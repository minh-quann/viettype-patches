import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.InputType;
import android.view.MotionEvent;
import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import vn.honor.viettype.Vietnamese;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 34)
public class BuWinLayoutTest {
    public static class Key {
        final String id; public boolean visible = true; public float width = 103; public String anchor = "enSwitch";
        Key(String id) { this.id = id; }
        public String getId() { return id; }
        public void setVisible(Boolean value) { visible = value; }
        public void setWidth(Float value) { width = value; }
        public void setToLeftOf(String value) { anchor = value; }
    }
    static class Service extends InputMethodService {
        Service(Context context) { attachBaseContext(context); }
    }
    static class NativeStrip extends RelativeLayout {
        int originalDraws, originalTouches;
        NativeStrip(Context context) { super(context); }
        @Override protected void dispatchDraw(Canvas canvas) {
            if (Vietnamese.drawSuggestions(this, canvas)) return;
            originalDraws++; super.dispatchDraw(canvas);
        }
        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            if (Vietnamese.routeSuggestionsTouch(this, event)) return true;
            originalTouches++; return super.dispatchTouchEvent(event);
        }
    }
    private void assertGeometry(int width, int height, int stripHeight) {
        Context context = RuntimeEnvironment.getApplication();
        Service service = new Service(context);
        FrameLayout outer = new FrameLayout(context);
        FrameLayout original = new FrameLayout(context);
        FrameLayout.LayoutParams rootParams = new FrameLayout.LayoutParams(width, height);
        outer.addView(original, rootParams);
        RelativeLayout strip = new RelativeLayout(context);
        original.addView(strip, new FrameLayout.LayoutParams(width, stripHeight));
        View keys = new View(context);
        FrameLayout.LayoutParams keysParams = new FrameLayout.LayoutParams(width, height - stripHeight);
        keysParams.topMargin = stripHeight;
        original.addView(keys, keysParams);
        View returned = Vietnamese.wrap(service, original);
        Vietnamese.attachSuggestionHost(service, strip);
        assertSame("IME root must never be reparented/replaced", original, returned);
        assertSame(outer, original.getParent());
        assertSame(rootParams, original.getLayoutParams());
        original.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        original.layout(0, 0, width, height);
        assertEquals(height, original.getMeasuredHeight());
        assertEquals(stripHeight, keys.getTop());
        assertEquals(height, keys.getBottom());
        assertEquals(1, strip.getChildCount());
        View row = strip.getChildAt(0);
        assertEquals(stripHeight, row.getMeasuredHeight());
        assertEquals(width, row.getMeasuredWidth());
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, row.getLayoutParams().height);
        Vietnamese.attachSuggestionHost(service, strip);
        assertEquals("Repeated input starts cannot duplicate the strip", 1, strip.getChildCount());
    }
    @Test public void portraitRootAndInsetsRemainUnchanged() { assertGeometry(1080, 720, 126); }
    @Test public void landscapeRootAndInsetsRemainUnchanged() { assertGeometry(2400, 420, 84); }
    @Test public void compactRootAndInsetsRemainUnchanged() { assertGeometry(720, 480, 96); }
    @Test public void wrapContentRootDoesNotExpandToScreenHeight() {
        Context context = RuntimeEnvironment.getApplication();
        Service service = new Service(context);
        FrameLayout root = new FrameLayout(context);
        root.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
        RelativeLayout strip = new RelativeLayout(context);
        root.addView(strip, new FrameLayout.LayoutParams(-1, 120));
        View keys = new View(context);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, 600);
        params.topMargin = 120; root.addView(keys, params);
        int width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST);
        root.measure(width, height);
        int before = root.getMeasuredHeight();
        assertEquals(720, before);
        assertSame(root, Vietnamese.wrap(service, root));
        Vietnamese.attachSuggestionHost(service, strip);
        root.measure(width, height);
        assertEquals("Suggestion strip must not stretch the keyboard toward the top of the screen", before, root.getMeasuredHeight());
    }
    @Test public void nativeEnglishLayoutCannotReenableRemovedSwitch() {
        Key switchKey = new Key("enSwitch");
        assertTrue(Vietnamese.hideLanguageSwitch(switchKey));
        assertFalse(switchKey.visible); assertEquals(0, switchKey.width, 0);
        Key space = new Key("space");
        assertTrue(Vietnamese.hideLanguageSwitch(space)); assertEquals("enter", space.anchor);
        Key letter = new Key("S3_key_a"); assertFalse(Vietnamese.hideLanguageSwitch(letter));
    }
    @Test public void nativeCandidatesNeverDrawOrReceiveTouchesUnderVietnameseSuggestions() {
        Context context = RuntimeEnvironment.getApplication();
        Service service = new Service(context);
        EditorInfo info = new EditorInfo(); info.inputType = InputType.TYPE_CLASS_TEXT;
        context.getSharedPreferences("viettype", 0).edit().putBoolean("enabled", true).commit();
        Vietnamese.start(service, info);
        NativeStrip host = new NativeStrip(context);
        TextView chinese = new TextView(context);
        chinese.setText("了 币");
        host.addView(chinese, new RelativeLayout.LayoutParams(-1, -1));
        Vietnamese.attachSuggestionHost(service, host);
        host.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY));
        host.layout(0, 0, 1080, 120);
        // Native refresh can make old candidate views visible again. They must still never draw.
        chinese.setVisibility(View.VISIBLE);
        Canvas canvas = new Canvas(Bitmap.createBitmap(1080, 120, Bitmap.Config.ARGB_8888));
        host.draw(canvas);
        assertEquals("Native candidate drawing must be bypassed, not merely covered by alpha", 0, host.originalDraws);
        LinearLayout row = (LinearLayout) host.findViewWithTag("buwin-suggestions");
        View toggle = row.getChildAt(0);
        assertTrue("Suggestion toggle must have layout bounds", toggle.getWidth() > 0 && toggle.getHeight() > 0);
        float x = row.getLeft() + (toggle.getLeft() + toggle.getRight()) / 2f;
        float y = row.getTop() + (toggle.getTop() + toggle.getBottom()) / 2f;
        long now = android.os.SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 20, MotionEvent.ACTION_UP, x, y, 0);
        try { assertTrue(host.dispatchTouchEvent(down)); assertTrue(host.dispatchTouchEvent(up)); }
        finally { down.recycle(); up.recycle(); }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("Touches must never reach native Chinese candidates", 0, host.originalTouches);
        assertEquals("EN", ((TextView) row.getChildAt(0)).getText().toString());
        // Drawing ownership remains exclusive in EN as well: no Chinese strip can reappear.
        host.draw(canvas); assertEquals(0, host.originalDraws);
        Vietnamese.stop();
        assertFalse(Vietnamese.drawSuggestions(host, canvas));
    }
}
