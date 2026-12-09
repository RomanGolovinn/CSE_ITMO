package ru.itmo.lab3.checker;

import ru.itmo.lab3.model.PointRequest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class PointValidator {
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(?:\\d+(?:[.,]\\d{1,10})?|[.,]\\d{1,10})");
    private static final double GRAPH_MAX_X = 8.5;
    private static final double GRAPH_MAX_Y = 6.25;

    private PointValidator() {
    }

    public static List<PointRequest> validate(Map<String, String[]> parameters) {
        String source = parameters.containsKey("source") ? single(parameters, "source") : "form";
        if (!source.equals("form") && !source.equals("graph")) {
            throw new IllegalArgumentException("Неизвестный источник координат.");
        }
        double x = number("X", single(parameters, "x"));
        double r = number("R", single(parameters, "r"));
        if (r < 1 || r > 5 || r != Math.rint(r)) {
            throw new IllegalArgumentException("Выберите R: 1, 2, 3, 4 или 5.");
        }
        boolean graph = source.equals("graph");
        if (graph ? x < -GRAPH_MAX_X || x > GRAPH_MAX_X : x < -5 || x > 3) {
            throw new IllegalArgumentException(graph
                    ? "Точка находится вне графика." : "X должен быть от −5 до 3 включительно.");
        }
        String[] ys = parameters.get("y");
        if (ys == null || ys.length == 0 || ys.length > (graph ? 1 : 9)) {
            throw new IllegalArgumentException("Выберите Y; для клика нужна одна координата Y.");
        }
        List<PointRequest> points = new ArrayList<>();
        Set<Double> unique = new HashSet<>();
        for (String raw : ys) {
            double y = number("Y", raw);
            if (graph ? y < -GRAPH_MAX_Y || y > GRAPH_MAX_Y : y < -4 || y > 4 || y != Math.rint(y)) {
                throw new IllegalArgumentException(graph
                        ? "Точка находится вне графика." : "Y должен быть целым числом от −4 до 4.");
            }
            if (!unique.add(y)) {
                throw new IllegalArgumentException("Значения Y не должны повторяться.");
            }
            points.add(new PointRequest(x, y, r));
        }
        return List.copyOf(points);
    }

    private static String single(Map<String, String[]> parameters, String name) {
        String[] values = parameters.get(name);
        if (values == null || values.length != 1 || values[0] == null) {
            throw new IllegalArgumentException("Параметр " + name + " должен быть указан ровно один раз.");
        }
        return values[0];
    }

    private static double number(String name, String raw) {
        if (raw == null || raw.length() > 32 || !DECIMAL.matcher(raw.trim()).matches()) {
            throw new IllegalArgumentException(name + ": введите десятичное число (до 10 знаков после запятой).");
        }
        double value = Double.parseDouble(raw.trim().replace(',', '.'));
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + ": число должно быть конечным.");
        }
        return value == 0 ? 0 : value;
    }
}
