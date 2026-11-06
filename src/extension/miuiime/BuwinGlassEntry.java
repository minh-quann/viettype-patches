package miuiime;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Build;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import app.buwin.glass.KyantLensShaders;
import app.buwin.glass.LiquidGlass;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;

/** Renders the Liquid Glass settings inside WeType's Compose appearance card. */
public final class BuwinGlassEntry {
    private static final LiquidGlass.Control[] CONTROLS = {
        LiquidGlass.Control.HEIGHT, LiquidGlass.Control.AMOUNT, LiquidGlass.Control.DISPERSION
    };
    private static HostUi ui;

    private static Preview preview;

    /** Draw the glass material over WeType's compositor backdrop and below all keys. */
    public static void bindMaterial(View backdrop) {
        if (Build.VERSION.SDK_INT >= 33) vn.honor.viettype.GlassGpuBackdrop.bind(backdrop, () -> surface(backdrop));
    }

    private static android.view.SurfaceControl surface(View backdrop) {
        try {
            Class<?> reflection=Class.forName("miuiime.qh1",false,BuwinGlassEntry.class.getClassLoader());
            Method call=reflection.getMethod("g",Object.class,String.class,Object[].class);
            Object root=call.invoke(null,backdrop,"getViewRootImpl",new Object[0]);
            return (android.view.SurfaceControl)call.invoke(null,root,"getSurfaceControl",new Object[0]);
        } catch(ReflectiveOperationException e){throw new IllegalStateException("Get IME surface",e);}
    }

