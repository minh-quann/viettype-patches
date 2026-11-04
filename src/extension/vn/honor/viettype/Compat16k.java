package vn.honor.viettype;

public final class Compat16k {
    private static volatile boolean loaded = false;

    public static synchronized void init() {
        if (loaded) return;
        try {
            System.loadLibrary("compat16k");
            loaded = true;
            android.util.Log.i("VietType", "compat16k loaded successfully");
        } catch (Throwable t) {
            android.util.Log.w("VietType", "compat16k failed to load", t);
        }
    }
}
