package org.firstinspires.ftc.teamcode.autos.actions;

import com.pedropathing.follower.Follower;

/**
 * One step of an autonomous, Roadrunner style. Build a fresh tree for each run; actions keep
 * their own progress. This package must only use Pedro core so PathViewer can load it.
 */
public interface Action {
    /** Called every loop after {@code follower.update()}. Returns true while still running. */
    boolean run(Follower follower);
}
