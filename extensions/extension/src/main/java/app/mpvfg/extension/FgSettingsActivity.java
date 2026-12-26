package app.mpvfg.extension;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public class FgSettingsActivity extends Activity implements SeekBar.OnSeekBarChangeListener {
    private static WeakReference<Activity> sHostRef;
    private static long sLastOpen = 0L;

    // Theme colors matching mpvFG Material 3 dark palette
    private static final int C_BG        = 0xFF0E0F14;
    private static final int C_CARD      = 0xFF181A22;
    private static final int C_CARD_STR  = 0xFF282C3A;
    private static final int C_INPUT     = 0xFF222531;
    private static final int C_INPUT_STR = 0xFF353A4D;
    private static final int C_ACCENT    = 0xFF7C6CFF;
    private static final int C_ACCENT_BG = 0xFF6C5CE7;
    private static final int C_BADGE_BG  = 0xFF23203D;
    private static final int C_BADGE_TX  = 0xFFB3A8FF;
    private static final int C_SUBTEXT   = 0xFF9A9EB2;
    private static final int C_LABEL     = 0xFFE4E6F0;
    private static final int C_BTN_SEC   = 0xFF232634;

    private static final int[] HZ_VALUES     = {60, 90, 120, 144};
    private static final int[] MULT_VALUES   = {2, 3, 4, 5};
    private static final int[] TARGET_VALUES = {0, 60, 90, 120};

    private int fOn = 1;
    private int fQuality = 0; // 0 = Eco 5-Tap L0, 1 = Ultra L1
    private int fAlgo = 2;    // 0 = anime, 1 = movie, 2 = auto
    private int fMult = 2;
    private int fTarget = 0;
    private int fHz = 120;
    private int fScale = 48;
    private int fFsr = 1;
    private int fSharp = 45;
    private int fSub = 1;     // 0 = Off, 1 = Bottom Only, 2 = Full Screen
    private int fDelay = 30;
    private int fScan = 15;
    private int fSad = 45;
    private int fSmooth = 60;
    private int fLog = 0;

    private Switch swOn, swFsr, swLog;
    private Spinner spQuality, spAlgo, spMult, spTarget, spHz, spSub;
    private SeekBar sbScale, sbSharp, sbDelay, sbScan, sbSad, sbSmooth;
    private TextView tvScale, tvSharp, tvDelay, tvScan, tvSad, tvSmooth;

    public static void setHost(Activity activity) {
        sHostRef = activity == null ? null : new WeakReference<>(activity);
    }

    public static void open(Context context) {
        long now = System.currentTimeMillis();
        if (now - sLastOpen < 500L) return;
        sLastOpen = now;
        Context ctx = context;
        if (ctx == null && sHostRef != null) {
            ctx = sHostRef.get();
        }
        if (ctx == null) return;
        Intent intent = new Intent(ctx, FgSettingsActivity.class);
        if (!(ctx instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        ctx.startActivity(intent);
    }

    public static void openAndPop(List<?> backStack) {
        try {
            if (backStack != null && backStack.size() > 1) {
                backStack.remove(backStack.size() - 1);
            }
        } catch (Throwable ignored) {}
        open(null);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LsfgAutoInit.ensureConfig(this);
        loadConfig();
        setContentView(buildUi());
        syncViewsFromState();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable box(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) {
            d.setStroke(dp(1), stroke);
        }
        return d;
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(C_BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        scroll.addView(root);

        // Header
        TextView title = new TextView(this);
        title.setText("mpvFG Frame Generation");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("MEMC-Vulkan Engine • Morphe Patch v3.3.0-beta5");
        subtitle.setTextColor(C_BADGE_TX);
        subtitle.setTextSize(12);
        subtitle.setBackground(box(C_BADGE_BG, C_ACCENT, 8));
        subtitle.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(6);
        subLp.bottomMargin = dp(14);
        root.addView(subtitle, subLp);

        // Card 1: Dual Profiles
        LinearLayout profileCard = addCard(root, "Dual Editable Profiles");
        LinearLayout profRow = new LinearLayout(this);
        profRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnFgProf = makeBtn("Frame Gen (8-bit)", C_ACCENT_BG, Color.WHITE);
        btnFgProf.setOnClickListener(v -> applyProfile(true));
        Button btn10Prof = makeBtn("True 10-bit (Cinema)", C_BTN_SEC, C_LABEL);
        btn10Prof.setOnClickListener(v -> applyProfile(false));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p1.rightMargin = dp(6);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p2.leftMargin = dp(6);
        profRow.addView(btnFgProf, p1);
        profRow.addView(btn10Prof, p2);
        profileCard.addView(profRow);

        // Card 2: Core Engine
        LinearLayout coreCard = addCard(root, "MEMC-Vulkan Engine");
        swOn = addSwitchRow(coreCard, "Enable Frame Generation");
        spQuality = addSpinnerRow(coreCard, "MEMC Quality", new String[]{
                "Eco (5-Tap L0 Edge-Snap)",
                "Ultra (Full L3->L2->L1)"
        });
        spAlgo = addSpinnerRow(coreCard, "Detection Mode (algo)", new String[]{
                "Auto (One-Shot Grain/Cadence)",
                "Anime (12fps Cadence)",
                "Movie (24fps + Artifact Mask)"
        });
        spMult = addSpinnerRow(coreCard, "Multiplier", new String[]{"2x", "3x", "4x", "5x"});
        spTarget = addSpinnerRow(coreCard, "Target FPS Cap", new String[]{"Off (Uncapped)", "60 FPS", "90 FPS", "120 FPS"});
        spHz = addSpinnerRow(coreCard, "Display Refresh Rate (Hz)", new String[]{"60 Hz", "90 Hz", "120 Hz", "144 Hz"});
        spSub = addSpinnerRow(coreCard, "Subtitle Shield", new String[]{
                "Off (0)",
                "Bottom Only / Subtitles (1)",
                "Full Screen / UI + Subs (2)"
        });

        // Card 3: Image & Scaling
        LinearLayout imgCard = addCard(root, "Scaling & Sharpness");
        tvScale = addLabel(imgCard, "Resolution Scale: 48%");
        sbScale = addSeekBar(imgCard, 65); // 35..100
        swFsr = addSwitchRow(imgCard, "FSR / Spatial Upscale");
        tvSharp = addLabel(imgCard, "Sharpness: 45%");
        sbSharp = addSeekBar(imgCard, 100);

        // Card 4: Auto-Detect & Motion Tuning
        LinearLayout tuneCard = addCard(root, "Auto-Detect & Motion Tuning");
        tvDelay = addLabel(tuneCard, "Auto Delay: 30s");
        sbDelay = addSeekBar(tuneCard, 180);
        tvScan = addLabel(tuneCard, "Auto Scan Window: 15s");
        sbScan = addSeekBar(tuneCard, 57); // 3..60
        tvSad = addLabel(tuneCard, "Scene Cut SAD Threshold: 45");
        sbSad = addSeekBar(tuneCard, 90); // 10..100
        tvSmooth = addLabel(tuneCard, "Motion Smoothing: 60%");
        sbSmooth = addSeekBar(tuneCard, 100);
        swLog = addSwitchRow(tuneCard, "Write Runtime Log (/sdcard/mpv/mpvfg_log.txt)");

        // Action Buttons
        Button btnSave = makeBtn("Save Settings (Applies in 2s)", C_ACCENT_BG, Color.WHITE);
        btnSave.setOnClickListener(v -> saveConfig(true));
        addTopMargin(root, btnSave, 12);

        Button btnEditor = makeBtn("Edit mpvfg.conf (Text Editor)", C_BTN_SEC, C_LABEL);
        btnEditor.setOnClickListener(v -> showConfEditorDialog());
        addTopMargin(root, btnEditor, 8);

        LinearLayout botRow = new LinearLayout(this);
        botRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnReset = makeBtn("Reset Defaults", C_BTN_SEC, C_SUBTEXT);
        btnReset.setOnClickListener(v -> {
            resetDefaults();
            syncViewsFromState();
        });
        Button btnClose = makeBtn("Close", C_BTN_SEC, C_SUBTEXT);
        btnClose.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = dp(6);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b2.leftMargin = dp(6);
        botRow.addView(btnReset, b1);
        botRow.addView(btnClose, b2);
        addTopMargin(root, botRow, 8);

        return scroll;
    }

    private void addTopMargin(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        parent.addView(child, lp);
    }

    private LinearLayout addCard(LinearLayout parent, String header) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(box(C_CARD, C_CARD_STR, 14));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        parent.addView(card, lp);

        TextView tv = new TextView(this);
        tv.setText(header);
        tv.setTextColor(C_ACCENT);
        tv.setTextSize(13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(8);
        card.addView(tv, hlp);
        return card;
    }

    private TextView addLabel(LinearLayout card, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(C_LABEL);
        tv.setTextSize(13);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        card.addView(tv, lp);
        return tv;
    }

    private Switch addSwitchRow(LinearLayout card, String label) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(C_LABEL);
        sw.setTextSize(14);
        sw.setPadding(0, dp(6), 0, dp(6));
        card.addView(sw);
        return sw;
    }

    private Spinner addSpinnerRow(LinearLayout card, String label, String[] items) {
        addLabel(card, label);
        Spinner sp = new Spinner(this);
        sp.setBackground(box(C_INPUT, C_INPUT_STR, 8));
        sp.setPadding(dp(8), dp(6), dp(8), dp(6));
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convertView, parent);
                v.setTextColor(Color.WHITE);
                v.setTextSize(13);
                return v;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView v = (TextView) super.getDropDownView(position, convertView, parent);
                v.setBackgroundColor(C_INPUT);
                v.setTextColor(Color.WHITE);
                v.setPadding(dp(12), dp(10), dp(12), dp(10));
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(adapter);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(4);
        card.addView(sp, lp);
        return sp;
    }

    private SeekBar addSeekBar(LinearLayout card, int max) {
        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setOnSeekBarChangeListener(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        card.addView(sb, lp);
        return sb;
    }

    private Button makeBtn(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(13);
        b.setBackground(box(bg, 0, 10));
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        b.setGravity(Gravity.CENTER);
        return b;
    }

    private void resetDefaults() {
        fOn = 1;
        fQuality = 0;
        fAlgo = 2;
        fMult = 2;
        fTarget = 0;
        fHz = LsfgAutoInit.detectRefreshRate(this);
        fScale = 48;
        fFsr = 1;
        fSharp = 45;
        fSub = 1;
        fDelay = 30;
        fScan = 15;
        fSad = 45;
        fSmooth = 60;
        fLog = 0;
    }

    private void loadConfig() {
        resetDefaults();
        File f = new File(LsfgAutoInit.CONF_PATH);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String k = line.substring(0, eq).trim();
                String v = line.substring(eq + 1).trim();
                if ("algo".equals(k)) {
                    if ("anime".equals(v)) fAlgo = 0;
                    else if ("movie".equals(v)) fAlgo = 1;
                    else fAlgo = 2;
                    continue;
                }
                int n;
                try {
                    n = Integer.parseInt(v);
                } catch (NumberFormatException ignored) {
                    continue;
                }
                switch (k) {
                    case "on": fOn = n != 0 ? 1 : 0; break;
                    case "quality": fQuality = n != 0 ? 1 : 0; break;
                    case "mult": fMult = clamp(n, 2, 5); break;
                    case "target": fTarget = Math.max(0, n); break;
                    case "hz": fHz = clamp(n, 60, 240); break;
                    case "scale": fScale = clamp(n, 35, 100); break;
                    case "fsr": fFsr = n != 0 ? 1 : 0; break;
                    case "sharp": fSharp = clamp(n, 0, 100); break;
                    case "sub_shield": fSub = clamp(n, 0, 2); break;
                    case "auto_delay": fDelay = clamp(n, 0, 180); break;
                    case "auto_scan": fScan = clamp(n, 3, 60); break;
                    case "sad_cut": fSad = clamp(n, 10, 100); break;
                    case "smooth": fSmooth = clamp(n, 0, 100); break;
                    case "log": fLog = n != 0 ? 1 : 0; break;
                }
            }
        } catch (Throwable ignored) {}
    }

    private void syncViewsFromState() {
        swOn.setChecked(fOn != 0);
        spQuality.setSelection(clamp(fQuality, 0, 1));
        spAlgo.setSelection(fAlgo == 2 ? 0 : (fAlgo == 0 ? 1 : 2));
        spMult.setSelection(indexOfClosest(MULT_VALUES, fMult));
        spTarget.setSelection(indexOfClosest(TARGET_VALUES, fTarget));
        spHz.setSelection(indexOfClosest(HZ_VALUES, fHz));
        spSub.setSelection(clamp(fSub, 0, 2));
        sbScale.setProgress(clamp(fScale - 35, 0, 65));
        swFsr.setChecked(fFsr != 0);
        sbSharp.setProgress(clamp(fSharp, 0, 100));
        sbDelay.setProgress(clamp(fDelay, 0, 180));
        sbScan.setProgress(clamp(fScan - 3, 0, 57));
        sbSad.setProgress(clamp(fSad - 10, 0, 90));
        sbSmooth.setProgress(clamp(fSmooth, 0, 100));
        swLog.setChecked(fLog != 0);
        updateLabels();
    }

    private void updateLabels() {
        tvScale.setText("Resolution Scale: " + (sbScale.getProgress() + 35) + "%");
        tvSharp.setText("Sharpness: " + sbSharp.getProgress() + "%");
        tvDelay.setText("Auto Delay: " + sbDelay.getProgress() + "s");
        tvScan.setText("Auto Scan Window: " + (sbScan.getProgress() + 3) + "s");
        tvSad.setText("Scene Cut SAD Threshold: " + (sbSad.getProgress() + 10));
        tvSmooth.setText("Motion Smoothing: " + sbSmooth.getProgress() + "%");
    }

    private void saveConfig(boolean closeAfter) {
        try {
            int algoPos = spAlgo.getSelectedItemPosition();
            String algoStr = algoPos == 1 ? "anime" : (algoPos == 2 ? "movie" : "auto");
            String content =
                    "on=" + (swOn.isChecked() ? 1 : 0) + "\n" +
                    "quality=" + spQuality.getSelectedItemPosition() + "\n" +
                    "algo=" + algoStr + "\n" +
                    "mult=" + MULT_VALUES[clamp(spMult.getSelectedItemPosition(), 0, MULT_VALUES.length - 1)] + "\n" +
                    "target=" + TARGET_VALUES[clamp(spTarget.getSelectedItemPosition(), 0, TARGET_VALUES.length - 1)] + "\n" +
                    "hz=" + HZ_VALUES[clamp(spHz.getSelectedItemPosition(), 0, HZ_VALUES.length - 1)] + "\n" +
                    "scale=" + (sbScale.getProgress() + 35) + "\n" +
                    "fsr=" + (swFsr.isChecked() ? 1 : 0) + "\n" +
                    "sharp=" + sbSharp.getProgress() + "\n" +
                    "sub_shield=" + clamp(spSub.getSelectedItemPosition(), 0, 2) + "\n" +
                    "auto_delay=" + sbDelay.getProgress() + "\n" +
                    "auto_scan=" + (sbScan.getProgress() + 3) + "\n" +
                    "sad_cut=" + (sbSad.getProgress() + 10) + "\n" +
                    "smooth=" + sbSmooth.getProgress() + "\n" +
                    "log=" + (swLog.isChecked() ? 1 : 0) + "\n";
            LsfgAutoInit.ensureProfiles();
            LsfgAutoInit.writeFile(new File(LsfgAutoInit.CONF_PATH), content);
            Toast.makeText(this, "Saved mpvfg.conf (applies in 2s)", Toast.LENGTH_SHORT).show();
            if (closeAfter) finish();
        } catch (Throwable t) {
            Toast.makeText(this, "Save failed (grant All Files Access): " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void applyProfile(boolean enableFg) {
        try {
            LsfgAutoInit.ensureProfiles();
            File mpvConf = new File(LsfgAutoInit.MPV_CONF_PATH);
            List<String> lines = new ArrayList<>();
            boolean foundFg = false;
            boolean found10 = false;
            if (mpvConf.exists()) {
                try (BufferedReader br = new BufferedReader(new FileReader(mpvConf))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (line.contains("mpvfg_profile_fg.conf")) {
                            foundFg = true;
                            lines.add((enableFg ? "" : "# ") + "include=" + LsfgAutoInit.PROFILE_FG_PATH);
                        } else if (line.contains("mpvfg_profile_10.conf")) {
                            found10 = true;
                            lines.add((enableFg ? "# " : "") + "include=" + LsfgAutoInit.PROFILE_10_PATH);
                        } else {
                            lines.add(line);
                        }
                    }
                }
            }
            if (!foundFg) {
                lines.add((enableFg ? "" : "# ") + "include=" + LsfgAutoInit.PROFILE_FG_PATH);
            }
            if (!found10) {
                lines.add((enableFg ? "# " : "") + "include=" + LsfgAutoInit.PROFILE_10_PATH);
            }
            StringBuilder sb = new StringBuilder();
            for (String l : lines) sb.append(l).append('\n');
            LsfgAutoInit.writeFile(mpvConf, sb.toString());

            swOn.setChecked(enableFg);
            saveConfig(false);
            Toast.makeText(this,
                    enableFg ? "Switched to Frame Gen (8-bit)" : "Switched to True 10-bit (Cinema)",
                    Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Profile switch failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showConfEditorDialog() {
        StringBuilder sb = new StringBuilder();
        File f = new File(LsfgAutoInit.CONF_PATH);
        if (f.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
            } catch (Throwable ignored) {}
        }
        EditText et = new EditText(this);
        et.setTypeface(Typeface.MONOSPACE);
        et.setTextSize(13);
        et.setTextColor(Color.WHITE);
        et.setBackground(box(C_INPUT, C_INPUT_STR, 8));
        et.setPadding(dp(12), dp(12), dp(12), dp(12));
        et.setText(sb.toString());
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setMinLines(10);

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Edit mpvfg.conf")
                .setView(et)
                .setPositiveButton("Save", (DialogInterface dialog, int which) -> {
                    try {
                        LsfgAutoInit.writeFile(f, et.getText().toString());
                        loadConfig();
                        syncViewsFromState();
                        Toast.makeText(this, "Saved /sdcard/mpv/mpvfg.conf", Toast.LENGTH_SHORT).show();
                    } catch (Throwable t) {
                        Toast.makeText(this, "Failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int indexOfClosest(int[] arr, int val) {
        int best = 0;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < arr.length; i++) {
            int d = Math.abs(arr[i] - val);
            if (d < bestDiff) {
                bestDiff = d;
                best = i;
            }
        }
        return best;
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        updateLabels();
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {}

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {}
}
