package org.firstinspires.ftc.teamcode.vision;

import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.Settings.ConfigInfo;

import java.util.List;

/**
 * Picks the target nearest the crosshair, then sticks with it rather than jumping to whichever
 * target is nearest the crosshair that frame. Call {@link #update} once per loop while locking
 * and {@link #reset()} to release.
 *
 * Targets have no frame-to-frame identity beyond tag or class ID, so the locked one is followed by
 * predicting where it should appear: rotating the robot shifts every target's tx by the heading
 * change, and the nearest match to that prediction is taken as the same target.
 */
public class TargetLock {
    private final ElapsedTime sinceSeen = new ElapsedTime();

    private boolean locked;
    private int id;
    private double expectedTx;
    private double lastHeadingDeg;
    private LimelightCamera.Target target;

    public void update(List<LimelightCamera.Target> targets, double headingRadians) {
        double headingDeg = Math.toDegrees(headingRadians);
        // Turning counterclockwise swings a fixed target to the right, which is positive tx.
        if (locked) expectedTx += AngleUnit.normalizeDegrees(headingDeg - lastHeadingDeg);
        lastHeadingDeg = headingDeg;

        target = locked
                ? nearest(targets, expectedTx, id, ConfigInfo.Aim.MAX_JUMP_DEG)
                : nearest(targets, 0.0, LimelightCamera.Target.NO_ID, Double.POSITIVE_INFINITY);

        if (target != null) {
            locked = true;
            id = target.id;
            expectedTx = target.tx;
            sinceSeen.reset();
        } else if (locked && sinceSeen.milliseconds() > ConfigInfo.Aim.LOCK_TIMEOUT_MS) {
            locked = false;
        }
    }

    private static LimelightCamera.Target nearest(
            List<LimelightCamera.Target> targets, double tx, int id, double maxDistance) {
        LimelightCamera.Target best = null;
        double bestDistance = maxDistance;
        for (LimelightCamera.Target candidate : targets) {
            if (id != LimelightCamera.Target.NO_ID && candidate.id != id) continue;
            double distance = Math.abs(candidate.tx - tx);
            if (distance <= bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    public void reset() {
        locked = false;
        target = null;
    }

    /** Still holding a lock, even if the target was briefly not seen. */
    public boolean locked() {
        return locked;
    }

    /** The locked target this frame, or null if it was not seen. */
    public LimelightCamera.Target target() {
        return target;
    }
}
