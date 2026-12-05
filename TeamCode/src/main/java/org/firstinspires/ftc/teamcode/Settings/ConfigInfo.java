package org.firstinspires.ftc.teamcode.Settings;

import com.aimrobotics.aimlib.util.HardwareInterface;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

public  class ConfigInfo {
    public static final String PINPOINT_NAME = "pinpoint";
//    public static final double PINPOINT_PEDRO_X_OFFSET_IN = 4.489277817132905;
//    public static final double PINPOINT_PEDRO_Y_OFFSET_IN = -1.4069387480968565;
public static final double PINPOINT_PEDRO_X_OFFSET_IN = 2;
    public static final double PINPOINT_PEDRO_Y_OFFSET_IN = -4.75;
    public static final double PINPOINT_BASIC_X_OFFSET_IN = 4.75;
    public static final double PINPOINT_BASIC_Y_OFFSET_IN = 0.2542410698838122;

    public static final HardwareInterface leftIntake = new HardwareInterface("leftIntake", false, 0);
    public static final HardwareInterface rightIntake = new HardwareInterface("rightIntake", false, 1);

    public static final HardwareInterface bottomFlywheel = new HardwareInterface("bottomFlywheel", true, 2);
    public static final HardwareInterface topFlywheel = new HardwareInterface("topFlywheel", true, 3);


    public static final HardwareInterface rightFlower = new HardwareInterface("rightFlower", false, 4);
    public static final HardwareInterface leftFlower = new HardwareInterface("leftFlower", false, 1);

    public static final HardwareInterface gate = new HardwareInterface("gate", false, 5);

    public static final HardwareInterface frontLeftDrive = new HardwareInterface("flDrive", false, 3);
    public static final HardwareInterface frontRightDrive = new HardwareInterface("frDrive", true, 1);
    public static final HardwareInterface backLeftDrive = new HardwareInterface("blDrive", false, 2);
    public static final HardwareInterface backRightDrive = new HardwareInterface("brDrive", true, 0);

    public static final class Vision {
        public static final String LIMELIGHT = "limelight";
        public static final int DEFAULT_PIPELINE = 0;
        public static final int POLL_RATE_HZ = 100;
        public static final long MAX_STALENESS_MS = 200;
        public static final double FIELD_ORIGIN_OFFSET_X = 72.0;
        public static final double FIELD_ORIGIN_OFFSET_Y = 72.0;
    }

    /** Shot regression from the team's testing: mainSpeed = SPEED_SCALE * SPEED_BASE^distance(in). */
    public static final class Launcher {
        public static final double SPEED_SCALE = 1.30068;
        public static final double SPEED_BASE = 1.00815;
    }

    public static final class Aim {
        public static final double KP = 0.02;
        public static final double MIN_TURN = 0.08;
        public static final double MAX_TURN = 0.30;
        public static final double TOLERANCE_DEG = 1.0;
        public static final double MAX_JUMP_DEG = 8.0;
        public static final long LOCK_TIMEOUT_MS = 250;
    }

    public static final class Test {
        public static final String MOTOR = "LR";
        public static final DcMotorSimple.Direction MOTOR_DIRECTION = DcMotorSimple.Direction.FORWARD;
    }
}
