package org.firstinspires.ftc.teamcode.autos;

import static org.firstinspires.ftc.teamcode.autos.actions.Actions.follow;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.instant;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.sequential;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.sleep;
import static org.firstinspires.ftc.teamcode.autos.actions.Actions.waitUntil;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.teamcode.Subsystems.Intake;
import org.firstinspires.ftc.teamcode.Subsystems.ScoringAssembly;
import org.firstinspires.ftc.teamcode.autos.actions.Action;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.pedro.OpModeStorage;

/** Shared poses, scoring actions and OpMode lifecycle for the Left and Right autos. */
public abstract class AutoBase extends OpMode {

    // The first shot spins up from rest. Before the later shots the wheels have been commanded for
    // seconds while driving, so they only need to recover.
    protected static final double SPIN_UP_TIMEOUT_SECONDS = 2.0;
    protected static final double RECOVERY_TIMEOUT_SECONDS = 1.0;

    protected static final double FEED_SECONDS = 1.5;

    protected static final double RETRIEVE_SECONDS = 1.5;

    protected static final double SCOOPER_SETTLE_SECONDS = 1.0;

    protected static final double GARDEN_DWELL_SECONDS = 2.0;

    private final PoseFactory poseFactory = PoseFactory.degrees();

    // Poses are written for blue. The field is 180° symmetric about its centre, so the red autos
    // rotate every one of them onto the matching red element.
    protected boolean isRed() {
        return false;
    }

    protected Pose at(double x, double y, double headingDegrees) {
        return isRed()
                ? poseFactory.of(144 - x, 144 - y, headingDegrees + 180)
                : poseFactory.of(x, y, headingDegrees);
    }

    protected final Pose rearCell     = at(84.75, 86.477, 0);
    protected final Pose audienceCell = at(84.75, 57.523, 0);

    // Stops short of the rear wall: a path that ends in the wall never completes, which stalls the auto.
    private static final double GARDEN_WALL_GAP = 2.0;
    private static final double GARDEN_X = 133;
    protected final Pose gardenApproach = at(GARDEN_X, 118, 90);
    protected final Pose gardenPickup   = at(GARDEN_X, 144 - 9 - GARDEN_WALL_GAP, 90);

    protected final Pose southShot = at(84.75, 16, 90);

    protected final Pose audienceFlowerApproach = at(96, 26, -90);
    protected final Pose audienceFlowerPickup   = at(96, 15, -90);

    protected final Pose park = at(131, 36, 90);

    protected abstract Pose startPose();

    public abstract Action buildAuto();

    /** Spins up for the shot from {@code from} (a no-op if already spun up), waits for speed, feeds all 4. */
    protected Action shoot(Pose from, Pose target, double spinUpTimeout) {
        return sequential(
                spinUpFor(from, target),
                waitUntil("flywheels at speed", () -> scorer.flywheels.isReady(), spinUpTimeout),
                // Teleop feeds at STALLED power whenever the gate is open (Robot.loop).
                instant("open gate, feed", () -> {
                    scorer.gate.open();
                    scorer.intake.setMode(Intake.IntakeMode.STALLED);
                }),
                sleep(FEED_SECONDS),
                instant("close gate, intake off", () -> {
                    scorer.gate.close();
                    scorer.intake.setMode(Intake.IntakeMode.OFF);
                })
        );
    }

    protected Action spinUpFor(Pose from, Pose target) {
        double distance = Math.hypot(target.x() - from.x(), target.y() - from.y());
        return instant(String.format("flywheels for %.1f in", distance), () -> {
            scorer.flywheels.mainSpeed = ScoringAssembly.getVelocity(distance);
            scorer.flywheels.setSpeeds();
        });
    }

    protected Action intakeOn() {
        return instant("intake in", () -> scorer.intake.setMode(Intake.IntakeMode.IN));
    }

    protected Action intakeOff() {
        return instant("intake off", () -> scorer.intake.setMode(Intake.IntakeMode.OFF));
    }

    protected Action scooperDown() {
        return instant("scooper down", () -> scorer.flower.setDown());
    }

    protected Action flywheelsOff() {
        return instant("flywheels off", () -> scorer.flywheels.turnSpeedOff());
    }

    /**
     * Call after {@link #scooperDown()} and the drive to the approach pose; the pause there makes
     * sure the scooper is fully down before the final approach.
     */
    protected Action retrieveFromFlower(Path in) {
        return sequential(
                sleep(SCOOPER_SETTLE_SECONDS),
                intakeOn(),
                follow(in),
                sleep(RETRIEVE_SECONDS),
                instant("scooper up, intake off", () -> {
                    scorer.flower.setUp();
                    scorer.intake.setMode(Intake.IntakeMode.OFF);
                })
        );
    }

    private Follower follower;
    private ScoringAssembly scorer;
    private Action auto;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(startPose());
        follower.update();
        scorer = new ScoringAssembly();
        scorer.init(hardwareMap);
    }

    @Override
    public void start() {
        auto = buildAuto();
    }

    @Override
    public void loop() {
        follower.update();
        scorer.loop(null);
        if (auto != null && !auto.run(follower)) auto = null;

        Pose pose = follower.pose();
        telemetry.addData("Running", auto != null);
        telemetry.addData("X", pose.x());
        telemetry.addData("Y", pose.y());
        telemetry.addData("Heading", Math.toDegrees(pose.heading()));
        telemetry.addData("Follower Mode", follower.mode());
        telemetry.addData("Path completion", follower.completion());
        scorer.telemetry(telemetry);
        telemetry.update();
    }

    @Override
    public void stop() {
        scorer.flywheels.turnSpeedOff();
        OpModeStorage.autonomousEndPose = follower.pose();
    }
}
