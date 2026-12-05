package org.firstinspires.ftc.teamcode.opmode;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;

import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

/**
 * Bench test for a single motor. A toggles between running and stopped; holding dpad up or down
 * ramps the commanded power. Nothing here touches the follower, so it runs on a bare chassis.
 */
@TeleOp(name = "Motor Speed Test", group = "Test")
public class MotorSpeedTest extends OpMode {
    /** Power change per second while increase or decrease is held. */
    private static final double RAMP_PER_SECOND = 0.5;
    private static final double MIN_POWER = -1.0;
    private static final double MAX_POWER = 1.0;

    /** Power applied when started from a standstill, so the start button alone spins the motor. */
    private static final double START_POWER = 0.25;
    /** A setpoint this small will not turn a motor, so starting treats it as a standstill. */
    private static final double STANDSTILL = 0.05;

    private final ElapsedTime loopTimer = new ElapsedTime();

    private DcMotorEx motor;
    private AIMPad pad;

    private double commandedPower;
    private boolean running;

    @Override
    public void init() {
        motor = hardwareMap.get(DcMotorEx.class, ConfigInfo.Test.MOTOR);
        motor.setDirection(ConfigInfo.Test.MOTOR_DIRECTION);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        // Open loop, so the commanded value is what actually reaches the motor.
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        pad = new AIMPad(gamepad1);

        telemetry.addLine("Motor stopped. A starts at 25%, dpad up/down changes speed.");
        telemetry.update();
    }

    @Override
    public void start() {
        loopTimer.reset();
    }

    @Override
    public void loop() {
        pad.update(gamepad1);

        double deltaSeconds = loopTimer.seconds();
        loopTimer.reset();

        if (pad.isAPressed()) {
            running = !running;
            if (running && Math.abs(commandedPower) < STANDSTILL) commandedPower = START_POWER;
        }

        commandedPower = Range.clip(
                commandedPower + rampDirection() * RAMP_PER_SECOND * deltaSeconds,
                MIN_POWER, MAX_POWER);

        motor.setPower(running ? commandedPower : 0.0);

        addTelemetry();
    }

    @Override
    public void stop() {
        if (motor != null) motor.setPower(0.0);
    }

    /**
     * AIMPad only reports "held" once a button has been down for two consecutive loops, so the
     * press loop has to count as well or a short tap would do nothing.
     */
    private double rampDirection() {
        double direction = 0.0;
        if (pad.isDPadUpPressed() || pad.isDPadUpHeld()) direction += 1.0;
        if (pad.isDPadDownPressed() || pad.isDPadDownHeld()) direction -= 1.0;
        return direction;
    }

    private void addTelemetry() {
        telemetry.addData("motor", running ? "RUNNING" : "STOPPED");
        telemetry.addData("setpoint", "%.0f %%", commandedPower * 100.0);
        telemetry.addData("applied power", "%.3f", motor.getPower());
        // Zero unless the motor's encoder is wired to the same port.
        telemetry.addData("measured velocity", "%.1f ticks/s", motor.getVelocity());
        telemetry.addLine("A stop/start   dpad up faster   dpad down slower");
        telemetry.update();
    }
}
