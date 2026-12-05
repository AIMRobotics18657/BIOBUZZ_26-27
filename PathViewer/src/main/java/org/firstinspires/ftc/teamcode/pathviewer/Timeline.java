package org.firstinspires.ftc.teamcode.pathviewer;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Turns an auto's action sequence into a time-indexed animation. Path geometry and heading come
 * straight from the Pedro {@link Path} objects; only speeds are estimated, with a trapezoidal
 * profile limited by whichever of translation or rotation takes longer.
 */
final class Timeline {
    static final int SAMPLES = 240;

    final Auto auto;
    final List<Segment> segments;
    final double totalTime;

    private Timeline(Auto auto, List<Segment> segments) {
        this.auto = auto;
        this.segments = Collections.unmodifiableList(segments);
        this.totalTime = segments.isEmpty() ? 0 : segments.get(segments.size() - 1).end();
    }

    static Timeline build(Auto auto, SimSettings sim) {
        List<Segment> segments = new ArrayList<>();
        Pose current = auto.startPose;
        double time = 0;
        int moves = 0;
        for (int i = 0; i < auto.steps.size(); i++) {
            Auto.Step step = auto.steps.get(i);
            Segment segment;
            switch (step.kind) {
                case PATH: segment = Segment.path(i, step, time, sim); break;
                case TURN: segment = Segment.turn(i, step, time, current, sim); break;
                case WAIT: segment = Segment.hold(i, step, time, current, step.seconds); break;
                default:   segment = Segment.hold(i, step, time, current, 0); break;
            }
            // Counted among moves only, so inserting a wait doesn't recolour later paths.
            if (segment.moves()) segment.ordinal = moves++;
            segments.add(segment);
            current = segment.endPose();
            time = segment.end();
        }
        return new Timeline(auto, segments);
    }

    Pose poseAt(double time) {
        if (segments.isEmpty()) return auto.startPose;
        return segments.get(segmentIndexAt(time)).poseAt(time);
    }

    /** Zero-length steps (instant actions) are skipped so the robot shows the step it is doing. */
    int segmentIndexAt(double time) {
        for (int i = 0; i < segments.size(); i++) {
            Segment s = segments.get(i);
            if (time < s.end() && s.duration > 0) return i;
        }
        return segments.size() - 1;
    }

    static final class Segment {
        final int index;
        final Auto.Kind kind;
        final String label;
        final Path path;
        final double start;
        final double duration;
        final double length;
        final double turn;
        final boolean turnLimited;
        int ordinal = -1;
        /** Poses at evenly spaced progress; a single pose for steps that don't move. */
        final Pose[] trace;

        private final double[] cumulativeDistance;
        private final double[] cumulativeTurn;
        private final double profileDistance;
        private final double profileVelocity;
        private final double profileAcceleration;
        private final double profileDuration;

        private Segment(int index, Auto.Step step, double start, double duration, Pose[] trace,
                        double[] cumulativeDistance, double[] cumulativeTurn, boolean turnLimited,
                        double profileDistance, double profileVelocity, double profileAcceleration) {
            this.index = index;
            this.kind = step.kind;
            this.label = step.label;
            this.path = step.path;
            this.start = start;
            this.duration = duration;
            this.trace = trace;
            this.cumulativeDistance = cumulativeDistance;
            this.cumulativeTurn = cumulativeTurn;
            this.length = cumulativeDistance[cumulativeDistance.length - 1];
            this.turn = cumulativeTurn[cumulativeTurn.length - 1];
            this.turnLimited = turnLimited;
            this.profileDistance = profileDistance;
            this.profileVelocity = profileVelocity;
            this.profileAcceleration = profileAcceleration;
            this.profileDuration = Profile.duration(profileDistance, profileVelocity, profileAcceleration);
        }

        static Segment hold(int index, Auto.Step step, double start, Pose pose, double seconds) {
            double[] zero = {0};
            return new Segment(index, step, start, seconds, new Pose[]{pose}, zero, zero, false, 0, 1, 1);
        }

        static Segment path(int index, Auto.Step step, double start, SimSettings sim) {
            Pose[] trace = new Pose[SAMPLES + 1];
            for (int i = 0; i <= SAMPLES; i++) trace[i] = step.path.get((double) i / SAMPLES);
            return moving(index, step, start, trace, sim);
        }

