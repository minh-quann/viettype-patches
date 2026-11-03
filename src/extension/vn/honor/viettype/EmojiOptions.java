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
 public static View settings(android.app.Activity activity,View root){
  if(!"SetupEmoji".equals(activity.getIntent().getStringExtra("moduleName"))||!(root instanceof android.view.ViewGroup))return root;
  ViewGroup parent=(ViewGroup)root;if(parent.getChildCount()!=1)return root;View original=parent.getChildAt(0);ViewGroup.LayoutParams originalParams=original.getLayoutParams();parent.removeView(original);
  LinearLayout column=new LinearLayout(activity);column.setOrientation(LinearLayout.VERTICAL);column.addView(original,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout card=new LinearLayout(activity);card.setGravity(Gravity.CENTER_VERTICAL);int pad=ClipboardExtras.dp(root,16);card.setPadding(pad,pad,pad,pad);boolean dark=(activity.getResources().getConfiguration().uiMode&48)==32;android.graphics.drawable.GradientDrawable background=ClipboardExtras.pill(dark?0xff1c1c1e:0xfff0f0f0);background.setCornerRadius(ClipboardExtras.dp(root,16));card.setBackground(background);
  LinearLayout labels=new LinearLayout(activity);labels.setOrientation(LinearLayout.VERTICAL);TextView label=new TextView(activity);label.setText("Dùng emoji hệ thống");label.setTextSize(15);label.setTextColor(dark?-1:0xff202020);labels.addView(label);TextView hint=new TextView(activity);hint.setText("Hiển thị emoji bằng font Android trên máy");hint.setTextSize(12);hint.setTextColor(dark?0xffaaaaaa:0xff666666);hint.setPadding(0,pad/3,pad,0);labels.addView(hint);card.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  Switch toggle=new Switch(activity);toggle.setContentDescription("Dùng emoji hệ thống");toggle.setChecked(enabled(activity));toggle.setOnCheckedChangeListener((v,on)->setEnabled(activity,on));card.addView(toggle,new LinearLayout.LayoutParams(-2,-2));card.setOnClickListener(v->toggle.setChecked(!toggle.isChecked()));
  LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.setMargins(pad,pad/2,pad,pad);column.addView(card,cardParams);parent.addView(column,originalParams);return root;
 }
}
