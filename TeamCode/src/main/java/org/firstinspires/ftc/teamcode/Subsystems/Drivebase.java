package org.firstinspires.ftc.teamcode.Subsystems;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ReadWriteFile;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.Settings.GamepadSettings;
import org.firstinspires.ftc.teamcode.Settings.InputModification;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;

public class Drivebase {

    private Follower follower;

    private Pose robotPose;
    private double aimError;
    private double aimTurn;
    public static double kP = 0.1;


//    private File file;
//    private FileWriter writer;

    public void init(HardwareMap hwMap, Pose startingPose) {
        follower = Constants.create(hwMap);
        follower.setPose(startingPose);

        robotPose = startingPose;
//        follower.localizer.reset();
    }

    private double deadzonedStickInput(double input) {
        if (Math.abs(input) > GamepadSettings.GP1_STICK_DEADZONE) {
            return input;
        } else {
            return 0;
        }
    }
    public void manualDrive(AIMPad aimPad) {

        double y = InputModification.poweredInput(deadzonedStickInput(-aimPad.getLeftStickY()), GamepadSettings.EXPONENT_MODIFIER);
        double x = InputModification.poweredInput(deadzonedStickInput(-aimPad.getLeftStickX()), GamepadSettings.EXPONENT_MODIFIER);
        double rx = InputModification.poweredInput(deadzonedStickInput(-aimPad.getRightStickX()), GamepadSettings.EXPONENT_MODIFIER_HEADING);

        follower.manual(y, x, rx);
    }

    public void update() {
        follower.update();
        robotPose = follower.pose();
    }

    public void recordPose() {

    }

    public void telemetry(Telemetry telemetry) {
        telemetry.addData("Current Pose", robotPose);
    }

    public void aimTelemetry(Telemetry telemetry) {
        telemetry.addData("Aim error used (deg)", "%.1f", Math.toDegrees(aimError));
        telemetry.addData("Aim turn command", "%.3f", aimTurn);
    }

    public void setHeading(double x, double y, double heading) {
        follower.hold(new Pose(x, y, heading));
    }

    public void setOrbit(AIMPad aimPad, double heading) {

        double y = InputModification.poweredInput(deadzonedStickInput(-aimPad.getLeftStickY()), GamepadSettings.EXPONENT_MODIFIER);
        double x = InputModification.poweredInput(deadzonedStickInput(-aimPad.getLeftStickX()), GamepadSettings.EXPONENT_MODIFIER);

        double delta = heading - robotPose.heading();
        aimError = Math.atan2(Math.sin(delta), Math.cos(delta));
        aimTurn = aimError * kP;
        follower.manual(y, x, aimTurn);
    }

    public Pose getPose() {
        return robotPose;
    }

}
