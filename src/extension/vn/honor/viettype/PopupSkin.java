package vn.honor.viettype;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.Drawable;import android.view.View;import android.widget.ImageView;
/** Share the host popup palette and the pressed key's corner geometry. */
public final class PopupSkin {
 static float keyRadius;static boolean letterKey;
 public static void captureKey(Object key){try{keyRadius=((Number)ClipboardExtras.call(key,"j")).floatValue();String text=(String)ClipboardExtras.call(key,"R");letterKey=text.length()==1&&Character.isLetter(text.charAt(0));}catch(Exception ignored){}}
 public static float corner(float original){return Math.max(original,keyRadius*1.35f);}
 public static boolean connected(Object popup,boolean original){try{String type=String.valueOf(ClipboardExtras.call(popup,"getFloatViewType"));if(type.equals("SYMBOL")||type.equals("SYMBOL_SINGLE")||type.equals("SYMBOL_HOVER"))return false;}catch(Exception ignored){}return original;}
 static int color(View view,String name,int fallback){try{int resource=Class.forName("com.tencent.wetype.plugin.hld.o").getField(name).getInt(null);return (Integer)Class.forName("com.tencent.wetype.plugin.hld.utils.i3").getMethod("k",Context.class,int.class).invoke(null,view.getContext(),resource);}catch(Exception e){return fallback;}}
 static boolean dark(View view){return Color.luminance(color(view,"ime_key_text_color",(view.getResources().getConfiguration().uiMode&48)==32?-1:0xff202124))>.5;}
 static Context context(View view){return new android.view.ContextThemeWrapper(view.getContext(),dark(view)?android.R.style.Theme_DeviceDefault:android.R.style.Theme_DeviceDefault_Light);}
 static int secondary(View view){int text=color(view,"ime_key_text_color",dark(view)?-1:0xff202124);return Color.argb(180,Color.red(text),Color.green(text),Color.blue(text));}
 private static final int CLEAR_ALL_ICON = 2131231198;
 private static final int UNDO_ICON = 2131231208;
 private static Rect deleteAnchorOnScreen;

 public static boolean showActionLabel(int icon, boolean original) {
  return icon != CLEAR_ALL_ICON && icon != UNDO_ICON && original;
 }

 public static void captureDeleteAnchor(Object key, View keyboard) {
  deleteAnchorOnScreen = null;
  try {
   Rect bounds = new Rect((Rect) ClipboardExtras.call(key, "t"));
   if (bounds.isEmpty()) return;
   int[] screen = new int[2];
   keyboard.getLocationOnScreen(screen);
   bounds.offset(screen[0], screen[1]);
   android.view.MotionEvent touch = (android.view.MotionEvent) ClipboardExtras.call(keyboard, "getLastMotionEvent");
   if (touch != null && touch.getPointerCount() > 0) {
    int pointer = touch.getPointerCount() - 1;
    int x = Math.round(touch.getRawX() + touch.getX(pointer) - touch.getX());
    int y = Math.round(touch.getRawY() + touch.getY(pointer) - touch.getY());
    if (!bounds.contains(x, y)) bounds.offsetTo(x - bounds.width() / 2, y - bounds.height() / 2);
   }
   deleteAnchorOnScreen = bounds;
  } catch (Exception ignored) {}
 }

 public static float deleteHitCoordinate(View popup, float coordinate, boolean vertical) {
  try {
   if (actionIcon(popup) != 0) {
    return coordinate + (vertical ? popup.getTranslationY() : popup.getTranslationX());
   }
  } catch (Exception ignored) {}
  return coordinate;
 }

 private static int actionIcon(View popup) throws Exception {
  String type = String.valueOf(ClipboardExtras.call(popup, "getFloatViewType"));
  if (type.equals("CLEAR_ALL")) return CLEAR_ALL_ICON;
  return type.equals("RECALL") ? UNDO_ICON : 0;
 }

 public static int actionWidth(Object popup) {
  if (!(popup instanceof View)) return 0;
  View view = (View) popup;
  try {
   return actionIcon(view) == 0 ? 0 : ClipboardExtras.dp(view, 44);
  } catch (Exception ignored) { return 0; }
 }

 public static void bindAction(View popup, Object holder) {
  try {
   int resource = actionIcon(popup);
   if (resource == 0) return;
   View item = (View) ClipboardExtras.call(holder, "a");
   item.findViewById(1).setVisibility(View.GONE);
   ImageView icon = item.findViewById(3);
   icon.setImageResource(resource);
   icon.setVisibility(View.VISIBLE);
   icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
   android.view.ViewGroup.LayoutParams size = icon.getLayoutParams();
   size.width = size.height = ClipboardExtras.dp(popup, 26);
   icon.setLayoutParams(size);
   item.setContentDescription(resource == CLEAR_ALL_ICON ? "Vuốt lên để xóa tất cả" : "Vuốt xuống để hoàn tác");
  } catch (Exception e) {
   android.util.Log.w("VietType", "Cannot bind delete gesture icon", e);
  }
 }

