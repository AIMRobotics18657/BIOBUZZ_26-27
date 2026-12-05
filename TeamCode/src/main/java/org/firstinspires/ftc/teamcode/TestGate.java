package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.Servo;

@TeleOp (name = "test Gate")
public class TestGate extends OpMode {

    public CRServo gate;

    public void init() {
        gate = hardwareMap.get(CRServo.class, "gate");
    }

    public void loop() {
        if (gamepad1.a) {
            gate.setPower(1);
        } else if (gamepad1.b) {
            gate.setPower(0);
        }

        telemetry.addData("gate position", gate.getPower());
        telemetry.update();
    }

}
