package vn.honor.viettype;
import android.inputmethodservice.InputMethodService;import android.view.View;import android.view.inputmethod.InputConnection;import android.text.TextUtils;import android.text.InputType;
/** Use sentence capitalization without disturbing manual Shift or Caps Lock. */
public final class AutoCaps {
 static String lastStatus="";static void status(String s){if(!s.equals(lastStatus)){lastStatus=s;android.util.Log.d("VietType","Sentence case: "+s);}}
 static boolean updating;static final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());static final Runnable refresh=AutoCaps::update;public static void schedule(){InputMethodService s=Vietnamese.inputService();if(s==null||!s.isInputViewShown())return;handler.removeCallbacks(refresh);handler.postDelayed(refresh,24); }public static void cancel(){handler.removeCallbacks(refresh);}
 static void init(InputMethodService service){android.content.SharedPreferences p=service.getSharedPreferences("viettype",0);if(p.getBoolean("auto_caps_initialized",false))return;try{Class<?> c=Class.forName("com.tencent.wetype.plugin.hld.utils.a3");ClipboardExtras.call(c.getField("a").get(null),"n4",new Class<?>[]{boolean.class},true);p.edit().putBoolean("auto_caps_initialized",true).apply();}catch(Exception ignored){}}
 static boolean sentenceStart(CharSequence before){if(before==null)return false;int i=before.length()-1;while(i>=0){char c=before.charAt(i);if(c=='\n'||c=='\r')return true;if(Character.isWhitespace(c)||"\"'“”‘’()[]{}".indexOf(c)>=0){i--;continue;}return ".?!。！？".indexOf(c)>=0;}return true;}
 static boolean sentenceStart(CharSequence before,boolean afterPunctuation){if(!sentenceStart(before))return false;if(afterPunctuation)return true;int i=before.length()-1;while(i>=0&&(before.charAt(i)==' '||before.charAt(i)=='\t'))i--;return i<0||before.charAt(i)=='\n'||before.charAt(i)=='\r';}
 public static android.view.View settings(android.app.Activity activity,android.view.View root){return NativeSettings.settings(activity,root);}
 static void consumeLetter() {
  try {
   View keyboard = currentKeyboard();
   if (keyboard != null && (Integer) ClipboardExtras.call(keyboard, "getUpperMode") == 2) {
    applyMode(keyboard, 1);
   }
  } catch (Exception e) {
   android.util.Log.w("VietType", "Cannot release one-shot Shift", e);
  }
 }

 private static View currentKeyboard() throws Exception {
  Class<?> manager = Class.forName("com.tencent.wetype.plugin.hld.model.n0");
  Object keyboard = ClipboardExtras.call(manager.getField("a").get(null), "j0");
  return keyboard instanceof View ? (View) keyboard : null;
 }

 private static void applyMode(View keyboard, int mode) throws Exception {
  ClipboardExtras.call(keyboard, "m0", new Class<?>[]{int.class}, mode);
  ClipboardExtras.call(keyboard, "r0");
  NativeKeys.reset(keyboard);
  keyboard.invalidate();
 }

 public static void update(){if(updating||Vietnamese.hasTypingWord())return;if(!Vietnamese.active()){status("inactive");return;}InputMethodService service=Vietnamese.inputService();if(service==null)return;InputConnection phrase=NativePanels.phraseConnection();InputConnection input=phrase!=null?phrase:service.getCurrentInputConnection();if(input==null)return;try{
  Class<?> a3=Class.forName("com.tencent.wetype.plugin.hld.utils.a3");if(phrase==null&&!(Boolean)ClipboardExtras.call(a3.getField("a").get(null),"U1")){status("option disabled");return;}
  View keyboard=currentKeyboard();if(keyboard==null)return;
  Object ids=ClipboardExtras.call(keyboard,"getKeyIdsForLayoutInfo");if(ids==null){status("layout has no letters");return;}int old=((Number)ClipboardExtras.call(keyboard,"getUpperMode")).intValue();if(old==3||old==4){status("manual case "+old);return;}
  CharSequence before=input.getTextBeforeCursor(1024,0);if(before==null)return;int mode=phrase==null&&sentenceStart(before,service.getSharedPreferences("buwin_input_options",0).getBoolean("caps_after_punctuation",true))?2:1;status("mode "+old+" -> "+mode);if(old==mode)return;updating=true;
  applyMode(keyboard,mode);
 }catch(Exception e){android.util.Log.w("VietType","Cannot synchronize sentence case",e);}finally{updating=false;}}
}
