package vn.honor.viettype;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import java.lang.ref.WeakReference;

/**
 * Manages clean keyboard dismissal on screen off and ensures window insets
 * so chat input boxes are always pushed above the keyboard when resuming.
 */
public final class ScreenLockDismiss {
    private static volatile BroadcastReceiver screenOffReceiver;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static volatile WeakReference<InputMethodService> activeService = new WeakReference<>(null);
    private static volatile int cachedKeyboardHeight = 0;

    private ScreenLockDismiss() {}

    public static synchronized void register(InputMethodService service) {
        if (service == null) return;
        activeService = new WeakReference<>(service);
        if (screenOffReceiver != null) return;
        Context app = service.getApplicationContext();
        if (app == null) app = service;
        try {
            screenOffReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    if (intent == null) return;
                    if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                        dismissOnScreenOff();
                    }
                }
            };
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            app.registerReceiver(screenOffReceiver, filter);
        } catch (Throwable ignored) {}
    }

    private static void dismissOnScreenOff() {
        mainHandler.post(() -> {
            InputMethodService service = activeService.get();
            if (service != null) {
                try {
                    service.requestHideSelf(0);
                } catch (Throwable ignored) {}
            }
        });
    }

    /**
     * Called when the input view finishes.
     * We only clean up composing state and DO NOT call requestHideSelf() here,
     * so that Android can automatically restore the keyboard when returning to the chat app.
     */
    public static void onFinishInputView(InputMethodService service, boolean finishingInput) {
        Vietnamese.finishInput();
    }

    /**
     * Observes input view layout changes to cache the keyboard height
     * and trigger an insets update so the target app's chat frame is never trapped underneath.
     */
    public static void observeInputView(InputMethodService service, View inputView) {
        if (service != null) {
            activeService = new WeakReference<>(service);
        }
        if (inputView == null) return;
        inputView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int h = bottom - top;
            if (h > 100 && h != cachedKeyboardHeight) {
                cachedKeyboardHeight = h;
                InputMethodService s = activeService.get();
                if (s != null && s.isInputViewShown()) {
                    try {
                        s.updateInputViewShown();
                    } catch (Throwable ignored) {}
                }
            }
        });
    }

    /**
     * Computes window insets to push chat inputs above the keyboard.
     */
    public static void onComputeInsets(InputMethodService service, InputMethodService.Insets insets) {
        if (service == null || insets == null) return;
        activeService = new WeakReference<>(service);
        try {
            if (!service.isInputViewShown()) {
                return;
            }
            android.app.Dialog dialog = service.getWindow();
            View decor = dialog != null ? dialog.findViewById(android.R.id.content) : null;
            View root = decor != null ? decor.getRootView() : null;
            int screenHeight = root != null ? root.getHeight() : 0;
            if (screenHeight <= 0 && decor != null) {
                android.util.DisplayMetrics dm = decor.getResources().getDisplayMetrics();
                screenHeight = dm.heightPixels;
            }

            int keyboardTop = 0;
            if (decor != null && decor.isShown() && decor.getHeight() > 100) {
                int[] loc = new int[2];
                decor.getLocationInWindow(loc);
                keyboardTop = loc[1];
                cachedKeyboardHeight = decor.getHeight();
            } else {
                int h = cachedKeyboardHeight;
                if (h <= 100 && decor != null) {
                    h = (int) (280 * decor.getResources().getDisplayMetrics().density);
                }
                if (screenHeight > h && h > 100) {
                    keyboardTop = screenHeight - h;
                }
            }

            if (keyboardTop > 0) {
                insets.contentTopInsets = keyboardTop;
                insets.visibleTopInsets = keyboardTop;
                insets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_CONTENT;
            }
        } catch (Throwable ignored) {}
    }
}
