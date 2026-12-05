package org.firstinspires.ftc.teamcode.Settings;

import java.util.TreeMap;

public class Interpolator {

    private final TreeMap<Double, Double> points = new TreeMap<>();

    public void add(double x, double y) {
        points.put(x, y);
    }

    public double interpolate(double x) {

        Double lower = points.floorKey(x);
        Double upper = points.ceilingKey(x);

        // Below minimum
        if (lower == null) {
            return points.get(upper);
        }

        // Above maximum
        if (upper == null) {
            return points.get(lower);
        }

        // Exact match
        if (lower.equals(upper)) {
            return points.get(lower);
        }

        double y1 = points.get(lower);
        double y2 = points.get(upper);

        double t = (x - lower) / (upper - lower);

        return y1 + t * (y2 - y1);
    }

}