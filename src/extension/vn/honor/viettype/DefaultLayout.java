package vn.honor.viettype;
import android.app.Activity;import android.content.*;
/** Complete the host's layout step with QWERTY instead of showing Chinese choices. */
public final class DefaultLayout {
 static Object preferences()throws Exception{return Class.forName("com.tencent.wetype.plugin.hld.utils.a3").getField("a").get(null);}
 static void configure(Object prefs,boolean force)throws Exception {
  boolean chosen=(Boolean)ClipboardExtras.call(prefs,"B",new Class<?>[]{String.class,boolean.class},"ime_has_choose_default_keyboard",false);
  if(force||!chosen)ClipboardExtras.call(prefs,"v3",new Class<?>[]{int.class},100);
  ClipboardExtras.call(prefs,"A5",new Class<?>[]{boolean.class},false);
  ClipboardExtras.call(prefs,"J5",new Class<?>[]{boolean.class},false);
  ClipboardExtras.call(prefs,"t3",new Class<?>[]{String.class,boolean.class},"ime_has_choose_default_keyboard",true);
  ClipboardExtras.call(prefs,"t3",new Class<?>[]{String.class,boolean.class},"ime_has_activated",true);
 }
 public static boolean ready(){try{configure(preferences(),false);return true;}catch(Exception e){android.util.Log.e("VietType","Cannot set default QWERTY",e);return false;}}
 public static void finishSetup(Activity activity){try{Compat16k.init();configure(preferences(),true);Intent next=new Intent();next.setClassName(activity.getPackageName(),"com.tencent.wetype.plugin.hld.reactnative.activity.ImeMainSettingActivity");next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);if(activity.getIntent().getExtras()!=null)next.putExtras(activity.getIntent().getExtras());activity.startActivity(next);}catch(Exception e){android.util.Log.e("VietType","Cannot finish keyboard setup",e);}finally{activity.finish();}}
}
