package org.firstinspires.ftc.teamcode.pathviewer;

import com.pedropathing.math.Pose;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.JPanel;

/** Draws the field in Pedro coordinates: origin bottom-left, +x right, +y up, heading CCW from +x. */
final class FieldPanel extends JPanel {
    static final Color[] PALETTE = {
            new Color(0x4C9AFF), new Color(0xFF8B3D), new Color(0x36B37E), new Color(0xE5534B),
            new Color(0xA371F7), new Color(0xF2CC60), new Color(0x2DCCD3), new Color(0xFF6EB4),
    };

    private static final Color BACKGROUND = new Color(0x16181D);
    private static final Color FIELD = new Color(0x23262D);
    private static final Color GRID = new Color(0x343842);
    private static final Color BORDER = new Color(0x6E7681);
    private static final Color TEXT = new Color(0xC9D1D9);
    private static final Color MUTED = new Color(0x8B949E);
    private static final int MARGIN = 76;
    private static final double TILE = 24;

    private final SimSettings sim;
    private final BufferedImage fieldImage;
    private FieldMap fieldMap = FieldMap.rotated(0);
    private boolean showElements = true;
    private Timeline timeline;
    private double time;
    private int highlightedStep = -1;
    private boolean showGhosts = true;
    private double[] hover;
    private String toast;
    private long toastUntil;