    /** Extend the host's own color editor and resource remapping, including light/dark variants. */
    public static java.util.List<?> keyColors(java.util.List<?> original) {
        try {
            java.util.ArrayList<Object> colors=new java.util.ArrayList<Object>(original);
            Constructor<?> group=Class.forName("miuiime.ce1",false,BuwinGlassEntry.class.getClassLoader())
                .getConstructor(String.class,String.class,int.class,java.util.Set.class,int.class);
            colors.add(group.newInstance("key_bg_light","Màu phím · Sáng",0xffffffff,
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList(
                    "ime_skin_key_white_color","ime_skin_color_btn_white_bg","ime_key_white_color","ime_color_btn_white_bg","ime_skin_color_12"
                )),48));
            colors.add(group.newInstance("key_bg_dark","Màu phím · Tối",0xff333333,
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList(
                    "ime_skin_dark_key_white_color","ime_skin_dark_color_btn_white_bg","ime_skin_dark_color_12","ime_key_grey_color","ime_color_btn_grey_bg"
                )),48));
            colors.add(group.newInstance("function_light","Màu phím chức năng · Sáng",0xffb7bcc4,
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList("ime_skin_key_grey_color","ime_skin_color_btn_grey_bg","ime_skin_color_13")),48));
            colors.add(group.newInstance("function_dark","Màu phím chức năng · Tối",0xff414141,
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList("ime_skin_dark_key_grey_color","ime_skin_dark_color_btn_grey_bg","ime_skin_dark_color_13")),48));
            colors.add(group.newInstance("key_text_light","Màu chữ trên phím · Sáng",0xe6000000,
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList("ime_skin_key_text_color","ime_skin_key_white_text_color","ime_skin_key_grey_text_color","ime_skin_color_btn_white_text")),48));
            colors.add(group.newInstance("key_text_dark","Màu chữ trên phím · Tối",0xe6ffffff,
                new java.util.LinkedHashSet<String>(java.util.Arrays.asList("ime_skin_dark_key_text_color","ime_skin_dark_key_white_text_color","ime_skin_dark_key_grey_text_color","ime_skin_dark_color_btn_white_text")),48));
            return colors;
        }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot extend keyboard colors",e);}
    }

    private static String sCurrentTitle;
    private static int sCurrentColor;
    private static Object sCurrentCallback;
    private static Object sCurrentComposer;

    /** Captures current color item metadata at the start of nd0.d composable. */
    public static void prepareColorItem(String title, String summary, int currentColor, Object onColorChange, Object composer) {
        sCurrentTitle = title;
        sCurrentColor = currentColor;
        sCurrentCallback = onColorChange;
        sCurrentComposer = composer;
    }

    /** Wraps the preview circle's modifier with a click listener opening the circular color wheel. */
    public static Object wrapColorModifier(Object modifier) {
        try {
            final String title = sCurrentTitle;
            final int currentColor = sCurrentColor;
            final Object callback = sCurrentCallback;
            final Object composer = sCurrentComposer;
            if (composer == null || callback == null) return modifier;

            ClassLoader cl = BuwinGlassEntry.class.getClassLoader();
            Object contextKey = Class.forName("miuiime.l3", false, cl).getField("b").get(null);
            Class<?> composerClass = composer.getClass();
            Context context = (Context) composerClass
                .getMethod("j", Class.forName("miuiime.or0", false, cl))
                .invoke(composer, contextKey);
            final Activity activity = activity(context);
            if (activity == null) return modifier;

            Class<?> nwClass = Class.forName("miuiime.nw", false, cl);
            Class<?> ue0Class = Class.forName("miuiime.ue0", false, cl);
            Class<?> he1Class = Class.forName("miuiime.he1", false, cl);
            final Method changeMethod = callback.getClass().getMethod("k", Object.class);

            Object onClick = Proxy.newProxyInstance(nwClass.getClassLoader(), new Class<?>[]{nwClass}, (proxy, method, args) -> {
                if ("a".equals(method.getName())) {
                    activity.runOnUiThread(() -> {
                        ColorWheelDialog.show(activity, title, currentColor, newColor -> {
                            try {
                                changeMethod.invoke(callback, Integer.valueOf(newColor));
                            } catch (Exception e) {
                                android.util.Log.e("BuwinColorPicker", "Failed to update selected color", e);
                            }
                        });
                    });
                    return Class.forName("miuiime.cc1", false, cl).getField("a").get(null);
                }
                return null;
            });

            Method kMethod = he1Class.getMethod("k", ue0Class, nwClass);
            return kMethod.invoke(null, modifier, onClick);
        } catch (Throwable t) {
            android.util.Log.w("BuwinColorPicker", "Failed to wrap color modifier", t);
            return modifier;
        }
    }

    public static void openPreview(Activity activity) {
        if (Build.VERSION.SDK_INT < 33 || preview != null) return;
        try {
            preview = new Preview(activity.getApplicationContext());
        } catch (ReflectiveOperationException | IllegalArgumentException error) {
            android.util.Log.w("BuwinGlass", "Cannot initialize the glass preview", error);
        }
    }

    public static void previewBackdrop(Object layer) {
        if (preview == null) return;
        try {
            preview.apply(layer);
        } catch (ReflectiveOperationException | IllegalArgumentException error) {
            android.util.Log.w("BuwinGlass", "Cannot update the glass preview", error);
            preview = null;
        }
    }

    private static final class Preview {
        final Context context;
        final Field size, effect, radius, nativeEffect;
        final Method setEffect, get, set;
        final Constructor<?> effectHolder;
        final Object revision;
        final RuntimeShader lens = new RuntimeShader(KyantLensShaders.LENS);
        final RuntimeShader dispersed = new RuntimeShader(KyantLensShaders.DISPERSION);
        int version, lastVersion = -1;
        long lastSize;
        float lastBlur;
        int lastCorner;
        Object lastEffect;

        Preview(Context context) throws ReflectiveOperationException {
            this.context = context;
            Class<?> layer = HostUi.type("rt0");
            Class<?> holder = HostUi.type("lb");
            Class<?> state = HostUi.type("pm0");
            size = layer.getField("q");
            effect = layer.getField("t");
            radius = holder.getField("b");
            nativeEffect = holder.getField("a");
            setEffect = layer.getMethod("g", holder);
            effectHolder = holder.getConstructor(float.class, float.class, int.class);
            revision = state.getConstructor(int.class).newInstance(0);
            get = state.getMethod("h");
            set = state.getMethod("i", int.class);
        }

        void apply(Object layer) throws ReflectiveOperationException {
            // Reading a Compose snapshot state makes the graphics layer redraw when a slider changes.
            int current = (int) get.invoke(revision);
            if (!LiquidGlass.refractionEnabled(context)) return;
            long packed = size.getLong(layer);
            float width = Float.intBitsToFloat((int) (packed >>> 32));
            float height = Float.intBitsToFloat((int) packed);
            if (!(width > 0 && height > 0 && Float.isFinite(width) && Float.isFinite(height))) return;
            SharedPreferences settings = LiquidGlass.preferences(context);
            float density = context.getResources().getDisplayMetrics().density;
            float band = read(settings, LiquidGlass.Control.HEIGHT) * density;
            float amount = read(settings, LiquidGlass.Control.AMOUNT) * density;
            if (band == 0 || amount == 0) return;
            float dispersion = read(settings, LiquidGlass.Control.DISPERSION) / 100f;
            Object original = effect.get(layer);
            float blur = original == null ? 0 : radius.getFloat(original);
            int cornerDp = context.getSharedPreferences("wetype_settings", Context.MODE_MULTI_PROCESS)
                .getInt("corner_radius", 28);
            if (lastEffect == null || current != lastVersion || packed != lastSize || blur != lastBlur || cornerDp != lastCorner) {
                float corner = Math.max(0, Math.min(cornerDp * density, Math.min(width, height) / 2));
                RenderEffect render = LiquidGlass.refractionEffect(dispersion > 0 ? dispersed : lens,
                    width, height, corner, band, amount, dispersion);
                if (blur > 0) render = RenderEffect.createChainEffect(render,
                    RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
                // The host holder returns its cached RenderEffect before inspecting tile mode.
                Object next = effectHolder.newInstance(blur, blur, Integer.MIN_VALUE + current);
                nativeEffect.set(next, render);
                lastEffect = next;
                lastVersion = current;
                lastSize = packed;
                lastBlur = blur;
                lastCorner = cornerDp;
            }
            setEffect.invoke(layer, lastEffect);
        }

        private static int read(SharedPreferences settings, LiquidGlass.Control control) {
            return Math.max(0, Math.min(control.max, settings.getInt(control.name(), control.initial)));
        }

        void changed() {
            try {
                set.invoke(revision, ++version);
            } catch (ReflectiveOperationException error) {
                android.util.Log.w("BuwinGlass", "Cannot invalidate the glass preview", error);
            }
        }
    }

    public static void appearance(Object composer) {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            if (ui == null) ui = new HostUi(composer.getClass());
            ui.appearance(composer);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot render the embedded Liquid Glass controls", error);
        }
    }

    private static Activity activity(Context context) {
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) return null;
            context = base;
        }
        return context instanceof Activity ? (Activity) context : null;
    }

    private static final class HostUi {
        final Class<?> change;
        final Constructor<?> intState;
        final Method local, startGroup, endGroup, readSlot, writeSlot, get, set, toggle, slider, divider;
        final Object contextKey, emptySlot, unit;

        HostUi(Class<?> composer) throws ReflectiveOperationException {
            Class<?> widgets = type("nd0");
            change = type("yw");
            Class<?> state = type("pm0");
            intState = state.getConstructor(int.class);
            get = state.getMethod("h");
            set = state.getMethod("i", int.class);
            local = composer.getMethod("j", type("or0"));
            startGroup = composer.getMethod("W", int.class);
            endGroup = composer.getMethod("p", boolean.class);
            readSlot = composer.getMethod("L");
            writeSlot = composer.getMethod("g0", Object.class);
            toggle = widgets.getMethod("k", String.class, String.class, boolean.class, change, composer, int.class);
            slider = widgets.getMethod("q", String.class, int.class, int.class, change, composer, int.class);
            divider = type("he1").getMethod("b", composer);
            contextKey = type("l3").getField("b").get(null);
            emptySlot = type("bi").getField("a").get(null);
            unit = type("cc1").getField("a").get(null);
        }

        void appearance(Object composer) throws ReflectiveOperationException {
            Activity activity = activity((Context) local.invoke(composer, contextKey));
            if (activity == null) return;
            SharedPreferences settings = LiquidGlass.preferences(activity);
            startGroup.invoke(composer, 0x42574c47);
            Object enabled = state(composer, LiquidGlass.refractionEnabled(activity) ? 1 : 0);
            boolean checked = (int) get.invoke(enabled) != 0;
            Object onToggle = callback(change, "k", value -> {
                boolean on = (boolean) value;
                update(enabled, on ? 1 : 0);
                settings.edit().putBoolean("refraction_enabled", on).commit();
                if (preview != null) preview.changed();
            });
            toggle.invoke(null, "Liquid Glass", "Khúc xạ nền phía sau bàn phím",
                checked, onToggle, composer, 0);

            startGroup.invoke(composer, checked ? 0x42574c48 : 0x42574c49);
            if (checked) {
                Object edge=state(composer,settings.getBoolean("glass_edge_enabled",false)?1:0);
                Object edgeChanged=callback(change,"k",next->{
                    boolean on=(boolean)next;update(edge,on?1:0);
                    settings.edit().putBoolean("glass_edge_enabled",on).commit();
                    if(preview!=null)preview.changed();
                });
                toggle.invoke(null,"Viền Liquid Glass","Bật riêng viền kính; có thể tắt để dùng viền sáng gốc",
                    (int)get.invoke(edge)!=0,edgeChanged,composer,0);
                for (LiquidGlass.Control control : CONTROLS) {
                    int initial = settings.getInt(control.name(), control.initial);
                    Object value = state(composer, Math.max(0, Math.min(control.max, initial)));
                    Object onChange = callback(change, "k", next -> {
                        int progress = (int) next;
                        update(value, progress);
                        settings.edit().putInt(control.name(), progress).apply();
                        if (preview != null) preview.changed();
                    });
                    slider.invoke(null, control.label, get.invoke(value), control.max, onChange, composer, 384);
                }
            }
            endGroup.invoke(composer, false);
            divider.invoke(null, composer);
            endGroup.invoke(composer, false);
        }

        private Object state(Object composer, int initial) throws ReflectiveOperationException {
            Object value = readSlot.invoke(composer);
            if (value == emptySlot) {
                value = intState.newInstance(initial);
                writeSlot.invoke(composer, value);
            }
            return value;
        }

        private void update(Object state, int value) {
            try {
                set.invoke(state, value);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Cannot update the embedded Liquid Glass controls", error);
            }
        }

        private Object callback(Class<?> contract, String name, Consumer<Object> action) {
            return Proxy.newProxyInstance(contract.getClassLoader(), new Class<?>[]{contract}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "equals": return proxy == args[0];
                    case "hashCode": return System.identityHashCode(proxy);
                    case "toString": return "Liquid Glass action";
                    default:
                        if (!method.getName().equals(name)) throw new UnsupportedOperationException(method.getName());
                        action.accept(args == null ? null : args[0]);
                        return unit;
                }
            });
        }

        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName("miuiime." + name, false, BuwinGlassEntry.class.getClassLoader());
        }
    }
}
