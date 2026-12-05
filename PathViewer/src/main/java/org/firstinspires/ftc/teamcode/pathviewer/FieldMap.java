package org.firstinspires.ftc.teamcode.pathviewer;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * BIOBUZZ (2026-27) field elements, from Competition Manual TU10 section 9 and the Event Field
 * Setup Guide V1.0. Nominal dimensions carry the manual's +/- 1 in tolerance.
 *
 * <p>Elements are defined in the manual's frame (Figure 9-5): x runs from column A to F (red wall
 * to blue wall), y from row 1 to 6 (audience wall to rear wall), origin at the A1 corner. The
 * team's Pedro frame may differ, so the whole map can be rotated about the field centre.
 *
 * <p>Values marked "from figure" are read off the manual's drawings because the text gives no
 * number; everything else is quoted from the text.
 */
final class FieldMap {
    static final double SIZE = 144;
    static final double CENTER = SIZE / 2;

    enum Alliance { RED, BLUE, NONE }

    enum Kind {
        ALLIANCE_AREA, LOADING_ZONE, GARDEN, FRAME, FRAME_FOOT, HIVE_CELL, FLOWER;

        /** Things a robot physically cannot drive through. Hive cells hang above the floor. */
        boolean obstacle() { return this == FLOWER || this == FRAME_FOOT; }
    }

    static final class Element {
        final Kind kind;
        final Alliance alliance;
        final String label;
        final Shape shape;

        Element(Kind kind, Alliance alliance, String label, Shape shape) {
            this.kind = kind;
            this.alliance = alliance;
            this.label = label;
            this.shape = shape;
        }
    }

    // Loading Zone: 23 in wide by 11 in deep against the side wall (red A5, blue F2).
    private static final double LOADING_WIDTH = 23, LOADING_DEPTH = 11;
    // Garden: 23 in by 2 in in opposite corners (red A1 on the audience wall, blue F6 on the rear wall).
    private static final double GARDEN_LENGTH = 23, GARDEN_DEPTH = 2;
    // Alliance Area: ~97 in wide, set by tile seams 1 and 5, outside the field. Drawn as a band only.
    private static final double ALLIANCE_FROM = 24, ALLIANCE_TO = 120, ALLIANCE_BAND = 5;
    // Hive Frame: 49.46 in wide (along x) by 38.95 in deep (along y), centred on the field.
    private static final double FRAME_WIDTH = 49.46, FRAME_DEPTH = 38.95;
    // Foot bar cross-section is not stated; 2 in approximates the extrusion in Figure 9-8.
    private static final double FRAME_FOOT_THICKNESS = 2;
    // Hive: 42.91 in long, 12.04 in deep cells with an 18.84 in gap; cell opening 20 in wide.
    private static final double HIVE_LENGTH = 42.91, CELL_DEPTH = 12.04, CELL_WIDTH = 20;
    // Hive centre lines along x: 25.5 in centre to centre about the field centre (Figure 9-10).
    private static final double RED_HIVE_X = 72 - 12.75, BLUE_HIVE_X = 72 + 12.75;
    // Flower: 4 in top opening; plate edge 2.40 in from the opening centre on the wall side.
    private static final double FLOWER_WALL_OFFSET = 2.40, FLOWER_RADIUS = 2.40, FLOWER_OPENING_RADIUS = 2.0;

    final int rotationDegrees;
    final List<Element> elements;
    private final AffineTransform toPedro;
    private final AffineTransform toManual;

    private FieldMap(int rotationDegrees) {
        this.rotationDegrees = rotationDegrees;
        toPedro = AffineTransform.getRotateInstance(Math.toRadians(rotationDegrees), CENTER, CENTER);
        toManual = AffineTransform.getRotateInstance(Math.toRadians(-rotationDegrees), CENTER, CENTER);
        List<Element> list = new ArrayList<>();
        for (Element e : manualElements()) {
            list.add(new Element(e.kind, e.alliance, e.label, toPedro.createTransformedShape(e.shape)));
        }
        elements = Collections.unmodifiableList(list);
    }

    static FieldMap rotated(int degrees) {
        return new FieldMap(((degrees % 360) + 360) % 360);
    }

    /** The line between the red half (columns A-C) and blue half (columns D-F). */
    Shape allianceDivider() {
        return toPedro.createTransformedShape(new Line2D.Double(CENTER, 0, CENTER, SIZE));
    }

    /** Where to print the "Audience" label, just outside the audience wall. */
    Point2D audienceLabel() {
        return toPedro.transform(new Point2D.Double(CENTER, -1), null);
    }

