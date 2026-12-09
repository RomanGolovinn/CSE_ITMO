package ru.itmo.lab3.checker;

public final class AreaChecker {
    private AreaChecker() {
    }

    public static boolean contains(double x, double y, double r) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(r) || r <= 0) {
            return false;
        }
        boolean inQuarterCircle = x >= 0 && y >= 0
                && x * x + y * y <= r * r;

        boolean inTriangle = x >= -r && x <= 0 && y >= 0
                && y <= (x + r) / 2;

        boolean inRectangle = x >= 0 && x <= r / 2 && y >= -r && y <= 0;

        return inQuarterCircle || inTriangle || inRectangle;
    }
}
