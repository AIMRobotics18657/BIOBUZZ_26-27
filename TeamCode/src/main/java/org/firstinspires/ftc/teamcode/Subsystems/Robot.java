package org.firstinspires.ftc.teamcode.Subsystems;

import com.aimrobotics.aimlib.gamepad.AIMPad;
import com.aimrobotics.aimlib.util.Mechanism;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ReadWriteFile;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.Settings.InputHandler;

import java.io.File;
import java.util.ArrayList;

public class Robot extends Mechanism {

    private Pose startingPose;
    private boolean isAuto;
    private boolean isRed;

    private Drivebase drivebase = new Drivebase();
    private ScoringAssembly scorer = new ScoringAssembly();

    private InputHandler handler = new InputHandler();
    private boolean shooterEnabled = false;
//
//    ArrayList<Double> positions = new ArrayList<>();

    public Robot (Pose startingPose, boolean isAuto, boolean isRed) {
        this.startingPose = startingPose;
        this.isAuto = isAuto;
        this.isRed = isRed;
    }

    public void init(HardwareMap hwMap) {
        drivebase.init(hwMap, startingPose);
        scorer.init(hwMap);

//        File file = AppUtil.getInstance().getSettingsFile("positions");
//        String savedPositions = ReadWriteFile.readFile(file);
    }

    public void loop(AIMPad aimPad1, AIMPad aimPad2) {
        handler.updateInputs(aimPad1, aimPad2);

//        if (aimPad.isXPressed()) {
//            positions.add(10.0);
//            ReadWriteFile.writeFile(file, positions.toString());
//        }



        if (!isAuto) {
            drivebase.manualDrive(aimPad1);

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

            if (handler.SWITCH_MAIN) {
                scorer.flywheels.switchMain();
            }

            if (shooterEnabled) {
                scorer.flywheels.setSpeeds();
            } else {
                scorer.flywheels.turnSpeedOff();
            }

            if (handler.INTAKE_IN) {
                scorer.intake.setMode(Intake.IntakeMode.IN);
            } else if (handler.INTAKE_OUT) {
                scorer.intake.setMode(Intake.IntakeMode.OUT);
            } else {
                scorer.intake.setMode(Intake.IntakeMode.OFF);
            }

            if (handler.TOGGLE_FLOWER) {
                if (scorer.flower.getServoState() == scorer.flower.UP) {
                    scorer.flower.setDown();
                } else {
                    scorer.flower.setUp();
                }
            }

//            if (handler.AUTO_AIM) {
//                double x = drivebase.getPose().x();
//                double y = drivebase.getPose().y();
//
//                double targetX = 59.25;
//                double targetY = 57.523;
//                //(59.25, 57.523), (84.75, 57.523), (59.25, 86.477), (84.75, 86.477)
//
//                double targetHeading = Math.atan2((targetY - y), (targetX - x));
//
//
//
//                drivebase.setHeading(targetHeading);
//            }
            //TEDDY CONTROLS

            if (handler.TOGGLE_GATE) {
                if (scorer.gate.getServoState() == scorer.gate.OPEN) {
                    scorer.gate.close();
                } else if (scorer.gate.getServoState() == scorer.gate.CLOSED){
                    scorer.gate.open();
                }
            }

//            if (handler.GATE) {
//                scorer.gate.open();
//            } else {
//                scorer.gate.close();
//            }

//            if (handler.GATE_OPEN) {
//                scorer.gate.open();
//            } else if (handler.GATE_CLOSE) {
//                scorer.gate.close();
//            }
        }

        scorer.loop(aimPad1);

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
        return distance;
    }

    public void telemetry(Telemetry telemetry) {
        drivebase.telemetry(telemetry);
        scorer.telemetry(telemetry);
        telemetry.addData("odo distance", getDistanceOdo());

    }

}