    FieldPanel(SimSettings sim, BufferedImage fieldImage) {
        this.sim = sim;
        this.fieldImage = fieldImage;
        setBackground(BACKGROUND);
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e); }
            @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
            @Override public void mouseClicked(MouseEvent e) { copyHover(); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setTimeline(Timeline timeline) { this.timeline = timeline; repaint(); }
    void setTime(double time) { this.time = time; repaint(); }
    void setHighlightedStep(int step) { highlightedStep = step; repaint(); }
    void setShowGhosts(boolean show) { showGhosts = show; repaint(); }
    void setFieldMap(FieldMap map) { fieldMap = map; repaint(); }
    void setShowElements(boolean show) { showElements = show; repaint(); }

    static final Color STILL_COLOR = new Color(0x8B949E);

    static Color colorFor(Timeline.Segment segment) {
        return segment.moves() ? PALETTE[segment.ordinal % PALETTE.length] : STILL_COLOR;
    }

    // --- coordinate transform ---

    private double scale() {
        return (Math.min(getWidth(), getHeight()) - 2.0 * MARGIN) / PathChecks.FIELD_SIZE;
    }

    private double originX() {
        return (getWidth() - scale() * PathChecks.FIELD_SIZE) / 2;
    }

    private double originY() {
        return (getHeight() - scale() * PathChecks.FIELD_SIZE) / 2;
    }

    private double sx(double x) { return originX() + x * scale(); }
    private double sy(double y) { return originY() + (PathChecks.FIELD_SIZE - y) * scale(); }

    private void updateHover(MouseEvent e) {
        double x = (e.getX() - originX()) / scale();
        double y = PathChecks.FIELD_SIZE - (e.getY() - originY()) / scale();
        boolean inside = x >= 0 && y >= 0 && x <= PathChecks.FIELD_SIZE && y <= PathChecks.FIELD_SIZE;
        hover = inside ? new double[]{Math.round(x * 2) / 2.0, Math.round(y * 2) / 2.0} : null;
        repaint();
    }

    private void copyHover() {
        if (hover == null) return;
        String text = String.format("poseFactory.of(%s, %s, 0)", trim(hover[0]), trim(hover[1]));
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        toast = "Copied " + text;
        toastUntil = System.currentTimeMillis() + 1800;
        javax.swing.Timer clear = new javax.swing.Timer(1900, e -> repaint());
        clear.setRepeats(false);
        clear.start();
        repaint();
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    // --- painting ---

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        drawField(g);
        if (timeline != null) {
            int current = timeline.segmentIndexAt(time);
            drawPaths(g, current);
            drawWaypoints(g);
            if (showGhosts) drawGhosts(g);
            Color color = timeline.segments.isEmpty() ? TEXT : colorFor(timeline.segments.get(current));
            drawRobot(g, timeline.poseAt(time), color, 1f);
        }
        drawHover(g);
        drawToast(g);
        g.dispose();
    }

    private void drawField(Graphics2D g) {
        double size = PathChecks.FIELD_SIZE * scale();
        int x0 = (int) Math.round(sx(0)), y0 = (int) Math.round(sy(PathChecks.FIELD_SIZE));
        int s = (int) Math.round(size);
        g.setColor(FIELD);
        g.fillRect(x0, y0, s, s);
        if (fieldImage != null) g.drawImage(fieldImage, x0, y0, s, s, null);

        g.setStroke(new BasicStroke(1f));
        g.setColor(fieldImage == null ? GRID : new Color(255, 255, 255, 40));
        for (double v = TILE; v < PathChecks.FIELD_SIZE; v += TILE) {
            g.drawLine((int) sx(v), y0, (int) sx(v), y0 + s);
            g.drawLine(x0, (int) sy(v), x0 + s, (int) sy(v));
        }
        if (showElements) drawElements(g);
        g.setColor(BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(x0, y0, s, s);

        g.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(MUTED);
        for (double v = 0; v <= PathChecks.FIELD_SIZE; v += TILE) {
            String label = String.valueOf((int) v);
            // Pushed past the alliance-area bands that sit just outside the walls.
            int pad = 8 + (int) Math.round(6 * scale());
            g.drawString(label, (int) sx(v) - fm.stringWidth(label) / 2, y0 + s + fm.getAscent() + pad);
            g.drawString(label, x0 - fm.stringWidth(label) - pad, (int) sy(v) + fm.getAscent() / 2 - 1);
        }
    }

    private void drawPaths(Graphics2D g, int current) {
        for (Timeline.Segment segment : timeline.segments) {
            if (segment.kind != Auto.Kind.PATH) continue;
            Color color = colorFor(segment);
            boolean highlighted = segment.index == highlightedStep;
            float alpha = segment.index <= current || highlighted ? 1f : 0.4f;
            Path2D line = new Path2D.Double();
            for (int i = 0; i < segment.trace.length; i++) {
                Pose p = segment.trace[i];
                if (i == 0) line.moveTo(sx(p.x()), sy(p.y())); else line.lineTo(sx(p.x()), sy(p.y()));
            }
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            if (highlighted) {
                g.setColor(withAlpha(color, 70));
                g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(line);
            }
            g.setColor(color);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(line);
            drawChevron(g, segment, color);
            g.setComposite(old);
        }
    }

    private void drawChevron(Graphics2D g, Timeline.Segment segment, Color color) {
        int mid = segment.trace.length / 2;
        Pose a = segment.trace[Math.max(0, mid - 1)], b = segment.trace[Math.min(segment.trace.length - 1, mid + 1)];
        double dx = sx(b.x()) - sx(a.x()), dy = sy(b.y()) - sy(a.y());
        if (Math.hypot(dx, dy) < 1e-9) return;
        double angle = Math.atan2(dy, dx);
        double cx = sx(segment.trace[mid].x()), cy = sy(segment.trace[mid].y());
        double len = 9;
        Path2D chevron = new Path2D.Double();
        chevron.moveTo(cx + Math.cos(angle + 2.5) * len, cy + Math.sin(angle + 2.5) * len);
        chevron.lineTo(cx, cy);
        chevron.lineTo(cx + Math.cos(angle - 2.5) * len, cy + Math.sin(angle - 2.5) * len);
        g.setColor(color);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(chevron);
    }

    private void drawWaypoints(Graphics2D g) {
        g.setFont(getFont().deriveFont(Font.BOLD, 11f));
        drawWaypoint(g, timeline.auto.startPose, "Start", TEXT);
        for (Timeline.Segment segment : timeline.segments) {
            if (segment.kind == Auto.Kind.PATH) drawWaypoint(g, segment.endPose(), null, colorFor(segment));
        }
    }

    private void drawWaypoint(Graphics2D g, Pose pose, String label, Color color) {
        double r = 4.5;
        double x = sx(pose.x()), y = sy(pose.y());
        g.setColor(BACKGROUND);
        g.fill(new java.awt.geom.Ellipse2D.Double(x - r - 1.5, y - r - 1.5, 2 * r + 3, 2 * r + 3));
        g.setColor(color);
        g.fill(new java.awt.geom.Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        if (label != null) {
            g.setColor(TEXT);
            g.drawString(label, (float) (x + 8), (float) (y - 8));
        }
    }

    private void drawGhosts(Graphics2D g) {
        for (Timeline.Segment segment : timeline.segments) {
            if (segment.moves()) drawRobot(g, segment.endPose(), colorFor(segment), 0.22f);
        }
    }

    private void drawRobot(Graphics2D g, Pose pose, Color color, float alpha) {
        double[][] corners = PathChecks.footprint(pose, sim);
        Path2D body = new Path2D.Double();
        for (int i = 0; i < 4; i++) {
            if (i == 0) body.moveTo(sx(corners[i][0]), sy(corners[i][1]));
            else body.lineTo(sx(corners[i][0]), sy(corners[i][1]));
        }
        body.closePath();

        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(withAlpha(color, 55));
        g.fill(body);
        g.setColor(color);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(body);

        // Front edge (corners 0 and 1 sit at +length/2) plus a heading line from the centre.
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Line2D.Double(sx(corners[0][0]), sy(corners[0][1]),
                sx(corners[1][0]), sy(corners[1][1])));
        double frontX = pose.x() + Math.cos(pose.heading()) * sim.robotLength / 2;
        double frontY = pose.y() + Math.sin(pose.heading()) * sim.robotLength / 2;
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Line2D.Double(sx(pose.x()), sy(pose.y()), sx(frontX), sy(frontY)));
        double r = 3;
        g.fill(new java.awt.geom.Ellipse2D.Double(sx(pose.x()) - r, sy(pose.y()) - r, 2 * r, 2 * r));
        g.setComposite(old);
    }

    private void drawHover(Graphics2D g) {
        if (hover == null) return;
        double x = sx(hover[0]), y = sy(hover[1]);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{4f, 4f}, 0f));
        g.draw(new java.awt.geom.Line2D.Double(x, sy(0), x, sy(PathChecks.FIELD_SIZE)));
        g.draw(new java.awt.geom.Line2D.Double(sx(0), y, sx(PathChecks.FIELD_SIZE), y));
        String text = String.format("x %s   y %s   · click to copy", trim(hover[0]), trim(hover[1]));
        drawBadge(g, text, (int) sx(0) + 10, (int) sy(PathChecks.FIELD_SIZE) + 10);
    }

    private void drawToast(Graphics2D g) {
        if (toast == null) return;
        if (System.currentTimeMillis() > toastUntil) { toast = null; return; }
        g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        int w = g.getFontMetrics().stringWidth(toast) + 20;
        drawBadge(g, toast, (int) (sx(PathChecks.FIELD_SIZE) - w - 10), (int) sy(PathChecks.FIELD_SIZE) + 10);
    }

    private void drawBadge(Graphics2D g, String text, int x, int y) {
        g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 20, h = fm.getHeight() + 10;
        g.setColor(new Color(13, 17, 23, 220));
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.setColor(TEXT);
        g.drawString(text, x + 10, y + 5 + fm.getAscent());
    }

    private static final Color RED = new Color(0xE5534B);
    private static final Color BLUE = new Color(0x4C9AFF);
    private static final Color FLOWER = new Color(0xF2CC60);
    private static final Color FRAME_COLOR = new Color(0xB1BAC4);

    private AffineTransform fieldToScreen() {
        AffineTransform t = new AffineTransform();
        t.translate(sx(0), sy(0));
        t.scale(scale(), -scale());
        return t;
    }

    private void drawElements(Graphics2D g) {
        AffineTransform toScreen = fieldToScreen();
        g.setFont(getFont().deriveFont(Font.BOLD, 10f));
        for (FieldMap.Element e : fieldMap.elements) {
            Shape s = toScreen.createTransformedShape(e.shape);
            Color alliance = e.alliance == FieldMap.Alliance.RED ? RED
                    : e.alliance == FieldMap.Alliance.BLUE ? BLUE : FRAME_COLOR;
            switch (e.kind) {
                case ALLIANCE_AREA:
                    g.setColor(withAlpha(alliance, 150));
                    g.fill(s);
                    break;
                case LOADING_ZONE:
                    g.setColor(withAlpha(alliance, 45));
                    g.fill(s);
                    g.setColor(alliance);
                    g.setStroke(new BasicStroke(2f));
                    g.draw(s);
                    break;
                case GARDEN:
                    g.setColor(alliance);
                    g.fill(s);
                    break;
                case FRAME:
                    g.setColor(withAlpha(FRAME_COLOR, 90));
                    g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
                            new float[]{5f, 4f}, 0f));
                    g.draw(s);
                    break;
                case FRAME_FOOT:
                    g.setColor(FRAME_COLOR);
                    g.fill(s);
                    break;
                case HIVE_CELL:
                    g.setColor(withAlpha(alliance, 35));
                    g.fill(s);
                    g.setColor(withAlpha(alliance, 170));
                    g.setStroke(new BasicStroke(1.5f));
                    g.draw(s);
                    label(g, e.label, s, withAlpha(alliance, 220));
                    break;
                case FLOWER:
                    g.setColor(FLOWER);
                    g.fill(s);
                    Rectangle2D b = e.shape.getBounds2D();
                    double r = FieldMap.flowerOpeningRadius();
                    g.setColor(BACKGROUND);
                    g.fill(toScreen.createTransformedShape(new java.awt.geom.Ellipse2D.Double(
                            b.getCenterX() - r * 0.6, b.getCenterY() - r * 0.6, r * 1.2, r * 1.2)));
                    break;
                default:
                    break;
            }
        }
        g.setColor(withAlpha(TEXT, 50));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{8f, 6f}, 0f));
        g.draw(toScreen.createTransformedShape(fieldMap.allianceDivider()));

        drawAudienceLabel(g, toScreen.transform(fieldMap.audienceLabel(), null));
    }

    // Sits beyond the axis numbers on whichever wall faces the audience, rotated on side walls.
    private void drawAudienceLabel(Graphics2D g, Point2D wall) {
        g.setFont(getFont().deriveFont(Font.BOLD, 10f));
        FontMetrics fm = g.getFontMetrics();
        String text = "AUDIENCE";
        double dx = wall.getX() - sx(FieldMap.CENTER), dy = wall.getY() - sy(FieldMap.CENTER);
        double len = Math.hypot(dx, dy);
        double out = 8 + 6 * scale() + 22;
        double x = wall.getX() + dx / len * out, y = wall.getY() + dy / len * out;
        Graphics2D t = (Graphics2D) g.create();
        t.translate(x, y);
        if (Math.abs(dx) > Math.abs(dy)) t.rotate(dx > 0 ? Math.PI / 2 : -Math.PI / 2);
        t.setColor(MUTED);
        t.drawString(text, -fm.stringWidth(text) / 2f, fm.getAscent() / 2f - 1);
        t.dispose();
    }

    private static void label(Graphics2D g, String text, Shape s, Color color) {
        FontMetrics fm = g.getFontMetrics();
        Rectangle2D b = s.getBounds2D();
        g.setColor(color);
        g.drawString(text, (float) (b.getCenterX() - fm.stringWidth(text) / 2.0),
                (float) (b.getCenterY() + fm.getAscent() / 2.0 - 1));
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }
}
