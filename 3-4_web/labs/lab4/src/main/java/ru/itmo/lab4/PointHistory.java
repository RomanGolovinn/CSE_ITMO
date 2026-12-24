package ru.itmo.lab4;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class PointHistory {
    private final List<Point> points = new ArrayList<>();
    private String lastClear = "Ещё не очищали";

    public synchronized void add(Point point) {
        points.add(0, point);
    }

    public synchronized List<Point> getPoints() {
        return List.copyOf(points);
    }

    public synchronized void clear() {
        points.clear();
        lastClear = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"));
    }

    public synchronized Stats getStats() {
        long hits = points.stream().filter(Point::isHit).count();
        return new Stats(points.size(), hits, points.size() - hits, lastClear);
    }

    public record Stats(int total, long hits, long misses, String lastClear) {}
}