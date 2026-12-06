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

/**
 * BlueAutoLeft mirrored onto the audience wall, directly across the field from its start. The
 * Garden and Flowers are not mirror-symmetric, so it visits the same elements in the opposite
 * order: audience CELL, audience Flower, audience CELL, Garden, rear CELL.
 */
@Autonomous(name = "Blue Auto Right_EXPERIMENTAL")
public class BlueAutoRight_EXPERIMENTAL extends AutoBase {

    // The audience-wall Flower blocks the Hive axis (x = 84.75), so the start sits 1 in west of the
    // spot where the robot would touch it. The robot turns onto the CELL while leaving the wall.
    private static final double START_X = 83.5;
    private final Pose startPose = at(START_X, 9, 90);

    private final Pose offAudienceWall = at(START_X, 13, Math.toDegrees(Math.atan2(57.523 - 13, 84.75 - START_X)));

    // Nearer the Flower than audienceFlowerApproach to fit 30 s; the corners still clear it while turning.
    private final Pose flowerApproach = at(96, 21, -90);

    private final Pose rearShot = at(84.75, 144 - 13, -90);

    // Closer to the wall than gardenApproach, but still far enough to turn without a corner leaving the field.
    private final Pose gardenExit = at(133, 124, 90);

    private final Path leaveAudienceWall = line(startPose, offAudienceWall).linear(startPose, offAudienceWall);
    private final Path toAudienceFlower = line(offAudienceWall, flowerApproach)
            .linear(offAudienceWall, flowerApproach);
    private final Path intoAudienceFlower = line(flowerApproach, audienceFlowerPickup)
            .constant(audienceFlowerPickup);
    // Back straight out before turning so the corners don't swing into the FLOWER.
    private final Path outOfAudienceFlower = line(audienceFlowerPickup, flowerApproach)
            .constant(audienceFlowerPickup);
    private final Path toSouthShot = line(flowerApproach, southShot)
            .linear(flowerApproach, southShot);
    // BlueAutoLeft's Garden-to-south-shot curve driven the other way.
    private final Path toGarden = curve(southShot, at(116, 26, 0),
            at(118, 110, 0), gardenApproach).constant(gardenApproach);
    private final Path intoGarden = line(gardenApproach, gardenPickup).constant(gardenPickup);
    // Back off the wall before turning, as BlueAutoLeft does on the way in.
    private final Path outOfGarden = line(gardenPickup, gardenExit).constant(gardenPickup);
    private final Path toRearShot = line(gardenExit, rearShot).linear(gardenExit, rearShot);
    // Swings east of the HIVE frame foot. Parks facing the way it shot, since turning costs time.
    private final Path toPark = curve(rearShot, at(118, 110, 0), park).constant(rearShot);

    @Override
    protected Pose startPose() {
        return startPose;
    }

    @Override
    public Action buildAuto() {
        return sequential(
                spinUpFor(offAudienceWall, audienceCell),
                follow(leaveAudienceWall),
                shoot(offAudienceWall, audienceCell, SPIN_UP_TIMEOUT_SECONDS),

                scooperDown(),
                follow(toAudienceFlower),
                retrieveFromFlower(intoAudienceFlower),
                follow(outOfAudienceFlower),
                spinUpFor(southShot, audienceCell),
                follow(toSouthShot),
                shoot(southShot, audienceCell, RECOVERY_TIMEOUT_SECONDS),

                intakeOn(),
                follow(toGarden),
                follow(intoGarden),
                sleep(GARDEN_DWELL_SECONDS),
                intakeOff(),
                spinUpFor(rearShot, rearCell),
                follow(outOfGarden),
                follow(toRearShot),
                shoot(rearShot, rearCell, RECOVERY_TIMEOUT_SECONDS),
                flywheelsOff(),
                follow(toPark)
        );
    }
}
