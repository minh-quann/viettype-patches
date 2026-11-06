package vn.honor.viettype;
import android.view.*;import android.widget.*;import android.os.Build;import android.util.TypedValue;
/** Fit two Vietnamese label lines inside the host's fixed tool tiles. */
public final class ToolGrid {
 static boolean aiTool(int id){
  switch(id){
   case 16: case 512: case 1024: case 2048: case 131072: case 1048576: case 33554432: case 67108864: case 536870912:
   case 2131297385: case 2131297386: case 2131297388: case 2131297392: case 2131297394:
   case 2131297399: case 2131297403: case 2131297404: case 2131297405: case 2131297407:
   case 2131297408: case 2131297409: case 2131297410: case 2131297422:
    return true;
   default: return false;
  }
 }
 public static void removeAiTools(java.util.List<?> tools){
  tools.removeIf(tool->{
   try{return aiTool(tool instanceof Integer?(Integer)tool:((Number)ClipboardExtras.call(tool,"c")).intValue());}
   catch(Exception e){return false;}
  });
 }
 public static void removeAiToolbarItems(Object result){
  try{
   removeAiTools((java.util.List<?>)ClipboardExtras.call(result,"j"));
   ((java.util.Map<?,?>)ClipboardExtras.call(result,"o")).keySet().removeIf(key->key instanceof Integer&&aiTool((Integer)key));
  }
  catch(Exception e){android.util.Log.w("VietType","Cannot filter AI toolbar",e);}
 }
 public static Object filterAiToolbarConfig(Object config){
  try{
   java.util.List<?> saved=(java.util.List<?>)ClipboardExtras.call(config,"getToolsList");
   java.util.List<Object> tools=new java.util.ArrayList<>(saved);
   removeAiTools(tools);
   boolean hasVoice=false;
   for(Object t:tools){
    try{
     int id=(t instanceof Number)?((Number)t).intValue():((Number)ClipboardExtras.call(t,"c")).intValue();
     if(id==4){hasVoice=true;break;}
    }catch(Exception ignored){}
   }
   if(!hasVoice){tools.add(0,Integer.valueOf(4));}
   if(tools.size()==saved.size()&&hasVoice)return config;
   Object builder=ClipboardExtras.call(config,"toBuilder");
   ClipboardExtras.call(builder,"clearTools");
   ClipboardExtras.call(builder,"addAllTools",new Class<?>[]{Iterable.class},tools);
   return ClipboardExtras.call(builder,"build");
  }catch(Exception e){
   android.util.Log.w("VietType","Cannot filter pinned AI tools",e);
   return config;
  }
 }
 public static void fit(View tile){TextView label;View icon;try{label=(TextView)ClipboardExtras.call(tile,"getTextTv");icon=(View)ClipboardExtras.call(tile,"getIconIv");}catch(Exception ignored){return;}fitParts(tile,label,icon);}
 public static void fitModel(Object model){try{View tile=(View)ClipboardExtras.call(model,"d");fitParts(tile,(TextView)tile.findViewById(2),tile.findViewById(1));}catch(Exception e){android.util.Log.e("VietType","Cannot fit native tool tile",e);}}
 static void fitParts(View tile,TextView label,View icon){if(label==null||icon==null||!(tile instanceof ViewGroup))return;FrameLayout frame=tile.findViewById(0x7e071011);if(frame==null){frame=new FrameLayout(tile.getContext());frame.setId(0x7e071011);tile.getViewTreeObserver().addOnPreDrawListener(()->{android.graphics.drawable.Drawable bg=tile.getBackground();if(bg!=null&&!(bg instanceof CircleBackground))tile.setBackground(new CircleBackground(bg,ClipboardExtras.dp(tile,44)));return true;});((ViewGroup)icon.getParent()).removeView(icon);((ViewGroup)label.getParent()).removeView(label);frame.addView(icon,new FrameLayout.LayoutParams(ClipboardExtras.dp(tile,30),ClipboardExtras.dp(tile,30),Gravity.TOP|Gravity.CENTER_HORIZONTAL));frame.addView(label,new FrameLayout.LayoutParams(-1,ClipboardExtras.dp(tile,32),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));((ViewGroup)tile).addView(frame,new ViewGroup.LayoutParams(-1,-1));}fitLabel(label);FrameLayout.LayoutParams labelParams=(FrameLayout.LayoutParams)label.getLayoutParams();labelParams.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;labelParams.topMargin=ClipboardExtras.dp(tile,46);labelParams.height=ViewGroup.LayoutParams.MATCH_PARENT;label.setLayoutParams(labelParams);tile.setMinimumHeight(ClipboardExtras.dp(tile,84));icon.setPadding(0,0,0,0);if(icon instanceof ImageView)((ImageView)icon).setScaleType(ImageView.ScaleType.FIT_CENTER);size(icon,ClipboardExtras.dp(tile,30),ClipboardExtras.dp(tile,30),ClipboardExtras.dp(tile,7),0,0);}
 static final class CircleBackground extends android.graphics.drawable.Drawable implements android.graphics.drawable.Drawable.Callback {
  final int diameter;final android.graphics.drawable.Drawable original;final android.graphics.Path path=new android.graphics.Path();
  CircleBackground(android.graphics.drawable.Drawable original,int diameter){this.diameter=diameter;this.original=original;original.setCallback(this);}
  public void draw(android.graphics.Canvas canvas){int save=canvas.save();path.reset();android.graphics.Rect b=getBounds();float size=Math.min(diameter,Math.min(b.width(),b.height()));path.addCircle(b.exactCenterX(),b.top+size/2,size/2,android.graphics.Path.Direction.CW);canvas.clipPath(path);original.draw(canvas);canvas.restoreToCount(save);}
  protected void onBoundsChange(android.graphics.Rect bounds){original.setBounds(bounds);}
  public boolean isStateful(){return original.isStateful();}protected boolean onStateChange(int[] state){return original.setState(state);}protected boolean onLevelChange(int level){return original.setLevel(level);}
  public void setAlpha(int alpha){original.setAlpha(alpha);}public void setColorFilter(android.graphics.ColorFilter filter){original.setColorFilter(filter);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
  public void invalidateDrawable(android.graphics.drawable.Drawable who){invalidateSelf();}public void scheduleDrawable(android.graphics.drawable.Drawable who,Runnable what,long when){scheduleSelf(what,when);}public void unscheduleDrawable(android.graphics.drawable.Drawable who,Runnable what){unscheduleSelf(what);}
 }
 static String shortName(String text){if(text.equals("Tùy chỉnh thanh công cụ"))return "Thanh công cụ";if(text.equals("Tạo ảnh từ văn bản"))return "Tạo ảnh chữ";if(text.equals("Chỉnh sửa văn bản"))return "Sửa văn bản";if(text.equals("Diễn đạt linh hoạt"))return "Diễn đạt";if(text.equals("Nhập chữ phồn thể"))return "Chữ phồn thể";return text;}
 static void fitLabel(TextView label){
  String full=label.getText().toString(),shorter=shortName(full);if(!shorter.equals(full)){label.setContentDescription(full);label.setText(shorter);}

  if(label.getMaxLines()!=2){label.setSingleLine(false);label.setMaxLines(2);}
  if(label.getEllipsize()!=null)label.setEllipsize(null);
  if(!label.getIncludeFontPadding())label.setIncludeFontPadding(true);
  if(label.getGravity()!=Gravity.CENTER)label.setGravity(Gravity.CENTER);
  if(label.getPaddingLeft()!=0||label.getPaddingTop()!=0||label.getPaddingRight()!=0||label.getPaddingBottom()!=0)label.setPadding(0,0,0,0);
  if(Build.VERSION.SDK_INT>=23)label.setBreakStrategy(0);
  if(Build.VERSION.SDK_INT>=26){int low=Math.round(9*label.getResources().getDisplayMetrics().scaledDensity),high=Math.round(12*label.getResources().getDisplayMetrics().scaledDensity);if(label.getAutoSizeTextType()!=1||label.getAutoSizeMinTextSize()!=low||label.getAutoSizeMaxTextSize()!=high)label.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,TypedValue.COMPLEX_UNIT_SP);}else{float px=11*label.getResources().getDisplayMetrics().scaledDensity;if(label.getTextSize()!=px)label.setTextSize(TypedValue.COMPLEX_UNIT_SP,11);}
  if(label.getLayoutParams()!=null&&label.getLayoutParams().height<=0){label.getLayoutParams().height=ClipboardExtras.dp(label,32);}
 
 }
 static void size(View view,int width,int height,int top,int bottom,int side){ViewGroup.LayoutParams p=view.getLayoutParams();if(p==null)return;boolean changed=p.width!=width||p.height!=height;p.width=width;p.height=height;if(p instanceof ViewGroup.MarginLayoutParams){ViewGroup.MarginLayoutParams m=(ViewGroup.MarginLayoutParams)p;changed|=m.topMargin!=top||m.bottomMargin!=bottom||m.leftMargin!=side||m.rightMargin!=side;m.topMargin=top;m.bottomMargin=bottom;m.leftMargin=side;m.rightMargin=side;m.setMarginStart(side);m.setMarginEnd(side);}if(changed)view.setLayoutParams(p);}
}
