package vn.honor.viettype;
import android.content.*;import android.view.*;import android.widget.*;import android.text.*;import android.text.style.ClickableSpan;import android.text.method.LinkMovementMethod;import java.util.*;import java.lang.ref.WeakReference;
/** Reuse the native inline language strip and its expand/collapse animation. */
public final class WorldTranslation {
 static WeakReference<Object> current=new WeakReference<>(null);static boolean choosingSource;
 public static android.view.inputmethod.InputConnection connection(){try{Class<?> type=Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.q");return (android.view.inputmethod.InputConnection)ClipboardExtras.call(type.getField("a").get(null),"j0");}catch(Exception ignored){return null;}}
 static android.content.SharedPreferences prefs(){return ClipboardExtras.app.getSharedPreferences("buwin_translation",0);}
 static int source(){return ClipboardExtras.app==null?0:prefs().getInt("source",0);}static int target(){return ClipboardExtras.app==null?2:prefs().getInt("target",2);}
 public static String header(String ignored){return VietnameseFeatures.name(source())+" → "+VietnameseFeatures.name(target());}
 static final java.util.Map<View,Header> headers=new java.util.WeakHashMap<>();
 static final class Header {android.widget.LinearLayout row;TextView from,to;ImageView swap;View[] nativeControls;}
 static int state(Object panel){try{return ((Number)ClipboardExtras.call(ClipboardExtras.call(panel,"getCurrentLanguageModeSelectionState"),"getValue")).intValue();}catch(Exception ignored){return 0;}}
 static void toggle(Object panel,boolean from){if(state(panel)==2&&choosingSource==from){try{ClipboardExtras.call(panel,"t0",new Class<?>[]{int.class},0);}catch(Exception e){ClipboardExtras.error(e);}}else choose(panel,from);}
 static TextView languageButton(View panel,int color){TextView text=new TextView(panel.getContext());text.setGravity(Gravity.CENTER);text.setTextSize(14);text.setTextColor(color);text.setMaxLines(1);text.setEllipsize(TextUtils.TruncateAt.END);text.setPadding(ClipboardExtras.dp(panel,8),0,ClipboardExtras.dp(panel,8),0);text.setCompoundDrawablePadding(ClipboardExtras.dp(panel,4));Arrow arrow=new Arrow(false,color);arrow.setBounds(0,0,ClipboardExtras.dp(panel,12),ClipboardExtras.dp(panel,12));text.setCompoundDrawablesRelative(null,null,arrow,null);text.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),null,ClipboardExtras.pill(-1)));return text;}
 static Header headerView(Object panel)throws Exception{
  View host=(View)panel;Header h=headers.get(host);if(h!=null)return h;
  ViewGroup parent=(ViewGroup)ClipboardExtras.field(panel,"C");TextView original=(TextView)ClipboardExtras.field(panel,"I");int color=android.graphics.Color.WHITE;
  h=new Header();h.row=new android.widget.LinearLayout(host.getContext());h.row.setGravity(Gravity.CENTER_VERTICAL);h.row.setPadding(ClipboardExtras.dp(host,8),0,ClipboardExtras.dp(host,8),0);h.from=languageButton(host,color);h.to=languageButton(host,color);h.swap=new ImageView(host.getContext());h.swap.setImageDrawable(new Arrow(true,color));h.swap.setPadding(ClipboardExtras.dp(host,9),ClipboardExtras.dp(host,6),ClipboardExtras.dp(host,9),ClipboardExtras.dp(host,6));h.swap.setContentDescription("Đổi chiều dịch");h.swap.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),null,ClipboardExtras.pill(-1)));
  h.row.addView(h.from,new android.widget.LinearLayout.LayoutParams(0,-1,1));h.row.addView(h.swap,new android.widget.LinearLayout.LayoutParams(ClipboardExtras.dp(host,44),-1));h.row.addView(h.to,new android.widget.LinearLayout.LayoutParams(0,-1,1));
  h.from.setOnClickListener(v->toggle(panel,true));h.to.setOnClickListener(v->toggle(panel,false));h.swap.setOnClickListener(v->swap(panel));h.nativeControls=new View[]{(View)ClipboardExtras.field(panel,"G"),(View)ClipboardExtras.field(panel,"H"),original,(View)ClipboardExtras.field(panel,"E")};
  headers.put(host,h);parent.addView(h.row,new ViewGroup.LayoutParams(-1,-1));final Header saved=h;
  parent.getViewTreeObserver().addOnPreDrawListener(()->{for(View v:saved.nativeControls){v.setAlpha(0);v.setClickable(false);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}return true;});return h;
 }
 public static void label(Object panel){try{((TextView)ClipboardExtras.field(panel,"I")).setText(header(""));Header h=headerView(panel);h.from.setText(VietnameseFeatures.name(source()));h.to.setText(VietnameseFeatures.name(target()));h.from.setContentDescription("Ngôn ngữ nguồn: "+VietnameseFeatures.name(source()));h.to.setContentDescription("Dịch sang: "+VietnameseFeatures.name(target()));}catch(Exception e){ClipboardExtras.error(e);}}
 public static void bind(Object panel){
  if(!(panel instanceof View))return;
  current=new WeakReference<>(panel);
  try{
   EditText input=(EditText)ClipboardExtras.field(panel,"z");
   input.setHint("Nhập nội dung cần dịch");
   ((TextView)ClipboardExtras.field(panel,"E")).setText("Thu gọn");
   ((TextView)ClipboardExtras.field(panel,"A")).setText("Chạm để tiếp tục nhập");
   label(panel);
   Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.r").getMethod("d",int.class).invoke(null,target());
   View panelView=(View)panel;
   panelView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
    @Override public void onViewAttachedToWindow(View v){updateHideButton(true);}
    @Override public void onViewDetachedFromWindow(View v){updateHideButton(false);current=new WeakReference<>(null);}
   });
   updateHideButton(true);
   panelView.post(()->updateHideButton(true));
  }catch(Exception e){ClipboardExtras.error(e);}
 }
 public static boolean isTranslating(){
  Object p=current.get();
  if(p instanceof View&&((View)p).isAttachedToWindow())return true;
  try{
   Class<?> q=Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.q");
   Object inst=q.getField("a").get(null);
   return ((Boolean)ClipboardExtras.call(inst,"t0")).booleanValue();
  }catch(Throwable ignored){return false;}
 }
 public static int overrideToolbarIcon(Integer num){
  if(num!=null&&num.intValue()==64&&isTranslating()){
   return 2131231372; // icon_toolbar_close
  }
  return 0;
 }
 public static Object handleHideKeyboard(){
  if(isTranslating()){
   closeTranslation();
   return Boolean.TRUE;
  }
  return null;
 }
 public static void closeTranslation(){
  try{
   Object panel=current.get();
   if(panel!=null){
    View closeBtn=(View)ClipboardExtras.field(panel,"E");
    if(closeBtn!=null){
     closeBtn.performClick();
     updateHideButton(false);
     return;
    }
   }
  }catch(Throwable ignored){}
  try{
   Class<?> q=Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.q");
   Object inst=q.getField("a").get(null);
   java.lang.reflect.Method q0=null;
   for(java.lang.reflect.Method m:q.getMethods()){
    if(m.getName().equals("Q0")&&m.getParameterTypes().length==6){q0=m;break;}
   }
   if(q0!=null)q0.invoke(null,inst,false,false,null,6,null);
  }catch(Exception t){ClipboardExtras.error(t);}
  updateHideButton(false);
 }
 static View findHideButton(View panel){
  if(panel!=null){
   View root=panel.getRootView();
   if(root!=null){
    View btn=root.findViewById(2131296685);
    if(btn!=null)return btn;
   }
  }
  try{
   Class<?> n0=Class.forName("com.tencent.wetype.plugin.hld.model.n0");
   Object inst=n0.getField("a").get(null);
   View cv=(View)ClipboardExtras.call(inst,"s0");
   if(cv!=null){
    View btn=cv.findViewById(2131296685);
    if(btn!=null)return btn;
   }
  }catch(Throwable ignored){}
  return null;
 }
 static ImageView findImageView(View v){
  if(v instanceof ImageView)return (ImageView)v;
  if(v instanceof ViewGroup){
   ViewGroup g=(ViewGroup)v;
   for(int i=0;i<g.getChildCount();i++){
    ImageView found=findImageView(g.getChildAt(i));
    if(found!=null)return found;
   }
  }
  return null;
 }
 static void updateHideButton(boolean translating){
  View host=current.get() instanceof View?(View)current.get():null;
  View btn=findHideButton(host);
  if(btn==null)return;
  ImageView iv=btn.findViewById(2131296693);
  if(iv==null)iv=findImageView(btn);
  if(iv!=null){
   if(translating){
    iv.setImageResource(2131231372); // icon_toolbar_close
    iv.setContentDescription("Đóng dịch");
   }else{
    iv.setImageResource(2131231388); // icon_toolbar_hide_keyboard
    iv.setContentDescription("Thu bàn phím");
   }
  }
  if(translating){
   btn.setOnClickListener(v->closeTranslation());
  }else{
   btn.setOnClickListener(v->hideKeyboard(v));
  }
 }
 static void hideKeyboard(View v){
  try{
   Class<?> service=Class.forName("com.tencent.wetype.plugin.hld.WxHldService");
   Object e=ClipboardExtras.call(service.getField("E").get(null),"e");
   if(e!=null)ClipboardExtras.call(e,"requestHideSelf",new Class<?>[]{int.class},0);
  }catch(Throwable ignored){}
 }
 /** Auto-detect cannot become a target; use the keyboard's Vietnamese default on reversal. */
 static void swap(Object panel){int from=source(),to=target();if(from==0)from=to==6?2:6;prefs().edit().putInt("source",to).putInt("target",from).apply();apply(panel);}
 static void apply(Object panel){try{Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.r").getMethod("d",int.class).invoke(null,target());label(panel);ClipboardExtras.call(panel,"t0",new Class<?>[]{int.class},0);Class<?> q=Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.q");Object manager=q.getField("a").get(null);EditText input=(EditText)ClipboardExtras.field(panel,"z");ClipboardExtras.call(manager,"T0",new Class<?>[]{CharSequence.class},input.getText());}catch(Exception e){ClipboardExtras.error(e);}}
 static final class Arrow extends android.graphics.drawable.Drawable {
  final boolean swap;final android.graphics.Paint paint=new android.graphics.Paint(3);Arrow(boolean swap,int color){this.swap=swap;paint.setColor(color);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(1.8f);paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);}
  public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);android.graphics.Path p=new android.graphics.Path();if(swap){p.moveTo(4,7);p.lineTo(20,7);p.lineTo(16,3);p.moveTo(20,7);p.lineTo(16,11);p.moveTo(20,17);p.lineTo(4,17);p.lineTo(8,13);p.moveTo(4,17);p.lineTo(8,21);}else{p.moveTo(6,9);p.lineTo(12,15);p.lineTo(18,9);}c.drawPath(p,paint);c.restore();}
  public void setAlpha(int a){paint.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){paint.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 }
 static List<Object> choices(boolean from)throws Exception{ArrayList<Object> values=new ArrayList<>();Class<?> item=Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.m");if(from)values.add(item.getConstructor(int.class,String.class).newInstance(-1000,(source()==0?"✓ ":"")+"Tự nhận diện"));for(Map.Entry<Integer,String> e:VietnameseFeatures.NAMES.entrySet()){int id=from?-1000-e.getKey():e.getKey();String name=(from&&source()==e.getKey()?"✓ ":"")+e.getValue();values.add(item.getConstructor(int.class,String.class).newInstance(id,name));}return values;}
 static void choose(Object panel,boolean from){current=new WeakReference<>(panel);choosingSource=from;try{Object list=ClipboardExtras.field(panel,"D"),adapter=ClipboardExtras.call(list,"getLanguageListAdapter");ClipboardExtras.call(adapter,"j",new Class<?>[]{List.class},choices(from));ClipboardExtras.call(panel,"t0",new Class<?>[]{int.class},2);}catch(Exception e){ClipboardExtras.error(e);}}
 public static boolean select(Object language){Object panel=current.get();if(panel==null)return false;try{int id=((Number)ClipboardExtras.call(language,"a")).intValue();if(id<=-1000)prefs().edit().putInt("source",-1000-id).apply();else if(id>0)prefs().edit().putInt("target",id).apply();else return false;apply(panel);return true;}catch(Exception e){ClipboardExtras.error(e);return false;}}
}
