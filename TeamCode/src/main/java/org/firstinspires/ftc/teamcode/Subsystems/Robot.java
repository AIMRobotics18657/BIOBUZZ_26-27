package org.firstinspires.ftc.teamcode.Subsystems;

import org.firstinspires.ftc.teamcode.Settings.Interpolator;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.aimrobotics.aimlib.util.Mechanism;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.ReadWriteFile;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.Settings.InputHandler;

import java.io.File;
import java.util.ArrayList;
import java.util.TreeMap;

public class Robot extends Mechanism {

    private Pose startingPose;
    private boolean isAuto;
    private boolean isRed;
    private boolean isAutoAim;
    double targetHeading = 0;
    double targetXAudience = 0;
    double targetYAudience = 0;
    double targetXAway = 0;
    double targetYAway = 0;
    double targetX = 0;
    double targetY = 0;

    //(59.25, 57.523), (84.75, 57.523), (59.25, 86.477), (84.75, 86.477)
    //red gamepad is broken

    private Drivebase drivebase = new Drivebase();
    private ScoringAssembly scorer = new ScoringAssembly();

    private InputHandler handler = new InputHandler();
    private boolean shooterEnabled = false;
//
//    ArrayList<Double> positions = new ArrayList<>();

    private Interpolator interpolator = new Interpolator();

    public Robot (Pose startingPose, boolean isAuto, boolean isRed) {
        this.startingPose = startingPose;
        this.isAuto = isAuto;
        this.isRed = isRed;

        if (isRed) {
            targetXAudience = 59.25;
            targetYAudience = 57.523;
            targetXAway = 59.25;
            targetYAway = 86.477;

        } else {
            targetXAudience = 84.75;
            targetYAudience = 57.523;
            targetXAway = 84.75;
            targetYAway = 86.477;
        }
    }

    public void init(HardwareMap hwMap) {
        drivebase.init(hwMap, startingPose);
        scorer.init(hwMap);
        addValues();

//        File file = AppUtil.getInstance().getSettingsFile("positions");
//        String savedPositions = ReadWriteFile.readFile(file);
    }

    public void loop(AIMPad aimPad1, AIMPad aimPad2) {

        scorer.loop(aimPad1);

//        if (aimPad.isXPressed()) {
//            positions.add(10.0);
//            ReadWriteFile.writeFile(file, positions.toString());
//        }



        if (!isAuto) {


            handler.updateInputs(aimPad1, aimPad2);


            if (handler.SHOOT_OFF) {
                shooterEnabled = false;
            } else if (handler.SHOOT) {
                shooterEnabled = true;
            }

            if (handler.INCREASE_RATIO) {
                scorer.flywheels.increaseRatio();
            } else if (handler.DECREASE_RATIO) {
                scorer.flywheels.decreaseRatio();
            }

            if (handler.INCREASE_MAIN) {
                scorer.flywheels.increaseMain();
            } else if (handler.DECREASE_MAIN) {
                scorer.flywheels.decreaseMain();
            }

//            if (handler.SWITCH_MAIN) {
//                scorer.flywheels.switchMain();
//            }

//            if (handler.AUTO_SHOOT) {
                scorer.flywheels.getMain(autoShoot(getDistanceOdo()));
//            }

            if (shooterEnabled) {
                scorer.flywheels.setSpeeds();
            } else {
                scorer.flywheels.turnSpeedOff();
            }

            if (handler.INTAKE_IN) {
                if (scorer.gate.getServoState() == scorer.gate.OPEN) {
                    scorer.intake.setMode(Intake.IntakeMode.STALLED);
                } else {
                    scorer.intake.setMode(Intake.IntakeMode.IN);
                }

            } else if (handler.INTAKE_OUT) {
                scorer.intake.setMode(Intake.IntakeMode.OUT);
            } else {
                scorer.intake.setMode(Intake.IntakeMode.OFF);
            }

//            if (handler.CYCLE) {
//                scorer.intake.cycle();
//            }

            if (handler.UNJAMB) {
                ElapsedTime timer = new ElapsedTime();
                if (timer.milliseconds() < 0.5) {
                    scorer.intake.setMode(Intake.IntakeMode.OUT);
                }
            }

            if (handler.TOGGLE_FLOWER) {
                if (scorer.flower.getServoState() == scorer.flower.UP) {
                    scorer.flower.setDown();
                } else {
                    scorer.flower.setUp();
                }
            }

//            if (handler.AUTO_AIM) {
//                isAutoAim = !isAutoAim;
//            }

//            if (isAutoAim) {
//                Pose pose = drivebase.getPose();
//                targetX = 59.25;
//                targetY = 57.523;
//                targetHeading = Math.atan2(targetY - pose.y(), targetX - pose.x());
//                drivebase.setOrbit(aimPad1, targetHeading);
//            } else {
//                drivebase.manualDrive(aimPad1);
//            }

            boolean manualInput = Math.abs(handler.FORWARD) > 0.05 || Math.abs(handler.LATERAL) > 0.05 || Math.abs(handler.TURN) > 0.05;

            if (manualInput) {
                isAutoAim = false;
                drivebase.manualDrive(aimPad1);

            } else if (handler.AUTO_AIM && !isAutoAim) {
                double x = drivebase.getPose().x();
                double y = drivebase.getPose().y();

                targetX = 59.25;
                targetY = 57.23;
//
                if (x > 72) {
                    targetX = targetXAway;
                    targetY = targetYAway;
                } else if (x < 72) {
                    targetX = targetXAudience;
                    targetY = targetYAudience;
                }

                targetHeading = Math.atan2(targetY - y, targetX - x);

                isAutoAim = true;
                drivebase.setHeading(x, y, targetHeading);

            } else if (isAutoAim) {
                double headingError = Math.abs(targetHeading - drivebase.getPose().heading());

                if (headingError < Math.toRadians(2)) {
                    isAutoAim = false;
                }

            } else {
                drivebase.manualDrive(aimPad1);
            }

            //TEDDY CONTROLS

//            if (handler.TOGGLE_GATE) {
//                if (scorer.gate.getServoState() == scorer.gate.OPEN) {
//                    scorer.gate.close();
//                } else if (scorer.gate.getServoState() == scorer.gate.CLOSED){
//                    scorer.gate.open();
//                }
//            }

            if (handler.GATE) {
                scorer.gate.open();
            } else {
                scorer.gate.close();
//                scorer.intake.withGateClosed();
            }

//            if (handler.INCREASEP) {
//                scorer.flywheels.increaseP();
//            } else if (handler.DECREASEP) {
//                scorer.flywheels.decreaseP();
//            } else if (handler.INCREASEF) {
//                scorer.flywheels.increaseF();
//            } else if (handler.DECREASEF) {
//                scorer.flywheels.decreaseF();
//            }

//            if (handler.GATE_OPEN) {
//                scorer.gate.open();
//            } else if (handler.GATE_CLOSE) {
//                scorer.gate.close();
//            }
        }
        drivebase.update();

    }