        // Pedro's hold drives the shortest way to the target heading.
        static Segment turn(int index, Auto.Step step, double start, Pose from, SimSettings sim) {
            double delta = signedAngle(step.heading - from.heading());
            Pose[] trace = new Pose[SAMPLES + 1];
            for (int i = 0; i <= SAMPLES; i++) {
                trace[i] = from.withHeading(from.heading() + delta * i / SAMPLES);
            }
            return moving(index, step, start, trace, sim);
        }

        private static Segment moving(int index, Auto.Step step, double start, Pose[] trace, SimSettings sim) {
            double[] distance = new double[trace.length];
            double[] turn = new double[trace.length];
            for (int i = 1; i < trace.length; i++) {
                Pose a = trace[i - 1], b = trace[i];
                distance[i] = distance[i - 1] + Math.hypot(b.x() - a.x(), b.y() - a.y());
                turn[i] = turn[i - 1] + Math.abs(signedAngle(b.heading() - a.heading()));
            }
            double length = distance[trace.length - 1];
            double totalTurn = turn[trace.length - 1];
            double turnRate = Math.toRadians(sim.maxTurnRateDeg);
            double turnAccel = Math.toRadians(sim.maxTurnAccelerationDeg);
            double driveTime = Profile.duration(length, sim.maxVelocity, sim.maxAcceleration);
            double turnTime = Profile.duration(totalTurn, turnRate, turnAccel);
            boolean turnLimited = turnTime > driveTime;
            double duration = Math.max(driveTime, turnTime);
            return turnLimited
                    ? new Segment(index, step, start, duration, trace, distance, turn, true,
                            totalTurn, turnRate, turnAccel)
                    : new Segment(index, step, start, duration, trace, distance, turn, false,
                            length, sim.maxVelocity, sim.maxAcceleration);
        }

        /** Paths and turns; waits and instant actions stay put. */
        boolean moves() {
            return kind == Auto.Kind.PATH || kind == Auto.Kind.TURN;
        }

        double end() {
            return start + duration;
        }

        Pose endPose() {
            return trace[trace.length - 1];
        }

        Pose poseAt(double time) {
            if (duration <= 0 || profileDistance <= 0) return time <= start ? trace[0] : endPose();
            double local = clamp((time - start) / duration, 0, 1) * profileDuration;
            double travelled = Profile.distanceAt(local, profileDistance, profileVelocity, profileAcceleration);
            double t = invert(turnLimited ? cumulativeTurn : cumulativeDistance, travelled);
            if (path != null) return path.get(t);
            double exact = t * (trace.length - 1);
            int i = (int) Math.min(trace.length - 2, Math.floor(exact));
            double f = exact - i;
            Pose a = trace[i], b = trace[i + 1];
            return new Pose(a.x() + (b.x() - a.x()) * f, a.y() + (b.y() - a.y()) * f,
                    a.heading() + signedAngle(b.heading() - a.heading()) * f);
        }

        private static double invert(double[] cumulative, double value) {
            int lo = 0, hi = cumulative.length - 1;
            if (value <= cumulative[lo]) return 0;
            if (value >= cumulative[hi]) return 1;
            while (hi - lo > 1) {
                int mid = (lo + hi) >>> 1;
                if (cumulative[mid] <= value) lo = mid; else hi = mid;
            }
            double span = cumulative[hi] - cumulative[lo];
            double frac = span <= 0 ? 0 : (value - cumulative[lo]) / span;
            return (lo + frac) / (cumulative.length - 1);
        }
    }

    static double signedAngle(double radians) {
        return Math.atan2(Math.sin(radians), Math.cos(radians));
    }

    static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Symmetric trapezoidal (or triangular, for short moves) velocity profile. */
    static final class Profile {
        private Profile() {}

        static double duration(double distance, double velocity, double acceleration) {
            if (distance <= 0) return 0;
            if (distance >= velocity * velocity / acceleration) {
                return distance / velocity + velocity / acceleration;
            }
            return 2 * Math.sqrt(distance / acceleration);
        }

        static double distanceAt(double t, double distance, double velocity, double acceleration) {
            double total = duration(distance, velocity, acceleration);
            if (t <= 0) return 0;
            if (t >= total) return distance;
            double peak = Math.min(velocity, Math.sqrt(distance * acceleration));
            double rampTime = peak / acceleration;
            double rampDistance = 0.5 * acceleration * rampTime * rampTime;
            if (t < rampTime) return 0.5 * acceleration * t * t;
            if (t < total - rampTime) return rampDistance + peak * (t - rampTime);
            double remaining = total - t;
            return distance - 0.5 * acceleration * remaining * remaining;
        }
    }
}
