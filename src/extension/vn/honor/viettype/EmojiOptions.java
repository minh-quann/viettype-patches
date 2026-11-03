package vn.honor.viettype;
import android.content.Context;import android.graphics.Typeface;import android.view.*;import android.widget.*;import java.util.*;
/** Keep the native emoji catalogue and picker; choose its Unicode/system-font path. */
public final class EmojiOptions {
 static final Map<Object,Binding> bindings=new WeakHashMap<>();
 static final class Binding {Object data;int index;boolean original;Binding(Object d,int i,boolean o){data=d;index=i;original=o;}}
 static boolean enabled(Context context){return context!=null&&NativeSettings.option(context,"system_emoji",true);}
 static void setEnabled(Context context,boolean enabled){context.getSharedPreferences("buwin_input_options",0).edit().putBoolean("system_emoji",enabled).apply();reload();}
 public static boolean prepare(Object holder,Object data,int index,boolean original){bindings.put(holder,new Binding(data,index,original));return enabled(ClipboardExtras.app)?false:original;}
 public static void bound(Object holder){boolean system=enabled(ClipboardExtras.app);try{List<?> pairs=(List<?>)ClipboardExtras.field(holder,"c");for(Object pair:pairs){TextView text=(TextView)ClipboardExtras.call(pair,"j");if(system)text.setTypeface(Typeface.DEFAULT);skinBoard(text);}}catch(Exception e){android.util.Log.w("VietType","Cannot select system emoji typeface",e);}}
 static void skinBoard(View cell){
  for(android.view.ViewParent parent=cell.getParent();parent instanceof View;parent=parent.getParent()){
   View board=(View)parent;
   if(!board.getClass().getName().endsWith(".ImeEmojiBoardView"))continue;
   if(board.getTag(0x7e071091)!=null)return;
   android.graphics.drawable.GradientDrawable glass=new android.graphics.drawable.GradientDrawable();
   glass.setColor(PopupSkin.dark(board)?0x99202020:0x99ffffff);
   glass.setCornerRadius(ClipboardExtras.dp(board,20));
   board.setBackground(glass);board.setClipToOutline(true);
   board.setTag(0x7e071091,Boolean.TRUE);
   return;
  }
 }
 static void reload(){for(Map.Entry<Object,Binding> entry:new ArrayList<>(bindings.entrySet())){Object holder=entry.getKey();Binding binding=entry.getValue();if(holder==null||binding.data==null)continue;try{ClipboardExtras.call(holder,"d",new Class<?>[]{binding.data.getClass(),int.class,boolean.class},binding.data,binding.index,binding.original);}catch(Exception e){android.util.Log.w("VietType","Cannot refresh emoji row",e);}}}
 public static View settings(android.app.Activity activity,View root){return NativeSettings.settings(activity,root);}
}
