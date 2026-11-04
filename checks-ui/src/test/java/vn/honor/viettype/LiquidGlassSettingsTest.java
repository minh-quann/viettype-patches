package vn.honor.viettype;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import app.buwin.glass.LiquidGlass;
import app.buwin.glass.LiquidGlassControls;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 34)
public class LiquidGlassSettingsTest {

    @Test
    public void settingsEntryCreatesLiquidGlassCardAndTogglesInlineExpansion() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout content = new FrameLayout(activity);
        content.setId(android.R.id.content);
        activity.setContentView(content);

        SharedPreferences prefs = LiquidGlass.preferences(activity);
        prefs.edit().putBoolean("refraction_enabled", false).commit();

        GlassSettingsEntry.attach(activity);

        View root = activity.findViewById(android.R.id.content);
        assertNotNull(root);
        ScrollView scroll = root.findViewWithTag("buwin.settings.home");
        assertNotNull(scroll);
        LinearLayout page = (LinearLayout) scroll.getChildAt(0);
        assertNotNull(page);

        // Find the Liquid Glass card
        LinearLayout card = null;
        Switch toggle = null;
        for (int i = 0; i < page.getChildCount(); i++) {
            View child = page.getChildAt(i);
            if (child instanceof LinearLayout) {
                LinearLayout layout = (LinearLayout) child;
                for (int j = 0; j < layout.getChildCount(); j++) {
                    View sub = layout.getChildAt(j);
                    if (sub instanceof LinearLayout) {
                        LinearLayout row = (LinearLayout) sub;
                        for (int k = 0; k < row.getChildCount(); k++) {
                            View item = row.getChildAt(k);
                            if (item instanceof Switch) {
                                toggle = (Switch) item;
                                card = layout;
                                break;
                            }
                        }
                    }
                }
            }
            if (toggle != null) break;
        }

        assertNotNull("Liquid Glass toggle switch must exist in the card", toggle);
        assertNotNull("Liquid Glass card must exist", card);
        assertFalse(toggle.isChecked());

        // Expanded area should be collapsed when toggle is off
        LinearLayout expandedArea = (LinearLayout) card.getChildAt(1);
        assertEquals(View.GONE, expandedArea.getVisibility());

        // Toggle on: should expand inline
        toggle.setChecked(true);
        assertTrue(LiquidGlass.refractionEnabled(activity));
        assertEquals(View.VISIBLE, expandedArea.getVisibility());

