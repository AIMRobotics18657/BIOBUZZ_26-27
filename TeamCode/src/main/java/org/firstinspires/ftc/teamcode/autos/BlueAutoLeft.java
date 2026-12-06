package org.firstinspires.ftc.teamcode.autos;

import static com.pedropathing.api.Paths.curve;
import static com.pedropathing.api.Paths.line;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.follow;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.sequential;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.sleep;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.autos.actions.Action;

/** Starts against the rear wall: rear CELL, Garden, audience CELL, audience Flower, audience CELL. */
@Autonomous(name = "Blue Auto Left")
public class BlueAutoLeft extends AutoBase {

    private final Pose startPose = at(84.75, 144 - 9, -90);

    private final Pose offRearWall = at(84.75, 144 - 13, -90);

    private final Path leaveRearWall = line(startPose, offRearWall).constant(startPose);
    private final Path toGarden = line(offRearWall, gardenApproach).linear(offRearWall, gardenApproach);
    private final Path intoGarden = line(gardenApproach, gardenPickup).constant(gardenPickup);
    // Comes down east of the HIVE frame, keeping clear of the side-wall FLOWER.
    private final Path toSouthShot = curve(gardenPickup, at(118, 110, 0),
            at(116, 26, 0), southShot).constant(southShot);
    private final Path toAudienceFlower = line(southShot, audienceFlowerApproach)
            .linear(southShot, audienceFlowerApproach);
    private final Path intoAudienceFlower = line(audienceFlowerApproach, audienceFlowerPickup)
            .constant(audienceFlowerPickup);
    // Back straight out before turning so the corners don't swing into the FLOWER.
    private final Path outOfAudienceFlower = line(audienceFlowerPickup, audienceFlowerApproach)
            .constant(audienceFlowerPickup);
    private final Path backToSouthShot = line(audienceFlowerApproach, southShot)
            .linear(audienceFlowerApproach, southShot);
    private final Path toPark = line(southShot, park).constant(park);

    @Override
    protected Pose startPose() {
        return startPose;
    }

    @Override
    public Action buildAuto() {
        return sequential(
                shoot(startPose, rearCell, SPIN_UP_TIMEOUT_SECONDS),

                follow(leaveRearWall),
                intakeOn(),
                follow(toGarden),
                follow(intoGarden),
                sleep(GARDEN_DWELL_SECONDS),
                intakeOff(),
                spinUpFor(southShot, audienceCell),
                follow(toSouthShot),
                shoot(southShot, audienceCell, RECOVERY_TIMEOUT_SECONDS),

                scooperDown(),
                follow(toAudienceFlower),
                retrieveFromFlower(intoAudienceFlower),
                follow(outOfAudienceFlower),
                spinUpFor(southShot, audienceCell),
                follow(backToSouthShot),
                shoot(southShot, audienceCell, RECOVERY_TIMEOUT_SECONDS),
                flywheelsOff(),
                follow(toPark)
        );
    }
}
