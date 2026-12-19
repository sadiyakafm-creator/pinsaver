package com.pinsaver.app;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.ViewOutlineProvider;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONTokener;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private SharedPreferences sp;
    private int appliedTheme;

    private EditText linkBox;
    private Button startBtn, pasteBtn;
    private TextView status, info;
    private ProgressBar bar;
    private WebView web;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final LinkedHashSet<String> found = new LinkedHashSet<>();
    private int target = 50, idle = 0, ticks = 0, delay = 1200, quality = 0, minSize = 200;
    private String folder = "SadiyaWallpapers";
    private String treeStr = "";
    private String pageUrl = "";
    private boolean running = false, scrolling = false;

    private static final Pattern SIZE = Pattern.compile(
            "https://i\\.pinimg\\.com/(236x|474x|564x|736x|originals)/([^\\s\"',)]+)");

    private static final String JS =
            "(function(){var o=[];"
            + "function abs(u){try{return new URL(u,location.href).href;}catch(e){return '';}}"
            + "function best(i){var b='',bw=-1;(i.srcset||'').split(',').forEach(function(p){"
            + "var t=p.trim().split(/\\s+/);if(!t[0])return;var w=0;"
            + "if(t[1]){w=parseFloat(t[1])||0;if(t[1].slice(-1)=='x')w=w*1000;}"
            + "if(w>bw){bw=w;b=t[0];}});return abs(b||i.currentSrc||i.src||'');}"
            + "document.querySelectorAll('img').forEach(function(i){"
            + "if(!i.complete||i.naturalWidth<1)return;var u=best(i);if(u)o.push([u,i.naturalWidth]);});"
            + "var m=document.querySelector('meta[property=\"og:image\"]');"
            + "if(m&&m.content)o.push([abs(m.content),99999]);"
            + "document.querySelectorAll('a[href]').forEach(function(a){"
            + "if(/\\.(jpe?g|png|webp|gif)([?#]|$)/i.test(a.href))o.push([a.href,99999]);});"
            + "window.scrollBy(0,1800);return JSON.stringify(o);})()";

    static int themeFor(int t) {
        if (t == 1) return android.R.style.Theme_DeviceDefault_Light;
        if (t == 2) return android.R.style.Theme_DeviceDefault;
        return android.R.style.Theme_DeviceDefault_DayNight;
    }

    static String saveLabel(SharedPreferences sp) {
        String t = sp.getString("treeUri", "");
        if (!t.isEmpty()) {
            String seg = Uri.parse(t).getLastPathSegment();
            if (seg != null) return seg.replace("primary:", "ফোন/");
        }
        return "Pictures/" + sp.getString("folder", "SadiyaWallpapers");
    }

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    private String normalize(String u) {
        Matcher m = SIZE.matcher(u);
        if (m.find()) return "https://i.pinimg.com/originals/" + m.group(2);
        return u;
    }

    private List<String> candidates(String u) {
        List<String> c = new ArrayList<>();
        String pin = "https://i.pinimg.com/originals/";
        if (u.startsWith(pin)) {
            if (quality == 0) c.add(u);
            c.add("https://i.pinimg.com/736x/" + u.substring(pin.length()));
        } else {
            if (quality == 0) {
                String stripped = u.replaceAll(
                        "-\\d{2,4}x\\d{2,4}(\\.(?:jpe?g|png|webp|gif))(\\?.*)?$", "$1");
                if (!stripped.equals(u)) c.add(stripped);
            }
            c.add(u);
        }
        return c;
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            web.evaluateJavascript(JS, v -> {
                try {
                    String s = new JSONTokener(v).nextValue().toString();
                    JSONArray a = new JSONArray(s);
                    int before = found.size();
                    for (int i = 0; i < a.length(); i++) {
                        JSONArray e = a.getJSONArray(i);
                        String u = e.getString(0);
                        int w = e.getInt(1);
                        if (!u.startsWith("http")) continue;
                        if (u.toLowerCase().contains(".svg")) continue;
                        if (w < minSize) continue;
                        found.add(normalize(u));
                    }
                    idle = (found.size() == before) ? idle + 1 : 0;
                } catch (Exception ignored) {
                }
                ticks++;
                status.setText("ছবি পাওয়া গেছে: " + found.size());
                if (found.size() >= target || idle >= 10 || ticks > 150) {
                    startDownload();
                } else {
                    h.postDelayed(this, delay);
                }
            });
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        sp = getSharedPreferences("pinsaver", MODE_PRIVATE);
        appliedTheme = sp.getInt("theme", 0);
        setTheme(themeFor(appliedTheme));
        super.onCreate(b);
        boolean d = Ui.dark(this, sp);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setStatusBarColor(Ui.ACCENT_DARK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(d));

        // হেডার
        LinearLayout header = Ui.header(this);
        header.addView(Ui.text(this, "Sadiya's Wallpaper Downloader", 20, Color.WHITE, true));
        TextView sub = Ui.text(this, "যেকোনো লিংক থেকে সেরা মানের ছবি ডাউনলোড",
                13, 0xCCFFFFFF, false);
        sub.setPadding(0, dp(2), 0, dp(12));
        header.addView(sub);

        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        TextView loginPill = Ui.pill(this, "🔐 লগইন");
        TextView setPill = Ui.pill(this, "⚙ সেটিংস");
        pills.addView(loginPill, Ui.lp(this, Ui.WRAP, Ui.WRAP, 0, 0, 8, 0));
        pills.addView(setPill);
        header.addView(pills);
        root.addView(header);

        // লিংক কার্ড
        LinearLayout c1 = Ui.card(this, d);
        linkBox = new EditText(this);
        linkBox.setHint("লিংক এখানে পেস্ট করো");
        linkBox.setSingleLine(true);
        Ui.input(this, linkBox, d);

        pasteBtn = new Button(this);
        pasteBtn.setText("পেস্ট");
        Ui.button(this, pasteBtn, false, d);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(linkBox, new LinearLayout.LayoutParams(0, Ui.WRAP, 1f));
        row.addView(pasteBtn, Ui.lp(this, Ui.WRAP, Ui.WRAP, 8, 0, 0, 0));
        c1.addView(row);

        startBtn = new Button(this);
        startBtn.setText("⬇  ছবি খুঁজে ডাউনলোড করো");
        Ui.button(this, startBtn, true, d);
        c1.addView(startBtn, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0, 10, 0, 0));

        info = Ui.text(this, "", 12, Ui.sub(d), false);
        c1.addView(info, Ui.lp(this, Ui.WRAP, Ui.WRAP, 0, 8, 0, 0));
        root.addView(c1, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12, 12, 12, 0));

        // অগ্রগতি কার্ড
        LinearLayout c2 = Ui.card(this, d);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressTintList(ColorStateList.valueOf(Ui.ACCENT));
        bar.setProgressBackgroundTintList(
                ColorStateList.valueOf(d ? 0xFF3A3155 : 0xFFE0D9F5));
        c2.addView(bar, new LinearLayout.LayoutParams(Ui.MATCH, dp(8)));
        status = Ui.text(this, "লিংক দিয়ে বাটন চাপো। লগইন লাগলে ওপরের 🔐 লগইন চাপো।",
                14, Ui.text(d), false);
        status.setPadding(0, dp(8), 0, 0);
        c2.addView(status);
        root.addView(c2, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12, 12, 12, 0));

        // ব্রাউজার প্রিভিউ
        web = new WebView(this);
        Ui.setupWeb(web);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !Ui.isWeb(r.getUrl());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                CookieManager.getInstance().flush();
                if (running && !scrolling) {
                    scrolling = true;
                    h.postDelayed(tick, 2500);
                }
            }
        });
        FrameLayout holder = new FrameLayout(this);
        holder.setBackground(Ui.round(Ui.cardColor(d), 18, this));
        holder.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        holder.setClipToOutline(true);
        holder.addView(web, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        LinearLayout.LayoutParams hp = Ui.lp(this, Ui.MATCH, 0, 12, 12, 12, 0);
        hp.weight = 1f;
        root.addView(holder, hp);

        // ফুটার
        TextView foot = Ui.text(this, "Created by Sadiya ♥", 12, Ui.sub(d), false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(8), 0, dp(10));
        root.addView(foot);
        setContentView(root);

        pasteBtn.setOnClickListener(v -> paste());
        startBtn.setOnClickListener(v -> start());
        loginPill.setOnClickListener(v -> openLogin());
        setPill.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        handleIntent(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sp.getInt("theme", 0) != appliedTheme) {
            recreate();
            return;
        }
        String[] q = {"সর্বোচ্চ", "মাঝারি"};
        int qi = Math.max(0, Math.min(sp.getInt("quality", 0), 1));
        info.setText("ছবি: " + sp.getInt("count", 50)
                + "  |  মান: " + q[qi]
                + "  |  সেভ: " + saveLabel(sp));
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        handleIntent(i);
    }

    private void handleIntent(Intent i) {
        if (i != null && Intent.ACTION_SEND.equals(i.getAction())) {
            String t = i.getStringExtra(Intent.EXTRA_TEXT);
            if (t != null) linkBox.setText(t);
        }
    }

    private void paste() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            linkBox.setText(t);
        } else {
            status.setText("ক্লিপবোর্ডে কিছু নেই");
        }
    }

    private void openLogin() {
        Matcher m = Pattern.compile("https?://\\S+").matcher(linkBox.getText().toString());
        String link = m.find() ? m.group() : "";
        String url = (link.isEmpty() || link.contains("pinterest.") || link.contains("pin.it"))
                ? "https://www.pinterest.com/login/" : link;
        Intent i = new Intent(this, LoginActivity.class);
        i.putExtra("url", url);
        startActivity(i);
    }

    private void start() {
        Matcher m = Pattern.compile("https?://\\S+").matcher(linkBox.getText().toString());
        if (!m.find()) {
            status.setText("সঠিক লিংক দাও");
            return;
        }
        String url = m.group();
        pageUrl = url;

        target = Math.max(1, Math.min(sp.getInt("count", 50), 300));
        quality = sp.getInt("quality", 0);
        minSize = Math.max(0, sp.getInt("minsize", 200));
        int[] delays = {800, 1200, 2000};
        delay = delays[Math.max(0, Math.min(sp.getInt("speed", 1), 2))];
        folder = sp.getString("folder", "SadiyaWallpapers");
        treeStr = sp.getString("treeUri", "");

        found.clear();
        idle = 0;
        ticks = 0;
        running = false;
        scrolling = false;
        Ui.enable(startBtn, false);
        bar.setMax(target);
        bar.setProgress(0);

        if (url.matches("(?i)^[^?#]+\\.(jpe?g|png|webp|gif)([?#].*)?$")) {
            found.add(normalize(url));
            status.setText("সরাসরি ছবির লিংক পাওয়া গেছে");
            startDownload();
            return;
        }

        running = true;
        status.setText("পেজ লোড হচ্ছে...");
        web.loadUrl(url);
    }

    private void startDownload() {
        running = false;
        final List<String> list = new ArrayList<>(found);
        if (list.isEmpty()) {
            status.setText("কোনো ছবি পাওয়া যায়নি। লগইন লাগলে ওপরের 🔐 লগইন চাপো, তারপর আবার চেষ্টা করো।");
            Ui.enable(startBtn, true);
            return;
        }
        if (list.size() > target) {
            list.subList(target, list.size()).clear();
        }
        bar.setMax(Math.max(1, list.size()));
        new Thread(() -> {
            int ok = 0, i = 0;
            for (String u : list) {
                i++;
                if (saveImage(u, i)) ok++;
                final int dn = i, o = ok, total = list.size();
                runOnUiThread(() -> {
                    bar.setProgress(dn);
                    status.setText("ডাউনলোড " + dn + "/" + total + " (সফল " + o + ")");
                });
            }
            final int fo = ok;
            runOnUiThread(() -> {
                status.setText("শেষ! " + fo + "টি ছবি সেভ হয়েছে: " + saveLabel(sp));
                Ui.enable(startBtn, true);
            });
        }).start();
    }

    private boolean saveImage(String u, int index) {
        for (String cand : candidates(u)) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(cand).openConnection();
                c.setRequestProperty("User-Agent", Ui.WEB_UA);
                c.setRequestProperty("Referer", pageUrl);
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                if (c.getResponseCode() != 200) continue;

                String ct = c.getContentType();
                if (ct == null || !ct.toLowerCase().startsWith("image/")) continue;
                String mime = ct.split(";")[0].trim().toLowerCase();
                if (mime.contains("svg")) continue;

                String name = makeName(cand, mime, index);
                OutputStream out = openOut(name, mime);
                if (out == null) return false;
                try (InputStream in = c.getInputStream()) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                } finally {
                    out.close();
                }
                return true;
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return false;
    }

    private String makeName(String url, String mime, int index) {
        String path = Uri.parse(url).getLastPathSegment();
        if (path == null || path.isEmpty()) path = "image_" + index;
        path = path.replaceAll("[^A-Za-z0-9._-]", "_");
        int dot = path.lastIndexOf('.');
        String base = dot > 0 ? path.substring(0, dot) : path;
        if (base.length() > 60) base = base.substring(0, 60);
        String subType = mime.substring(6);
        String ext = subType.equals("jpeg") ? "jpg" : subType.replaceAll("[^a-z0-9]", "");
        if (ext.isEmpty()) ext = "jpg";
        return base + "." + ext;
    }

    private OutputStream openOut(String name, String mime) throws Exception {
        if (!treeStr.isEmpty()) {
            Uri tree = Uri.parse(treeStr);
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(
                    tree, DocumentsContract.getTreeDocumentId(tree));
            Uri f = DocumentsContract.createDocument(getContentResolver(), parent, mime, name);
            return f == null ? null : getContentResolver().openOutputStream(f);
        }
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        cv.put(MediaStore.Images.Media.MIME_TYPE, mime);
        cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/" + folder);
        Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
        return u == null ? null : getContentResolver().openOutputStream(u);
    }
}
