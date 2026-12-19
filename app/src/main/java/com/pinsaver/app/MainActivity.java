package com.pinsaver.app;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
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

    private static final String UA =
            "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36";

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
        return (int) (v * getResources().getDisplayMetrics().density);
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
        setTitle("Sadiya's Wallpaper Downloader");

        int p = dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(p, p, p, p);

        TextView head = new TextView(this);
        head.setText("Sadiya's Wallpaper Downloader");
        head.setTextSize(20);

        TextView sub = new TextView(this);
        sub.setText("Pinterest বা যেকোনো ওয়েবসাইটের লিংক দাও");
        sub.setTextSize(13);
        sub.setPadding(0, 0, 0, dp(8));

        linkBox = new EditText(this);
        linkBox.setHint("লিংক এখানে");
        linkBox.setSingleLine(true);

        pasteBtn = new Button(this);
        pasteBtn.setText("পেস্ট");

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(linkBox, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(pasteBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        startBtn = new Button(this);
        startBtn.setText("ছবি খুঁজে ডাউনলোড করো");

        info = new TextView(this);
        info.setTextSize(12);
        info.setPadding(0, dp(4), 0, dp(4));

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);

        status = new TextView(this);
        status.setText("লিংক দিয়ে বাটন চাপো");
        status.setTextSize(15);
        status.setPadding(0, dp(8), 0, dp(8));

        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                if (running && !scrolling) {
                    scrolling = true;
                    h.postDelayed(tick, 2500);
                }
            }
        });

        TextView foot = new TextView(this);
        foot.setText("Created by Sadiya");
        foot.setTextSize(12);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(8), 0, 0);

        root.addView(head);
        root.addView(sub);
        root.addView(row);
        root.addView(startBtn);
        root.addView(info);
        root.addView(bar);
        root.addView(status);
        root.addView(web, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(foot);
        setContentView(root);

        pasteBtn.setOnClickListener(v -> paste());
        startBtn.setOnClickListener(v -> start());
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
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem m = menu.add(0, 1, 0, "⚙ সেটিংস");
        m.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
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
        startBtn.setEnabled(false);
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
        if (list.size() > target) {
            list.subList(target, list.size()).clear();
        }
        bar.setMax(Math.max(1, list.size()));
        new Thread(() -> {
            int ok = 0, i = 0;
            for (String u : list) {
                i++;
                if (saveImage(u, i)) ok++;
                final int d = i, o = ok, total = list.size();
                runOnUiThread(() -> {
                    bar.setProgress(d);
                    status.setText("ডাউনলোড " + d + "/" + total + " (সফল " + o + ")");
                });
            }
            final int fo = ok;
            runOnUiThread(() -> {
                status.setText("শেষ! " + fo + "টি ছবি সেভ হয়েছে: " + saveLabel(sp));
                startBtn.setEnabled(true);
            });
        }).start();
    }

    private boolean saveImage(String u, int index) {
        for (String cand : candidates(u)) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(cand).openConnection();
                c.setRequestProperty("User-Agent", UA);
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
        String sub = mime.substring(6);
        String ext = sub.equals("jpeg") ? "jpg" : sub.replaceAll("[^a-z0-9]", "");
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
