package ru.itmo.lab4;

public record Point(double x, double y, int r) {
    public boolean isHit() {
        boolean triangle = x >= 0 && y >= 0 && x + y <= r;
        boolean circle = x >= 0 && y <= 0 && x * x + y * y <= r * r;
        boolean rectangle = x >= -r / 2.0 && x <= 0 && y >= -r && y <= 0;
        return triangle || circle || rectangle;
    }
}