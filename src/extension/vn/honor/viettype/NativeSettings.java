package vn.honor.viettype;
import android.app.Activity;import android.content.*;import android.view.*;import android.widget.*;
/** Android-only settings pages: a single scroll surface, with persisted native switches. */
public final class NativeSettings {
 static final String TAG="buwin.native.settings";
 interface Read {boolean get();}interface Write {void set(boolean value);}
 static Object config(String name)throws Exception{Class<?> c=Class.forName("com.tencent.wetype.plugin.hld.utils."+name);return c.getField("a").get(null);}
 static boolean get(String type,String method,boolean fallback){try{return (Boolean)ClipboardExtras.call(config(type),method);}catch(Exception ignored){return fallback;}}
 static void set(String type,String method,boolean value){if(type.equals("a3")&&method.equals("W3")&&ClipboardExtras.app!=null)ClipboardExtras.app.getSharedPreferences("buwin_input_options",0).edit().putBoolean("clipboard_choice_set",true).apply();try{ClipboardExtras.call(config(type),method,new Class<?>[]{boolean.class},value);}catch(Exception e){ClipboardExtras.error(e);}}
 static boolean option(Context c,String key,boolean fallback){return c.getSharedPreferences("buwin_input_options",Context.MODE_MULTI_PROCESS).getBoolean(key,fallback);}
 static void setOption(Context c,String key,boolean value){c.getSharedPreferences("buwin_input_options",0).edit().putBoolean(key,value).apply();}
 static int px(Context c,float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 static TextView text(Context c,String value,float size,int color){TextView t=new TextView(c);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(true);return t;}
 static void section(LinearLayout list,String label,boolean dark){((NativeSettingsActivity)list.getContext()).section(label);}
 static void row(LinearLayout list,String key,String title,String description,boolean dark,Read read,Write write){((NativeSettingsActivity)list.getContext()).option(key,title,description,read,write);}
 static void nativeRow(LinearLayout list,String title,String hint,boolean dark,String getter,String setter,boolean fallback){row(list,getter,title,hint,dark,()->get("a3",getter,fallback),on->{set("a3",setter,on);AutoCaps.schedule();});}
 static void ownRow(LinearLayout list,String key,String title,String hint,boolean dark,boolean fallback){Context c=list.getContext();row(list,key,title,hint,dark,()->option(c,key,fallback),on->{setOption(c,key,on);AutoCaps.schedule();});}
 public static boolean redirect(Activity activity){String module=activity.getIntent().getStringExtra("moduleName");if(!"SetupAuxiliaryInput".equals(module)&&!"SetupEmoji".equals(module)&&!"SetupClipboard".equals(module))return false;activity.startActivity(new Intent(activity,NativeSettingsActivity.class).putExtra("moduleName",module));activity.finish();return true;}
 public static View settings(Activity activity,View root){if(!(activity instanceof NativeSettingsActivity))redirect(activity);return root;}
 static void populate(Activity activity,LinearLayout list,boolean dark,String module){
  if(module.equals("SetupAuxiliaryInput")){
   section(list,"Nhập văn bản",dark);nativeRow(list,"Tự viết hoa đầu câu","Áp dụng khi bắt đầu câu và ô nhập mới",dark,"U1","n4",true);ownRow(list,"caps_after_punctuation","Viết hoa sau dấu chấm","Áp dụng cả sau dấu hỏi và dấu chấm than",dark,true);nativeRow(list,"Chạm đúp phím cách để nhập dấu chấm","Chèn dấu chấm và một khoảng trắng",dark,"R1","k4",false);nativeRow(list,"Nhấn Enter để gửi","Dùng khi ứng dụng cho phép gửi bằng Enter",dark,"L1","a4",false);nativeRow(list,"Gợi ý từ tiếp theo","Sử dụng gợi ý của bàn phím",dark,"O1","g4",true);
   section(list,"Cử chỉ và bố cục",dark);ownRow(list,"swipe_down_hide","Vuốt xuống để ẩn bàn phím","Bắt đầu vuốt từ thanh công cụ",dark,true);row(list,"landscape_split","Tách bàn phím khi xoay ngang","Bật: chia phím sang hai bên. Tắt: bàn phím liền",dark,()->get("r2","B1",true),on->{set("r2","B3",on);setOption(activity,"landscape_layout_explicit",true);LandscapeLayout.choice(true);});
   section(list,"Tiếng Anh",dark);nativeRow(list,"Tự sửa từ tiếng Anh","Dùng bộ sửa từ tiếng Anh của ứng dụng",dark,"S1","l4",false);
  }else if(module.equals("SetupEmoji")){section(list,"Hiển thị",dark);row(list,"system_emoji","Dùng emoji hệ thống","Hiển thị bằng bộ emoji Android trên thiết bị",dark,()->EmojiOptions.enabled(activity),on->EmojiOptions.setEnabled(activity,on));}
  else{section(list,"Lịch sử",dark);nativeRow(list,"Lưu lịch sử bảng tạm","Giữ 200 nội dung mới nhất; mục ghim được giữ lại",dark,"J1","W3",true);row(list,"screenshots","Lưu ảnh chụp màn hình","Giữ 50 ảnh chưa ghim; cần quyền đọc ảnh",dark,()->ScreenshotStore.enabled(),on->{if(on&&!ScreenshotStore.permitted())activity.startActivity(new Intent(activity,ClipboardPermissionActivity.class));else ScreenshotStore.enable(on);});}
 }
 static final class Back extends android.graphics.drawable.Drawable {final android.graphics.Paint p=new android.graphics.Paint(3);Back(int color){p.setColor(color);p.setStrokeWidth(2);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);}public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();float size=Math.min(b.width(),b.height())*.44f;c.save();c.translate(b.exactCenterX()-size/2,b.exactCenterY()-size/2);c.scale(size/24,size/24);android.graphics.Path path=new android.graphics.Path();path.moveTo(15,4);path.lineTo(7,12);path.lineTo(15,20);c.drawPath(path,p);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return -3;}}
}