    Point2D toManual(double x, double y) {
        return toManual.transform(new Point2D.Double(x, y), null);
    }

    private static List<Element> manualElements() {
        List<Element> e = new ArrayList<>();
        double allianceMid = (ALLIANCE_FROM + ALLIANCE_TO) / 2;
        e.add(new Element(Kind.ALLIANCE_AREA, Alliance.RED, "Red Alliance Area",
                new Rectangle2D.Double(-ALLIANCE_BAND, ALLIANCE_FROM, ALLIANCE_BAND, ALLIANCE_TO - ALLIANCE_FROM)));
        e.add(new Element(Kind.ALLIANCE_AREA, Alliance.BLUE, "Blue Alliance Area",
                new Rectangle2D.Double(SIZE, ALLIANCE_FROM, ALLIANCE_BAND, ALLIANCE_TO - ALLIANCE_FROM)));

        e.add(new Element(Kind.LOADING_ZONE, Alliance.RED, "Loading Zone",
                new Rectangle2D.Double(0, 108 - LOADING_WIDTH / 2, LOADING_DEPTH, LOADING_WIDTH)));
        e.add(new Element(Kind.LOADING_ZONE, Alliance.BLUE, "Loading Zone",
                new Rectangle2D.Double(SIZE - LOADING_DEPTH, 36 - LOADING_WIDTH / 2, LOADING_DEPTH, LOADING_WIDTH)));

        e.add(new Element(Kind.GARDEN, Alliance.RED, "Garden",
                new Rectangle2D.Double(0, 0, GARDEN_LENGTH, GARDEN_DEPTH)));
        e.add(new Element(Kind.GARDEN, Alliance.BLUE, "Garden",
                new Rectangle2D.Double(SIZE - GARDEN_LENGTH, SIZE - GARDEN_DEPTH, GARDEN_LENGTH, GARDEN_DEPTH)));

        double frameLeft = CENTER - FRAME_WIDTH / 2, frameBottom = CENTER - FRAME_DEPTH / 2;
        e.add(new Element(Kind.FRAME, Alliance.NONE, "Hive Frame",
                new Rectangle2D.Double(frameLeft, frameBottom, FRAME_WIDTH, FRAME_DEPTH)));
        e.add(new Element(Kind.FRAME_FOOT, Alliance.NONE, "Hive Frame foot",
                new Rectangle2D.Double(frameLeft, frameBottom, FRAME_FOOT_THICKNESS, FRAME_DEPTH)));
        e.add(new Element(Kind.FRAME_FOOT, Alliance.NONE, "Hive Frame foot",
                new Rectangle2D.Double(frameLeft + FRAME_WIDTH - FRAME_FOOT_THICKNESS, frameBottom,
                        FRAME_FOOT_THICKNESS, FRAME_DEPTH)));

        // Tag IDs per manual 9.9: red rear 30-33, red audience 34-37, blue audience 38-41, blue rear 42-45.
        double hiveBottom = CENTER - HIVE_LENGTH / 2, hiveTop = CENTER + HIVE_LENGTH / 2;
        e.add(cell(Alliance.RED, "Tags 34–37", RED_HIVE_X, hiveBottom));
        e.add(cell(Alliance.RED, "Tags 30–33", RED_HIVE_X, hiveTop - CELL_DEPTH));
        e.add(cell(Alliance.BLUE, "Tags 38–41", BLUE_HIVE_X, hiveBottom));
        e.add(cell(Alliance.BLUE, "Tags 42–45", BLUE_HIVE_X, hiveTop - CELL_DEPTH));

        // Flowers sit on tile seams against the wall, 180° symmetric (Figures 9-5 and 10-2).
        e.add(flower(48, SIZE - FLOWER_WALL_OFFSET));
        e.add(flower(SIZE - FLOWER_WALL_OFFSET, 96));
        e.add(flower(FLOWER_WALL_OFFSET, 48));
        e.add(flower(96, FLOWER_WALL_OFFSET));
        return e;
    }

    private static Element cell(Alliance alliance, String label, double centerX, double bottom) {
        return new Element(Kind.HIVE_CELL, alliance, label,
                new Rectangle2D.Double(centerX - CELL_WIDTH / 2, bottom, CELL_WIDTH, CELL_DEPTH));
    }

    private static Element flower(double x, double y) {
        return new Element(Kind.FLOWER, Alliance.NONE, "Flower",
                new Ellipse2D.Double(x - FLOWER_RADIUS, y - FLOWER_RADIUS, 2 * FLOWER_RADIUS, 2 * FLOWER_RADIUS));
    }

    static double flowerOpeningRadius() {
        return FLOWER_OPENING_RADIUS;
    }
}
