package ru.itmo.lab3.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public final class PointResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final double x;
    private final double y;
    private final double r;
    private final boolean hit;
    private final LocalDateTime checkedAt;

    public PointResult(PointRequest request, boolean hit, LocalDateTime checkedAt) {
        this.x = request.getX();
        this.y = request.getY();
        this.r = request.getR();
        this.hit = hit;
        this.checkedAt = checkedAt;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getR() {
        return r;
    }

    public boolean isHit() {
        return hit;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }
}
