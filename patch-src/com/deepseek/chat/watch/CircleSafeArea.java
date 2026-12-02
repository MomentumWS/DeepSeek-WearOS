package com.deepseek.chat.watch;

import android.app.Activity;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import java.lang.ref.WeakReference;

/** Per-region circular padding; no scaling or system density changes. */
public final class CircleSafeArea {
    private static WeakReference<Activity> owner = new WeakReference<Activity>(null);
    public static void install(Activity activity) { owner = new WeakReference<Activity>(activity); }
    private static DisplayMetrics metrics() {
        Activity activity = owner.get();
        if (activity == null || activity.isFinishing()) return null;
        DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        metrics.density = activity.getResources().getDisplayMetrics().density;
        boolean smallSquare = Math.abs(metrics.widthPixels - metrics.heightPixels)
                <= Math.min(metrics.widthPixels, metrics.heightPixels) * 0.05f
                && Math.min(metrics.widthPixels, metrics.heightPixels) / metrics.density <= 300f;
        return activity.getResources().getConfiguration().isScreenRound() || smallSquare ? metrics : null;
    }
    public static boolean enabled() { return metrics() != null; }
    public static float topPadding() { return enabled() ? 28f : 0f; }
    public static float bottomPadding() {
        DisplayMetrics m = metrics();
        if (m == null) return 0f;
        Rect frame = new Rect();
        owner.get().getWindow().getDecorView().getWindowVisibleDisplayFrame(frame);
        return frame.bottom > 0 && frame.bottom < m.heightPixels * 0.8f ? 0f : 32f;
    }
    public static float horizontalPadding(int band) {
        DisplayMetrics m = metrics();
        if (m == null) return 0f;
        float top, bottom;
        if (band == 0) {
            top = 28f * m.density;
            bottom = top + 48f * m.density;
        } else if (band == 1) {
            Rect frame = new Rect();
            owner.get().getWindow().getDecorView().getWindowVisibleDisplayFrame(frame);
            bottom = (frame.bottom > 0 ? Math.min(m.heightPixels, frame.bottom) : m.heightPixels)
                    - 60f * m.density;
            top = Math.max(68f * m.density, bottom - 80f * m.density);
        } else {
            top = 68f * m.density;
            bottom = m.heightPixels - (32f + 80f) * m.density;
        }
        return CircleGeometry.horizontalInset(m.widthPixels, m.heightPixels, m.density, top, bottom);
    }
    public static String thinkLabel(String original) {
        if (!enabled()) return original;
        return original.matches(".*[\\p{IsHan}].*") ? "思考" : "Think";
    }
}
