package org.firstinspires.ftc.teamcode.Settings;

import com.aimrobotics.aimlib.gamepad.AIMPad;

public class InputHandler {

    public double FORWARD = 0;
    public double LATERAL = 0;
    public double TURN = 0;

    // OP 2 CONTROLS
    public boolean SHOOT = false;
    public boolean SHOOT_OFF = false;
    public boolean INCREASE_RATIO = false;
    public boolean DECREASE_RATIO = false;
    public boolean INCREASE_MAIN = false;
    public boolean DECREASE_MAIN = false;

    public boolean SWITCH_MAIN = false;

    public boolean INTAKE_IN = false;
    public boolean INTAKE_OUT = false;

    public boolean TOGGLE_FLOWER = false;

    //TEDDY CONTROLS
    public boolean TOGGLE_GATE = false;
    public boolean GATE = false;
    public boolean GATE_OPEN = false;
    public boolean GATE_CLOSE = false;

    public boolean AUTO_AIM = false;
    public boolean ENABLE_AIM = false;
    public boolean CYCLE = false;
    public boolean UNJAMB = false;
    public boolean INCREASEP = false;
    public boolean DECREASEP = false;
    public boolean INCREASEF = false;
    public boolean DECREASEF = false;
    public boolean FULLSPEED = false;

    public boolean AUTO_SHOOT = false;


//    public boolean FORWARD = false;
//    public boolean LATERAL = false;
//    public boolean TURN = false;

    public void updateInputs(AIMPad aimPad1, AIMPad aimPad2) {

        // OP 2 CONTROLS
        SHOOT = aimPad1.isRightBumperPressed();
        SHOOT_OFF = aimPad1.isLeftBumperPressed();
        INCREASE_RATIO = aimPad1.isDPadUpPressed();
        DECREASE_RATIO = aimPad1.isDPadDownPressed();//need to do not pressed in last loop?
        INCREASE_MAIN = aimPad1.isDPadRightPressed();
        DECREASE_MAIN = aimPad1.isDPadLeftPressed();
        SWITCH_MAIN = aimPad1.isXPressed();

        INTAKE_IN = aimPad1.getRightTrigger() > 0.01;
        INTAKE_OUT = aimPad1.getLeftTrigger() > 0.01;



//        TOGGLE_FLOWER = aimPad1.isBPressed();

        //TEDDY CONTROLS

//        TOGGLE_GATE = aimPad1.isAPressed();
        GATE = aimPad1.isAPressed() || aimPad1.isAHeld();
//        GATE_OPEN = aimPad1.isAPressed();
//        GATE_CLOSE = aimPad1.isBPressed();

        AUTO_AIM = aimPad1.isYPressed();
//        ENABLE_AIM = aimPad2.isYPressed();

        FORWARD = -aimPad1.getLeftStickY();
        LATERAL = aimPad1.getLeftStickX();
        TURN = aimPad1.getRightStickX();

//        CYCLE = aimPad1.isYPressed();
        UNJAMB = aimPad1.isBPressed();

        INCREASEP = aimPad1.isDPadUpPressed() && ! aimPad1.isDPadUpHeld();
        DECREASEP = aimPad1.isDPadDownPressed() && ! aimPad1.isDPadDownHeld();
        INCREASEF = aimPad1.isDPadRightPressed() && ! aimPad1.isDPadRightHeld();
        DECREASEF = aimPad1.isDPadLeftPressed() && ! aimPad1.isDPadLeftHeld();

        FULLSPEED = aimPad2.isAPressed();

        AUTO_SHOOT = aimPad1.isXPressed();




    }
}
