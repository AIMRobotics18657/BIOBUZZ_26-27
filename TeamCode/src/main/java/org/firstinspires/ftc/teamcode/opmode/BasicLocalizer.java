package org.firstinspires.ftc.teamcode.opmode;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;

import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

@TeleOp (name = "Basic Localizer")
public class BasicLocalizer extends OpMode {

    private GoBildaPinpointDriver pinpoint;
    double currentX = 6.25;
    double currentY = 8.5;

    @Override
    public void init() {
        pinpoint = hardwareMap.get(GoBildaPinpointDriver.class, ConfigInfo.PINPOINT_NAME);
        pinpoint.recalibrateIMU();
        pinpoint.resetPosAndIMU();
        pinpoint.setPosition(new Pose2D(DistanceUnit.INCH, 6.25, 8.5, AngleUnit.DEGREES, 0));
        pinpoint.setOffsets(ConfigInfo.PINPOINT_BASIC_X_OFFSET_IN, ConfigInfo.PINPOINT_BASIC_Y_OFFSET_IN, DistanceUnit.INCH);
        pinpoint.setEncoderDirections(GoBildaPinpointDriver.EncoderDirection.REVERSED, GoBildaPinpointDriver.EncoderDirection.REVERSED);
        pinpoint.setEncoderResolution(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
    }

    @Override
    public void loop() {
        pinpoint.update();
        currentX = pinpoint.getPosX(DistanceUnit.INCH);
        currentY = pinpoint.getPosY(DistanceUnit.INCH);

        telemetry.addData("x", currentX);
        telemetry.addData("y", currentY);
        telemetry.addData("current pose", pinpoint.getPosition());
        telemetry.update();

    }
}
