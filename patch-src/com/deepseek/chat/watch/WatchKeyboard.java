package com.deepseek.chat.watch;

import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.View;
import android.widget.TextView;

/** Single-line watch input ends editing before the user chooses a form action. */
public final class WatchKeyboard {
    public static boolean show(InputMethodManager manager, View view, int flags) {
        return manager.showSoftInput(view, flags);
    }
    public static int inputType(int original) {
        // Wear's Phone IME falls back to its full-screen text editor. Use the
        // numeric editor for national phone digits; the country code is separate.
        return CircleSafeArea.enabled() && original == 3 ? 2 : original;
    }
    private static boolean isAuthInput(TextView field) {
        int type = field.getInputType();
        int inputClass = type & 0xf;
        int variation = type & 0xff0;
        return (type & 0x20000) == 0 && (inputClass == 2 || inputClass == 3
                || variation == 0x80 || variation == 0xe0 || variation == 0x90);
    }
    public static void prepare(TextView field) {
        if (!CircleSafeArea.enabled()) return;
        field.setShowSoftInputOnFocus(true);
    }
    public static void configure(TextView field) {
        prepare(field);
        if (!CircleSafeArea.enabled() || !isAuthInput(field)) return;
        field.setImeOptions((field.getImeOptions() & ~EditorInfo.IME_MASK_ACTION)
                | EditorInfo.IME_ACTION_DONE);
    }
    public static boolean finish(TextView field, int action, KeyEvent event) {
        if (!CircleSafeArea.enabled() || !isAuthInput(field)) return false;
        boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
        if (action != EditorInfo.IME_ACTION_DONE && !enter) return false;
        // Let TextView's standard Done handler and the IME complete their commit.
        // Neither hide the IME nor clear focus before Wear's final text arrives.
        return true;
    }
}
