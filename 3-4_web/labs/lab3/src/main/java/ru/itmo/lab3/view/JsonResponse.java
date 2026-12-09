package ru.itmo.lab3.view;

import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.lab3.model.PointResult;

import java.io.IOException;
import java.util.List;

public final class JsonResponse {
    private JsonResponse() {
    }

    public static void write(HttpServletResponse response, String error,
                             List<PointResult> results, List<PointResult> history,
                             Double selectedRadius) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        StringBuilder json = new StringBuilder(512);
        json.append('{');
        json.append("\"error\":");
        if (error == null) {
            json.append("null");
        } else {
            string(json, error);
        }
        json.append(",\"results\":");
        points(json, results);
        json.append(",\"history\":");
        points(json, history);
        json.append(",\"selectedRadius\":");
        json.append(selectedRadius == null ? "null" : Html.number(selectedRadius));
        json.append('}');
        response.getWriter().write(json.toString());
    }

    private static void points(StringBuilder json, List<PointResult> points) {
        json.append('[');
        for (int index = 0; index < points.size(); index++) {
            if (index > 0) json.append(',');
            PointResult point = points.get(index);
            json.append('{')
                    .append("\"x\":").append(Html.number(point.getX()))
                    .append(",\"y\":").append(Html.number(point.getY()))
                    .append(",\"r\":").append(Html.number(point.getR()))
                    .append(",\"hit\":").append(point.isHit())
                    .append(",\"checkedAt\":");
            string(json, Html.date(point.getCheckedAt()));
            json.append('}');
        }
        json.append(']');
    }

    private static void string(StringBuilder json, String value) {
        json.append('"');
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (character < 0x20) {
                        json.append(String.format("\\u%04x", (int) character));
                    } else {
                        json.append(character);
                    }
                }
            }
        }
        json.append('"');
    }
}