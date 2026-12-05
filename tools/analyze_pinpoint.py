#!/usr/bin/env python3
"""Analyze CSV trials from the FTC SDK 12 Pinpoint diagnostic OpModes."""

import argparse
import csv
import json
import math
from collections import defaultdict
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

NUMERIC_FIELDS = (
    "elapsed_s", "mark", "firmware", "yaw_scalar", "ticks_per_mm", "x_requested_mm",
    "y_requested_mm", "x_offset_mm", "y_offset_mm", "x_pre_reset_mm", "y_pre_reset_mm",
    "forward_ticks", "strafe_ticks", "forward_mm", "strafe_mm", "expected_forward_mm",
    "expected_strafe_mm", "residual_forward_mm", "residual_strafe_mm", "x_mm", "y_mm",
    "delta_heading_rad", "heading_unwrapped_rad", "dx_mm", "dy_mm", "host_update_ms",
    "device_loop_us",
)


def load_trial(path):
    with path.open(newline="") as source:
        reader = csv.DictReader(source)
        missing = set(NUMERIC_FIELDS + ("mode", "profile", "status")) - set(reader.fieldnames or ())
        if missing:
            raise ValueError(f"{path.name} is missing columns: {', '.join(sorted(missing))}")
        rows = list(reader)
    ready = [row for row in rows if row["status"] == "READY"]
    if not ready:
        raise ValueError(f"{path.name} has no READY readings")
    data = {field: np.array([float(row[field]) for row in ready]) for field in NUMERIC_FIELDS}
    if any(not np.isfinite(values).all() for values in data.values()):
        raise ValueError(f"{path.name} contains a non-finite required reading")
    metadata = dict(mode=ready[0]["mode"], profile=ready[0]["profile"],
                    rejected_status_rows=len(rows) - len(ready))
    return data, metadata


def rms(vectors):
    return float(np.sqrt(np.mean(np.sum(np.square(vectors), axis=1))))


def assess_shapes(angle, time, position):
    # Each model uses baseline-relative coordinates. Circle is one rotating rigid offset.
    c = np.cos(angle) - 1
    s = np.sin(angle)
    circle = np.empty((len(angle), 2, 2))
    circle[:, 0, :] = np.column_stack((c, -s))
    circle[:, 1, :] = np.column_stack((s, c))
    parameters, *_ = np.linalg.lstsq(circle.reshape(-1, 2), position.ravel(), rcond=None)
    circle_prediction = circle @ parameters

    scaled_time = time / max(float(time[-1]), 0.001)
    drift = scaled_time[:, None]
    ellipse = np.column_stack((c, s))
    # The circular trajectory's radius may also change approximately linearly with travel.
    rotated = circle + np.eye(2)
    radius_change = (angle / (2 * np.pi))[:, None, None] * rotated
    spiral = np.concatenate((circle, radius_change), axis=2)
    no_motion = np.zeros_like(position)
    predictions = {"stationary": (0, no_motion), "circle": (2, circle_prediction)}
    for name, basis in (("linear_drift", drift), ("ellipse", ellipse)):
        coefficients, *_ = np.linalg.lstsq(basis, position, rcond=None)
        predictions[name] = (coefficients.size, basis @ coefficients)
    spiral_parameters, *_ = np.linalg.lstsq(spiral.reshape(-1, 4), position.ravel(), rcond=None)
    predictions["spiral_like"] = (4, spiral @ spiral_parameters)

    count = position.size
    scores = {}
    for name, (size, prediction) in predictions.items():
        residual = position - prediction
        # A small floor avoids ranking models on floating-point or CSV rounding differences.
        variance = max(float(np.mean(residual**2)), 0.01**2)
        scores[name] = {"bic": count * math.log(variance) + size * math.log(count),
                        "residual_rms_mm": rms(residual)}
    best = min(scores, key=lambda name: scores[name]["bic"])
    baseline_sse = np.sum((position - np.mean(position, axis=0))**2)
    circle_r2 = None if baseline_sse <= 1e-12 else float(
        1 - np.sum((position - circle_prediction)**2) / baseline_sse
    )
    return parameters, circle_prediction, predictions[best][1], best, scores, circle_r2