        // Toggle off: should collapse inline
        toggle.setChecked(false);
        assertFalse(LiquidGlass.refractionEnabled(activity));
        assertEquals(View.GONE, expandedArea.getVisibility());
    }

    @Test
    public void slidersUpdateLiquidGlassPreferencesAndSyncWithWeType() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        LinearLayout container = new LinearLayout(activity);

        SharedPreferences settings = LiquidGlass.preferences(activity);
        SharedPreferences wetype = activity.getSharedPreferences("wetype_settings", Context.MODE_MULTI_PROCESS);

        final boolean[] changed = {false};
        LiquidGlassControls.addStyled(container, 0xff000000, 0xff0000ff, () -> changed[0] = true,
            LiquidGlass.Control.HEIGHT,
            LiquidGlass.Control.AMOUNT,
            LiquidGlass.Control.DISPERSION,
            LiquidGlass.Control.BLUR,
            LiquidGlass.Control.CORNER);

        // Verify sliders were added
        // Each control adds a TextView label and a SeekBar slider (5 controls * 2 = 10 views)
        assertEquals(10, container.getChildCount());

        // Simulate user dragging CORNER slider
        android.widget.SeekBar cornerBar = (android.widget.SeekBar) container.getChildAt(9);
        org.robolectric.Shadows.shadowOf(cornerBar).getOnSeekBarChangeListener()
            .onProgressChanged(cornerBar, 35, true);
        assertEquals(35, settings.getInt("CORNER", 0));
        assertEquals(35, wetype.getInt("corner_radius", 0));
        assertTrue(changed[0]);

        // Simulate user dragging BLUR slider
        changed[0] = false;
        android.widget.SeekBar blurBar = (android.widget.SeekBar) container.getChildAt(7);
        org.robolectric.Shadows.shadowOf(blurBar).getOnSeekBarChangeListener()
            .onProgressChanged(blurBar, 18, true);
        assertEquals(18, settings.getInt("BLUR", 0));
        assertEquals(72, wetype.getInt("blur_radius", 0));
        assertTrue(changed[0]);

        // Test restoreDefaults
        LiquidGlassControls.restoreDefaults(activity);
        assertEquals(28, wetype.getInt("corner_radius", 0));
        assertEquals(60, wetype.getInt("blur_radius", 0));
        assertFalse(settings.contains("CORNER"));
        assertFalse(settings.contains("BLUR"));
    }

    @Test
    public void livePreviewReceivesImageBackdrop() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        LiquidGlass preview = new LiquidGlass(activity);
        Bitmap testBmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888);
        preview.backdrop(testBmp, 100, 100, 100, 100, true);
        assertNotNull(preview);
    }

    @Test
    public void handleActivityResultGracefullyHandlesEmptyOrNullData() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        // Should not crash on null data or canceled result
        GlassSettingsEntry.handleActivityResult(activity, 16, Activity.RESULT_CANCELED, null);
        GlassSettingsEntry.handleActivityResult(activity, 17, Activity.RESULT_OK, new Intent());
    }

    @Test
    public void buwinGlassEntryExpandsInlineInsideDialogWithoutPopup() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        android.app.Dialog dialog = new android.app.Dialog(activity);
        FrameLayout content = new FrameLayout(activity);
        content.setId(android.R.id.content);
        View placeholder = new View(activity);
        content.addView(placeholder);
        dialog.setContentView(content);

        SharedPreferences settings = activity.getSharedPreferences("buwin_liquid_glass", Context.MODE_MULTI_PROCESS);
        settings.edit().putBoolean("refraction_enabled", false).commit();

        miuiime.BuwinGlassEntry.attach(dialog);

        View root = dialog.findViewById(android.R.id.content);
        assertNotNull(root);
        View section = root.findViewWithTag("buwin.kyant.dialog");
        assertNotNull("Section must be attached to dialog", section);
        assertTrue(section instanceof LinearLayout);
        LinearLayout sectionLayout = (LinearLayout) section;

        View toggle = null;
        LinearLayout expanded = null;
        for (int i = 0; i < sectionLayout.getChildCount(); i++) {
            View v = sectionLayout.getChildAt(i);
            if (v instanceof Switch || (v != null && v.getClass().getName().contains("MMSwitchBtn"))) {
                toggle = v;
            } else if (v instanceof LinearLayout) {
                LinearLayout row = (LinearLayout) v;
                for (int j = 0; j < row.getChildCount(); j++) {
                    View item = row.getChildAt(j);
                    if (item instanceof Switch || (item != null && item.getClass().getName().contains("MMSwitchBtn"))) {
                        toggle = item;
                        break;
                    }
                }
                if (row.getTag() != null && row.getTag().equals("buwin.kyant.expanded")) {
                    expanded = row;
                }
            }
        }
        if (expanded == null) {
            expanded = (LinearLayout) sectionLayout.findViewWithTag("buwin.kyant.expanded");
        }
        assertNotNull("Switch or native toggle must exist in dialog section", toggle);
        assertNotNull("Inline expanded area must exist in dialog section", expanded);
        assertEquals(View.GONE, expanded.getVisibility());

        // Toggle on: should expand inline inside the dialog
        if (toggle instanceof Switch) {
            ((Switch) toggle).setChecked(true);
        } else {
            toggle.performClick();
        }
        assertEquals(View.VISIBLE, expanded.getVisibility());
        assertTrue(settings.getBoolean("refraction_enabled", false));

        // Toggle off: collapses
        if (toggle instanceof Switch) {
            ((Switch) toggle).setChecked(false);
        } else {
            toggle.performClick();
        }
        assertEquals(View.GONE, expanded.getVisibility());
        assertFalse(settings.getBoolean("refraction_enabled", false));
    }

    @Test
    public void buwinGlassEntryUsesNativeMMSwitchBtnAndHandlesSliders() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        android.app.Dialog dialog = new android.app.Dialog(activity);
        FrameLayout content = new FrameLayout(activity);
        content.setId(android.R.id.content);
        content.addView(new View(activity));
        dialog.setContentView(content);

        miuiime.BuwinGlassEntry.attach(dialog);

        View root = dialog.findViewById(android.R.id.content);
        View toggle = root.findViewWithTag("buwin.kyant.toggle");
        assertNotNull("Native toggle should exist", toggle);
        assertEquals("com.tencent.mm.ui.widget.MMSwitchBtn", toggle.getClass().getName());

        LinearLayout expanded = root.findViewWithTag("buwin.kyant.expanded");
        assertNotNull("Expanded section should exist", expanded);

        // Find sliders layout inside expanded section (3 controls: HEIGHT, AMOUNT, DISPERSION)
        LinearLayout sliders = null;
        for (int i = 0; i < expanded.getChildCount(); i++) {
            View child = expanded.getChildAt(i);
            if (child instanceof LinearLayout && ((LinearLayout) child).getChildCount() == 6) {
                sliders = (LinearLayout) child;
                break;
            }
        }
        assertNotNull("Sliders layout should exist", sliders);
        assertEquals(6, sliders.getChildCount());
    }
}
