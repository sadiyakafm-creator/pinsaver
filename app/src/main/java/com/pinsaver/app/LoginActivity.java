package com.pinsaver.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

public class LoginActivity extends Activity {

    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        SharedPreferences sp = getSharedPreferences("pinsaver", MODE_PRIVATE);
        setTheme(MainActivity.themeFor(sp.getInt("theme", 0)));
        super.onCreate(b);
        boolean d = Ui.dark(this, sp);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setStatusBarColor(Ui.ACCENT_DARK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(d));

        LinearLayout header = Ui.header(this);
        header.addView(Ui.text(this, "লগইন করো", 20, Color.WHITE, true));
        TextView hint = Ui.text(this,
                "ইমেইল দিয়ে লগইন করো। (Google/Facebook লগইন এখানে কাজ করে না)\n"
                        + "লগইন শেষ হলে নিচের ✓ সম্পন্ন চাপো।",
                12, 0xCCFFFFFF, false);
        hint.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 12));
        header.addView(hint);

        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        TextView back = Ui.pill(this, "← ফিরে যাও");
        TextView done = Ui.pill(this, "✓ সম্পন্ন");
        pills.addView(back, Ui.lp(this, Ui.WRAP, Ui.WRAP, 0, 0, 8, 0));
        pills.addView(done);
        header.addView(pills);
        root.addView(header);

        web = new WebView(this);
        Ui.setupWeb(web);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !Ui.isWeb(r.getUrl());
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                CookieManager.getInstance().flush();
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);

        back.setOnClickListener(v -> onBackPressed());
        done.setOnClickListener(v -> {
            CookieManager.getInstance().flush();
            finish();
        });

        String url = getIntent().getStringExtra("url");
        if (url == null || url.isEmpty()) url = "https://www.pinterest.com/login/";
        web.loadUrl(url);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            CookieManager.getInstance().flush();
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }
}
