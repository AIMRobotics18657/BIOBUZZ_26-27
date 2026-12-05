package org.firstinspires.ftc.teamcode.Settings;

import com.aimrobotics.aimlib.util.HardwareInterface;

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

}
