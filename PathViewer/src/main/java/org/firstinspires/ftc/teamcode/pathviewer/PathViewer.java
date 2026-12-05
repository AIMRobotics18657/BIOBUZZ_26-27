package org.firstinspires.ftc.teamcode.pathviewer;

import com.formdev.flatlaf.FlatDarkLaf;
import com.pedropathing.math.Pose;


import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.function.DoubleConsumer;

import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Desktop preview of every TeamCode {@code @Autonomous}, built from the same Pedro path objects the
 * robot follows. Run with {@code ./gradlew :PathViewer:run}.
 */
public final class PathViewer {
    private static final int SLIDER_STEPS = 10_000;
    private static final Color OK = new Color(0x3FB950);
    private static final Color WARN = new Color(0xD29922);

    private final List<Auto> autos = Auto.discover();
    private final SimSettings sim = new SimSettings();
    private final FieldPanel field;

    private final JFrame frame = new JFrame("Pedro Path Viewer");
    private final JComboBox<Auto> autoBox = new JComboBox<>(autos.toArray(new Auto[0]));
    private final DefaultListModel<Timeline.Segment> stepModel = new DefaultListModel<>();
    private final JList<Timeline.Segment> stepList = new JList<>(stepModel);
    private final JPanel checksPanel = new JPanel();
    private final JSlider slider = new JSlider(0, SLIDER_STEPS, 0);
    private final JButton playButton = new JButton("Play");
    private final JLabel timeLabel = new JLabel();
    private final JLabel poseLabel = new JLabel();
    private final JComboBox<String> speedBox = new JComboBox<>(new String[]{"0.25×", "0.5×", "1×", "2×", "4×"});
    private final JCheckBox loopBox = new JCheckBox("Loop");

    private FieldMap fieldMap = FieldMap.rotated(0);
    private Timeline timeline;
    private double time;
    private boolean playing;
    private long lastTick;
    private boolean syncing;

    public static void main(String[] args) {
        FlatDarkLaf.setup();
        BufferedImage image = loadFieldImage(args.length > 0 ? args[0] : "field.png");
        SwingUtilities.invokeLater(() -> new PathViewer(image).show());
    }

    /** Optional backdrop, drawn square over the full 144 in field. Not checked in. */
    private static BufferedImage loadFieldImage(String path) {
        File file = new File(path);
        if (!file.isFile()) return null;
        try {
            return ImageIO.read(file);
        } catch (Exception e) {
            System.err.println("Could not read field image " + file.getAbsolutePath() + ": " + e.getMessage());
            return null;
        }
    }

    private PathViewer(BufferedImage fieldImage) {
        field = new FieldPanel(sim, fieldImage);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(field, BorderLayout.CENTER);
        frame.add(buildSidebar(), BorderLayout.EAST);
        frame.add(buildTransport(), BorderLayout.SOUTH);
        bindKeys(frame.getRootPane());

        autoBox.addActionListener(e -> { time = 0; rebuild(); });
        if (autos.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "No @Autonomous in TeamCode has a public static List<Path> PATHS.",
                    "Pedro Path Viewer", javax.swing.JOptionPane.WARNING_MESSAGE);
            System.exit(1);
        }
        rebuild();

