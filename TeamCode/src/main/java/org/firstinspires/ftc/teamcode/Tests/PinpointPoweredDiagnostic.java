package org.firstinspires.ftc.teamcode.Tests;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.Constants;

@TeleOp(name = "Pinpoint Diagnostic - Powered", group = "Diagnostics")
public class PinpointPoweredDiagnostic extends PinpointDiagnostic {
    private static final double MAX_TURN_POWER = 0.25;
    private static final double TURN_DEADZONE = 0.08;
    private Mecanum drive;
    private boolean enabled;

    @Override
    public void init() {
        super.init();
        drive = new Mecanum(hardwareMap, Constants.drivetrainConfig);
        drive.applyDrive(DrivePowers.zero());
    }

    @Override
    public void start() {
        super.start();
        enabled = true;
    }

    @Override
    public void loop() {
        double stick = -gamepad1.right_stick_x;
        double turn = enabled && gamepad1.left_bumper && Math.abs(stick) > TURN_DEADZONE
                ? MAX_TURN_POWER * stick : 0;
        drive.applyDrive(new DrivePowers(0, 0, turn));
        telemetry.addData("Powered rotation", "Hold LB and use right stick X | turn %.2f", turn);
        super.loop();
    }

    @Override
    protected String mode() {
        return "powered";
    }

    @Override
    public void stop() {
        if (drive != null) {
            drive.applyDrive(DrivePowers.zero());
        }
        super.stop();
    }
}