 public static void fit(Object object) {
  if (!(object instanceof View)) return;
  View view = (View) object;
  if (!(view.getParent() instanceof View)) return;
  try {
   String type = String.valueOf(ClipboardExtras.call(object, "getFloatViewType"));
   View parent = (View) view.getParent();
   if (type.equals("SYMBOL_SINGLE") || type.equals("SYMBOL_HOVER")) {
    view.setPivotX(view.getWidth() / 2f);
    view.setPivotY(view.getHeight());
    view.setScaleX(.9f);
    view.setScaleY(.9f);
   }
   if (!type.equals("CLEAR_ALL") && !type.equals("RECALL")) return;
   View icon = view.findViewById(3);
   if (icon == null || !(icon.getParent() instanceof View)) return;
   View item = (View) icon.getParent();
   icon.setTranslationX((item.getWidth() - icon.getWidth()) / 2f - icon.getLeft());
   icon.setTranslationY((item.getHeight() - icon.getHeight()) / 2f - icon.getTop());
   int[] parentScreen = new int[2];
   parent.getLocationOnScreen(parentScreen);
   Rect anchor = deleteAnchorOnScreen;
   if (anchor == null) {
    Rect original = (Rect) ClipboardExtras.call(object, "getAnchorBounds");
    if (original == null) return;
    int[] window = new int[2];
    parent.getLocationInWindow(window);
    anchor = new Rect(original);
    anchor.offset(parentScreen[0] - window[0], parentScreen[1] - window[1]);
   }
   int[] itemScreen = new int[2];
   item.getLocationOnScreen(itemScreen);
   int gap = ClipboardExtras.dp(view, 4);
   float left = Math.max(parentScreen[0] + gap, Math.min(anchor.exactCenterX() - item.getWidth() / 2f,
       parentScreen[0] + parent.getWidth() - item.getWidth() - gap));
   float top = Math.max(parentScreen[1], anchor.top - gap - item.getHeight());
   view.setTranslationX(view.getTranslationX() + left - itemScreen[0]);
   view.setTranslationY(view.getTranslationY() + top - itemScreen[1]);
  } catch (Exception ignored) {}
 }
 static float nativeRadius(View view){float radius=keyRadius>0?keyRadius:ClipboardExtras.dp(view,8);try{Class<?> q=Class.forName("com.tencent.wetype.plugin.hld.floatview.q");Object config=ClipboardExtras.call(q.getField("a").get(null),"t");radius=((Number)ClipboardExtras.call(config,"h")).floatValue();}catch(Exception ignored){}return radius;}
 static Drawable rounded(View view){
  android.graphics.drawable.GradientDrawable surface=new android.graphics.drawable.GradientDrawable();
  surface.setColor(color(view,"ime_color_12",dark(view)?0xff666666:0xffeeeeee));
  surface.setCornerRadius(Math.max(nativeRadius(view)*1.5f,ClipboardExtras.dp(view,16)));
  return surface;
 }
 static Drawable anchored(View view,int bodyHeight,float tip){int mode=view.getResources().getConfiguration().uiMode&48;return new Anchored(color(view,"ime_color_12",mode==32?0xff666666:0xffeeeeee),color(view,"ime_color_09",0x22666666),Math.max(nativeRadius(view)*1.5f,ClipboardExtras.dp(view,16)),bodyHeight,tip,ClipboardExtras.dp(view,9));}
 static final class Anchored extends Drawable {
  final int fill,stroke,body;final float radius,tip,half;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path shape=new Path();
  Anchored(int fill,int stroke,float radius,int body,float tip,float half){this.fill=fill;this.stroke=stroke;this.radius=radius;this.body=body;this.tip=tip;this.half=half;}
  void path(){Rect b=getBounds();float r=Math.min(radius,Math.min(b.width()/2f,body/2f)),center=Math.max(r+half,Math.min(b.width()-r-half,tip));shape.reset();shape.addRoundRect(new RectF(b.left+.5f,b.top+.5f,b.right-.5f,b.top+body),r,r,Path.Direction.CW);Path tail=new Path();float x=b.left+tip,y=b.top+body;tail.moveTo(b.left+center-half,y-1);tail.quadTo(b.left+center-half/2,y,x-1,b.bottom-2);tail.quadTo(x,b.bottom,x+1,b.bottom-2);tail.quadTo(b.left+center+half/2,y,b.left+center+half,y-1);tail.close();shape.op(tail,Path.Op.UNION);}
  public void draw(Canvas canvas){path();paint.setStyle(Paint.Style.FILL);paint.setColor(fill);canvas.drawPath(shape,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);paint.setColor(stroke);canvas.drawPath(shape,paint);}
  public void getOutline(Outline outline){Rect b=getBounds();outline.setRoundRect(b.left,b.top,b.right,b.top+body,radius);}
  public void setAlpha(int value){paint.setAlpha(value);}public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
}
