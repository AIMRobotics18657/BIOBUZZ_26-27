package org.firstinspires.ftc.teamcode.opmode;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.Subsystems.Flower;
import org.firstinspires.ftc.teamcode.Subsystems.Gate;
import org.firstinspires.ftc.teamcode.Subsystems.Intake;

@TeleOp (name="test and zero")
public class TestAndZero extends OpMode {

    private AIMPad aimPad;
    private Intake intake = new Intake();
    public Gate gate = new Gate();
    public Flower flower = new Flower();


    @Override
    public void init() {
        intake.init(hardwareMap);
        gate.init(hardwareMap);
        flower.init(hardwareMap);
        aimPad = new AIMPad(gamepad1);
    }

    public void loop() {
        aimPad.update(gamepad1);
        intake.loop(aimPad);
        gate.loop(aimPad);
        flower.loop(aimPad);

        if (aimPad.isXPressed()) {
            intake.setMode(Intake.IntakeMode.IN);
        } else if (aimPad.isYPressed()) {
            intake.setMode(Intake.IntakeMode.OUT);
        }

        if (aimPad.isDPadUpPressed()) {
            gate.close();
            flower.setDown();
        } else if (aimPad.isDPadDownPressed()) {
            gate.open();
            flower.setUp();
        }

        telemetry.addData("gate", gate.getServoState());
        telemetry.addData("gate position", gate.toString());
        telemetry.addData("flower", flower.getServoState());
        telemetry.addData("flower position", flower.toString());
        telemetry.update();

    }
}
