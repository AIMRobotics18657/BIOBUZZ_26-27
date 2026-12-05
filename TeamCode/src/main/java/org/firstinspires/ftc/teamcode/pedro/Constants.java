package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

public class Constants {
    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set(ConfigInfo.frontLeftDrive.getDeviceName());
        c.frontRightName.set(ConfigInfo.frontRightDrive.getDeviceName());
        c.backLeftName.set(ConfigInfo.backLeftDrive.getDeviceName());
        c.backRightName.set(ConfigInfo.backRightDrive.getDeviceName());
        c.frontLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.frontRightDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backLeftDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backRightDirection.set(DcMotorSimple.Direction.FORWARD);
    });

//    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
//        c.name.set("pinpoint");
//        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
//        c.xPodOffset.set(4.757489001657081);
//        c.yPodOffset.set(0.2542410698838122); //def wrong
//        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
//        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
//        c.globalDistanceUnit.set(DistanceUnit.INCH);
//        c.offsetUnits.set(DistanceUnit.INCH);
//    });
//public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
//    c.name.set(ConfigInfo.PINPOINT_NAME);
//    c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
//    c.xPodOffset.set(ConfigInfo.PINPOINT_PEDRO_X_OFFSET_IN);
//    c.yPodOffset.set(ConfigInfo.PINPOINT_PEDRO_Y_OFFSET_IN);
//    c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
//    c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
//    c.globalDistanceUnit.set(DistanceUnit.INCH);
//    c.offsetUnits.set(DistanceUnit.INCH);
//});
//
//    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
//        c.name.set("pinpoint");
//        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
//        c.xPodOffset.set(2.0);
//        c.yPodOffset.set(4.75);
//        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
//        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
//        c.globalDistanceUnit.set(DistanceUnit.INCH);
//        c.offsetUnits.set(DistanceUnit.INCH);
//    });

    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set("pinpoint");
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        c.xPodOffset.set(-5.147976011741819);
        c.yPodOffset.set(1.6726818234901728);
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });

    public static ForesightConfig foresightConfig = new ForesightConfig(
            c -> {
                Controller primaryTranslationalForward = Controller.proportional(0.33194758750057485);
                Controller secondaryTranslationalForward = Controller.proportional(0.12264576377856691);
                Controller primaryTranslationalLateral = Controller.proportional(0.8622423180753099);
                Controller secondaryTranslationalLateral = Controller.proportional(0.3185754969897628);

                c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
                c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

                c.coast.set(Controller.proportionalFeedforward(0.01534245612954652));
                c.brake.set(Controller.proportionalFeedforward(0.013041087710114542));

                c.headingFeedback.set(Controller.proportional(5.904128183157597));
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.06343557926229668, 0.005445271626412741));

                c.linearBrakeCoefficients.set(Matrix.diag(0.11873985106105062, 0.05640353890312636));
                c.quadraticBrakeCoefficients.set(Matrix.diag(0.001098259081726635, 0.001800953446711929));

                c.maxAchievableForwardVelocity.set(68.2040549262862);
                c.maxAchievableStrafeVelocity.set(54.924457642650694);
                c.naturalForwardDeceleration.set(38.88414642627327);
                c.naturalStrafeDeceleration.set(76.5842163650659);
            }
    );
    public static Follower create(HardwareMap h) {
        return new Follower(
                new PinpointLocalizer(h, localizerConfig),
                new Mecanum(h, drivetrainConfig),
                new Foresight(foresightConfig)
        );
    }


}