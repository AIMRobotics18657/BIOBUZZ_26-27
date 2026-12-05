package org.firstinspires.ftc.teamcode.autos;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

/** BlueAuto rotated 180° about the field centre onto the red side. */
@Autonomous(name = "Red Auto")
public class RedAuto extends BlueAuto {
    @Override
    protected boolean isRed() {
        return true;
    }
}
