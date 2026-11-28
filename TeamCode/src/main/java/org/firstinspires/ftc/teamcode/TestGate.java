package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;

@TeleOp (name = "test Gate")
public class TestGate extends OpMode {

    public Servo gate;

    public void init() {
        gate = hardwareMap.get(Servo.class, "gate");
    }

    public void loop() {
        if (gamepad1.a) {
            gate.setPosition(1);
        } else if (gamepad1.b) {
            gate.setPosition(0);
        }

        telemetry.addData("gate position", gate.getPosition());
        telemetry.update();
    }

}