def revolution_closures(angle, position, direction):
    progress = direction * angle
    result = []
    revolutions = int(max(0.0, float(np.max(progress))) // (2 * np.pi))
    for revolution in range(1, revolutions + 1):
        target = revolution * 2 * np.pi
        crossings = np.flatnonzero((progress[:-1] < target) & (progress[1:] >= target))
        if not len(crossings):
            continue
        index = crossings[0]
        fraction = (target - progress[index]) / (progress[index + 1] - progress[index])
        endpoint = position[index] + fraction * (position[index + 1] - position[index])
        result.append({"turn": revolution, "dx_mm": float(endpoint[0]), "dy_mm": float(endpoint[1]),
                       "displacement_mm": float(np.linalg.norm(endpoint))})
    return result


def physical_references(data, references):
    results = []
    counts = np.column_stack((data["forward_ticks"], data["strafe_ticks"])).astype(np.int64)
    for mark, expected in references.items():
        matches = np.flatnonzero(data["mark"] == int(mark))
        if not len(matches):
            results.append({"mark": int(mark), "error": "Mark missing or sample rejected"})
            continue
        index = matches[0]
        result = {"mark": int(mark), "delta_heading_deg": float(np.degrees(data["delta_heading_rad"][index])),
                  "reported_displacement_mm": [float(data["dx_mm"][index]), float(data["dy_mm"][index])]}
        if "dx_mm" in expected and "dy_mm" in expected:
            physical = np.array([expected["dx_mm"], expected["dy_mm"]])
            difference = result["reported_displacement_mm"] - physical
            result["physical_displacement_mm"] = physical.tolist()
            result["pose_minus_physical_mm"] = difference.tolist()
            result["pose_error_mm"] = float(np.linalg.norm(difference))
        if "angle_deg" in expected:
            result["physical_angle_deg"] = expected["angle_deg"]
            result["heading_error_deg"] = result["delta_heading_deg"] - expected["angle_deg"]
        for axis, slot in (("forward", 0), ("strafe", 1)):
            distance = expected.get(axis + "_mm")
            if distance:
                delta = (counts[index, slot] - counts[0, slot] + 2**31) % 2**32 - 2**31
                result[axis + "_signed_ticks_per_mm"] = float(delta / distance)
        results.append(result)
    return results


def analyze(data, metadata, measured_offsets, references):
    angle = data["delta_heading_rad"]
    angle_deg = np.degrees(angle)
    time = data["elapsed_s"]
    position = np.column_stack((data["dx_mm"], data["dy_mm"]))
    distance = np.linalg.norm(position, axis=1)
    actual = np.column_stack((data["forward_mm"], data["strafe_mm"]))
    offsets = [float(data["x_offset_mm"][0]), float(data["y_offset_mm"][0])]
    requested = [float(data["x_requested_mm"][0]), float(data["y_requested_mm"][0])]
    direction = 1 if angle[np.argmax(np.abs(angle))] >= 0 else -1
    turning = len(angle) >= 12 and np.ptp(angle) >= math.pi / 2
    direction_label = ("CCW" if direction > 0 else "CW") if turning else "short or stationary"
    summary = dict(metadata, direction=direction_label, ready_rows=len(angle),
                   firmware=int(data["firmware"][0]), yaw_scalar=float(data["yaw_scalar"][0]),
                   requested_ticks_per_mm=float(data["ticks_per_mm"][0]),
                   requested_offsets_mm=requested, readback_offsets_mm=offsets,
                   initial_pedro_offsets_before_reset_mm=[
                       float(data["x_pre_reset_mm"][0]), float(data["y_pre_reset_mm"][0])
                   ],
                   median_host_update_ms=float(np.median(data["host_update_ms"])),
                   median_device_loop_us=float(np.median(data["device_loop_us"])),
                   readback_minus_request_mm=(np.array(offsets) - requested).tolist(),
                   max_baseline_displacement_mm=float(distance.max()),
                   final_displacement_mm=float(distance[-1]), final_heading_change_deg=float(angle_deg[-1]),
                   physical_references=physical_references(data, references))
    circle = None
    errors = np.diff(position, axis=0)
    if turning:
        radius, circle, best_prediction, best, scores, r_squared = assess_shapes(angle, time, position)
        errors = np.diff(position - best_prediction, axis=0)
        slope, *_ = np.linalg.lstsq(angle[:, None], actual, rcond=None)
        encoder_fit = angle[:, None] * slope
        effective = np.array([-slope[0, 0], slope[0, 1]])
        h0 = data["heading_unwrapped_rad"][0] - angle[0]
        rotate_to_body = np.array([[np.cos(h0), np.sin(h0)], [-np.sin(h0), np.cos(h0)]])
        predicted_tracking_offset_body = np.array([effective[1] - offsets[1], effective[0] - offsets[0]])
        summary.update(
            encoder_predicted_tracking_offset_initial_robot_mm=predicted_tracking_offset_body.tolist(),
            effective_pod_offsets_mm=effective.tolist(),
            effective_minus_readback_mm=(effective - offsets).tolist(),
            effective_minus_physically_measured_mm=(
                (effective - measured_offsets).tolist() if measured_offsets is not None else None
            ),
            encoder_fit_rms_mm_per_axis=np.sqrt(np.mean((actual - encoder_fit)**2, axis=0)).tolist(),
            effective_tracking_offset_field_mm=radius.tolist(),
            effective_tracking_offset_initial_robot_mm=(rotate_to_body @ radius).tolist(),
            circle_predicted_peak_displacement_mm=float(2 * np.linalg.norm(radius)),
            circle_r_squared=r_squared,
            circle_systematic_rms_mm=rms(circle),
            circle_residual_rms_mm=rms(position - circle),
            best_candidate_shape=best,
            model_scores=scores,
            pose_closure_at_device_reported_turns=revolution_closures(angle, position, direction),
        )

    # Flag abrupt residual steps for review. Compare with sample gaps and device status.
    step = np.linalg.norm(errors, axis=1)
    if len(step):
        median = np.median(step)
        mad = np.median(np.abs(step - median))
        threshold = max(15.0, median + 8 * 1.4826 * mad)
        summary["abrupt_step_candidates"] = [
            {"time_s": float(time[i + 1]), "residual_step_mm": float(step[i]),
             "sample_gap_s": float(time[i + 1] - time[i])}
            for i in np.flatnonzero(step > threshold)
        ]
    return summary, circle


def plot_trial(path, data, summary, circle):
    angle = np.degrees(data["delta_heading_rad"])
    t = data["elapsed_s"]
    x, y = data["dx_mm"], data["dy_mm"]
    abscissa = angle if summary["direction"] in ("CW", "CCW") else t
    label = "Accumulated heading change (°)" if abscissa is angle else "Elapsed time (s)"
    fig, panels = plt.subplots(3, 3, figsize=(14, 11), layout="constrained")
    fig.suptitle(f"{path.stem}  |  {summary['direction']}")
    ax = panels[0, 0]
    ax.plot(x, y, label="Pinpoint")
    if circle is not None:
        ax.plot(circle[:, 0], circle[:, 1], "--", label="Rotating-offset fit")
        ax.legend()
    ax.set(xlabel="ΔX (mm)", ylabel="ΔY (mm)", title="Position trajectory")
    ax.set_aspect("equal", adjustable="datalim")
    panels[0, 1].plot(abscissa, data["x_mm"])
    panels[0, 1].set(title="Reported X", ylabel="X (mm)", xlabel=label)
    panels[0, 2].plot(abscissa, data["y_mm"])
    panels[0, 2].set(title="Reported Y", ylabel="Y (mm)", xlabel=label)
    for column, axis in enumerate(("forward", "strafe")):
        ax = panels[1, column]
        ax.plot(abscissa, data[f"{axis}_mm"], label="Actual from raw ticks")
        ax.plot(abscissa, data[f"expected_{axis}_mm"], "--", label="Expected from offset")
        ax.legend()
        ax.set(title=f"{axis.title()} encoder displacement", ylabel="Displacement (mm)", xlabel=label)
    panels[1, 2].plot(abscissa, data["residual_forward_mm"], label="Forward")
    panels[1, 2].plot(abscissa, data["residual_strafe_mm"], label="Strafe")
    panels[1, 2].legend()
    panels[1, 2].set(title="Encoder compensation residuals", ylabel="Residual (mm)", xlabel=label)
    panels[2, 0].plot(abscissa, np.hypot(x, y))
    panels[2, 0].set(title="Displacement from baseline", ylabel="Distance (mm)", xlabel=label)
    if circle is not None:
        panels[2, 1].plot(abscissa, x - circle[:, 0], label="X")
        panels[2, 1].plot(abscissa, y - circle[:, 1], label="Y")
        panels[2, 1].legend()
    panels[2, 1].set(title="Rotating-offset fit residuals", ylabel="Residual (mm)", xlabel=label)
    panels[2, 2].plot(t, angle)
    marked = data["mark"] > 0
    panels[2, 2].scatter(t[marked], angle[marked], label="Measurement marks", s=12)
    panels[2, 2].set(title="Unwrapped heading", ylabel="Heading change (°)", xlabel="Elapsed time (s)")
    for ax in panels.flat:
        ax.grid(alpha=0.25)
    fig.savefig(path, dpi=150)
    plt.close(fig)


def compare(trials, destination):
    groups = defaultdict(list)
    for summary, data in trials:
        if summary["direction"] in ("CW", "CCW"):
            key = (summary["mode"], summary["profile"], summary["direction"],
                   summary["requested_ticks_per_mm"], tuple(summary["readback_offsets_mm"]))
            groups[key].append((summary, data))

    comparisons = []
    if not groups:
        return comparisons

    fig, ax = plt.subplots(figsize=(10, 6), layout="constrained")
    for (mode, profile, direction, resolution, offsets), members in sorted(groups.items()):
        label = f"{mode} / {profile} / {direction} / {resolution:.2f} ticks/mm"
        if profile == "CUSTOM":
            label += f" / ({offsets[0]:.1f}, {offsets[1]:.1f}) mm"
        color = None
        for summary, data in members:
            sign = 1 if direction == "CCW" else -1
            line, = ax.plot(sign * np.degrees(data["delta_heading_rad"]),
                            np.hypot(data["dx_mm"], data["dy_mm"]),
                            alpha=0.65, color=color, label=label if color is None else None)
            color = line.get_color()
        comparisons.append(dict(mode=mode, profile=profile, direction=direction,
                                ticks_per_mm=resolution, readback_offsets_mm=offsets, trials=len(members)))
        for field in ("max_baseline_displacement_mm", "effective_pod_offsets_mm",
                      "circle_residual_rms_mm", "effective_tracking_offset_initial_robot_mm"):
            values = np.asarray([summary[field] for summary, _ in members])
            standard_deviation = np.std(values, axis=0, ddof=1).tolist() if len(values) > 1 else None
            comparisons[-1][field] = {"mean": np.mean(values, axis=0).tolist(), "sample_sd": standard_deviation}
    ax.set(xlabel="Heading traveled in the trial direction (°)", ylabel="Baseline displacement (mm)",
           title="Rotation trial comparison")
    ax.grid(alpha=0.25)
    ax.legend()
    fig.savefig(destination, dpi=150)
    plt.close(fig)
    return comparisons


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("csv", type=Path, nargs="+", help="One diagnostic CSV per trial")
    parser.add_argument("--out", type=Path, default=Path("pinpoint-analysis"))
    parser.add_argument("--measured-offsets-mm", type=float, nargs=2, metavar=("X_OFFSET", "Y_OFFSET"))
    parser.add_argument("--references", type=Path, help="JSON mapping CSV filenames to physical mark measurements")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    references = json.loads(args.references.read_text()) if args.references else {}
    trials = []
    for index, path in enumerate(args.csv, 1):
        try:
            data, metadata = load_trial(path)
            summary, circle = analyze(data, metadata, args.measured_offsets_mm, references.get(path.name, {}))
        except (ValueError, TypeError) as error:
            parser.error(str(error))
        summary["source"] = str(path)
        plot_trial(args.out / f"{index:02d}-{path.stem}.png", data, summary, circle)
        trials.append((summary, data))

    comparisons = compare(trials, args.out / "rotation-comparison.png")
    report = {"trials": [summary for summary, _ in trials], "repeatability_groups": comparisons}
    summary_path = args.out / "summary.json"
    summary_path.write_text(json.dumps(report, indent=2, allow_nan=False) + "\n")
    print(summary_path)


if __name__ == "__main__":
    main()
