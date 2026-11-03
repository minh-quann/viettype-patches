package vn.honor.viettype;
import android.content.Context;import android.graphics.Typeface;import android.view.*;import android.widget.*;import java.util.*;
/** Keep the native emoji catalogue and picker; choose its Unicode/system-font path. */
public final class EmojiOptions {
 static final Map<Object,Binding> bindings=new WeakHashMap<>();
 static final class Binding {Object data;int index;boolean original;Binding(Object d,int i,boolean o){data=d;index=i;original=o;}}
 static boolean enabled(Context context){return context!=null&&context.getSharedPreferences("buwin_input_options",0).getBoolean("system_emoji",true);}
 static void setEnabled(Context context,boolean enabled){context.getSharedPreferences("buwin_input_options",0).edit().putBoolean("system_emoji",enabled).apply();reload();}
 public static boolean prepare(Object holder,Object data,int index,boolean original){bindings.put(holder,new Binding(data,index,original));return enabled(ClipboardExtras.app)?false:original;}
 public static void bound(Object holder){if(!enabled(ClipboardExtras.app))return;try{List<?> pairs=(List<?>)ClipboardExtras.field(holder,"c");for(Object pair:pairs){TextView text=(TextView)ClipboardExtras.call(pair,"j");text.setTypeface(Typeface.DEFAULT);}}catch(Exception e){android.util.Log.w("VietType","Cannot select system emoji typeface",e);}}
 static void reload(){for(Map.Entry<Object,Binding> entry:new ArrayList<>(bindings.entrySet())){Object holder=entry.getKey();Binding binding=entry.getValue();if(holder==null||binding.data==null)continue;try{ClipboardExtras.call(holder,"d",new Class<?>[]{binding.data.getClass(),int.class,boolean.class},binding.data,binding.index,binding.original);}catch(Exception e){android.util.Log.w("VietType","Cannot refresh emoji row",e);}}}
 public static View settings(android.app.Activity activity,View root){return NativeSettings.settings(activity,root);}
}
