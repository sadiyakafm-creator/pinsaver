package com.pinsaver.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private static final int PICK = 11;

    private SharedPreferences sp;
    private boolean d;
    private LinearLayout content;
    private RadioGroup themeG, qualityG, speedG;
    private EditText countBox, folderBox, minBox;
    private TextView pathText;

    private LinearLayout section(String title) {
        LinearLayout c = Ui.card(this, d);
        c.addView(Ui.text(this, title, 15, Ui.accentText(d), true),
                Ui.lp(this, Ui.WRAP, Ui.WRAP, 0, 0, 0, 6));
        content.addView(c, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12, 12, 12, 0));
        return c;
    }

    private TextView small(String t) {
        TextView tv = Ui.text(this, t, 13, Ui.sub(d), false);
        tv.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        return tv;
    }

    private RadioGroup group(int checked, String... names) {
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.VERTICAL);
        for (int i = 0; i < names.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(i + 1);
            rb.setText(names[i]);
            rb.setTextColor(Ui.text(d));
            rb.setButtonTintList(ColorStateList.valueOf(Ui.ACCENT));
            g.addView(rb);
        }
        g.check(checked + 1);
        return g;
    }

    private int selected(RadioGroup g) {
        return Math.max(0, g.getCheckedRadioButtonId() - 1);
    }

    private int readInt(EditText e, int def, int min, int max) {
        int v;
        try {
            v = Integer.parseInt(e.getText().toString().trim());
        } catch (Exception ex) {
            v = def;
        }
        return Math.max(min, Math.min(v, max));
    }

    @Override
    protected void onCreate(Bundle b) {
        sp = getSharedPreferences("pinsaver", MODE_PRIVATE);
        setTheme(MainActivity.themeFor(sp.getInt("theme", 0)));
        super.onCreate(b);
        d = Ui.dark(this, sp);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setStatusBarColor(Ui.ACCENT_DARK);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(Ui.bg(d));

        LinearLayout header = Ui.header(this);
        header.addView(Ui.text(this, "সেটিংস", 20, Color.WHITE, true));
        TextView back = Ui.pill(this, "← ফিরে যাও");
        header.addView(back, Ui.lp(this, Ui.WRAP, Ui.WRAP, 0, 12, 0, 0));
        back.setOnClickListener(v -> finish());
        outer.addView(header);

        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content);
        outer.addView(sv, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(outer);

        // থিম
        LinearLayout c = section("🎨 থিম");
        themeG = group(sp.getInt("theme", 0), "সিস্টেম অনুযায়ী", "লাইট", "ডার্ক");
        c.addView(themeG);

        // ডাউনলোড
        c = section("⬇ ডাউনলোড");
        c.addView(small("কয়টি ছবি ডাউনলোড হবে (১ থেকে ৩০০)"));
        countBox = new EditText(this);
        countBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        countBox.setText(String.valueOf(sp.getInt("count", 50)));
        Ui.input(this, countBox, d);
        c.addView(countBox);
        c.addView(small("ন্যূনতম ছবির সাইজ px (ছোট আইকন বাদ দিতে)"));
        minBox = new EditText(this);
        minBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        minBox.setText(String.valueOf(sp.getInt("minsize", 200)));
        Ui.input(this, minBox, d);
        c.addView(minBox);

        // মান
        c = section("🖼 ছবির মান");
        qualityG = group(sp.getInt("quality", 0), "সর্বোচ্চ (Original)", "মাঝারি (দ্রুত)");
        c.addView(qualityG);

        // সেভ লোকেশন
        c = section("📁 সেভ লোকেশন");
        pathText = Ui.text(this, "বর্তমান: " + MainActivity.saveLabel(sp), 14, Ui.text(d), false);
        c.addView(pathText);

        Button pick = new Button(this);
        pick.setText("নিজের ফোল্ডার বাছাই করো");
        Ui.button(this, pick, true, d);
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, PICK);
        });
        c.addView(pick, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0, 10, 0, 0));

        Button reset = new Button(this);
        reset.setText("ডিফল্ট ফোল্ডারে ফিরে যাও");
        Ui.button(this, reset, false, d);
        reset.setOnClickListener(v -> {
            sp.edit().remove("treeUri").apply();
            pathText.setText("বর্তমান: " + MainActivity.saveLabel(sp));
        });
        c.addView(reset, Ui.lp(this, Ui.MATCH, Ui.WRAP, 0, 8, 0, 0));

        c.addView(small("ডিফল্ট ফোল্ডারের নাম (Pictures-এর ভেতরে, ইংরেজিতে)"));
        folderBox = new EditText(this);
        folderBox.setSingleLine(true);
        folderBox.setText(sp.getString("folder", "SadiyaWallpapers"));
        Ui.input(this, folderBox, d);
        c.addView(folderBox);

        // গতি
        c = section("⏱ স্ক্রল গতি");
        speedG = group(sp.getInt("speed", 1), "দ্রুত", "স্বাভাবিক", "ধীর (নেট স্লো হলে)");
        c.addView(speedG);

        // সেভ বাটন
        Button save = new Button(this);
        save.setText("✓ সেভ করো");
        Ui.button(this, save, true, d);
        content.addView(save, Ui.lp(this, Ui.MATCH, Ui.WRAP, 12, 16, 12, 0));

        TextView foot = Ui.text(this, "Created by Sadiya ♥", 12, Ui.sub(d), false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 24));
        content.addView(foot);

        save.setOnClickListener(v -> {
            String folder = folderBox.getText().toString().trim()
                    .replaceAll("[^A-Za-z0-9 _-]", "_");
            if (folder.isEmpty()) folder = "SadiyaWallpapers";

            sp.edit()
                    .putInt("theme", selected(themeG))
                    .putInt("count", readInt(countBox, 50, 1, 300))
                    .putInt("quality", selected(qualityG))
                    .putString("folder", folder)
                    .putInt("minsize", readInt(minBox, 200, 0, 5000))
                    .putInt("speed", selected(speedG))
                    .apply();
            Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == PICK && res == RESULT_OK && data != null && data.getData() != null) {
            Uri u = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {
            }
            sp.edit().putString("treeUri", u.toString()).apply();
            pathText.setText("বর্তমান: " + MainActivity.saveLabel(sp));
            Toast.makeText(this, "ফোল্ডার ঠিক হয়েছে", Toast.LENGTH_SHORT).show();
        }
    }
}
