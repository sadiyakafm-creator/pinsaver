package com.pinsaver.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {

    static final int MATCH = -1, WRAP = -2;
    static final int ACCENT = 0xFF7C3AED;
    static final int ACCENT_DARK = 0xFF5B21B6;

    static final String WEB_UA =
            "Mozilla/5.0 (Linux; Android 12; Pixel 6) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";

    static boolean dark(Context c, SharedPreferences sp) {
        int t = sp.getInt("theme", 0);
        if (t == 2) return true;
        if (t == 1) return false;
        int m = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return m == Configuration.UI_MODE_NIGHT_YES;
    }

    static int bg(boolean d) { return d ? 0xFF0F0B1A : 0xFFF5F3FF; }
    static int cardColor(boolean d) { return d ? 0xFF1C1630 : 0xFFFFFFFF; }
    static int text(boolean d) { return d ? 0xFFF3F0FF : 0xFF1F1B2E; }
    static int sub(boolean d) { return d ? 0xFFB4ABD1 : 0xFF6B6485; }
    static int accentText(boolean d) { return d ? 0xFFC4B5FD : ACCENT_DARK; }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static LinearLayout.LayoutParams lp(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    static LinearLayout header(Context c) {
        LinearLayout h = new LinearLayout(c);
        h.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{ACCENT_DARK, ACCENT});
        float r = dp(c, 24);
        g.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        h.setBackground(g);
        h.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 20));
        return h;
    }

    static TextView pill(Context c, String s) {
        TextView t = text(c, s, 13, Color.WHITE, false);
        t.setBackground(round(0x33FFFFFF, 20, c));
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setClickable(true);
        return t;
    }

    static LinearLayout card(Context c, boolean d) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round(cardColor(d), 18, c));
        l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        l.setElevation(dp(c, 3));
        return l;
    }

    static void button(Context c, Button b, boolean filled, boolean d) {
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setTextSize(15);
        int fill = filled ? ACCENT : (d ? 0xFF2A2342 : 0xFFEDE9FE);
        b.setTextColor(filled ? Color.WHITE : (d ? 0xFFE9E3FF : ACCENT_DARK));
        b.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x44FFFFFF), round(fill, 14, c), null));
        b.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
    }

    static void enable(Button b, boolean on) {
        b.setEnabled(on);
        b.setAlpha(on ? 1f : 0.5f);
    }

    static void input(Context c, EditText e, boolean d) {
        e.setBackground(round(d ? 0xFF2A2342 : 0xFFF1EEFB, 12, c));
        e.setTextColor(text(d));
        e.setHintTextColor(sub(d));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
    }

    static boolean isWeb(Uri u) {
        String s = u.getScheme();
        return "http".equals(s) || "https".equals(s);
    }

    static void setupWeb(WebView w) {
        WebSettings ws = w.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setJavaScriptCanOpenWindowsAutomatically(true);
        ws.setUserAgentString(WEB_UA);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(w, true);
    }
}
