package org.firstinspires.ftc.teamcode.pathviewer;

/**
 * Viewer-only knobs that shape the animation. Nothing here reaches the robot. These are rough
 * guesses, not measurements, until ForesightTuner provides real drivetrain limits.
 */
final class SimSettings {
    double maxVelocity = 50;            // in/s
    double maxAcceleration = 40;        // in/s^2
    double maxTurnRateDeg = 180;        // deg/s
    double maxTurnAccelerationDeg = 360; // deg/s^2
    // 18 in is the FTC sizing-cube limit, a safe default until the robot is measured.
    double robotLength = 18;            // in, along the heading
    double robotWidth = 18;             // in
}