    public void getDistanceLime() {

    }

    public double getDistanceOdo() {
        Pose odoDist = drivebase.getPose();

        double targetX = 59.25;
        double targetY = 57.523;
        Pose target = new Pose(59.25, 57.523);
        //(59.25, 57.523), (84.75, 57.523), (59.25, 86.477), (84.75, 86.477)

        double distance = target.distance(odoDist);

//        double distance = Math.sqrt(Math.pow(targetX-odoDist.x(), 2)+ Math.pow(targetY-odoDist.y(), 2));
        return distance;
    }
    public double autoShoot(double distance) {
        return ScoringAssembly.getVelocity(distance);
    }
    public double interpolator(double distance) {
        return interpolator.interpolate(distance);
    }

    public void telemetry(Telemetry telemetry) {
        drivebase.telemetry(telemetry);
        scorer.telemetry(telemetry);
        telemetry.addData("odo distance", getDistanceOdo());
        telemetry.addData("Auto aim", isAutoAim);
        telemetry.addData("auto shoot velo", autoShoot(getDistanceOdo()));
        if (isAutoAim) {
            telemetry.addData("Aim point (in)", "%.2f, %.2f", targetX, targetY);
            telemetry.addData("Target heading (deg)", "%.1f", Math.toDegrees(targetHeading));
            drivebase.aimTelemetry(telemetry);
        }

    }

    public void addValues() {
        interpolator.add(50,1.9);
        interpolator.add(32.95,1.6);
        interpolator.add(57.49,2.1);
        interpolator.add(42.67,1.8);
        interpolator.add(39.07,1.7);
        interpolator.add(50,1.9);
        interpolator.add(51.26,2.0);
        interpolator.add(47.59,2.0);
        interpolator.add(36.06,1.8);
        interpolator.add(34.3,1.736);
        interpolator.add(48.08,2.02);
        interpolator.add(48.3,2.046);
        interpolator.add(44.379,1.9365);
        interpolator.add(27.42,1.6);
        interpolator.add(34.76,1.6991);
        interpolator.add(27.29,1.679);
        interpolator.add(24.288,1.55);
        interpolator.add(25.113,1.7189);
        interpolator.add(28.598,1.8251);
        interpolator.add(30.8278,1.8581);
        interpolator.add(33.2232,1.6414);
        interpolator.add(36.6856,1.6967);
        interpolator.add(40.1,1.86);
        interpolator.add(36.86,1.7916);
        interpolator.add(39.72,1.7177);
        interpolator.add(44.83,1.8474);
        interpolator.add(45.08,1.8281);
        interpolator.add(50.945,1.9925);
        interpolator.add(51.92,1.8996);
        interpolator.add(47.1523,1.8345);
        interpolator.add(41.51,1.7505);
        interpolator.add(39.8935,1.6937);
        interpolator.add(36.8265,1.68);
        interpolator.add(33.51,1.6359);
        interpolator.add(28.1844,1.5638);
        interpolator.add(24.504,1.5154);
        interpolator.add(48.86,1.7344);
        interpolator.add(51.5515,1.8972);



    }

}
