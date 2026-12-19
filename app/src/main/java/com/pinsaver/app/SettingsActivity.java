package com.pinsaver.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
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
    private LinearLayout root;
    private RadioGroup themeG, qualityG, speedG;
    private EditText countBox, folderBox, minBox;
    private TextView pathText;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView label(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(16);
        tv.setPadding(0, dp(18), 0, dp(4));
        return tv;
    }

    private RadioGroup group(int checked, String... names) {
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.VERTICAL);
        for (int i = 0; i < names.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(i + 1);
            rb.setText(names[i]);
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
        setTitle("সেটিংস");

        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        root.setPadding(p, p, p, p);
        sv.addView(root);
        setContentView(sv);

        root.addView(label("থিম"));
        themeG = group(sp.getInt("theme", 0), "সিস্টেম অনুযায়ী", "লাইট", "ডার্ক");
        root.addView(themeG);

        root.addView(label("কয়টি ছবি ডাউনলোড হবে (১ থেকে ৩০০)"));
        countBox = new EditText(this);
        countBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        countBox.setText(String.valueOf(sp.getInt("count", 50)));
        root.addView(countBox);

        root.addView(label("ছবির মান"));
        qualityG = group(sp.getInt("quality", 0), "সর্বোচ্চ (Original)", "মাঝারি (দ্রুত)");
        root.addView(qualityG);

        root.addView(label("সেভ লোকেশন"));
        pathText = new TextView(this);
        pathText.setText("বর্তমান: " + MainActivity.saveLabel(sp));
        root.addView(pathText);

        Button pick = new Button(this);
        pick.setText("নিজের ফোল্ডার বাছাই করো");
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, PICK);
        });
        root.addView(pick);

        Button reset = new Button(this);
        reset.setText("ডিফল্ট ফোল্ডারে ফিরে যাও");
        reset.setOnClickListener(v -> {
            sp.edit().remove("treeUri").apply();
            pathText.setText("বর্তমান: " + MainActivity.saveLabel(sp));
        });
        root.addView(reset);

        root.addView(label("ডিফল্ট ফোল্ডারের নাম (Pictures-এর ভেতরে, ইংরেজিতে)"));
        folderBox = new EditText(this);
        folderBox.setSingleLine(true);
        folderBox.setText(sp.getString("folder", "SadiyaWallpapers"));
        root.addView(folderBox);

        root.addView(label("ন্যূনতম ছবির সাইজ px (ছোট আইকন বাদ দিতে)"));
        minBox = new EditText(this);
        minBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        minBox.setText(String.valueOf(sp.getInt("minsize", 200)));
        root.addView(minBox);

        root.addView(label("স্ক্রল গতি"));
        speedG = group(sp.getInt("speed", 1), "দ্রুত", "স্বাভাবিক", "ধীর (নেট স্লো হলে)");
        root.addView(speedG);

        Button save = new Button(this);
        save.setText("সেভ করো");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(24);
        root.addView(save, lp);

        TextView foot = new TextView(this);
        foot.setText("Created by Sadiya");
        foot.setTextSize(12);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(24), 0, dp(8));
        root.addView(foot);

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
