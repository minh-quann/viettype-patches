package vn.honor.viettype;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import app.buwin.glass.LiquidGlass;
import app.buwin.glass.LiquidGlassControls;
import java.lang.ref.WeakReference;

/** Compact settings index that integrates Liquid Glass controls with live preview. */
public final class GlassSettingsEntry {
    private static final String TAG = "buwin.settings.home";
    private static final String OPEN = "com.xposed.wetypehook.extra.OPEN_WETYPE_EMBEDDED_SETTINGS";
    private static final int SHARE_REQUEST = 16;
    private static final int IMAGE_REQUEST = 17;

    private static WeakReference<LiquidGlass> activePreview = new WeakReference<>(null);
    private static WeakReference<android.widget.ImageView> activeBackdrop = new WeakReference<>(null);

    public static void attach(Activity activity) {
        View root = activity.findViewById(android.R.id.content);
        if (!(root instanceof FrameLayout) || root.findViewWithTag(TAG) != null) return;
        FrameLayout frame = (FrameLayout) root;
        boolean dark = AppSettingsUi.dark(activity);
        int base = dark ? 0xff10171e : 0xfff4f7fa;
        int ink = dark ? 0xffedf3f9 : 0xff172734;
        int muted = dark ? 0xffa8b8c7 : 0xff526779;
        int accent = dark ? 0xffa0d9ff : 0xff065a84;
        int card = dark ? 0xff19232c : 0xffffffff;
        int cardBorder = dark ? 0x22ffffff : 0x14000000;
        int buttonBg = dark ? 0xff253341 : 0xffe6eff7;

        ScrollView scroll = new ScrollView(activity);
        scroll.setTag(TAG);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(base);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        int margin = dp(activity, 20);
        page.setPadding(margin, dp(activity, 28), margin, margin);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            page.setPadding(margin + insets.getSystemWindowInsetLeft(),
                dp(activity, 28) + insets.getSystemWindowInsetTop(),
                margin + insets.getSystemWindowInsetRight(), margin + insets.getSystemWindowInsetBottom());
            return insets;
        });

        // Heading
        TextView heading = NativeSettings.text(activity, "BuWin Keyboard", 29, ink);
        heading.setTypeface(null, Typeface.BOLD);
        page.addView(heading);
        TextView subtitle = NativeSettings.text(activity, "Telex và tùy chỉnh bàn phím", 14, muted);
        subtitle.setPadding(0, dp(activity, 3), 0, dp(activity, 20));
        page.addView(subtitle);

        // Section: Giao diện
        TextView glassSection = NativeSettings.text(activity, "Giao diện", 14, muted);
        glassSection.setTypeface(null, Typeface.BOLD);
        glassSection.setPadding(dp(activity, 4), 0, 0, dp(activity, 6));
        page.addView(glassSection);

        // Liquid Glass expandable card
        LinearLayout glassCard = new LinearLayout(activity);
        glassCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardShape = new GradientDrawable();
        cardShape.setColor(card);
        cardShape.setCornerRadius(dp(activity, 18));
        cardShape.setStroke(dp(activity, 1), cardBorder);
        glassCard.setBackground(cardShape);
        int cardPad = dp(activity, 16);
        glassCard.setPadding(cardPad, cardPad, cardPad, cardPad);

        // Top toggle row
        LinearLayout toggleRow = new LinearLayout(activity);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.CENTER_VERTICAL);
        toggleRow.setMinimumHeight(dp(activity, 48));

        LinearLayout toggleLabels = new LinearLayout(activity);
        toggleLabels.setOrientation(LinearLayout.VERTICAL);
        TextView glassTitle = NativeSettings.text(activity, "Liquid Glass", 16, ink);
        glassTitle.setTypeface(null, Typeface.BOLD);
        toggleLabels.addView(glassTitle);
        TextView glassSub = NativeSettings.text(activity, "Khúc xạ, làm mờ và tán sắc ánh sáng", 13, muted);
        toggleLabels.addView(glassSub);
        toggleRow.addView(toggleLabels, new LinearLayout.LayoutParams(0, -2, 1f));

        SharedPreferences prefs = LiquidGlass.preferences(activity);
        boolean isRefractionOn = LiquidGlass.refractionEnabled(activity);
        Switch toggle = new Switch(activity);
        toggle.setChecked(isRefractionOn);
        if (Build.VERSION.SDK_INT >= 21) {
            ColorStateList switchTint = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accent, muted}
            );
            toggle.setThumbTintList(switchTint);
            toggle.setTrackTintList(switchTint);
        }
        toggle.setContentDescription("Liquid Glass");
        toggleRow.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
        toggleRow.setClickable(true);
        toggleRow.setFocusable(true);
        toggleRow.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
        glassCard.addView(toggleRow);

        // Expanded Area (Preview, Sliders, Actions)
        LinearLayout expandedArea = new LinearLayout(activity);
        expandedArea.setOrientation(LinearLayout.VERTICAL);
        expandedArea.setVisibility(isRefractionOn ? View.VISIBLE : View.GONE);

        // Divider
        View divider = new View(activity);
        divider.setBackgroundColor(cardBorder);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, dp(activity, 1));
        divLp.topMargin = dp(activity, 12);
        divLp.bottomMargin = dp(activity, 14);
        expandedArea.addView(divider, divLp);

        // Preview Label
        TextView previewHeading = NativeSettings.text(activity, "Xem trước hiệu ứng", 14, ink);
        previewHeading.setTypeface(null, Typeface.BOLD);
        previewHeading.setPadding(0, 0, 0, dp(activity, 8));
        expandedArea.addView(previewHeading);

        // Preview Frame
        FrameLayout previewFrame = new FrameLayout(activity);
        GradientDrawable previewBg = new GradientDrawable();
        previewBg.setCornerRadius(dp(activity, 16));
        previewBg.setColor(dark ? 0xff0d131a : 0xffe6edf5);
        previewBg.setStroke(dp(activity, 1), cardBorder);
        previewFrame.setBackground(previewBg);
        if (Build.VERSION.SDK_INT >= 21) {
            previewFrame.setClipToOutline(true);
        }

        // Full-frame backdrop background
        android.widget.ImageView backdropView = new android.widget.ImageView(activity);
        backdropView.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        Bitmap sampleBmp = sample();
        backdropView.setImageBitmap(sampleBmp);
        activeBackdrop = new WeakReference<>(backdropView);
        previewFrame.addView(backdropView, new FrameLayout.LayoutParams(-1, -1));

        // Floating interactive Liquid Glass element
        LiquidGlass preview = new LiquidGlass(activity);
        activePreview = new WeakReference<>(preview);
        preview.setBackdropAnchor(previewFrame);
        preview.backdrop(sampleBmp, sampleBmp.getWidth(), sampleBmp.getHeight(), 0, 0, true);
        FrameLayout.LayoutParams glassLp = new FrameLayout.LayoutParams(
            dp(activity, 220), dp(activity, 74), Gravity.CENTER);
        previewFrame.addView(preview, glassLp);

        // Drag gesture to move the glass element over the backdrop
        preview.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    v.setTag(new float[]{event.getRawX() - v.getTranslationX(), event.getRawY() - v.getTranslationY()});
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    float[] origin = (float[]) v.getTag();
                    if (origin != null) {
                        float dx = event.getRawX() - origin[0];
                        float dy = event.getRawY() - origin[1];
                        int maxW = (previewFrame.getWidth() - v.getWidth()) / 2;
                        int maxH = (previewFrame.getHeight() - v.getHeight()) / 2;
                        if (maxW > 0) dx = Math.max(-maxW, Math.min(maxW, dx));
                        if (maxH > 0) dy = Math.max(-maxH, Math.min(maxH, dy));
                        v.setTranslationX(dx);
                        v.setTranslationY(dy);
                        v.invalidate();
                    }
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
            }
            return false;
        });

        expandedArea.addView(previewFrame, new LinearLayout.LayoutParams(-1, dp(activity, 160)));

        TextView hint = NativeSettings.text(activity, "✦ Chạm và kéo thanh kính để xem hiệu ứng khúc xạ di chuyển", 12, muted);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(activity, 4), 0, dp(activity, 2));
        expandedArea.addView(hint);

        // Sliders Section
        TextView slidersHeading = NativeSettings.text(activity, "Tùy chỉnh khúc xạ", 14, ink);
        slidersHeading.setTypeface(null, Typeface.BOLD);
        slidersHeading.setPadding(0, dp(activity, 12), 0, dp(activity, 4));
        expandedArea.addView(slidersHeading);

        LinearLayout sliders = new LinearLayout(activity);
        sliders.setOrientation(LinearLayout.VERTICAL);
        expandedArea.addView(sliders);

        Runnable onControlChanged = () -> {
            preview.invalidate();
            KeyboardGlass.refresh();
        };

        addSliders(sliders, ink, muted, accent, onControlChanged);

        // Action Buttons
        LinearLayout actionRow1 = new LinearLayout(activity);
        actionRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionRow1Lp = new LinearLayout.LayoutParams(-1, -2);
        actionRow1Lp.topMargin = dp(activity, 14);
        actionRow1.setLayoutParams(actionRow1Lp);

        Button restoreBtn = makeButton(activity, "Khôi phục mặc định", ink, buttonBg, 0x24067eaf, () -> {
            LiquidGlassControls.restoreDefaults(activity);
            sliders.removeAllViews();
            addSliders(sliders, ink, muted, accent, onControlChanged);
            preview.setTranslationX(0);
            preview.setTranslationY(0);
            backdropView.setImageBitmap(sampleBmp);
            preview.backdrop(sampleBmp, sampleBmp.getWidth(), sampleBmp.getHeight(), 0, 0, true);
            preview.invalidate();
            KeyboardGlass.refresh();
            Toast.makeText(activity, "Đã khôi phục cài đặt mặc định", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, -2, 1f);
        rLp.rightMargin = dp(activity, 6);
        actionRow1.addView(restoreBtn, rLp);

        Button pickImgBtn = makeButton(activity, "Chọn ảnh xem thử", ink, buttonBg, 0x24067eaf, () -> pickImage(activity));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, -2, 1f);
        pLp.leftMargin = dp(activity, 6);
        actionRow1.addView(pickImgBtn, pLp);
        expandedArea.addView(actionRow1);

        // Live backdrop actions for Android 14+
        if (Build.VERSION.SDK_INT >= 34) {
            TextView liveInfo = NativeSettings.text(activity,
                "Nền trực tiếp · Chọn Một ứng dụng trong hộp thoại Android để phản chiếu lên bàn phím.",
                12, muted);
            liveInfo.setPadding(0, dp(activity, 12), 0, dp(activity, 6));
            expandedArea.addView(liveInfo);

            LinearLayout actionRow2 = new LinearLayout(activity);
            actionRow2.setOrientation(LinearLayout.HORIZONTAL);

            Button startLiveBtn = makeButton(activity, "Chọn app làm nền trực tiếp", ink, buttonBg, 0x24067eaf,
                () -> requestSharing(activity));
            startLiveBtn.setEnabled(preview.available());
            LinearLayout.LayoutParams sLiveLp = new LinearLayout.LayoutParams(0, -2, 1f);
            sLiveLp.rightMargin = dp(activity, 6);
            actionRow2.addView(startLiveBtn, sLiveLp);

            Button stopLiveBtn = makeButton(activity, "Dừng nền trực tiếp", ink, buttonBg, 0x24067eaf, () -> {
                activity.stopService(new Intent(activity, GlassCapture.class));
                Toast.makeText(activity, "Đã dừng nền trực tiếp", Toast.LENGTH_SHORT).show();
            });
            LinearLayout.LayoutParams stopLiveLp = new LinearLayout.LayoutParams(0, -2, 1f);
            stopLiveLp.leftMargin = dp(activity, 6);
            actionRow2.addView(stopLiveBtn, stopLiveLp);
            expandedArea.addView(actionRow2);
        }

        // Original WeType color settings button
        Button colorsBtn = makeButton(activity, "Tùy chỉnh màu phím gốc ›", accent, dark ? 0xff193549 : 0xffdceffc, 0x24067eaf,
            () -> activity.startActivity(new Intent(activity, activity.getClass()).putExtra(OPEN, true)));
        LinearLayout.LayoutParams colorsLp = new LinearLayout.LayoutParams(-1, -2);
        colorsLp.topMargin = dp(activity, 10);
        expandedArea.addView(colorsBtn, colorsLp);

        // Toggle change listener
        toggle.setOnCheckedChangeListener((btn, checked) -> {
            prefs.edit().putBoolean("refraction_enabled", checked).apply();
            if (checked) {
                expandedArea.setVisibility(View.VISIBLE);
                preview.invalidate();
                KeyboardGlass.refresh();
            } else {
                expandedArea.setVisibility(View.GONE);
                activity.stopService(new Intent(activity, GlassCapture.class));
                KeyboardGlass.clear();
                KeyboardGlass.refresh();
            }
        });

        glassCard.addView(expandedArea);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.bottomMargin = dp(activity, 12);
        page.addView(glassCard, cardLp);

        // Section: Bàn phím
        TextView section = NativeSettings.text(activity, "Bàn phím", 14, muted);
        section.setTypeface(null, Typeface.BOLD);
        section.setPadding(dp(activity, 4), dp(activity, 12), 0, dp(activity, 6));
        page.addView(section);
        row(page, "Bố cục và hiển thị", "Kích thước phím và hàng số", ink, muted, accent, card,
            () -> open(activity, "SetupDisplaySetting"));
        row(page, "Hiệu ứng phím", "Âm thanh và rung phản hồi", ink, muted, accent, card,
            () -> open(activity, "SetupKeystrokeEffect"));
        row(page, "Hỗ trợ nhập liệu", "Telex, viết hoa và cử chỉ", ink, muted, accent, card,
            () -> open(activity, "SetupAuxiliaryInput"));
        row(page, "Bảng tạm", "Lịch sử sao chép và ảnh chụp", ink, muted, accent, card,
            () -> open(activity, "SetupClipboard"));
        row(page, "Thanh công cụ", "Sắp xếp các nút trên bàn phím", ink, muted, accent, card,
            () -> open(activity, "SetupCustomToolbar"));
        for (int i = 0; i < frame.getChildCount(); i++) frame.getChildAt(i).setVisibility(View.GONE);
        frame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        scroll.requestApplyInsets();
    }

    private static void addSliders(LinearLayout sliders, int ink, int muted, int accent, Runnable changed) {
        LiquidGlassControls.addStyled(sliders, muted, accent, changed,
            LiquidGlass.Control.HEIGHT,
            LiquidGlass.Control.AMOUNT,
            LiquidGlass.Control.DISPERSION,
            LiquidGlass.Control.BLUR,
            LiquidGlass.Control.CORNER);
    }

    private static Button makeButton(Context context, String label, int textColor, int bgColor, int rippleColor, Runnable action) {
        Button button = new Button(context);
        button.setText(label);
        button.setTextColor(textColor);
        button.setTextSize(13);
        button.setTypeface(null, Typeface.BOLD);
        button.setAllCaps(false);
        int padH = dp(context, 12), padV = dp(context, 10);
        button.setPadding(padH, padV, padH, padV);
        button.setMinHeight(dp(context, 44));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(context, 14));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor), bg, null));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private static void requestSharing(Activity activity) {
        if (Build.VERSION.SDK_INT < 34 || !LiquidGlass.refractionEnabled(activity)) return;
        MediaProjectionManager manager = activity.getSystemService(MediaProjectionManager.class);
        if (manager != null) {
            activity.startActivityForResult(manager.createScreenCaptureIntent(
                MediaProjectionConfig.createConfigForUserChoice()), SHARE_REQUEST);
        }
    }

    private static void pickImage(Activity activity) {
        activity.startActivityForResult(
            new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), IMAGE_REQUEST);
    }

    public static void handleActivityResult(Activity activity, int request, int result, Intent data) {
        if (result != Activity.RESULT_OK || data == null) return;
        if (request == SHARE_REQUEST && Build.VERSION.SDK_INT >= 34 && LiquidGlass.refractionEnabled(activity)) {
            activity.stopService(new Intent(activity, GlassCapture.class));
            activity.startForegroundService(new Intent(activity, GlassCapture.class).putExtra("projection", data));
            Toast.makeText(activity, "Đã bật nền trực tiếp", Toast.LENGTH_SHORT).show();
        } else if (request == IMAGE_REQUEST && data.getData() != null && Build.VERSION.SDK_INT >= 28) {
            try {
                Bitmap image = ImageDecoder.decodeBitmap(ImageDecoder.createSource(activity.getContentResolver(), data.getData()),
                    (decoder, info, source) -> {
                        int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                        float scale = Math.min(1f, 960f / Math.max(w, h));
                        decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
                    });
                LiquidGlass preview = activePreview.get();
                if (preview != null) {
                    preview.backdrop(image, image.getWidth(), image.getHeight(), 0, 0, true);
                }
                android.widget.ImageView backdrop = activeBackdrop.get();
                if (backdrop != null) {
                    backdrop.setImageBitmap(image);
                }
            } catch (Exception error) {
                Toast.makeText(activity, "Không mở được ảnh", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private static Bitmap sample() {
        Bitmap image = Bitmap.createBitmap(720, 360, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        canvas.drawColor(0xff121826);

        paint.setColor(0xff00d2ff);
        canvas.drawCircle(140, 100, 200, paint);

        paint.setColor(0xff7b2cbf);
        canvas.drawCircle(580, 260, 240, paint);

        paint.setColor(0xffff7b00);
        canvas.drawCircle(440, 90, 160, paint);

        paint.setColor(0xff06d6a0);
        canvas.drawCircle(220, 310, 150, paint);

        paint.setColor(0xddffffff);
        paint.setTextSize(36);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("LIQUID GLASS", 360, 160, paint);

        paint.setTextSize(20);
        paint.setColor(0xbbffffff);
        canvas.drawText("Kyant0 AGSL Refraction · Dispersion", 360, 205, paint);

        paint.setColor(0x44ffffff);
        paint.setStrokeWidth(3);
        paint.setStyle(Paint.Style.STROKE);
        for (int x = 60; x < 720; x += 80) {
            canvas.drawLine(x, 40, x, 320, paint);
        }
        for (int y = 50; y < 360; y += 60) {
            canvas.drawLine(60, y, 660, y, paint);
        }

        return image;
    }

    private static void open(Activity activity, String module) {
        Intent intent = new Intent().setClassName(activity.getPackageName(),
            "com.tencent.wetype.plugin.hld.reactnative.activity.SimpleReactActivity")
            .putExtra("bundleName", "setup").putExtra("moduleName", module);
        activity.startActivity(intent);
    }

    private static void row(LinearLayout page, String title, String detail, int ink,
        int muted, int accent, int fill, Runnable action) {
        Activity context = (Activity) page.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(context, 16);
        row.setPadding(pad, dp(context, 12), pad, dp(context, 12));
        row.setMinimumHeight(dp(context, 68));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(fill);
        surface.setCornerRadius(dp(context, 18));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x24067eaf), surface, null));
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = NativeSettings.text(context, title, 16, ink);
        name.setTypeface(null, Typeface.BOLD);
        labels.addView(name);
        labels.addView(NativeSettings.text(context, detail, 13, muted));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = NativeSettings.text(context, "›", 24, accent);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(arrow);
        row.setContentDescription(title);
        row.setFocusable(true);
        row.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.bottomMargin = dp(context, 8);
        page.addView(row, size);
    }

    private static int dp(Context context, float value) { return NativeSettings.px(context, value); }
}
