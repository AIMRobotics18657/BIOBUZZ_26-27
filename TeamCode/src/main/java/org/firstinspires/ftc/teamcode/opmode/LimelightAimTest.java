package org.firstinspires.ftc.teamcode.opmode;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;
import org.firstinspires.ftc.teamcode.Settings.GamepadSettings;
import org.firstinspires.ftc.teamcode.Settings.InputModification;
import org.firstinspires.ftc.teamcode.TeleOpConstants;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.vision.LimelightCamera;
import org.firstinspires.ftc.teamcode.vision.TargetLock;

import java.util.List;

/**
 * Teleop plus turn-to-target: pressing the aim button locks onto the target nearest the crosshair,
 * and while it is held the turn stick is replaced by a proportional controller that drives that
 * target's tx to 0, ignoring any others in frame. Translation stays on the sticks so the driver can
 * keep moving while aimed.
 *
 * Steers on tx directly rather than through Follower heading control, which needs the Foresight
 * constants that are still unmeasured.
 */
@TeleOp(name = "limelight_test", group = "Test")
public class LimelightAimTest extends OpMode {
    private Follower follower;
    private LimelightCamera camera;
    private final TargetLock lock = new TargetLock();
    private boolean fieldCentric = true;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(TeleOpConstants.ORIGIN);
        camera = new LimelightCamera(hardwareMap);

        telemetry.addLine("Initialized. Hold right bumper to aim. Press start.");
        telemetry.update();
    }

    @Override
    public void start() {
        follower.update();
        camera.start();
    }

    @Override
    public void loop() {
        camera.update();
        if (gamepad1.optionsWasPressed()) fieldCentric = !fieldCentric;

        if (gamepad1.shareWasPressed()) {
            follower.setHeading(0);
            lock.reset();
        }

        boolean aiming = gamepad1.right_bumper;
        double heading = follower.pose().heading();
        List<LimelightCamera.Target> targets = camera.ballTargets();
        if (aiming) {
            lock.update(targets, heading);
        } else {
            lock.reset();
        }

        LimelightCamera.Target target = lock.target();
        double turn = stickPower(-gamepad1.right_stick_x);
        if (aiming) turn = target == null ? 0.0 : aimTurn(target.tx);
        DrivePowers powers = new DrivePowers(
                stickPower(-gamepad1.left_stick_y), stickPower(-gamepad1.left_stick_x), turn);
        if (fieldCentric) powers = ManualDrive.fieldCentric(powers, heading);

        follower.manual(powers);
        follower.update();

        addTelemetry(aiming, target, targets.size(), turn);
    }

    private static double stickPower(double input) {
        if (Math.abs(input) <= GamepadSettings.GP1_STICK_DEADZONE) return 0.0;
        return InputModification.poweredInput(input, GamepadSettings.EXPONENT_MODIFIER);
    }

    /** Limelight tx is positive to the right; Pedro turn is positive counterclockwise. */
    private static double aimTurn(double tx) {
        if (Math.abs(tx) <= ConfigInfo.Aim.TOLERANCE_DEG) return 0.0;

        double magnitude = Math.max(Math.abs(tx) * ConfigInfo.Aim.KP, ConfigInfo.Aim.MIN_TURN);
        return -Math.signum(tx) * Range.clip(magnitude, 0.0, ConfigInfo.Aim.MAX_TURN);
    }

    @Override
    public void stop() {
        if (camera != null) camera.stop();
        if (follower != null) {
            follower.stop();
            follower.update();
        }
    }

    private void addTelemetry(boolean aiming, LimelightCamera.Target target, int targetCount, double turn) {
        Pose pose = follower.pose();
        telemetry.addData("mode", fieldCentric ? "field centric" : "robot centric");
        telemetry.addData("pipeline", camera.pipeline());
        telemetry.addData("ball targets", targetCount);
        if (target != null) {
            telemetry.addData("aim", turn == 0.0 ? "centered" : "turning");
            telemetry.addData("locked tx", "%.2f deg", target.tx);
        } else {
            telemetry.addData("aim", aiming ? "waiting for ball" : "hold right bumper");
        }
        if (aiming) telemetry.addData("aim turn", "%.2f", turn);
        telemetry.addData("heading", "%.2f deg", Math.toDegrees(pose.heading()));
        telemetry.addData("x", "%.2f", pose.x());
        telemetry.addData("y", "%.2f", pose.y());
        telemetry.update();
    }
}
