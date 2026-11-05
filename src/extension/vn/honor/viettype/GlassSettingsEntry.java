package vn.honor.viettype;

import android.app.Activity;

/** Routes the glass card from the host's settings grid to the embedded dialog. */
public final class GlassSettingsEntry {
    private static final String MODULE = "BuWinGlassSettings";
    private static final String OPEN = "com.xposed.wetypehook.extra.OPEN_WETYPE_EMBEDDED_SETTINGS";

    public static boolean open(Activity activity, Object params) {
        if (activity == null || params == null) return false;
        try {
            Object module = params.getClass().getMethod("getString", String.class).invoke(params, "moduleName");
            if (!MODULE.equals(module)) return false;
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            activity.getIntent().putExtra(OPEN, true);
            activity.recreate();
        });
        return true;
    }
}
