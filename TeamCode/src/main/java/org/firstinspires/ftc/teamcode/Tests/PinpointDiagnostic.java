package org.firstinspires.ftc.teamcode.Tests;

import static org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit.MM;
import static org.firstinspires.ftc.robotcore.external.navigation.UnnormalizedAngleUnit.RADIANS;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver.DeviceStatus;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver.EncoderDirection;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver.GoBildaOdometryPods;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Gamepad;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@TeleOp(name = "Pinpoint Diagnostic", group = "Diagnostics")
public class PinpointDiagnostic extends OpMode {
    private static final int MAX_ROWS = 12000;
    private static final long SAMPLE_NANOS = 40_000_000L;
    private static final long CALIBRATION_WAIT_NANOS = 500_000_000L;
    private static final double MIN_ESTIMATE_ANGLE_RAD = Math.PI / 4;
    private static final String HEADER =
            "unix_ms,elapsed_s,host_update_ms,device_loop_us,mode,profile,mark,status,firmware,"
            + "yaw_scalar,ticks_per_mm,x_requested_mm,y_requested_mm,x_offset_mm,y_offset_mm,"
            + "x_pre_reset_mm,y_pre_reset_mm,forward_ticks,strafe_ticks,forward_mm,strafe_mm,"
            + "x_mm,y_mm,heading_deg,heading_unwrapped_rad,delta_heading_rad,vx_mm_s,vy_mm_s,"
            + "omega_rad_s,expected_forward_mm,expected_strafe_mm,residual_forward_mm,"
            + "residual_strafe_mm,effective_x_offset_mm,effective_y_offset_mm,dx_mm,dy_mm,distance_mm";

    private enum Profile {
        PEDRO(ConfigInfo.PINPOINT_PEDRO_X_OFFSET_IN, ConfigInfo.PINPOINT_PEDRO_Y_OFFSET_IN),
        BASIC(ConfigInfo.PINPOINT_BASIC_X_OFFSET_IN, ConfigInfo.PINPOINT_BASIC_Y_OFFSET_IN),
        ZERO(0, 0),
        CUSTOM(ConfigInfo.PINPOINT_PEDRO_X_OFFSET_IN, ConfigInfo.PINPOINT_PEDRO_Y_OFFSET_IN);

        final double xMm;
        final double yMm;

        Profile(double xInches, double yInches) {
            xMm = DistanceUnit.INCH.toMm(xInches);
            yMm = DistanceUnit.INCH.toMm(yInches);
        }
    }

    private GoBildaPinpointDriver pinpoint;
    private Profile profile = Profile.PEDRO;
    private GoBildaOdometryPods pods = GoBildaOdometryPods.goBILDA_4_BAR_POD;
    private final Gamepad previous = new Gamepad();
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private File directory;
    private volatile String saveStatus = "No trial saved";
    private List<String> rows;
    private boolean recording;
    private boolean started;
    private Sample baseline;
    private long calibrationStarted;
    private long lastUpdate;
    private long lastLogged;
    private int markNumber;
    private int firmware;
    private double customX = Math.round(Profile.CUSTOM.xMm);
    private double customY = Math.round(Profile.CUSTOM.yMm);
    private double xOffset;
    private double yOffset;
    private double xBeforeReset;
    private double yBeforeReset;
    private double yawScalar;
    private boolean readbackPending = true;

    @Override
    public void init() {
        directory = hardwareMap.appContext.getExternalFilesDir(null);
        pinpoint = hardwareMap.get(GoBildaPinpointDriver.class, ConfigInfo.PINPOINT_NAME);
        firmware = pinpoint.getDeviceVersion();
        pinpoint.setEncoderDirections(EncoderDirection.REVERSED, EncoderDirection.REVERSED);
        pinpoint.setEncoderResolution(pods);
        writeOffsets();
        xBeforeReset = pinpoint.getXOffset(MM);
        yBeforeReset = pinpoint.getYOffset(MM);
        pinpoint.resetPosAndIMU();
        calibrationStarted = System.nanoTime();
        telemetry.setMsTransmissionInterval(100);
    }

    @Override
    public void init_loop() {
        loop();
    }

    @Override
    public void start() {
        started = true;
        baseline = null;
    }

