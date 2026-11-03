package vn.honor.viettype;
import android.content.Context;import android.graphics.Typeface;import android.view.*;import android.widget.*;import java.util.*;
/** Keep the native emoji catalogue and picker; choose its Unicode/system-font path. */
public final class EmojiOptions {
 static final Map<Object,Binding> bindings=new WeakHashMap<>();
 static final class Binding {Object data;int index;boolean original;Binding(Object d,int i,boolean o){data=d;index=i;original=o;}}
 static boolean enabled(Context context){return context!=null&&NativeSettings.option(context,"system_emoji_unicode",true);}
 static void setEnabled(Context context,boolean enabled){context.getSharedPreferences("buwin_input_options",0).edit().putBoolean("system_emoji_unicode",enabled).apply();reload();}
 public static boolean prepare(Object holder,Object data,int index,boolean original){bindings.put(holder,new Binding(data,index,original));return enabled(ClipboardExtras.app)?false:original;}
 public static void bound(Object holder){boolean system=enabled(ClipboardExtras.app);try{List<?> pairs=(List<?>)ClipboardExtras.field(holder,"c");for(Object pair:pairs){TextView text=(TextView)ClipboardExtras.call(pair,"j");if(system)text.setTypeface(Typeface.DEFAULT);}}catch(Exception e){android.util.Log.w("VietType","Cannot select system emoji typeface",e);}}
 static java.lang.ref.WeakReference<View> emojiPanel=new java.lang.ref.WeakReference<>(null);
 public static boolean hideKeys(View keyboard){
  View panel=emojiPanel.get();
  if(panel==null||panel==keyboard||!panel.isAttachedToWindow()||!panel.isShown()||panel.getRootView()!=keyboard.getRootView())return false;
  for(ViewParent parent=panel.getParent();parent!=null;parent=parent.getParent())if(parent==keyboard)return false;
  return true;
 }
 public static void opened(View panel){
  emojiPanel=new java.lang.ref.WeakReference<>(panel);
  if(panel.getTag(0x7e071091)!=null)return;
  panel.setTag(0x7e071091,Boolean.TRUE);
  panel.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
   android.graphics.drawable.Drawable applied;
   public boolean onPreDraw(){
   if(panel.getBackground()==applied&&applied!=null)return true;
   android.graphics.drawable.GradientDrawable surface=new android.graphics.drawable.GradientDrawable();
   surface.setColor(android.graphics.Color.TRANSPARENT);
   surface.setCornerRadius(ClipboardExtras.dp(panel,22));
   applied=surface;
   panel.setBackground(surface);
   panel.setClipToOutline(true);
   for(String getter:new String[]{"getSymbolEmojiContentPv","getSymbolEmojiTitleBoard","getSymbolTypeRv"})try{
    View child=(View)ClipboardExtras.call(panel,getter);
    if(child!=null)child.setBackgroundColor(android.graphics.Color.TRANSPARENT);
   }catch(Exception ignored){}
   return true;
   }
  });
 }
 static void reload(){for(Map.Entry<Object,Binding> entry:new ArrayList<>(bindings.entrySet())){Object holder=entry.getKey();Binding binding=entry.getValue();if(holder==null||binding.data==null)continue;try{ClipboardExtras.call(holder,"d",new Class<?>[]{binding.data.getClass(),int.class,boolean.class},binding.data,binding.index,binding.original);}catch(Exception e){android.util.Log.w("VietType","Cannot refresh emoji row",e);}}}
 public static View settings(android.app.Activity activity,View root){return NativeSettings.settings(activity,root);}
}
