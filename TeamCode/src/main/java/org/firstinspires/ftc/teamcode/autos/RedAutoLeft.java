package org.firstinspires.ftc.teamcode.autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** BlueAutoLeft rotated 180° about the field centre onto the red side. */
@Autonomous(name = "Red Auto Left")
public class RedAutoLeft extends BlueAutoLeft {
    @Override
    protected boolean isRed() {
        return true;
    }
}