    @Override
    public void loop() {
        pinpoint.update();
        Sample current = new Sample(System.nanoTime());
        double updateMs = lastUpdate == 0 ? 0 : (current.nanos - lastUpdate) / 1e6;
        lastUpdate = current.nanos;
        boolean ready = current.status == DeviceStatus.READY
                && current.nanos - calibrationStarted >= CALIBRATION_WAIT_NANOS;
        if (ready && readbackPending) {
            xOffset = pinpoint.getXOffset(MM);
            yOffset = pinpoint.getYOffset(MM);
            yawScalar = pinpoint.getYawScalar();
            readbackPending = false;
        }

        if (ready && !recording && rows == null) {
            selectConfiguration();
        }

        if (ready && !readbackPending && !recording && rows == null
                && (baseline == null || (gamepad1.a && !previous.a))) {
            baseline = current;
        }
        if (gamepad1.b && !previous.b) {
            if (recording) {
                recording = false;
            } else if (started && ready && !readbackPending && rows == null) {
                baseline = current;
                rows = new ArrayList<>();
                markNumber = 0;
                lastLogged = 0;
                recording = true;
            }
        }
        if (baseline != null) {
            boolean mark = recording && gamepad1.x && !previous.x;
            if (mark) {
                markNumber++;
            }
            report(current, updateMs, mark);
        }
        if (gamepad1.y && !previous.y) {
            save();
        }
        previous.copy(gamepad1);

        telemetry.addData("Controls", "A baseline | B start/stop | X mark | Y save");
        telemetry.addData("Profiles", "Left Pedro | Up Basic | Right zero | Down toggle pods");
        telemetry.addData("Custom offsets", "Hold RB: left/right adjust X, down/up adjust Y by 1 mm");
        telemetry.addData("Recording", rows == null ? "Idle" : (recording ? "Recording " : "Save with Y, rows ") + rows.size());
        telemetry.addData("File", saveStatus);
        telemetry.addData("Device", "%s | firmware %d | yaw scalar %.7f", current.status, firmware, yawScalar);
        telemetry.addData("Cadence", "Host %.1f ms | device %d us", updateMs, pinpoint.getLoopTime());
        telemetry.addData("Offsets W/R (mm)", "%s: X %.2f / %.2f, Y %.2f / %.2f", profile,
                requestedX(), xOffset, requestedY(), yOffset);
        telemetry.addData("Pedro offsets before init reset (mm)", "X %.2f, Y %.2f", xBeforeReset, yBeforeReset);
        telemetry.addData("Requested resolution (ticks/mm)", "%s | %.8f", pods, ticksPerMm());
        telemetry.update();
    }

    private void report(Sample current, double updateMs, boolean mark) {
        double angle = current.heading - baseline.heading;
        // The device counts are signed 32-bit. Integer subtraction preserves short deltas over rollover.
        double forward = (current.forwardTicks - baseline.forwardTicks) / ticksPerMm();
        double strafe = (current.strafeTicks - baseline.strafeTicks) / ticksPerMm();
        double expectedForward = -xOffset * angle;
        double expectedStrafe = yOffset * angle;
        double residualForward = forward - expectedForward;
        double residualStrafe = strafe - expectedStrafe;
        double effectiveX = Math.abs(angle) >= MIN_ESTIMATE_ANGLE_RAD ? -forward / angle : Double.NaN;
        double effectiveY = Math.abs(angle) >= MIN_ESTIMATE_ANGLE_RAD ? strafe / angle : Double.NaN;
        double dx = current.x - baseline.x;
        double dy = current.y - baseline.y;
        double distance = Math.hypot(dx, dy);
        double headingDeg = AngleUnit.DEGREES.fromRadians(current.heading);

        telemetry.addData("Ticks (device)", "Forward %d | Strafe %d", current.forwardTicks, current.strafeTicks);
        telemetry.addData("Actual / expected (mm)", "Forward %.1f / %.1f | Strafe %.1f / %.1f",
                forward, expectedForward, strafe, expectedStrafe);
        telemetry.addData("Encoder residuals (mm)", "Forward %.1f | Strafe %.1f", residualForward, residualStrafe);
        telemetry.addData("Effective offsets (mm, spin only)", "X %.1f | Y %.1f", effectiveX, effectiveY);
        telemetry.addData("Pose", "X %.1f mm | Y %.1f mm | Heading %.1f deg", current.x, current.y, headingDeg);
        telemetry.addData("Displacement (mm)", "dX %.1f | dY %.1f | norm %.1f", dx, dy, distance);
        telemetry.addData("Unwrapped heading (rad)", "%.4f | baseline delta %.4f", current.heading, angle);
        telemetry.addData("Velocity", "X %.1f mm/s | Y %.1f mm/s | %.4f rad/s",
                current.vx, current.vy, current.omega);
        telemetry.addData("Last mark", markNumber);

        if (recording && (rows.isEmpty() || mark || current.nanos - lastLogged >= SAMPLE_NANOS)) {
            rows.add(String.format(Locale.US,
                    "%d,%.6f,%.3f,%d,%s,%s,%d,%s,%d,%.8f,%.8f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,"
                    + "%d,%d,%.4f,%.4f,%.4f,%.4f,%.6f,%.8f,%.8f,%.4f,%.4f,%.8f,%.4f,%.4f,"
                    + "%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f",
                    current.unixMs, (current.nanos - baseline.nanos) / 1e9, updateMs,
                    pinpoint.getLoopTime(), mode(), profile, mark ? markNumber : 0, current.status,
                    firmware, yawScalar, ticksPerMm(), requestedX(), requestedY(), xOffset, yOffset,
                    xBeforeReset, yBeforeReset, current.forwardTicks, current.strafeTicks, forward, strafe,
                    current.x, current.y, headingDeg, current.heading, angle, current.vx, current.vy,
                    current.omega, expectedForward, expectedStrafe, residualForward, residualStrafe,
                    effectiveX, effectiveY, dx, dy, distance));
            lastLogged = current.nanos;
            if (rows.size() >= MAX_ROWS) {
                recording = false;
            }
        }
    }

