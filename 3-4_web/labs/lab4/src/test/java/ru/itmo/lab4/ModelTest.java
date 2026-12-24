package ru.itmo.lab4;

import org.springframework.util.LinkedMultiValueMap;

public class ModelTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static Point parse(String x, String y, String r, String source) {
        var params = new LinkedMultiValueMap<String, String>();
        params.add("x", x);
        params.add("y", y);
        params.add("r", r);
        params.add("source", source);
        return PointValidator.parse(params);
    }

    private static void invalid(String x, String y, String r, String source) {
        try {
            parse(x, y, r, source);
            throw new AssertionError("Accepted invalid point: " + x + ", " + y + ", " + r);
        } catch (IllegalArgumentException expected) {
            // Некорректная точка должна быть отклонена.
        }
    }

    public static void main(String[] args) {
        check(new Point(0, 0, 1).isHit(), "origin");
        check(new Point(1, 2, 3).isHit(), "triangle edge");
        check(!new Point(1, 2.001, 3).isHit(), "outside triangle");
        check(!new Point(-0.2, 0.1, 5).isHit(), "second quadrant");
        check(new Point(-1.5, -3, 3).isHit(), "rectangle corner");
        check(!new Point(-1.501, -3, 3).isHit(), "outside rectangle");
        check(new Point(3, -4, 5).isHit(), "arc");
        check(!new Point(3, -4.01, 5).isHit(), "outside arc");
        check(parse("-0.5", "-0,5", "1", "form").isHit(), "comma");
        check(parse("3.2", "-3.1", "5", "graph").isHit(), "graph");
        invalid("0.1", "0", "1", "form");
        invalid("0", "-3", "1", "form");
        invalid("0", "3", "1", "form");
        invalid("0", "NaN", "1", "form");
        invalid("0", "1", "1.5", "graph");
        check(!parse("-8.5", "6.25", "1", "graph").isHit(), "graph corner");
        invalid("8.501", "0", "1", "graph");
        invalid("0", "-6.251", "1", "graph");

        PointHistory history = new PointHistory();
        history.add(new Point(0, 0, 1));
        history.add(new Point(-1, 1, 1));
        var stats = history.getStats();
        check(stats.total() == 2 && stats.hits() == 1 && stats.misses() == 1, "statistics");
        history.clear();
        check(history.getPoints().isEmpty(), "clear");
        check(!stats.lastClear().equals(history.getStats().lastClear()), "clear date");
        System.out.println("Model tests passed");
    }
}