        new Timer(15, e -> tick()).start();
        frame.setSize(1320, 900);
        frame.setMinimumSize(new Dimension(900, 640));
        frame.setLocationRelativeTo(null);
    }

    private void show() {
        frame.setVisible(true);
    }

    // --- layout ---

    private JComponent buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(14, 12, 14, 14));
        side.setPreferredSize(new Dimension(330, 0));

        side.add(heading("Auto"));
        autoBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        autoBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        side.add(autoBox);
        side.add(Box.createVerticalStrut(14));

        side.add(heading("Steps"));
        stepList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stepList.setCellRenderer(new StepRenderer());
        stepList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || syncing) return;
            Timeline.Segment selected = stepList.getSelectedValue();
            if (selected == null) return;
            playing = false;
            setTime(selected.start);
        });
        JScrollPane steps = new JScrollPane(stepList);
        steps.setAlignmentX(Component.LEFT_ALIGNMENT);
        steps.setPreferredSize(new Dimension(300, 280));
        side.add(steps);
        side.add(Box.createVerticalStrut(14));

        side.add(heading("Checks"));
        checksPanel.setLayout(new BoxLayout(checksPanel, BoxLayout.Y_AXIS));
        checksPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(checksPanel);
        side.add(Box.createVerticalStrut(14));

        side.add(heading("Field · BIOBUZZ 2026-27"));
        side.add(note("Rotate until the field matches your Pedro axes. 0° puts the audience at the bottom "
                + "and red on the left (manual Figure 9-5)."));
        side.add(Box.createVerticalStrut(6));
        JPanel fieldRow = new JPanel();
        fieldRow.setLayout(new BoxLayout(fieldRow, BoxLayout.X_AXIS));
        fieldRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        fieldRow.add(new JLabel("Rotation  "));
        JComboBox<String> rotation = new JComboBox<>(new String[]{"0°", "90°", "180°", "270°"});
        rotation.setMaximumSize(rotation.getPreferredSize());
        rotation.addActionListener(e -> {
            fieldMap = FieldMap.rotated(90 * rotation.getSelectedIndex());
            field.setFieldMap(fieldMap);
            refreshChecks();
        });
        fieldRow.add(rotation);
        fieldRow.add(Box.createHorizontalStrut(12));
        JCheckBox elements = new JCheckBox("Show elements", true);
        elements.addActionListener(e -> field.setShowElements(elements.isSelected()));
        fieldRow.add(elements);
        fieldRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldRow.getPreferredSize().height));
        side.add(fieldRow);
        side.add(Box.createVerticalStrut(14));

        side.add(heading("Simulation"));
        side.add(note("Viewer-only estimates for timing and footprint. The robot never reads these."));
        side.add(Box.createVerticalStrut(6));
        JPanel knobs = new JPanel(new GridBagLayout());
        knobs.setAlignmentX(Component.LEFT_ALIGNMENT);
        int row = 0;
        row = knob(knobs, row, "Max velocity (in/s)", sim.maxVelocity, 1, 200, v -> sim.maxVelocity = v);
        row = knob(knobs, row, "Acceleration (in/s²)", sim.maxAcceleration, 1, 500, v -> sim.maxAcceleration = v);
        row = knob(knobs, row, "Turn rate (°/s)", sim.maxTurnRateDeg, 10, 1080, v -> sim.maxTurnRateDeg = v);
        row = knob(knobs, row, "Turn accel (°/s²)", sim.maxTurnAccelerationDeg, 10, 5000, v -> sim.maxTurnAccelerationDeg = v);
        row = knob(knobs, row, "Robot length (in)", sim.robotLength, 4, 30, v -> sim.robotLength = v);
        knob(knobs, row, "Robot width (in)", sim.robotWidth, 4, 30, v -> sim.robotWidth = v);
        knobs.setMaximumSize(new Dimension(Integer.MAX_VALUE, knobs.getPreferredSize().height));
        side.add(knobs);
        side.add(Box.createVerticalStrut(8));

        JCheckBox ghosts = new JCheckBox("Show robot at each path end", true);
        ghosts.setAlignmentX(Component.LEFT_ALIGNMENT);
        ghosts.addActionListener(e -> field.setShowGhosts(ghosts.isSelected()));
        side.add(ghosts);
        side.add(Box.createVerticalGlue());
        side.add(note("Space play/pause · ←/→ scrub · Shift+←/→ step · R restart"));

        JScrollPane scroll = new JScrollPane(side);
        scroll.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(0x30363D)));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JComponent buildTransport() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x30363D)),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        JButton restart = new JButton("⏮");
        restart.setToolTipText("Restart (R)");
        restart.addActionListener(e -> { playing = false; setTime(0); });
        playButton.setPreferredSize(new Dimension(78, playButton.getPreferredSize().height));
        playButton.addActionListener(e -> togglePlay());
        left.add(restart);
        left.add(Box.createHorizontalStrut(6));
        left.add(playButton);
        left.add(Box.createHorizontalStrut(12));
        timeLabel.setFont(timeLabel.getFont().deriveFont(Font.BOLD));
        left.add(timeLabel);

        slider.addChangeListener(e -> {
            if (syncing) return;
            if (slider.getValueIsAdjusting()) playing = false;
            setTime(timeline.totalTime * slider.getValue() / SLIDER_STEPS);
        });

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        poseLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        right.add(poseLabel);
        right.add(Box.createHorizontalStrut(14));
        speedBox.setSelectedItem("1×");
        speedBox.setMaximumSize(speedBox.getPreferredSize());
        right.add(speedBox);
        right.add(Box.createHorizontalStrut(8));
        right.add(loopBox);

        bar.add(left, BorderLayout.WEST);
        bar.add(slider, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private static JLabel heading(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(label.getFont().deriveFont(Font.BOLD, 11f));
        label.setForeground(new Color(0x8B949E));
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel note(String text) {
        JLabel label = new JLabel("<html><body style='width:270px'>" + text + "</body></html>");
        label.setFont(label.getFont().deriveFont(11f));
        label.setForeground(new Color(0x8B949E));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private int knob(JPanel panel, int row, String label, double value, double min, double max,
                     DoubleConsumer setter) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(2, 0, 2, 8);
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(new JLabel(label), c);
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        spinner.setPreferredSize(new Dimension(80, spinner.getPreferredSize().height));
        spinner.addChangeListener(e -> {
            setter.accept(((Number) spinner.getValue()).doubleValue());
            rebuild();
        });
        c.gridx = 1;
        c.weightx = 0;
        c.insets = new Insets(2, 0, 2, 0);
        panel.add(spinner, c);
        return row + 1;
    }

    // --- behaviour ---

    private void rebuild() {
        double fraction = timeline == null || timeline.totalTime <= 0 ? 0 : time / timeline.totalTime;
        timeline = Timeline.build((Auto) autoBox.getSelectedItem(), sim);
        field.setTimeline(timeline);
        syncing = true;
        stepModel.clear();
        for (Timeline.Segment segment : timeline.segments) stepModel.addElement(segment);
        syncing = false;
        refreshChecks();
        setTime(fraction * timeline.totalTime);
    }

    private void refreshChecks() {
        checksPanel.removeAll();
        List<PathChecks.Issue> issues = PathChecks.run(timeline, sim, fieldMap);
        if (issues.isEmpty()) {
            JLabel ok = new JLabel("✓  No issues found");
            ok.setForeground(OK);
            checksPanel.add(ok);
        }
        for (PathChecks.Issue issue : issues) {
            JLabel label = new JLabel("<html><body style='width:270px'>⚠ " + issue.message + "</body></html>");
            label.setForeground(WARN);
            label.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
            checksPanel.add(label);
        }
        checksPanel.revalidate();
        checksPanel.repaint();
    }

    private void togglePlay() {
        if (!playing && time >= timeline.totalTime) setTime(0);
        playing = !playing;
        lastTick = System.nanoTime();
        updateLabels();
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = (now - lastTick) / 1e9;
        lastTick = now;
        if (!playing) return;
        double next = time + dt * speed();
        if (next >= timeline.totalTime) {
            if (loopBox.isSelected()) {
                next = 0;
            } else {
                next = timeline.totalTime;
                playing = false;
            }
        }
        setTime(next);
    }

    private double speed() {
        String s = (String) speedBox.getSelectedItem();
        return Double.parseDouble(s.substring(0, s.length() - 1));
    }

    private void setTime(double t) {
        time = Timeline.clamp(t, 0, timeline.totalTime);
        field.setTime(time);
        syncing = true;
        slider.setValue(timeline.totalTime <= 0 ? 0 : (int) Math.round(time / timeline.totalTime * SLIDER_STEPS));
        if (!timeline.segments.isEmpty()) {
            int index = timeline.segmentIndexAt(time);
            stepList.setSelectedIndex(index);
            stepList.ensureIndexIsVisible(index);
            field.setHighlightedStep(index);
        }
        syncing = false;
        updateLabels();
    }

    private void updateLabels() {
        playButton.setText(playing ? "Pause" : "Play");
        timeLabel.setText(String.format("%5.2f / %.2f s", time, timeline.totalTime));
        Pose pose = timeline.poseAt(time);
        String step = timeline.segments.isEmpty() ? "" :
                timeline.segments.get(timeline.segmentIndexAt(time)).label;
        poseLabel.setText(String.format("%-12s x %6.1f  y %6.1f  h %5.1f°",
                step, pose.x(), pose.y(), PathChecks.degrees(pose.heading())));
    }

    private void jumpStep(int delta) {
        if (timeline.segments.isEmpty()) return;
        playing = false;
        int index = timeline.segmentIndexAt(time);
        Timeline.Segment current = timeline.segments.get(index);
        // Going back from mid-step lands on the start of the current step first.
        if (delta < 0 && time - current.start > 0.05) {
            setTime(current.start);
            return;
        }
        int target = Math.max(0, Math.min(timeline.segments.size() - 1, index + delta));
        setTime(delta > 0 && target == index ? timeline.totalTime : timeline.segments.get(target).start);
    }

    private void bindKeys(JComponent root) {
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "play", this::togglePlay);
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "restart", () -> { playing = false; setTime(0); });
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "back", () -> { playing = false; setTime(time - 0.1); });
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "forward", () -> { playing = false; setTime(time + 0.1); });
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.SHIFT_DOWN_MASK), "prevStep", () -> jumpStep(-1));
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.SHIFT_DOWN_MASK), "nextStep", () -> jumpStep(1));
    }

    private static void bind(JComponent root, KeyStroke key, String name, Runnable action) {
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        root.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    private static final class StepRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focused) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
            Timeline.Segment segment = (Timeline.Segment) value;
            String hex = String.format("#%06X", FieldPanel.colorFor(segment).getRGB() & 0xFFFFFF);
            String detail;
            switch (segment.kind) {
                case PATH: detail = String.format("%.1f in · %.0f° turn%s", segment.length,
                        Math.toDegrees(segment.turn), segment.turnLimited ? " · turn-limited" : ""); break;
                case TURN: detail = String.format("%.0f° in place", Math.toDegrees(segment.turn)); break;
                case WAIT: detail = "hold"; break;
                case INSTANT: detail = "instant"; break;
                default: detail = "not simulated"; break;
            }
            label.setText(String.format(
                    "<html><font color='%s'>■</font>&nbsp; <b>%s</b>&nbsp;&nbsp;<font color='#8B949E'>%s</font>"
                            + "<br><font color='#8B949E'>&nbsp;&nbsp;&nbsp;&nbsp;%.2f s → %.2f s (%.2f s)</font></html>",
                    hex, segment.label, detail, segment.start, segment.end(), segment.duration));
            label.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            return label;
        }
    }
}
