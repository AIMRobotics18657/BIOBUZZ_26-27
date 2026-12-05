package org.firstinspires.ftc.teamcode.pathviewer;

import com.pedropathing.math.Pose;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Mistakes that are easy to make when editing poses by hand and costly to find on the field. */
final class PathChecks {
    private PathChecks() {}

    static final double FIELD_SIZE = FieldMap.SIZE;
    private static final double POSITION_TOLERANCE_IN = 0.5;
    private static final double HEADING_TOLERANCE_DEG = 5;
    private static final double WALL_CONTACT_IN = 0.5;

    static final class Issue {
        final int stepIndex;
        final String message;

        Issue(int stepIndex, String message) {
            this.stepIndex = stepIndex;
            this.message = message;
        }
    }

    static List<Issue> run(Timeline timeline, SimSettings sim, FieldMap field) {
        List<Issue> issues = new ArrayList<>();
        checkStart(timeline.auto.startPose, sim, field, issues);
        Pose previousEnd = timeline.auto.startPose;
        for (Timeline.Segment segment : timeline.segments) {
            String label = segment.label;
            if (segment.kind == Auto.Kind.PATH) {
                Pose start = segment.trace[0];
                double gap = Math.hypot(start.x() - previousEnd.x(), start.y() - previousEnd.y());
                if (gap > POSITION_TOLERANCE_IN) {
                    issues.add(new Issue(segment.index, String.format(
                            "%s starts %.1f in away from where the robot is (%.1f, %.1f).",
                            label, gap, previousEnd.x(), previousEnd.y())));
                }
                double headingGap = Math.toDegrees(Math.abs(
                        Timeline.signedAngle(start.heading() - previousEnd.heading())));
                if (headingGap > HEADING_TOLERANCE_DEG) {
                    issues.add(new Issue(segment.index, String.format(
                            "%s starts at heading %.0f° but the robot is at %.0f°, so it will snap %.0f°.",
                            label, degrees(start.heading()), degrees(previousEnd.heading()), headingGap)));
                }
                if (segment.length < 1e-6 && segment.turn < 1e-6) {
                    issues.add(new Issue(segment.index, label + " has zero length and no turn."));
                }
            }
            if (segment.kind == Auto.Kind.UNKNOWN) {
                issues.add(new Issue(segment.index, label + ": PathViewer can't simulate this action, so the"
                        + " preview treats it as taking no time and not moving."));
            }
            checkTrace(segment, sim, field, issues);
            previousEnd = segment.endPose();
        }
        return issues;
    }

    // Competition Manual G304: own alliance side, touching the wall, not in the Loading Zone,
    // not contacting a Flower.
    private static void checkStart(Pose start, SimSettings sim, FieldMap field, List<Issue> issues) {
        double[][] corners = footprint(start, sim);
        boolean allRed = true, allBlue = true, touchesWall = false;
        for (double[] c : corners) {
            Point2D manual = field.toManual(c[0], c[1]);
            if (manual.getX() > FieldMap.CENTER + 1e-6) allRed = false;
            if (manual.getX() < FieldMap.CENTER - 1e-6) allBlue = false;
            if (c[0] <= WALL_CONTACT_IN || c[1] <= WALL_CONTACT_IN
                    || c[0] >= FIELD_SIZE - WALL_CONTACT_IN || c[1] >= FIELD_SIZE - WALL_CONTACT_IN) {
                touchesWall = true;
            }
        }
        if (!allRed && !allBlue) {
            issues.add(new Issue(-1, "Start: robot is not fully on one alliance's side (G304.A)."));
        }
        if (!touchesWall) {
            issues.add(new Issue(-1, "Start: robot is not touching the field perimeter wall (G304.C)."));
        }
        Area robot = robotArea(start, sim);
        for (FieldMap.Element e : field.elements) {
            if (e.kind == FieldMap.Kind.LOADING_ZONE && overlaps(robot, e)) {
                issues.add(new Issue(-1, "Start: robot is in a Loading Zone (G304.E)."));
            } else if (e.kind == FieldMap.Kind.FLOWER && overlaps(robot, e)) {
                issues.add(new Issue(-1, "Start: robot is contacting a Flower (G304.D)."));
            }
        }
    }

    private static void checkTrace(Timeline.Segment segment, SimSettings sim, FieldMap field, List<Issue> issues) {
        String label = segment.label;
        boolean reportedOutside = false;
        Set<FieldMap.Element> hit = new HashSet<>();
        for (Pose pose : segment.trace) {
            if (!reportedOutside && !footprintInField(pose, sim)) {
                issues.add(new Issue(segment.index, String.format(
                        "%s drives the robot outside the field near (%.1f, %.1f).", label, pose.x(), pose.y())));
                reportedOutside = true;
            }
            Area robot = robotArea(pose, sim);
            for (FieldMap.Element e : field.elements) {
                if (!e.kind.obstacle() || hit.contains(e) || !overlaps(robot, e)) continue;
                hit.add(e);
                double ex = e.shape.getBounds2D().getCenterX(), ey = e.shape.getBounds2D().getCenterY();
                issues.add(new Issue(segment.index, String.format(
                        "%s: robot hits the %s at (%.0f, %.0f) when at (%.1f, %.1f).",
                        label, e.label, ex, ey, pose.x(), pose.y())));
            }
        }
    }

    private static boolean overlaps(Area robot, FieldMap.Element element) {
        Area overlap = new Area(robot);
        overlap.intersect(new Area(element.shape));
        return !overlap.isEmpty();
    }

    static Area robotArea(Pose pose, SimSettings sim) {
        double[][] c = footprint(pose, sim);
        Path2D.Double p = new Path2D.Double();
        p.moveTo(c[0][0], c[0][1]);
        for (int i = 1; i < 4; i++) p.lineTo(c[i][0], c[i][1]);
        p.closePath();
        return new Area(p);
    }

    static double[][] footprint(Pose pose, SimSettings sim) {
        double hl = sim.robotLength / 2, hw = sim.robotWidth / 2;
        double cos = Math.cos(pose.heading()), sin = Math.sin(pose.heading());
        double[][] local = {{hl, hw}, {hl, -hw}, {-hl, -hw}, {-hl, hw}};
        double[][] world = new double[4][2];
        for (int i = 0; i < 4; i++) {
            world[i][0] = pose.x() + local[i][0] * cos - local[i][1] * sin;
            world[i][1] = pose.y() + local[i][0] * sin + local[i][1] * cos;
        }
        return world;
    }

    static double degrees(double radians) {
        double d = Math.toDegrees(radians) % 360;
        return d < 0 ? d + 360 : d;
    }

    private static boolean footprintInField(Pose pose, SimSettings sim) {
        for (double[] corner : footprint(pose, sim)) {
            if (corner[0] < -0.01 || corner[0] > FIELD_SIZE + 0.01
                    || corner[1] < -0.01 || corner[1] > FIELD_SIZE + 0.01) {
                return false;
            }
        }
        return true;
    }
}