    protected String mode() {
        return "manual";
    }

    private double ticksPerMm() {
        return pods == GoBildaOdometryPods.goBILDA_4_BAR_POD ? 19.89436789 : 13.26291192;
    }

    private void selectConfiguration() {
        boolean left = gamepad1.dpad_left && !previous.dpad_left;
        boolean right = gamepad1.dpad_right && !previous.dpad_right;
        boolean up = gamepad1.dpad_up && !previous.dpad_up;
        boolean down = gamepad1.dpad_down && !previous.dpad_down;
        if (!(left || right || up || down)) {
            return;
        }
        if (gamepad1.right_bumper) {
            customX += (right ? 1 : 0) - (left ? 1 : 0);
            customY += (up ? 1 : 0) - (down ? 1 : 0);
            changeProfile(Profile.CUSTOM);
        } else if (left) {
            changeProfile(Profile.PEDRO);
        } else if (up) {
            changeProfile(Profile.BASIC);
        } else if (right) {
            changeProfile(Profile.ZERO);
        } else {
            pods = pods == GoBildaOdometryPods.goBILDA_4_BAR_POD
                    ? GoBildaOdometryPods.goBILDA_SWINGARM_POD
                    : GoBildaOdometryPods.goBILDA_4_BAR_POD;
            pinpoint.setEncoderResolution(pods);
            baseline = null;
            readbackPending = true;
        }
    }

    private void changeProfile(Profile selected) {
        profile = selected;
        writeOffsets();
        baseline = null;
        readbackPending = true;
    }

    private double requestedX() {
        return profile == Profile.CUSTOM ? customX : profile.xMm;
    }

    private double requestedY() {
        return profile == Profile.CUSTOM ? customY : profile.yMm;
    }

    private void writeOffsets() {
        pinpoint.setOffsets(requestedX(), requestedY(), MM);
    }

    private void save() {
        if (rows == null) {
            return;
        }
        recording = false;
        List<String> trial = rows;
        rows = null;
        if (directory == null) {
            directory = hardwareMap.appContext.getFilesDir();
        }
        File target = new File(directory, "pinpoint_" + mode() + "_" + profile + "_" + System.currentTimeMillis() + ".csv");
        saveStatus = "Saving " + target.getName();
        writer.execute(() -> {
            File partial = new File(target.getPath() + ".partial");
            try {
                try (BufferedWriter output = new BufferedWriter(new FileWriter(partial))) {
                    output.write(HEADER);
                    output.newLine();
                    for (String row : trial) {
                        output.write(row);
                        output.newLine();
                    }
                }
                saveStatus = partial.renameTo(target) ? target.getAbsolutePath() : "Recover " + partial;
            } catch (IOException error) {
                saveStatus = "Save failed: " + error.getMessage();
            }
        });
    }

    @Override
    public void stop() {
        save();
        writer.shutdown();
    }

    private final class Sample {
        final long nanos;
        final long unixMs = System.currentTimeMillis();
        final DeviceStatus status = pinpoint.getDeviceStatus();
        final int forwardTicks = pinpoint.getEncoderX();
        final int strafeTicks = pinpoint.getEncoderY();
        final double x = pinpoint.getPosX(MM);
        final double y = pinpoint.getPosY(MM);
        final double heading = pinpoint.getHeading(RADIANS);
        final double vx = pinpoint.getVelX(MM);
        final double vy = pinpoint.getVelY(MM);
        final double omega = pinpoint.getHeadingVelocity(RADIANS);

        Sample(long nanos) {
            this.nanos = nanos;
        }
    }
}
