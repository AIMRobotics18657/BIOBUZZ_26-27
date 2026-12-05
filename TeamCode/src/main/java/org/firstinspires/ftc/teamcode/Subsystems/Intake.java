package org.firstinspires.ftc.teamcode.Subsystems;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.aimrobotics.aimlib.util.Mechanism;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

public class Intake extends Mechanism {

    private DcMotorEx rightIntake;
    private DcMotorEx leftIntake;

    public enum IntakeMode {
        IN(1),
        TEST1(0.1),
        STALLED(0.6),
        TEST3(0.3),
        TEST4(0.4),
        TEST5(0.5),
        TEST6(0.5),
        TEST7(0.5),
        TEST8(0.5),
        TEST9(0.5),
        OUT(-1),
        OFF(0);

        public final double power;

        IntakeMode (double power) {this.power = power;}
    }

    public IntakeMode activeIntakeMode = IntakeMode.OFF;

    @Override
    public void init(HardwareMap hwMap) {
        rightIntake = hwMap.get(DcMotorEx.class, ConfigInfo.rightIntake.getDeviceName());
        leftIntake = hwMap.get(DcMotorEx.class, ConfigInfo.leftIntake.getDeviceName());

        setRunMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        setRunMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        leftIntake.setDirection(DcMotorSimple.Direction.FORWARD);
        rightIntake.setDirection(DcMotorSimple.Direction.REVERSE);

    }
    public void setZeroPowerBehavior(DcMotorEx.ZeroPowerBehavior behavior) {
        rightIntake.setZeroPowerBehavior(behavior);
        leftIntake.setZeroPowerBehavior(behavior);
    }

    public void setRunMode(DcMotorEx.RunMode mode) {
        rightIntake.setMode(mode);
        leftIntake.setMode(mode);
    }

    @Override
    public void loop (AIMPad aimPad) {
        setPower(activeIntakeMode);
    }

    public void withGateClosed() {
        if (getCurrent() > 5.0) {
            activeIntakeMode = IntakeMode.STALLED;
//            setPower(IntakeMode.STALLED);
        } else {
            setPower(activeIntakeMode);
        }
    }
    public void withGateOpened() {
        setPower(activeIntakeMode);
    }

    public void setMode(IntakeMode mode) {
        activeIntakeMode = mode;
    }
    private void setLeftPower(IntakeMode mode) {
        leftIntake.setPower(activeIntakeMode.power);
    }
    private void setPower(IntakeMode mode) {
        leftIntake.setPower(activeIntakeMode.power);
        rightIntake.setPower(activeIntakeMode.power);
    }

    private void setRightPower(Intake.IntakeMode mode) {
        rightIntake.setPower(activeIntakeMode.power);
    }

    public double getCurrent() {
        double current = rightIntake.getCurrent(CurrentUnit.AMPS);
        return current;
    }

    public void cycle() {
        switch (activeIntakeMode) {
            case OFF:
                activeIntakeMode = IntakeMode.TEST1;
                break;
            case TEST1:
                activeIntakeMode = IntakeMode.STALLED;
                break;
            case STALLED:
                activeIntakeMode = IntakeMode.TEST3;
                break;
            case TEST3:
                activeIntakeMode = IntakeMode.TEST4;
                break;
            case TEST4:
                activeIntakeMode = IntakeMode.TEST5;
                break;
            case TEST5:
                activeIntakeMode = IntakeMode.TEST6;
                break;
            case TEST6:
                activeIntakeMode = IntakeMode.TEST7;
                break;
            case TEST7:
                activeIntakeMode = IntakeMode.TEST8;
                break;
            case TEST8:
                activeIntakeMode = IntakeMode.TEST9;
                break;
            case TEST9:
                activeIntakeMode = IntakeMode.TEST9;
                break;
            case IN:
                activeIntakeMode = IntakeMode.OFF;
                break;
        }
    }

    public void telemetry (Telemetry telemetry) {
        telemetry.addData("Intake Mode:", activeIntakeMode);
        telemetry.addData("Intake Current", getCurrent());
    }
}
