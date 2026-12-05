package org.firstinspires.ftc.teamcode.autos.actions;

import com.pedropathing.follower.Follower;
import com.pedropathing.paths.Path;
import com.pedropathing.utils.Angle;
import com.pedropathing.utils.Timer;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Building blocks for {@code buildAuto()}. Use with {@code import static ...Actions.*}. */
public final class Actions {
    private Actions() {}

    private static final double TURN_TOLERANCE_RAD = Math.toRadians(2);

    public static Action sequential(Action... actions) {
        return new Sequential(Arrays.asList(actions));
    }

    public static Action follow(Path path) {
        return new FollowPath(path);
    }

    public static Action sleep(double seconds) {
        return new Sleep(seconds);
    }

    /** Turn in place to a field heading (radians), holding the current position. */
    public static Action turnTo(double headingRadians) {
        return new TurnTo(headingRadians);
    }

    /**
     * Waits until {@code condition} is true, or {@code timeoutSeconds} pass so a sensor fault can't
     * stall the auto. PathViewer times it at the full timeout, the worst case. Like {@link #instant},
     * the condition is not evaluated while the sequence is built.
     */
    public static Action waitUntil(String label, BooleanSupplier condition, double timeoutSeconds) {
        return new WaitUntil(label, condition, timeoutSeconds);
    }

    /**
     * Runs once, then moves on. PathViewer builds the sequence without hardware, so write
     * {@code () -> intake.start()} rather than {@code intake::start}, which reads the field early.
     */
    public static Action instant(String label, Runnable runnable) {
        return new Instant(label, runnable);
    }

    public static final class Sequential implements Action {
        private final List<Action> actions;
        private int index;

        Sequential(List<Action> actions) {
            this.actions = Collections.unmodifiableList(actions);
        }

        public List<Action> actions() { return actions; }

        @Override
        public boolean run(Follower follower) {
            while (index < actions.size()) {
                if (actions.get(index).run(follower)) return true;
                index++;
            }
            return false;
        }
    }

    public static final class FollowPath implements Action {
        private final Path path;
        private boolean started;

        FollowPath(Path path) {
            this.path = path;
        }

        public Path path() { return path; }

        // The follower leaves FOLLOW mode (and holds the end pose) once the path is complete.
        @Override
        public boolean run(Follower follower) {
            if (!started) {
                follower.follow(path);
                started = true;
                return true;
            }
            return follower.following();
        }
    }

    public static final class Sleep implements Action {
        private final double seconds;
        private Timer timer;

        Sleep(double seconds) {
            this.seconds = seconds;
        }

        public double seconds() { return seconds; }

        @Override
        public boolean run(Follower follower) {
            if (timer == null) timer = new Timer();
            return timer.seconds() < seconds;
        }
    }

    public static final class WaitUntil implements Action {
        private final String label;
        private final BooleanSupplier condition;
        private final double timeout;
        private Timer timer;

        WaitUntil(String label, BooleanSupplier condition, double timeout) {
            this.label = label;
            this.condition = condition;
            this.timeout = timeout;
        }

        public String label() { return label; }
        public double timeout() { return timeout; }

        @Override
        public boolean run(Follower follower) {
            if (timer == null) timer = new Timer();
            return !condition.getAsBoolean() && timer.seconds() < timeout;
        }
    }

    public static final class TurnTo implements Action {
        private final double heading;
        private boolean started;

        TurnTo(double heading) {
            this.heading = heading;
        }

        public double heading() { return heading; }

        @Override
        public boolean run(Follower follower) {
            if (!started) {
                follower.hold(follower.pose().withHeading(heading));
                started = true;
            }
            return Math.abs(Angle.normalizeSigned(heading - follower.pose().heading())) > TURN_TOLERANCE_RAD;
        }
    }

    public static final class Instant implements Action {
        private final String label;
        private final Runnable runnable;

        Instant(String label, Runnable runnable) {
            this.label = label;
            this.runnable = runnable;
        }

        public String label() { return label; }

        @Override
        public boolean run(Follower follower) {
            runnable.run();
            return false;
        }
    }
}
