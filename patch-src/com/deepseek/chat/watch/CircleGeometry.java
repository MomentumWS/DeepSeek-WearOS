package com.deepseek.chat.watch;

public final class CircleGeometry {
    private CircleGeometry() {}
    public static float horizontalInset(int width, int height, float density, float top, float bottom) {
        double radius = Math.max(0, Math.min(width, height) / 2.0 - 4.0 * density);
        double dy = Math.max(Math.abs(top - height / 2.0), Math.abs(bottom - height / 2.0));
        double half = Math.sqrt(Math.max(0, radius * radius - dy * dy));
        return (float) Math.ceil(Math.max(0, width / 2.0 - half)) / density;
    }
}
