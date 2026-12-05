package org.firstinspires.ftc.teamcode.Subsystems;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.aimrobotics.aimlib.util.Mechanism;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

public class Flywheels extends Mechanism {
    private DcMotorEx bottomFlywheel;
    private DcMotorEx topFlywheel;

    public enum Coefficients{
        kP(1000.0),
        kI(0),
        kD(0),
        kF(13.0);

        public double gain;

        private Coefficients (double gain){
            this.gain = gain;
        }

    }

    public Coefficients activeCoefficient = Coefficients.kP;

    public PIDFCoefficients pidfCoefficients;

    public double mainSpeed = 2.8;
    public double counterSpeed = 0;
    public double speedRatio = 1.5;
    public boolean isBottomMain = true;
    public double bottomToTop = 0.19166666666; //bottom is 6000 top is 1150
    public double topToBottom = 5.21739130435;

    public double bottomMeasuredSpeed;
    public double topMeasuredSpeed;

    // Same "ready" test as Tests/ratioShooting: main wheel within 1% of target for 100 ms.
    private static final double READY_TOLERANCE = 0.01;
    private static final double READY_HOLD_MS = 100;
    private final ElapsedTime withinToleranceFor = new ElapsedTime();
    private boolean ready = false;


    public void init(HardwareMap hwMap){
        bottomFlywheel = hwMap.get(DcMotorEx.class, ConfigInfo.bottomFlywheel.getDeviceName());
        topFlywheel = hwMap.get(DcMotorEx.class, ConfigInfo.topFlywheel.getDeviceName());

        setRunMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        pidfCoefficients = new PIDFCoefficients(Coefficients.kP.gain, Coefficients.kI.gain, Coefficients.kD.gain, Coefficients.kF.gain);

        setPIDFCoefficients(pidfCoefficients);
    }

    public void setZeroPowerBehavior(DcMotorEx.ZeroPowerBehavior behavior) {
        bottomFlywheel.setZeroPowerBehavior(behavior);
        topFlywheel.setZeroPowerBehavior(behavior);
    }

    public void setRunMode(DcMotorEx.RunMode mode) {
        bottomFlywheel.setMode(mode);
        topFlywheel.setMode(mode);
    }

    public void setPIDFCoefficients(PIDFCoefficients coefficients) {
        bottomFlywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, coefficients);
        topFlywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, coefficients);
    }

    public void switchMain() {
        if (isBottomMain) {
            isBottomMain = false;
        } else {
            isBottomMain = true;
        }
    }

    public void increaseRatio() {
        speedRatio += 0.1;
    }

    public void decreaseRatio() {
        speedRatio = Math.max(0.0, speedRatio - 0.1);
    }
    public void increaseMain() {
        mainSpeed = Math.min(628.32, mainSpeed + 0.1);
    }
    public void decreaseMain() {
        mainSpeed = Math.max(0.0, mainSpeed - 0.1);
    }

    public void getMain(double targetVelo) {
        mainSpeed = targetVelo;
    }

    public void increaseP() {
        Coefficients.kP.gain += 1;
    }
    public void decreaseP() {
        Coefficients.kP.gain -= 1;
    }
    public void increaseF() {
        Coefficients.kF.gain += 0.1;
    }
    public void decreaseF() {
        Coefficients.kF.gain -= 0.1;
    }

    public void setSpeeds() {


//        counterSpeed = mainSpeed * speedRatio;

        if (isBottomMain) {
            counterSpeed = mainSpeed * speedRatio * topToBottom;
            topFlywheel.setVelocity(counterSpeed, AngleUnit.RADIANS);
            bottomFlywheel.setVelocity(mainSpeed, AngleUnit.RADIANS);
        } else {
            counterSpeed = mainSpeed * speedRatio * bottomToTop;
            topFlywheel.setVelocity(mainSpeed, AngleUnit.RADIANS);
            bottomFlywheel.setVelocity(counterSpeed, AngleUnit.RADIANS);
        }

    }

    public void fullSpeed() {
        topFlywheel.setVelocity(120, AngleUnit.RADIANS);
        bottomFlywheel.setVelocity(120, AngleUnit.RADIANS);
    }

    public void turnSpeedOff() {
        topFlywheel.setVelocity(0);
        bottomFlywheel.setVelocity(0);

    }

    @Override
    public void loop(AIMPad aimPad) {

        counterSpeed = mainSpeed * speedRatio;
        //max radians per second is 628.32
        //max radians per second is 628.32

        bottomMeasuredSpeed = bottomFlywheel.getVelocity(AngleUnit.RADIANS);
        topMeasuredSpeed = topFlywheel.getVelocity(AngleUnit.RADIANS);

        double mainMeasured = isBottomMain ? bottomMeasuredSpeed : topMeasuredSpeed;
        if (mainSpeed == 0 || Math.abs(mainSpeed - mainMeasured) > Math.abs(mainSpeed) * READY_TOLERANCE) {
            withinToleranceFor.reset();
            ready = false;
        } else {
            ready = withinToleranceFor.milliseconds() >= READY_HOLD_MS;
        }


        pidfCoefficients = new PIDFCoefficients(Coefficients.kP.gain, Coefficients.kI.gain, Coefficients.kD.gain, Coefficients.kF.gain);
        setPIDFCoefficients(pidfCoefficients);

    }

    /** True once the main wheel has held its commanded speed; see READY_TOLERANCE. */
    public boolean isReady() {
        return ready;
    }

    public void telemetry(Telemetry telemetry) {
        telemetry.addData("Flywheels ready", ready);

        telemetry.addData("Main Velo (Rad/Sec)", mainSpeed);
        telemetry.addData("Counter Velo (Rad/Sec) 0.37826086956", counterSpeed);

        telemetry.addData("Bottom Velo measured (Rad/sec)", bottomMeasuredSpeed);
        telemetry.addData("Top Velo measured (Rad/Sec)", topMeasuredSpeed);

        telemetry.addData("Speed Ratio", speedRatio);

        telemetry.addData("is Bottom Main?", isBottomMain);

        telemetry.addData("kp", pidfCoefficients.p);
        telemetry.addData("kf", pidfCoefficients.f);

    }

}
