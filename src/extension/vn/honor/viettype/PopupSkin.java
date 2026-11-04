package vn.honor.viettype;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.Drawable;import android.view.View;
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
 public static boolean clearAllIcon(int icon) { return icon == 2131231198; }

 public static int actionWidth(Object popup) {
  if (!(popup instanceof View)) return 0;
  try {
   View view = (View) popup;
   String type = String.valueOf(ClipboardExtras.call(popup, "getFloatViewType"));
   if (type.equals("CLEAR_ALL")) return ClipboardExtras.dp(view, 42);
   if (type.equals("RECALL")) {
    Paint paint = new Paint(3);
    paint.setTextSize(15 * view.getResources().getDisplayMetrics().scaledDensity);
    return Math.max(ClipboardExtras.dp(view, 96),
        (int) Math.ceil(paint.measureText("Hoàn tác")) + ClipboardExtras.dp(view, 52));
   }
  } catch (Exception ignored) {}
  return 0;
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
   int margin = ClipboardExtras.dp(view, 6);
   int left = view.getLeft(), top = view.getTop();
   if (type.equals("CLEAR_ALL")) {
    Rect anchor = (Rect) ClipboardExtras.call(object, "getAnchorBounds");
    if (anchor != null) {
     int[] position = new int[2];
     parent.getLocationInWindow(position);
     left = anchor.right - position[0] - view.getWidth();
     top = anchor.top - position[1] - view.getHeight() - margin;
    }
    View icon = view.findViewById(3);
    if (icon != null) {
     int[] iconPosition = new int[2], popupPosition = new int[2];
     icon.getLocationInWindow(iconPosition);
     view.getLocationInWindow(popupPosition);
     icon.setTranslationX(icon.getTranslationX()
         + popupPosition[0] + (view.getWidth() - icon.getWidth()) / 2f - iconPosition[0]);
    }
    view.setContentDescription("Vuốt lên để xóa tất cả");
   }
   int x = Math.max(margin, Math.min(left, parent.getWidth() - view.getWidth() - margin));
   int y = Math.max(margin, Math.min(top, parent.getHeight() - view.getHeight() - margin));
   view.setTranslationX(x - view.getLeft());
   view.setTranslationY(y - view.getTop());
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
