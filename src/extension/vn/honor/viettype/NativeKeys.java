package vn.honor.viettype;
import android.view.View;
import java.util.Locale;
/** Keep the native letter drawings in the same case as the host's actual output. */
public final class NativeKeys {
 static final java.util.Map<View,Boolean> states=new java.util.WeakHashMap<>();
 public static void reset(Object keyboard){states.remove(keyboard);update(keyboard);AutoCaps.schedule();}
 public static boolean ownedEmoji(Object key){try{String id=(String)ClipboardExtras.call(key,"K");return id.equals("buwin_emoji")||id.equals("buwin_unused_emoji");}catch(Exception e){return false;}}
 static void isolateEmoji(Object keyboard){for(String id:new String[]{"buwin_emoji","buwin_unused_emoji"})for(boolean copy:new boolean[]{false,true})try{Object key=ClipboardExtras.call(keyboard,"s1",new Class<?>[]{String.class,boolean.class},id,copy);if(key==null)continue;((android.graphics.Rect)ClipboardExtras.call(key,"F")).setEmpty();ClipboardExtras.call(key,"n1",new Class<?>[]{int.class},0);}catch(Exception ignored){}}
 public static void update(Object keyboard){isolateEmoji(keyboard);if(!(keyboard instanceof View))return;try{
  boolean upper=(Boolean)ClipboardExtras.call(keyboard,"W");
  if(Boolean.valueOf(upper).equals(states.get(keyboard)))return;states.put((View)keyboard,upper);
  String[] ids=(String[])ClipboardExtras.call(keyboard,"getKeyIdsForLayoutInfo");
  if(ids==null)return;
  for(String id:ids)for(boolean copy:new boolean[]{false,true}){
   Object key=ClipboardExtras.call(keyboard,"s1",new Class<?>[]{String.class,boolean.class},id,copy);
   if(key==null)continue;String text=(String)ClipboardExtras.call(key,"R");
   if(text.length()!=1||!Character.isLetter(text.charAt(0)))continue;
   String next=upper?text.toUpperCase(Locale.ROOT):text.toLowerCase(Locale.ROOT);
   if(!next.equals(text))ClipboardExtras.call(key,"c1",new Class<?>[]{String.class},next);
  }
 }catch(Exception e){android.util.Log.e("VietType","Cannot synchronize native key case",e);}}
}
