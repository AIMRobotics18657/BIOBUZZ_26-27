package org.firstinspires.ftc.teamcode.autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** BlueAutoRight_EXPERIMENTAL rotated 180° about the field centre onto the red side. */
@Autonomous(name = "Red Auto Right_EXPERIMENTAL")
public class RedAutoRight_EXPERIMENTAL extends BlueAutoRight_EXPERIMENTAL {
    @Override
    protected boolean isRed() {
        return true;
    }
}
