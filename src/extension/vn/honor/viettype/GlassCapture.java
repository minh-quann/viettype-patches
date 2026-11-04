package vn.honor.viettype;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;

/** Local, user-approved backdrop. Frames live in memory and are never stored or sent. */
public final class GlassCapture extends Service {
    private final Handler main = new Handler(Looper.getMainLooper());
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private Bitmap frame;
    private java.nio.ByteBuffer paddedPixels;
    private boolean visible = true;
    private long lastFrame;
    private int contentWidth, contentHeight;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || "stop".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (Build.VERSION.SDK_INT < 34 || !app.buwin.glass.LiquidGlass.refractionEnabled(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (projection != null) return START_NOT_STICKY;
        try {
            NotificationManager notifications = getSystemService(NotificationManager.class);
            notifications.createNotificationChannel(new NotificationChannel("buwin_glass",
                "Nền kính trực tiếp", NotificationManager.IMPORTANCE_LOW));
            PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, GlassCapture.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
            Notification notice = new Notification.Builder(this, "buwin_glass")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Buwin đang lấy nền kính")
                .setContentText("Ảnh nền chỉ dùng để vẽ bàn phím.")
                .addAction(new Notification.Action.Builder(null, "Dừng", stop).build())
                .setOngoing(true).build();
            startForeground(8374, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            Intent token = intent.getParcelableExtra("projection", Intent.class);
            projection = getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK, token);
            projection.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { stopSelf(); }
                @Override public void onCapturedContentResize(int w, int h) {
                    try {
                        resize(w, h);
                    } catch (RuntimeException error) {
                        android.util.Log.w("BuwinGlass", "Cannot resize the backdrop", error);
                        stopSelf();
                    }
                }
                @Override public void onCapturedContentVisibilityChanged(boolean shown) {
                    visible = shown;
                    if (!shown) KeyboardGlass.frame(null, 0, 0, 0, 0);
                }
            }, main);
            android.graphics.Rect bounds = getSystemService(android.view.WindowManager.class)
                .getMaximumWindowMetrics().getBounds();
            resize(bounds.width(), bounds.height());
        } catch (RuntimeException error) {
            android.util.Log.w("BuwinGlass", "Cannot start backdrop sharing", error);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void resize(int width, int height) {
        if (width <= 0 || height <= 0 || projection == null) return;
        if (width == contentWidth && height == contentHeight) return;
        contentWidth = width;
        contentHeight = height;
        float scale = Math.min(1f, 640f / Math.max(width, height));
        int w = Math.max(1, Math.round(width * scale)), h = Math.max(1, Math.round(height * scale));
        int density = getResources().getDisplayMetrics().densityDpi;
        ImageReader next = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
        try {
            if (display == null) {
                display = projection.createVirtualDisplay("BuwinGlass", w, h, density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, next.getSurface(), null, main);
            } else {
                display.resize(w, h, density);
                display.setSurface(next.getSurface());
            }
        } catch (RuntimeException error) {
            next.close();
            throw error;
        }
        if (reader != null) reader.close();
        reader = next;
        frame = null;
        next.setOnImageAvailableListener(this::receive, main);
    }

    private void receive(ImageReader source) {
        if (source != reader) return;
        try (Image image = source.acquireLatestImage()) {
            if (image == null || !visible || !KeyboardGlass.wantsFrames()) return;
            long now = SystemClock.uptimeMillis();
            if (now - lastFrame < 66) return;
            lastFrame = now;
            Image.Plane plane = image.getPlanes()[0];
            int stride = plane.getRowStride() / 4;
            int width = image.getWidth(), height = image.getHeight();
            if (frame == null || frame.getWidth() != stride || frame.getHeight() != height) {
                frame = Bitmap.createBitmap(stride, height, Bitmap.Config.ARGB_8888);
            }
            java.nio.ByteBuffer pixels = plane.getBuffer();
            if (pixels.remaining() < frame.getByteCount()) {
                // ImageReader may omit the last row's padding.
                if (paddedPixels == null || paddedPixels.capacity() != frame.getByteCount()) {
                    paddedPixels = java.nio.ByteBuffer.allocateDirect(frame.getByteCount());
                }
                paddedPixels.clear();
                paddedPixels.put(pixels).rewind();
                pixels = paddedPixels;
            }
            frame.copyPixelsFromBuffer(pixels);
            KeyboardGlass.frame(frame, width, height, contentWidth, contentHeight);
        } catch (RuntimeException error) {
            android.util.Log.w("BuwinGlass", "Cannot read backdrop frame", error);
            stopSelf();
        }
    }

    @Override public void onDestroy() {
        KeyboardGlass.frame(null, 0, 0, 0, 0);
        if (display != null) display.release();
        if (reader != null) reader.close();
        if (projection != null) projection.stop();
        super.onDestroy();
    }
}
