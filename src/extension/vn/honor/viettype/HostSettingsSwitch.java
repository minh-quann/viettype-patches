package vn.honor.viettype;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import java.lang.reflect.Proxy;

/** Reuse the app's setting_group_itemview/MMSwitchBtn, including its skin and animation. */
final class HostSettingsSwitch {
 static final String TYPE="com.tencent.mm.ui.widget.MMSwitchBtn";
 static void bind(View row,AppSettingsUi.Toggle preference){
  Context context=row.getContext();
  int frameId=context.getResources().getIdentifier("widget_frame","id","android");
  ViewGroup frame=row.findViewById(frameId);
  if(frame==null)throw new IllegalStateException("Missing native preference widget container");
  try{
   View toggle=frame.getChildCount()==1&&TYPE.equals(frame.getChildAt(0).getClass().getName())?frame.getChildAt(0):null;
   if(toggle==null){
    Class<?> itemType=Class.forName("com.tencent.wetype.plugin.hld.view.setting.h0");
    Object item=itemType.getConstructor(Context.class).newInstance(context);
    toggle=(View)ClipboardExtras.call(item,"getAccessoryCheckBox");
    Class<?> dimensions=Class.forName("com.tencent.wetype.plugin.hld.q");
    int width=context.getResources().getDimensionPixelSize(dimensions.getField("SwitchBtnWidth").getInt(null));
    int height=context.getResources().getDimensionPixelSize(dimensions.getField("SwitchBtnHeight").getInt(null));
    ((ViewGroup)toggle.getParent()).removeView(toggle);
    frame.removeAllViews();
    frame.addView(toggle,new LinearLayout.LayoutParams(width,height));
   }
   // The pinned APK changes the native switch accent to blue on API 28+.
   // Keep the app's original green palette; the host still owns all drawing and animation.
   java.lang.reflect.Field onColor=Class.forName(TYPE).getDeclaredField("w");
   onColor.setAccessible(true);
   onColor.setInt(toggle,0xff23c891);
   toggle.setVisibility(View.VISIBLE);
   toggle.setClickable(true);
   toggle.setFocusable(false);
   toggle.setContentDescription(preference.getTitle());
   toggle.setEnabled(preference.isEnabled());
   ClipboardExtras.call(toggle,"setCheck",new Class<?>[]{boolean.class},preference.isChecked());
   final View widget=toggle;
   Class<?> listener=Class.forName(TYPE+"$a");
   Object callback=Proxy.newProxyInstance(listener.getClassLoader(),new Class<?>[]{listener},(proxy,method,args)->{
    if(method.getDeclaringClass()==Object.class){if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);if(method.getName().equals("equals"))return proxy==args[0];return "Native settings switch listener";}
    if(args!=null&&args.length==1&&args[0] instanceof Boolean){boolean value=(Boolean)args[0];if(!preference.accept(value))ClipboardExtras.call(widget,"setCheck",new Class<?>[]{boolean.class},preference.isChecked());}
    return null;
   });
   ClipboardExtras.call(toggle,"setSwitchListener",new Class<?>[]{listener},callback);
  }catch(ClassNotFoundException absent){throw new IllegalStateException("The host app settings component is required",absent);}
  catch(Exception error){throw new IllegalStateException("Cannot bind the host app settings component",error);}
 }
}
