package vn.honor.viettype;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import app.buwin.glass.LiquidGlass;
import app.buwin.glass.LiquidGlassControls;

/** Preview and explicit Android sharing consent for the keyboard backdrop. */
public final class GlassSettings extends Activity {
    private static final int SHARE = 16, IMAGE = 17;
    private LiquidGlass preview;
    private LinearLayout controls;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Intent main = new Intent();
        main.setClassName(getPackageName(), "com.tencent.wetype.plugin.hld.reactnative.activity.ImeMainSettingActivity");
        main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(main);
        finish();
    }

    private void addSliders() {
        android.content.SharedPreferences appearance = getSharedPreferences("wetype_settings", MODE_MULTI_PROCESS);
        preview.setAppearance(appearance.getInt("corner_radius", 28), appearance.getInt("blur_radius", 60));
        LiquidGlassControls.add(controls, () -> {
            preview.invalidate();
            KeyboardGlass.refresh();
        }, LiquidGlass.Control.HEIGHT, LiquidGlass.Control.AMOUNT, LiquidGlass.Control.DISPERSION,
        LiquidGlass.Control.BLUR, LiquidGlass.Control.CORNER);
    }

    private void requestSharing() {
        if (Build.VERSION.SDK_INT < 34 || !LiquidGlass.refractionEnabled(this)) return;
        MediaProjectionManager manager = getSystemService(MediaProjectionManager.class);
        startActivityForResult(manager.createScreenCaptureIntent(
            MediaProjectionConfig.createConfigForUserChoice()), SHARE);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null) return;
        if (request == SHARE && Build.VERSION.SDK_INT >= 34 && LiquidGlass.refractionEnabled(this)) {
            stopService(new Intent(this, GlassCapture.class));
            startForegroundService(new Intent(this, GlassCapture.class).putExtra("projection", data));
            finish();
        } else if (request == IMAGE && data.getData() != null && Build.VERSION.SDK_INT >= 28) {
            try {
                Bitmap image = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), data.getData()),
                    (decoder, info, source) -> {
                        int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                        float scale = Math.min(1f, 960f / Math.max(w, h));
                        decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
                    });
                setPreview(image);
            } catch (java.io.IOException error) {
                Toast.makeText(this, "Không mở được ảnh", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void setPreview(Bitmap image) {
        preview.backdrop(image, image.getWidth(), image.getHeight(), 0, 0, true);
    }

    private static Button addButton(LinearLayout parent, String label, Runnable action) {
        Button button = new Button(parent.getContext());
        button.setText(label);
        button.setOnClickListener(v -> action.run());
        parent.addView(button);
        return button;
    }

    private static Bitmap sample() {
        Bitmap image = Bitmap.createBitmap(480, 240, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.drawColor(0xff1674c3);
        paint.setColor(0xff3cd7c0);
        canvas.drawOval(-125, 65, 275, 390, paint);
        paint.setColor(0xffade6f1);
        canvas.drawOval(-96, -162, 222, 150, paint);
        paint.setColor(0xff173a9d);
        canvas.drawOval(270, -90, 530, 190, paint);
        return image;
    }
}
