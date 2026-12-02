package com.deepseek.watchtests;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import android.view.View;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

/** Tests the real captcha factory's unavailable-provider branch without any SMS request. */
public final class CaptchaUnavailableTest extends Instrumentation {
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            runOnMainSync(new Runnable() {
                public void run() {
                    try {
                        ClassLoader loader = getTargetContext().getClassLoader();
                        Class<?> fallback = Class.forName("com.deepseek.chat.watch.WebFallback", true, loader);
                        boolean supported = (Boolean) fallback.getMethod("supported", android.content.Context.class)
                                .invoke(null, getTargetContext());
                        if (supported) throw new AssertionError("Test requires a system without WebView");
                        Class<?> stateType = Class.forName("a06", true, loader);
                        Class<?> callbackType = Class.forName("gl3", true, loader);
                        AtomicInteger canceled = new AtomicInteger();
                        Object cancellation = Proxy.newProxyInstance(loader, new Class<?>[]{callbackType},
                                (proxy, method, args) -> { if (method.getName().equals("t")) canceled.incrementAndGet(); return null; });
                        Object state = Proxy.newProxyInstance(loader, new Class<?>[]{stateType},
                                (proxy, method, args) -> method.getName().equals("getValue") ? cancellation : null);
                        Class<?> optionType = Class.forName("com.ishumei.sdk.captcha.SmCaptchaWebView$SmOption", true, loader);
                        Object option = optionType.getConstructor().newInstance();
                        Class<?> factoryType = Class.forName("u67", true, loader);
                        Constructor<?> constructor = factoryType.getConstructor(optionType, long.class, stateType,
                                Class.forName("rl3", true, loader), String.class, callbackType, stateType);
                        Object factory = constructor.newInstance(option, 0L, state, null, "", cancellation, state);
                        Object view = factoryType.getMethod("g", Object.class).invoke(factory, getTargetContext());
                        if (!(view instanceof View)) throw new AssertionError("No native error view returned");
                        if (canceled.get() != 1) throw new AssertionError("Cancellation callback not invoked exactly once");
                    } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
                }
            });
            result.putString("result", "PASS: captcha factory cancels safely without WebView; no SMS request or success token");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("result", "FAIL: " + error);
            finish(Activity.RESULT_CANCELED, result);
        }
    }
}
