package vn.honor.viettype;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.RenderEffect;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.PopupWindow;
import app.buwin.glass.LiquidGlass;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 34)
public class KeyboardGlassTest {

    private Activity activity;

    private static class TrackingView extends View {
        RenderEffect lastEffect;
        int renderEffectCallCount = 0;

        TrackingView(Context context) {
            super(context);
        }

        @Override
        public void setRenderEffect(RenderEffect renderEffect) {
            super.setRenderEffect(renderEffect);
            this.lastEffect = renderEffect;
            this.renderEffectCallCount++;
        }
    }

    @Before
    public void setUp() {
        activity = Robolectric.buildActivity(Activity.class).setup().get();
        KeyboardGlass.clear();
    }

    @Test
    public void wrapAppliesRenderEffectWhenRefractionEnabled() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", true)
            .putInt("HEIGHT", 16)
            .putInt("AMOUNT", 22)
            .putInt("DISPERSION", 12)
            .commit();

        TrackingView view = new TrackingView(activity);
        view.layout(0, 0, 800, 600);

        KeyboardGlass.wrap(view);

        assertNotNull("RenderEffect must be applied when refraction is enabled", view.lastEffect);
    }

    @Test
    public void wrapSetsRenderEffectNullWhenRefractionDisabled() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", false)
            .commit();

        TrackingView view = new TrackingView(activity);
        view.layout(0, 0, 800, 600);

        KeyboardGlass.wrap(view);

        assertNull("RenderEffect must be null when refraction is disabled", view.lastEffect);
    }

    @Test
    public void refreshUpdatesRenderEffectImmediatelyOnDockedAndFloating() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", true)
            .putInt("HEIGHT", 16)
            .putInt("AMOUNT", 22)
            .putInt("DISPERSION", 12)
            .commit();

        TrackingView dockedView = new TrackingView(activity);
        dockedView.layout(0, 0, 800, 600);
        KeyboardGlass.wrap(dockedView);

        TrackingView floatingView = new TrackingView(activity);
        floatingView.layout(0, 0, 400, 300);
        PopupWindow popup = new PopupWindow(floatingView, 400, 300);
        KeyboardGlass.wrapFloating(popup);

        int dockedInitialCount = dockedView.renderEffectCallCount;
        int floatingInitialCount = floatingView.renderEffectCallCount;

        // Change parameters and refresh
        prefs.edit()
            .putInt("HEIGHT", 20)
            .putInt("AMOUNT", 30)
            .putInt("DISPERSION", 25)
            .commit();

        KeyboardGlass.refresh();

        assertTrue("Docked view must receive updated RenderEffect on refresh()",
            dockedView.renderEffectCallCount > dockedInitialCount);
        assertTrue("Floating view must receive updated RenderEffect on refresh()",
            floatingView.renderEffectCallCount > floatingInitialCount);
        assertNotNull(dockedView.lastEffect);
        assertNotNull(floatingView.lastEffect);

        // Turn off refraction and refresh: both must be cleared
        prefs.edit().putBoolean("refraction_enabled", false).commit();
        KeyboardGlass.refresh();

        assertNull("Docked RenderEffect must be null when disabled", dockedView.lastEffect);
        assertNull("Floating RenderEffect must be null when disabled", floatingView.lastEffect);
    }

    @Test
    public void unmeasuredViewAppliesRenderEffectAfterLayoutChange() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", true)
            .putInt("HEIGHT", 16)
            .putInt("AMOUNT", 22)
            .commit();

        TrackingView view = new TrackingView(activity);
        // Initially 0x0
        assertEquals(0, view.getWidth());
        assertEquals(0, view.getHeight());

        KeyboardGlass.wrap(view);
        // Should not apply effect yet since width and height are 0
        assertNull("RenderEffect should not be set while width/height are 0", view.lastEffect);

        // Simulate layout pass
        view.layout(0, 0, 1080, 800);

        assertNotNull("RenderEffect must be applied after layout assigns positive width and height", view.lastEffect);
    }

    @Test
    public void frameFallbackWorksAlongsideRenderEffect() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit().putBoolean("refraction_enabled", true).commit();

        TrackingView view = new TrackingView(activity);
        activity.setContentView(view);
        view.layout(0, 0, 800, 600);
        KeyboardGlass.wrap(view);

        Bitmap testFrame = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
        KeyboardGlass.frame(testFrame, 800, 600, 800, 600);

        // Frame should be set as background
        assertNotNull(view.getBackground());

        // Clear frame restores background
        KeyboardGlass.clear();
        assertNull(view.getBackground());
    }

    @Test
    public void zeroDispersionAppliesLensShaderWithoutChromaticAberration() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", true)
            .putInt("HEIGHT", 16)
            .putInt("AMOUNT", 22)
            .putInt("DISPERSION", 0)
            .commit();

        TrackingView view = new TrackingView(activity);
        view.layout(0, 0, 800, 600);
        KeyboardGlass.wrap(view);

        assertNotNull("RenderEffect must be applied when dispersion is 0 using LENS shader", view.lastEffect);
    }

    @Test
    public void zeroOrNegativeHeightOrAmountClearsRenderEffect() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", true)
            .putInt("HEIGHT", 0)
            .putInt("AMOUNT", 22)
            .commit();

        TrackingView view = new TrackingView(activity);
        view.layout(0, 0, 800, 600);
        KeyboardGlass.wrap(view);

        assertNull("RenderEffect must be null when height is 0", view.lastEffect);

        prefs.edit()
            .putInt("HEIGHT", 16)
            .putInt("AMOUNT", 0)
            .commit();
        KeyboardGlass.refresh();

        assertNull("RenderEffect must be null when amount is 0", view.lastEffect);
    }

    @Test
    public void negativeCornerRadiusIsClampedSafely() {
        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit()
            .putBoolean("refraction_enabled", true)
            .putInt("HEIGHT", 16)
            .putInt("AMOUNT", 22)
            .putInt("CORNER", -10)
            .commit();

        TrackingView view = new TrackingView(activity);
        view.layout(0, 0, 800, 600);
        KeyboardGlass.wrap(view);

        assertNotNull("RenderEffect must be applied safely even if CORNER is negative", view.lastEffect);
    }
}
