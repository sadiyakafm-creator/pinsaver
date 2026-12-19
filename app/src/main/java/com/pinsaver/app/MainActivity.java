package com.pinsaver.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.InputType;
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

    private EditText linkBox, countBox;
    private Button startBtn;
    private TextView status;
    private ProgressBar bar;
    private WebView web;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final LinkedHashSet<String> found = new LinkedHashSet<>();
    private int target = 50, idle = 0, ticks = 0;
    private boolean running = false, scrolling = false;

    private static final Pattern SIZE = Pattern.compile(
            "https://i\\.pinimg\\.com/(236x|474x|564x|736x|originals)/([^\\s\"',)]+)");

    private static final String JS =
            "(function(){var o=[];document.querySelectorAll('img').forEach(function(i){"
            + "o.push(i.currentSrc||i.src||'');"
            + "(i.srcset||'').split(',').forEach(function(s){o.push(s.trim().split(' ')[0]);});});"
            + "window.scrollBy(0,1800);return JSON.stringify(o);})()";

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
                        Matcher m = SIZE.matcher(a.getString(i));
                        if (m.find()) found.add(m.group(2));
                    }
                    idle = (found.size() == before) ? idle + 1 : 0;
                } catch (Exception ignored) {
                }
                ticks++;
                status.setText("ছবি পাওয়া গেছে: " + found.size());
                if (found.size() >= target || idle >= 10 || ticks > 150) {
                    startDownload();
                } else {
                    h.postDelayed(this, 1200);
                }
            });
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 48, 24, 24);

        linkBox = new EditText(this);
        linkBox.setHint("Pinterest Pin লিংক পেস্ট করো");
        linkBox.setSingleLine(true);

        countBox = new EditText(this);
        countBox.setHint("কয়টি ছবি? (যেমন 50)");
        countBox.setText("50");
        countBox.setInputType(InputType.TYPE_CLASS_NUMBER);

        startBtn = new Button(this);
        startBtn.setText("ছবি খুঁজে ডাউনলোড করো");

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);

        status = new TextView(this);
        status.setText("লিংক দিয়ে বাটন চাপো");
        status.setPadding(0, 12, 0, 12);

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

        root.addView(linkBox);
        root.addView(countBox);
        root.addView(startBtn);
        root.addView(bar);
        root.addView(status);
        root.addView(web, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        startBtn.setOnClickListener(v -> start());
        handleIntent(getIntent());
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

    private void start() {
        Matcher m = Pattern.compile("https?://\\S+").matcher(linkBox.getText().toString());
        if (!m.find()) {
            status.setText("সঠিক লিংক দাও");
            return;
        }
        try {
            target = Integer.parseInt(countBox.getText().toString().trim());
        } catch (Exception e) {
            target = 50;
        }
        target = Math.max(1, Math.min(target, 300));
        found.clear();
        idle = 0;
        ticks = 0;
        running = true;
        scrolling = false;
        startBtn.setEnabled(false);
        bar.setMax(target);
        bar.setProgress(0);
        status.setText("পেজ লোড হচ্ছে...");
        web.loadUrl(m.group());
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
            for (String key : list) {
                i++;
                if (saveImage(key)) ok++;
                final int d = i, o = ok, total = list.size();
                runOnUiThread(() -> {
                    bar.setProgress(d);
                    status.setText("ডাউনলোড " + d + "/" + total + " (সফল " + o + ")");
                });
            }
            final int fo = ok;
            runOnUiThread(() -> {
                status.setText("শেষ! " + fo + "টি ছবি Pictures/PinSaver ফোল্ডারে সেভ হয়েছে");
                startBtn.setEnabled(true);
            });
        }).start();
    }

    private boolean saveImage(String key) {
        String[] bases = {"originals", "736x"};
        for (String base : bases) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL("https://i.pinimg.com/" + base + "/" + key).openConnection();
                c.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                if (c.getResponseCode() != 200) continue;

                String name = key.substring(key.lastIndexOf('/') + 1);
                String ext = name.contains(".")
                        ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "jpg";
                String mime = ext.equals("png") ? "image/png"
                        : ext.equals("webp") ? "image/webp"
                        : ext.equals("gif") ? "image/gif" : "image/jpeg";

                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                cv.put(MediaStore.Images.Media.MIME_TYPE, mime);
                cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PinSaver");
                Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (u == null) return false;

                try (InputStream in = c.getInputStream();
                     OutputStream out = getContentResolver().openOutputStream(u)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                return true;
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return false;
    }
}
