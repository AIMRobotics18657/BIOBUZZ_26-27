//package org.firstinspires.ftc.teamcode.Tests;
//
//import com.aimrobotics.aimlib.gamepad.AIMPad;
//import com.qualcomm.robotcore.eventloop.opmode.OpMode;
//import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
//import com.qualcomm.robotcore.hardware.DcMotor;
//import com.qualcomm.robotcore.hardware.DcMotorEx;
//import com.qualcomm.robotcore.hardware.HardwareMap;
//
//import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
//import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;
//import org.firstinspires.ftc.teamcode.Subsystems.Flywheels;
//import org.firstinspires.ftc.teamcode.Subsystems.Gate;
//import org.firstinspires.ftc.teamcode.Subsystems.Intake;
//
//@TeleOp(name = "Bang-Bang Flywheel Test", group = "Tests")
//public class BangBangFlywheelTest extends OpMode {
//    private final BangBangFlywheels flywheels = new BangBangFlywheels();
//
//    private final Gate gate = new Gate();
//    private final Intake intake = new Intake();
//    private AIMPad aimPad;
//
//    @Override
//    public void init() {
//        aimPad = new AIMPad(gamepad1);
//        flywheels.init(hardwareMap);
//        gate.init(hardwareMap);
//        intake.init(hardwareMap);
//        gate.loop(aimPad);
//        intake.loop(aimPad);
//        telemetry.addLine("Hold right bumper to run the flywheels.");
//    }
//
//    @Override
//    public void loop() {
//        if (gamepad1.dpadUpWasPressed()) flywheels.increaseRatio();
//        if (gamepad1.dpadDownWasPressed()) flywheels.decreaseRatio();
//        if (gamepad1.dpadRightWasPressed()) flywheels.increaseMain();
//        if (gamepad1.dpadLeftWasPressed()) flywheels.decreaseMain();
//        if (gamepad1.xWasPressed()) flywheels.switchMain();
//
//        flywheels.update(gamepad1.right_bumper);
//
//        boolean gateOpen = gamepad1.a;
//        if (gateOpen) {
//            gate.open();
//        } else {
//            gate.close();
//        }
//
//        if (gamepad1.right_trigger > 0.01) {
//            intake.setMode(gateOpen ? Intake.IntakeMode.STALLED : Intake.IntakeMode.IN);
//        } else if (gamepad1.left_trigger > 0.01) {
//            intake.setMode(Intake.IntakeMode.OUT);
//        } else {
//            intake.setMode(Intake.IntakeMode.OFF);
//        }
//        gate.loop(aimPad);
//        intake.loop(aimPad);
//
//        telemetry.addLine("Hold A to open gate | RT intake in | LT intake out");
//        telemetry.addData("Gate", gateOpen ? "Open" : "Closed");
//        intake.telemetry(telemetry);
//        telemetry.addLine("Hold RB to run | D-pad up/down: ratio | left/right: speed | X: swap main");
//        telemetry.addData("Main wheel", flywheels.isBottomMain ? "Bottom" : "Top");
//        telemetry.addData("Speed ratio", "%.2f", flywheels.speedRatio);
//        telemetry.addData("Bottom (rad/s)", "%.2f / %.2f target, power %.3f",
//                flywheels.bottomMeasuredSpeed, flywheels.bottomTarget, flywheels.bottom.getPower());
//        telemetry.addData("Top (rad/s)", "%.2f / %.2f target, power %.3f",
//                flywheels.topMeasuredSpeed, flywheels.topTarget, flywheels.top.getPower());
//        telemetry.update();
//    }
//
//    @Override
//    public void stop() {
//        flywheels.turnSpeedOff();
//        intake.setMode(Intake.IntakeMode.OFF);
//        intake.loop(aimPad);
//        gate.close();
//        gate.loop(aimPad);
//    }
//
//    private static class BangBangFlywheels extends Flywheels {
//        private static final double FEEDFORWARD_SCALE = 0.9;
//
//        private DcMotorEx bottom;
//        private DcMotorEx top;
//        private double bottomRatedSpeed;
//        private double topRatedSpeed;
//        private double bottomTarget;
//        private double topTarget;
//
//        @Override
//        public void init(HardwareMap hardwareMap) {
//            super.init(hardwareMap);
//            bottom = hardwareMap.get(DcMotorEx.class, ConfigInfo.bottomFlywheel.getDeviceName());
//            top = hardwareMap.get(DcMotorEx.class, ConfigInfo.topFlywheel.getDeviceName());
//            bottomRatedSpeed = bottom.getMotorType().getMaxRPM() * (2 * Math.PI / 60);
//            topRatedSpeed = top.getMotorType().getMaxRPM() * (2 * Math.PI / 60);
//            setRunMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
//            // Braking at zero power can destabilize bang-bang control.
//            setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
//            turnSpeedOff();
//        }
//
//        private void update(boolean enabled) {
//            counterSpeed = mainSpeed * speedRatio * (isBottomMain ? topToBottom : bottomToTop);
//            bottomTarget = isBottomMain ? mainSpeed : counterSpeed;
//            topTarget = isBottomMain ? counterSpeed : mainSpeed;
//            bottomMeasuredSpeed = bottom.getVelocity(AngleUnit.RADIANS);
//            topMeasuredSpeed = top.getVelocity(AngleUnit.RADIANS);
//
//            if (enabled) {
//                setSpeeds();
//            } else {
//                turnSpeedOff();
//            }
//        }
//
//        @Override
//        public void setSpeeds() {
//            bottom.setPower(bangBangPower(bottomTarget, bottomMeasuredSpeed, bottomRatedSpeed));
//            top.setPower(bangBangPower(topTarget, topMeasuredSpeed, topRatedSpeed));
//        }
//
//        @Override
//        public void turnSpeedOff() {
//            bottom.setPower(0);
//            top.setPower(0);
//        }
//
//        private static double bangBangPower(double target, double measuredSpeed, double ratedSpeed) {
//            if (target <= 0) {
//                return 0;
//            }
//            if (measuredSpeed < target) {
//                return 1;
//            }
//
//            // Estimate steady-state power from the configured motor's rated no-load speed.
//            return ratedSpeed > 0 ? FEEDFORWARD_SCALE * Math.min(1, target / ratedSpeed) : 0;
//        }
//    }
//}
