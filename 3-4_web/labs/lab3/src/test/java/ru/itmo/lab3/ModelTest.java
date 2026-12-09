package ru.itmo.lab3;

import ru.itmo.lab3.checker.AreaChecker;
import ru.itmo.lab3.checker.PointValidator;
import java.util.HashMap;
import java.util.Map;

public final class ModelTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static Map<String, String[]> point(String x, String y, String r) {
        Map<String, String[]> values = new HashMap<>();
        values.put("x", new String[]{x});
        values.put("y", new String[]{y});
        values.put("r", new String[]{r});
        return values;
    }

    private static void rejects(Map<String, String[]> values) {
        try {
            PointValidator.validate(values);
            throw new AssertionError("Invalid request was accepted");
        } catch (IllegalArgumentException expected) {
            checks++;
        }
    }

    public static void main(String[] args) {
        for (int r = 1; r <= 5; r++) {
            double[][] hits = {{0, 0}, {r, 0}, {0, r}, {.6*r, .8*r}, {-r, 0},
                    {-r/2.0, r/4.0}, {0, r/2.0}, {r/2.0, -r}, {0, -r}};
            for (double[] p : hits) check(AreaChecker.contains(p[0], p[1], r), "Boundary hit");
            double[][] misses = {{-.1, -.1}, {r, .1}, {.6*r, .8*r+.001}, {-r, .001},
                    {-r/2.0, r/4.0+.001}, {r/2.0+.001, -r}, {0, -r-.001}};
            for (double[] p : misses) check(!AreaChecker.contains(p[0], p[1], r), "Outside area");
        }
        check(!AreaChecker.contains(Double.NaN, 0, 1), "NaN");
        check(!AreaChecker.contains(0, 0, 0), "Zero radius");
        check(PointValidator.validate(point("-5", "-4", "1")).size() == 1, "Lower bound");
        check(PointValidator.validate(point("3", "4", "5")).size() == 1, "Upper bound");
        check(PointValidator.validate(point(" -0,5 ", "0", "2")).get(0).getX() == -.5, "Comma");
        for (String x : new String[]{"", "NaN", "Infinity", "1e2", "0x1p0", "3.01", "-5.01", "1.00000000001", "<script>"}) {
            rejects(point(x, "0", "1"));
        }
        for (String y : new String[]{"-5", "5", "0.1", "NaN"}) rejects(point("0", y, "1"));
        for (String r : new String[]{"0", "-1", "1.5", "6", "Infinity"}) rejects(point("0", "0", r));
        Map<String, String[]> values = point("0", "0", "2");
        values.put("y", new String[]{"-4", "0", "4"});
        check(PointValidator.validate(values).size() == 3, "Multiple Y");
        values.put("y", new String[]{"0", "0"});
        rejects(values);
        values.put("y", new String[]{"0", "bad"});
        rejects(values);
        values = point("0", "0", "2");
        values.put("x", new String[]{"0", "1"});
        rejects(values);
        values = point("0", "0", "2");
        values.remove("r");
        rejects(values);
        values = point("5.1", "-5.5", "5");
        values.put("source", new String[]{"graph"});
        check(PointValidator.validate(values).size() == 1, "Continuous graph domain");
        values.put("x", new String[]{"9"});
        rejects(values);
        values.put("source", new String[]{"other"});
        rejects(values);
        System.out.println("Model tests passed: " + checks);
    }
}