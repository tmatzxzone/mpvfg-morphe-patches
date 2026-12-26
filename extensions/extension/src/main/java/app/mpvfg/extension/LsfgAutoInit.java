package app.mpvfg.extension;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Environment;
import android.view.Display;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public final class LsfgAutoInit {
    public static final String MPV_DIR = "/sdcard/mpv";
    public static final String CONF_PATH = "/sdcard/mpv/mpvfg.conf";
    public static final String PROFILE_FG_PATH = "/sdcard/mpv/mpvfg_profile_fg.conf";
    public static final String PROFILE_10_PATH = "/sdcard/mpv/mpvfg_profile_10.conf";
    public static final String MPV_CONF_PATH = "/sdcard/mpv/mpv.conf";

    private static final String PROFILE_FG_CONTENT =
            "# mpvFG Profile: Frame Generation (8-bit)\n" +
            "vo=gpu-next\n" +
            "gpu-api=vulkan\n" +
            "hwdec=mediacodec-copy\n" +
            "video-sync=audio\n" +
            "interpolation=no\n" +
            "dither=fruit\n" +
            "dither-depth=8\n" +
            "temporal-dither=no\n";

    private static final String PROFILE_10_CONTENT =
            "# mpvFG Profile: True 10-bit Cinema (Passthrough)\n" +
            "vo=gpu-next\n" +
            "gpu-api=vulkan\n" +
            "hwdec=mediacodec-copy\n" +
            "fbo-format=rgba16hf\n" +
            "target-colorspace-hint=yes\n" +
            "dither=fruit\n" +
            "dither-depth=10\n" +
            "temporal-dither=yes\n";

    private LsfgAutoInit() {}

    public static boolean hasStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return true;
    }

    public static int detectRefreshRate(Context ctx) {
        int hz = 60;
        try {
            if (ctx != null) {
                Object svc = ctx.getSystemService(Context.DISPLAY_SERVICE);
                if (svc instanceof DisplayManager) {
                    Display d = ((DisplayManager) svc).getDisplay(Display.DEFAULT_DISPLAY);
                    if (d != null) {
                        float rr = d.getRefreshRate();
                        if (rr >= 132.0f) hz = 144;
                        else if (rr >= 105.0f) hz = 120;
                        else if (rr >= 75.0f) hz = 90;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return hz;
    }

    public static void ensureConfig(Context ctx) {
        try {
            if (!hasStorageAccess()) return;

            File dir = new File(MPV_DIR);
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }

            ensureProfiles();

            File conf = new File(CONF_PATH);
            if (!conf.exists()) {
                int hz = detectRefreshRate(ctx);
                String content =
                        "on=1\n" +
                        "quality=0\n" +
                        "mult=2\n" +
                        "target=0\n" +
                        "hz=" + hz + "\n" +
                        "algo=auto\n" +
                        "auto_delay=30\n" +
                        "auto_scan=15\n" +
                        "fsr=1\n" +
                        "sharp=45\n" +
                        "scale=48\n" +
                        "smooth=60\n" +
                        "sad_cut=45\n" +
                        "sub_shield=1\n" +
                        "log=0\n";
                writeFile(conf, content);
            }
        } catch (Throwable ignored) {}
    }

    public static void ensureProfiles() {
        try {
            File dir = new File(MPV_DIR);
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File fg = new File(PROFILE_FG_PATH);
            if (!fg.exists()) {
                writeFile(fg, PROFILE_FG_CONTENT);
            }
            File p10 = new File(PROFILE_10_PATH);
            if (!p10.exists()) {
                writeFile(p10, PROFILE_10_CONTENT);
            }
        } catch (Throwable ignored) {}
    }

    public static void writeFile(File file, String content) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(file, false)) {
            fos.write(content.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        }
    }
}
