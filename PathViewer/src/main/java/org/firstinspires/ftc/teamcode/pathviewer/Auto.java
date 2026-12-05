package org.firstinspires.ftc.teamcode.pathviewer;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.autos.actions.Action;
import org.firstinspires.ftc.teamcode.autos.actions.Actions;

import java.io.File;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * A TeamCode {@code @Autonomous}, read by constructing the OpMode (no init(), so no hardware) and
 * calling its public no-argument method that returns an {@link Action}. Its {@code startPose}
 * field gives the start; Path fields name the path steps.
 */
final class Auto {
    private static final String AUTONOMOUS = "com.qualcomm.robotcore.eventloop.opmode.Autonomous";
    private static final String TEAMCODE_PACKAGE = "org/firstinspires/ftc/teamcode/";

    enum Kind { PATH, WAIT, TURN, INSTANT, UNKNOWN }

    static final class Step {
        final Kind kind;
        final String label;
        final Path path;
        final double seconds;
        final double heading;

        private Step(Kind kind, String label, Path path, double seconds, double heading) {
            this.kind = kind;
            this.label = label;
            this.path = path;
            this.seconds = seconds;
            this.heading = heading;
        }
    }

    final String name;
    final Pose startPose;
    final List<Step> steps;

    private Auto(String name, Pose startPose, List<Step> steps) {
        this.name = name;
        this.startPose = startPose;
        this.steps = Collections.unmodifiableList(steps);
    }

    @Override
    public String toString() {
        return name;
    }

    /** Every {@code @Autonomous} with a buildAuto-style method, sorted by Driver Station name. */
    static List<Auto> discover() {
        List<Auto> autos = new ArrayList<>();
        for (String className : teamCodeClassNames()) {
            Class<?> c;
            try {
                c = Class.forName(className, false, Auto.class.getClassLoader());
            } catch (Throwable e) {
                continue; // Classes needing hardware libraries the viewer doesn't ship; never autos.
            }
            String name = autonomousName(c);
            if (name == null) continue;
            try {
                Auto auto = load(c, name);
                if (auto != null) autos.add(auto);
                else System.err.println("PathViewer: " + c.getName() + " has no public method returning Action; skipped.");
            } catch (Throwable e) {
                Throwable cause = e instanceof InvocationTargetException ? e.getCause() : e;
                System.err.println("PathViewer: could not build " + c.getName() + ": " + cause);
            }
        }
        autos.sort(Comparator.comparing(a -> a.name));
        return autos;
    }

    private static String autonomousName(Class<?> c) {
        for (Annotation a : c.getAnnotations()) {
            if (!a.annotationType().getName().equals(AUTONOMOUS)) continue;
            try {
                String name = (String) a.annotationType().getMethod("name").invoke(a);
                return name.isEmpty() ? c.getSimpleName() : name;
            } catch (ReflectiveOperationException e) {
                return c.getSimpleName();
            }
        }
        return null;
    }

    private static Auto load(Class<?> c, String name) throws ReflectiveOperationException {
        Method build = null;
        for (Method m : c.getMethods()) {
            if (m.getParameterCount() == 0 && Action.class.isAssignableFrom(m.getReturnType())) {
                build = m;
                break;
            }
        }
        if (build == null) return null;
        Object opMode = Modifier.isStatic(build.getModifiers()) ? null : c.getDeclaredConstructor().newInstance();
        Action root = (Action) build.invoke(opMode);

        Map<Path, String> names = new IdentityHashMap<>();
        Pose start = null;
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            if (!k.getName().startsWith("org.firstinspires.ftc.teamcode")) break;
            for (Field field : k.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && opMode == null) continue;
                field.setAccessible(true);
                Object value = field.get(Modifier.isStatic(field.getModifiers()) ? null : opMode);
                if (value instanceof Path) names.putIfAbsent((Path) value, field.getName());
                else if (start == null && field.getName().equals("startPose") && value instanceof Pose) start = (Pose) value;
            }
        }

        List<Step> steps = new ArrayList<>();
        flatten(root, names, steps);
        if (start == null) {
            for (Step s : steps) if (s.path != null) { start = s.path.get(0); break; }
        }
        if (start == null) start = new Pose(0, 0, 0);
        return new Auto(name, start, steps);
    }

    private static void flatten(Action action, Map<Path, String> names, List<Step> out) {
        if (action instanceof Actions.Sequential) {
            for (Action a : ((Actions.Sequential) action).actions()) flatten(a, names, out);
        } else if (action instanceof Actions.FollowPath) {
            Path path = ((Actions.FollowPath) action).path();
            String label = names.getOrDefault(path, "path " + (countPaths(out) + 1));
            out.add(new Step(Kind.PATH, label, path, 0, 0));
        } else if (action instanceof Actions.Sleep) {
            double s = ((Actions.Sleep) action).seconds();
            out.add(new Step(Kind.WAIT, String.format("sleep %.2f s", s), null, s, 0));
        } else if (action instanceof Actions.WaitUntil) {
            Actions.WaitUntil w = (Actions.WaitUntil) action;
            out.add(new Step(Kind.WAIT, String.format("until %s (≤ %.2f s)", w.label(), w.timeout()),
                    null, w.timeout(), 0));
        } else if (action instanceof Actions.TurnTo) {
            double h = ((Actions.TurnTo) action).heading();
            out.add(new Step(Kind.TURN, String.format("turnTo %.0f°", PathChecks.degrees(h)), null, 0, h));
        } else if (action instanceof Actions.Instant) {
            out.add(new Step(Kind.INSTANT, ((Actions.Instant) action).label(), null, 0, 0));
        } else {
            out.add(new Step(Kind.UNKNOWN, action.getClass().getSimpleName() + " (not simulated)", null, 0, 0));
        }
    }

    private static int countPaths(List<Step> steps) {
        int n = 0;
        for (Step s : steps) if (s.kind == Kind.PATH) n++;
        return n;
    }

    private static List<String> teamCodeClassNames() {
        List<String> names = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            java.nio.file.Path root = new File(entry).toPath();
            java.nio.file.Path teamcode = root.resolve(TEAMCODE_PACKAGE);
            if (!Files.isDirectory(teamcode)) continue;
            try (Stream<java.nio.file.Path> files = Files.walk(teamcode)) {
                files.filter(p -> p.toString().endsWith(".class") && !p.getFileName().toString().contains("$"))
                        .forEach(p -> {
                            String relative = root.relativize(p).toString();
                            names.add(relative.substring(0, relative.length() - ".class".length())
                                    .replace(File.separatorChar, '.'));
                        });
            } catch (IOException e) {
                System.err.println("PathViewer: could not scan " + teamcode + ": " + e);
            }
        }
        return names;
    }
}
