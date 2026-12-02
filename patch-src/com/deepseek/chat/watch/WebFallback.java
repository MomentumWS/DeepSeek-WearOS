package com.deepseek.chat.watch;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.webkit.WebView;

/** Honest fallback for systems without a WebView provider; no authentication bypass. */
public final class WebFallback extends ScrollView {
    public static void captchaUnsupported(Context context) {
        Toast.makeText(context, "当前系统缺少网页验证组件，无法完成安全验证。验证码尚未发送。", Toast.LENGTH_LONG).show();
    }
    private String url;
    private final Button open;
    public static boolean supported(Context context) {
        if (!context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_WEBVIEW)) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            try { return WebView.getCurrentWebViewPackage() != null; }
            catch (RuntimeException unavailable) { return false; }
        }
        return true;
    }
    public WebFallback(Context context) {
        super(context);
        setFillViewport(true);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        float density = context.getResources().getDisplayMetrics().density;
        int horizontal = Math.round(40f * density);
        int vertical = Math.round(12f * density);
        content.setPadding(horizontal, vertical, horizontal, vertical);
        TextView message = new TextView(context);
        message.setText("当前系统不支持应用内网页。\n可尝试在浏览器中打开。\n\n此页面尚未加载。");
        message.setTextSize(12);
        message.setGravity(Gravity.CENTER);
        content.addView(message);
        open = new Button(context);
        open.setText("浏览器打开");
        open.setTextSize(11);
        open.setMinHeight(Math.round(40f * density));
        open.setEnabled(false);
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                if (url == null) return;
                try { getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        .addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (android.content.ActivityNotFoundException unavailable) {
                    Toast.makeText(getContext(), "未安装可打开网页的浏览器", Toast.LENGTH_LONG).show();
                }
                catch (SecurityException unavailable) {
                    Toast.makeText(getContext(), "当前系统不允许打开此网页", Toast.LENGTH_LONG).show();
                }
            }
        });
        content.addView(open);
        addView(content, new ScrollView.LayoutParams(-1, -1));
    }
    // Existing app URL loader uses reflection, so retain this public method name.
    public void loadUrl(String value) {
        Uri parsed = Uri.parse(value);
        String scheme = parsed.getScheme();
        if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
            url = value;
            open.setEnabled(true);
        }
    }
}
