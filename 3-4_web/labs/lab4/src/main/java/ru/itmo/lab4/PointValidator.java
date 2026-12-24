package ru.itmo.lab4;

import org.springframework.util.MultiValueMap;

public class PointValidator {
    public static Point parse(MultiValueMap<String, String> params) {
        double x = number(params, "x");
        double y = number(params, "y");
        double r = number(params, "r");
        if (r < 1 || r > 5 || r != (int) r) {
            throw new IllegalArgumentException("Выберите целый радиус от 1 до 5.");
        }

        String source = params.containsKey("source") ? single(params, "source") : "form";
        if (source.equals("graph")) {
            // Половина графика 680 × 500 при масштабе 40 пикселей на единицу.
            if (Math.abs(x) > 8.5 || Math.abs(y) > 6.25) {
                throw new IllegalArgumentException("Точка за пределами графика.");
            }
        } else if (source.equals("form")) {
            if (Math.abs(x) > 2 || x * 2 != Math.round(x * 2)) {
                throw new IllegalArgumentException("Выберите X от −2 до 2 с шагом 0,5.");
            }
            if (y <= -3 || y >= 3) {
                throw new IllegalArgumentException("Y должен быть строго между −3 и 3.");
            }
        } else {
            throw new IllegalArgumentException("Неизвестный источник точки.");
        }
        return new Point(x, y, (int) r);
    }

    private static String single(MultiValueMap<String, String> params, String name) {
        if (!params.containsKey(name) || params.get(name).size() != 1) {
            throw new IllegalArgumentException("Параметр " + name + " нужен ровно один раз.");
        }
        return params.getFirst(name).trim();
    }

    private static double number(MultiValueMap<String, String> params, String name) {
        String text = single(params, name).replace(',', '.');
        if (!text.matches("[+-]?(?:\\d{1,6}|\\d{0,6}\\.\\d{1,10})")) {
            throw new IllegalArgumentException("Некорректное число: " + name);
        }
        return Double.parseDouble(text);
    }
}