package com.game.model;

import java.awt.Point;

public class DifferenceSpot {
    private int x, y, r; // Tọa độ tâm và bán kính
    private boolean found = false;

    public DifferenceSpot(int x, int y, int r) {
        this.x = x;
        this.y = y;
        this.r = r;
    }

    public boolean isFound() {
        return found;
    }

    public void setFound(boolean found) {
        this.found = found;
    }

    /**
     * Kiểm tra xem một điểm có nằm trong vùng khác biệt này không.
     * @param point Tọa độ điểm cần kiểm tra.
     * @return true nếu điểm nằm trong vùng.
     */
    public boolean contains(Point point) {
        // Sử dụng công thức khoảng cách: (x2-x1)^2 + (y2-y1)^2 <= r^2
        return Math.pow(point.x - this.x, 2) + Math.pow(point.y - this.y, 2) <= Math.pow(this.r, 2);
    }
}