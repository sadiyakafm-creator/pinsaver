package com.pinsaver.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private SharedPreferences sp;
    private LinearLayout root;
    private RadioGroup themeG, qualityG, speedG;
    private EditText countBox, folderBox;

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
        qualityG = group(sp.getInt("quality", 0), "Original (সর্বোচ্চ)", "মাঝারি (736px, দ্রুত)");
        root.addView(qualityG);

        root.addView(label("সেভ ফোল্ডারের নাম (Pictures-এর ভেতরে)"));
        folderBox = new EditText(this);
        folderBox.setSingleLine(true);
        folderBox.setText(sp.getString("folder", "PinSaver"));
        root.addView(folderBox);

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

        save.setOnClickListener(v -> {
            int count;
            try {
                count = Integer.parseInt(countBox.getText().toString().trim());
            } catch (Exception e) {
                count = 50;
            }
            count = Math.max(1, Math.min(count, 300));

            String folder = folderBox.getText().toString().trim()
                    .replaceAll("[^A-Za-z0-9 _-]", "_");
            if (folder.isEmpty()) folder = "PinSaver";

            sp.edit()
                    .putInt("theme", selected(themeG))
                    .putInt("count", count)
                    .putInt("quality", selected(qualityG))
                    .putString("folder", folder)
                    .putInt("speed", selected(speedG))
                    .apply();
            Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
