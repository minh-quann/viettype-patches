package vn.honor.viettype;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.View;

/**
 * Ensures the keyboard is cleanly dismissed when the screen turns off or locks,
 * and fixes window insets so chat input boxes are never trapped beneath the keyboard.
 */
public final class ScreenLockDismiss {
    private static volatile BroadcastReceiver receiver;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ScreenLockDismiss() {}

    public static synchronized void register(Context context) {
        if (receiver != null || context == null) return;
        Context app = context.getApplicationContext();
        if (app == null) app = context;
        try {
            receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    if (intent == null) return;
                    String action = intent.getAction();
                    if (Intent.ACTION_SCREEN_OFF.equals(action)
                            || Intent.ACTION_USER_PRESENT.equals(action)) {
                        dismiss();
                    }
                }
            };
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            app.registerReceiver(receiver, filter);
        } catch (Throwable ignored) {}
    }

    public static void dismiss() {
        mainHandler.post(() -> {
            InputMethodService service = Vietnamese.getCurrentService();
            if (service != null) {
                try {
                    service.requestHideSelf(0);
                } catch (Throwable ignored) {}
            }
        });
    }

    public static boolean isScreenOffOrLocked(Context context) {
        if (context == null) return false;
        try {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null && !pm.isInteractive()) {
                return true;
            }
            KeyguardManager km = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null && km.isKeyguardLocked()) {
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static void onFinishInputView(InputMethodService service, boolean finishingInput) {
        Vietnamese.stop();
        if (service == null) return;
        if (finishingInput || isScreenOffOrLocked(service)) {
            try {
                service.requestHideSelf(0);
            } catch (Throwable ignored) {}
        }
    }

    public static void onComputeInsets(InputMethodService service, InputMethodService.Insets insets) {
        if (service == null || insets == null) return;
        try {
            if (isScreenOffOrLocked(service)) {
                service.requestHideSelf(0);
                return;
            }
            android.app.Dialog dialog = service.getWindow();
            View decor = dialog != null ? dialog.findViewById(android.R.id.content) : null;
            if (decor != null && decor.isShown() && decor.getHeight() > 0) {
                int[] loc = new int[2];
                decor.getLocationInWindow(loc);
                int keyboardTop = loc[1];
                if (keyboardTop > 0) {
                    View root = decor.getRootView();
                    int screenHeight = root != null ? root.getHeight() : 0;
                    if (insets.contentTopInsets > keyboardTop
                            || (screenHeight > 0 && insets.contentTopInsets >= screenHeight)) {
                        insets.contentTopInsets = keyboardTop;
                        insets.visibleTopInsets = keyboardTop;
                    }
                }
            }
        } catch (Throwable ignored) {}
    }
}
