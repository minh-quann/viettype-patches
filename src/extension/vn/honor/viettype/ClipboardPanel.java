package vn.honor.viettype;
import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;import android.os.*;import org.json.*;import java.util.*;import java.lang.ref.WeakReference;
/** One native list in the main clipboard tab, containing both text and archived images. */
public final class ClipboardPanel {
 static WeakReference<Binding> current=new WeakReference<>(null);static final Map<View,Binding> bindings=new WeakHashMap<>();static final java.util.concurrent.ExecutorService reader=java.util.concurrent.Executors.newSingleThreadExecutor();static final Handler main=new Handler(Looper.getMainLooper());static final Runnable update=()->{Binding b=current.get();if(b!=null)load(b,false);};
 static final class Binding {Object keyboard;View original;FrameLayout panel;ListView list;LinearLayout controls;FrameLayout content;TextView empty;Adapter adapter;int filter;boolean opened;int generation;final Map<String,Entry> selected=new LinkedHashMap<>();}
 static final class Entry {JSONObject record;boolean image;Entry(JSONObject r,boolean image){record=r;this.image=image;}String id(){return image?record.optString("path"):record.optString("key");}long date(){return record.optLong("date")*(image?1000:1);}boolean pinned(){return record.optBoolean("pinned");}}
 static List<Entry> entries(int filter){List<Entry> items=new ArrayList<>();for(JSONObject r:ClipboardHistory.list())if(filter!=2&&(filter!=3||r.optBoolean("pinned")))items.add(new Entry(r,false));JSONArray photos=ScreenshotStore.list();for(int i=0;i<photos.length();i++){JSONObject r=photos.optJSONObject(i);if(r!=null&&filter!=1&&(filter!=3||r.optBoolean("pinned")))items.add(new Entry(r,true));}items.sort((a,b)->{int pin=Boolean.compare(b.pinned(),a.pinned());return pin!=0?pin:Long.compare(b.date(),a.date());});return items;}
 public static void changed(){main.removeCallbacks(update);main.postDelayed(update,100);}
 public static void selectRequestedClipboard(Object keyboard, Bundle request) {
  if (request == null || request.getInt("target_tab_index", -1) != 0) return;
  try {
   int clipboard = ((Number) ClipboardExtras.field(keyboard, "I")).intValue();
   View tabs = (View) ClipboardExtras.call(keyboard, "getTabContainer");
   View clipboardTab = tabs.findViewById(clipboard);
   if (clipboardTab != null && !clipboardTab.isSelected()) {
    ClipboardExtras.call(keyboard, "O", new Class<?>[]{tabs.getClass(), int.class}, tabs, clipboard);
   }
  } catch (Exception e) {
   ClipboardExtras.error(e);
  }
 }
 static ViewGroup.LayoutParams params(ViewGroup.LayoutParams source){try{return (ViewGroup.LayoutParams)source.getClass().getConstructor(source.getClass()).newInstance(source);}catch(Exception e){return source;}}
 public static void attach(Object keyboard){if(!(keyboard instanceof View))return;View root=(View)keyboard;if(bindings.containsKey(root))return;try{View original=(View)ClipboardExtras.call(keyboard,"getClipboardListContainerRv");ViewGroup parent=(ViewGroup)original.getParent();Binding b=new Binding();b.keyboard=keyboard;b.original=original;b.panel=new FrameLayout(root.getContext());b.panel.setId(View.generateViewId());b.panel.setTag("buwin.clipboard.panel");b.content=new FrameLayout(root.getContext());b.panel.addView(b.content,new FrameLayout.LayoutParams(-1,-1));b.controls=new LinearLayout(root.getContext());b.controls.setGravity(Gravity.CENTER_VERTICAL);int gap=ClipboardExtras.dp(root,8);b.controls.setPadding(gap,0,gap,gap);b.controls.setVisibility(View.GONE);b.panel.addView(b.controls,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));b.list=new ListView(root.getContext());b.list.setDivider(null);b.list.setClipToPadding(false);int p=ClipboardExtras.dp(root,10);b.list.setPadding(p,0,p,p);b.adapter=new Adapter(b);b.list.setAdapter(b.adapter);b.content.addView(b.list,new FrameLayout.LayoutParams(-1,-1));b.empty=NativeSettings.text(root.getContext(),"Chưa có nội dung đã lưu.\nNội dung sao chép và ảnh chụp sẽ hiện ở đây.",14,PopupSkin.color(root,"ime_key_text_color",0xffeeeeee));b.empty.setGravity(Gravity.CENTER);b.empty.setPadding(p,p,p,p);b.content.addView(b.empty,new FrameLayout.LayoutParams(-1,-1));b.list.setEmptyView(b.empty);parent.addView(b.panel,parent instanceof LinearLayout?new LinearLayout.LayoutParams(-1,0,1):params(original.getLayoutParams()));bindings.put(root,b);current=new WeakReference<>(b);b.panel.setVisibility(View.GONE);root.getViewTreeObserver().addOnPreDrawListener(()->{sync(keyboard);return true;});root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){b.opened=false;v.post(()->sync(keyboard));}public void onViewDetachedFromWindow(View v){b.opened=false;}});root.post(()->sync(keyboard));}catch(Exception e){ClipboardExtras.error(e);}}
 static boolean selected(Binding b){try{return ((Number)ClipboardExtras.field(b.keyboard,"K")).intValue()==((Number)ClipboardExtras.field(b.keyboard,"I")).intValue();}catch(Exception e){return false;}}
 static void syncVisibility(Binding b){boolean on=selected(b)&&((View)b.keyboard).isShown();if(b.panel.getVisibility()!=(on?View.VISIBLE:View.GONE))b.panel.setVisibility(on?View.VISIBLE:View.GONE);if(!on){b.opened=false;if(!b.selected.isEmpty())finishSelection(b);return;}if(b.original.getVisibility()!=View.GONE)b.original.setVisibility(View.GONE);for(String name:new String[]{"C","D","E","F"})try{View v=(View)ClipboardExtras.field(b.keyboard,name);if(v!=null&&v.getVisibility()!=View.GONE)v.setVisibility(View.GONE);}catch(Exception ignored){}}
 public static void sync(Object keyboard){attach(keyboard);Binding b=keyboard instanceof View?bindings.get((View)keyboard):null;if(b==null)return;current=new WeakReference<>(b);syncVisibility(b);if(selected(b)&&!b.opened){b.opened=true;load(b,true);}}
 static void load(Binding b,boolean importing){final int generation=++b.generation,filter=b.filter;reader.execute(()->{try{if(ClipboardHistory.app==null)ClipboardHistory.app=ClipboardExtras.app;publish(b,entries(filter),generation,filter);if(importing){ClipboardHistory.importNative();ScreenshotStore.scan();publish(b,entries(filter),generation,filter);}}catch(Exception e){ClipboardExtras.error(e);main.post(()->{if(generation==b.generation)b.opened=false;});}});}
 static void publish(Binding b,List<Entry> items,int generation,int filter){main.post(()->{if(generation!=b.generation||filter!=b.filter)return;b.adapter.items=items;b.adapter.notifyDataSetChanged();b.list.requestLayout();b.empty.setText(filter==0?"Chưa có nội dung đã lưu.\nNội dung sao chép và ảnh chụp sẽ hiện ở đây.":"Không có mục phù hợp với bộ lọc.");});}
 static TextView control(Binding b,String label,boolean selected,Runnable click){View host=(View)b.keyboard;Context c=host.getContext();TextView button=NativeSettings.text(c,label,14,PopupSkin.color(host,"ime_key_text_color",-1));button.setGravity(Gravity.CENTER);button.setSingleLine(true);int p=ClipboardExtras.dp(host,8);button.setPadding(p,0,p,0);android.graphics.drawable.GradientDrawable bg=ClipboardExtras.pill(selected?PopupSkin.color(host,"ime_color_12",0xff555555):0x22444444);bg.setCornerRadius(ClipboardExtras.dp(host,18));button.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ClipboardExtras.dp(host,40),1);lp.setMarginEnd(ClipboardExtras.dp(host,6));b.controls.addView(button,lp);button.setOnClickListener(v->click.run());return button;}
 static void settings(View anchor){Context c=anchor.getContext();try{Class<?> activity=Class.forName("com.tencent.wetype.plugin.hld.reactnative.activity.SimpleReactActivity");c.startActivity(new Intent(c,activity).putExtra("bundleName","setup").putExtra("moduleName","SetupClipboard").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){ClipboardExtras.error(e);}}
 static void filters(Binding b){b.controls.removeAllViews();b.controls.setVisibility(View.VISIBLE);b.content.setPadding(0,ClipboardExtras.dp((View)b.keyboard,48),0,0);String[] names={"Tất cả","Văn bản","Ảnh","Đã ghim"};for(int i=0;i<names.length;i++){final int filter=i;control(b,names[i],i==b.filter,()->{b.filter=filter;filters(b);load(b,false);});}View host=(View)b.keyboard;ImageButton settings=new ImageButton(host.getContext());settings.setImageResource(2131231256);settings.setColorFilter(PopupSkin.color(host,"ime_key_text_color",-1));settings.setBackgroundColor(0);settings.setPadding(ClipboardExtras.dp(host,8),ClipboardExtras.dp(host,8),ClipboardExtras.dp(host,8),ClipboardExtras.dp(host,8));settings.setContentDescription("Cài đặt bảng tạm");b.controls.addView(settings,new LinearLayout.LayoutParams(ClipboardExtras.dp(host,40),ClipboardExtras.dp(host,40)));settings.setOnClickListener(v->settings(v));}
 static void menu(View anchor){Binding b=current.get();if(b==null)return;if(!b.selected.isEmpty()){finishSelection(b);return;}if(b.controls.getVisibility()==View.VISIBLE){b.controls.setVisibility(View.GONE);b.content.setPadding(0,0,0,0);}else filters(b);}
 static void pin(Entry e){ScreenshotStore.io.execute(()->{if(e.image)ScreenshotStore.pin(e.record.optString("path"));else ClipboardHistory.pin(e.record.optString("key"));changed();});}
 static void finishSelection(Binding b){
  b.selected.clear();b.controls.setVisibility(View.GONE);b.content.setPadding(0,0,0,0);
  b.adapter.notifyDataSetChanged();
 }
 static void batch(Binding b,boolean delete){
  List<Entry> items=new ArrayList<>(b.selected.values());
  finishSelection(b);
  ScreenshotStore.io.execute(()->{
   for(Entry e:items){
    applyItemAction(e, delete);
   }
   changed();
  });
 }
 static void applyItemAction(Entry entry, boolean delete) {
  if (delete) {
   if (entry.image) ScreenshotStore.remove(entry.id());
   else ClipboardHistory.remove(entry.id());
  } else {
   if (entry.image) ScreenshotStore.ensurePinned(entry.id());
   else ClipboardHistory.ensurePinned(entry.id());
  }
 }

 static final class SwipeRow extends LinearLayout {
  private final Binding binding;
  private final Entry entry;
  private final int slop, threshold;
  private final Paint reveal = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final ClipboardExtras.ActionIcon trash = new ClipboardExtras.ActionIcon("Xóa");
  private final ClipboardExtras.PinIcon pin = new ClipboardExtras.PinIcon(true);
  private float startX, startY;
  private boolean dragging, rejected;

  SwipeRow(Context context, Binding binding, Entry entry) {
   super(context);
   this.binding = binding;
   this.entry = entry;
   slop = ViewConfiguration.get(context).getScaledTouchSlop();
   threshold = ClipboardExtras.dp(this, 56);
  }

  @Override public boolean onInterceptTouchEvent(MotionEvent event) {
   switch (event.getActionMasked()) {
    case MotionEvent.ACTION_DOWN:
     resetSlide(false);
     startX = event.getX();
     startY = event.getY();
     dragging = false;
     rejected = !binding.selected.isEmpty();
     break;
    case MotionEvent.ACTION_MOVE:
     if (rejected || !binding.selected.isEmpty()) break;
     float dx = Math.abs(event.getX() - startX);
     float dy = Math.abs(event.getY() - startY);
     if (dy > slop && dy >= dx) rejected = true;
     if (dx > slop && dx > dy * 1.25f) {
      dragging = true;
      getParent().requestDisallowInterceptTouchEvent(true);
      slide(event.getX() - startX);
      return true;
     }
     break;
    case MotionEvent.ACTION_POINTER_DOWN:
     rejected = true;
     break;
   }
   return super.onInterceptTouchEvent(event);
  }

  @Override public boolean onTouchEvent(MotionEvent event) {
   if (!dragging) return super.onTouchEvent(event);
   float dx = event.getX() - startX;
   switch (event.getActionMasked()) {
    case MotionEvent.ACTION_MOVE:
     if (!rejected) slide(dx);
     break;
    case MotionEvent.ACTION_POINTER_DOWN:
     rejected = true;
     resetSlide(true);
     break;
    case MotionEvent.ACTION_UP:
     if (!rejected && binding.selected.isEmpty() && Math.abs(dx) >= threshold) {
      ScreenshotStore.io.execute(() -> {
       applyItemAction(entry, dx > 0);
       changed();
      });
     }
     // Fall through to clear the drag on release as well as cancellation.
    case MotionEvent.ACTION_CANCEL:
     resetSlide(true);
     dragging = false;
     break;
   }
   return true;
  }

  private void slide(float dx) {
   float limit = Math.min(getWidth(), threshold * 1.4f);
   getChildAt(0).setTranslationX(Math.max(-limit, Math.min(dx, limit)));
   invalidate();
  }

  private void resetSlide(boolean animate) {
   View row = getChildAt(0);
   row.animate().cancel();
   if (animate && row.getTranslationX() != 0) {
    row.animate().translationX(0).setDuration(140).setUpdateListener(animation -> invalidate()).start();
   } else {
    row.setTranslationX(0);
    invalidate();
   }
  }

  @Override protected void dispatchDraw(Canvas canvas) {
   View row = getChildAt(0);
   float dx = row.getTranslationX();
   if (dx != 0) {
    boolean delete = dx > 0;
    float edge = delete ? row.getLeft() : row.getRight();
    float left = delete ? edge : edge + dx;
    float right = delete ? edge + dx : edge;
    canvas.save();
    canvas.clipRect(left, row.getTop(), right, row.getBottom());
    boolean armed = Math.abs(dx) >= threshold;
    reveal.setColor(delete ? (armed ? 0x50ff484f : 0x28ff484f)
        : (armed ? 0x504da3ff : 0x284da3ff));
    float radius = ClipboardExtras.dp(this, 14);
    canvas.drawRoundRect(left, row.getTop(), right, row.getBottom(), radius, radius, reveal);
    android.graphics.drawable.Drawable icon = delete ? trash : pin;
    int half = ClipboardExtras.dp(this, 11);
    int centerX = Math.round((left + right) / 2);
    int centerY = (row.getTop() + row.getBottom()) / 2;
    icon.setBounds(centerX - half, centerY - half, centerX + half, centerY + half);
    icon.draw(canvas);
    canvas.restore();
   }
   super.dispatchDraw(canvas);
  }

 }

 static void select(Binding b,Entry e){
  if(b.selected.remove(e.id())==null)b.selected.put(e.id(),e);
  if(b.selected.isEmpty()){finishSelection(b);return;}
  b.controls.removeAllViews();b.controls.setVisibility(View.VISIBLE);
  b.content.setPadding(0,ClipboardExtras.dp((View)b.keyboard,48),0,0);
  control(b,"Ghim",false,()->batch(b,false));
  control(b,"Xóa ("+b.selected.size()+")",false,()->batch(b,true));
  control(b,"Hủy",false,()->finishSelection(b));
  b.adapter.notifyDataSetChanged();
 }
 static final android.util.LruCache<String,Bitmap> thumbnails=new android.util.LruCache<String,Bitmap>(8*1024*1024){protected int sizeOf(String key,Bitmap image){return image.getByteCount();}};
 static void thumbnail(ImageView view,String path){view.setTag(path);Bitmap cached=thumbnails.get(path);view.setImageBitmap(cached);if(cached!=null)return;ScreenshotStore.io.execute(()->{BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,options);options.inJustDecodeBounds=false;options.inSampleSize=1;while(options.outWidth/options.inSampleSize>512||options.outHeight/options.inSampleSize>512)options.inSampleSize*=2;Bitmap image=BitmapFactory.decodeFile(path,options);if(image!=null)thumbnails.put(path,image);main.post(()->{if(path.equals(view.getTag()))view.setImageBitmap(image);});});}
 static final class SelectionMark extends android.graphics.drawable.Drawable {
  final boolean checked;
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  SelectionMark(boolean checked){this.checked=checked;}
  public void draw(Canvas canvas){
   Rect bounds=getBounds();float x=bounds.exactCenterX(),y=bounds.exactCenterY(),r=Math.min(bounds.width(),bounds.height())*.46f;
   paint.setColor(0xff23c891);paint.setStrokeWidth(r*.18f);paint.setStyle(checked?Paint.Style.FILL:Paint.Style.STROKE);
   canvas.drawCircle(x,y,r*.88f,paint);
   if(checked){paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);Path tick=new Path();tick.moveTo(x-r*.43f,y);tick.lineTo(x-r*.12f,y+r*.30f);tick.lineTo(x+r*.46f,y-r*.32f);canvas.drawPath(tick,paint);}
  }
  public void setAlpha(int alpha){}
  public void setColorFilter(ColorFilter filter){}
  public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
 static final class Adapter extends BaseAdapter {Binding binding;List<Entry> items=new ArrayList<>();Adapter(Binding b){binding=b;}public int getCount(){return items.size();}public Object getItem(int p){return items.get(p);}public long getItemId(int p){return p;}public View getView(int position,View reused,ViewGroup parent){Entry e=items.get(position);Context c=parent.getContext();LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);int p=ClipboardExtras.dp(parent,12);row.setPadding(p,p,p,p);boolean dark=PopupSkin.dark(parent);android.graphics.drawable.GradientDrawable bg=ClipboardExtras.pill(dark?0x22444444:0x22777777);bg.setCornerRadius(ClipboardExtras.dp(parent,16));row.setBackground(bg);LinearLayout outer=new SwipeRow(c,binding,e);outer.setPadding(0,0,0,ClipboardExtras.dp(parent,8));outer.addView(row,new LinearLayout.LayoutParams(-1,-2));
  if(e.image){ImageView image=new ImageView(c);image.setScaleType(ImageView.ScaleType.FIT_CENTER);int size=ClipboardExtras.dp(parent,76);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(size,size);ip.setMarginEnd(p);row.addView(image,ip);thumbnail(image,e.record.optString("path"));}
  LinearLayout labels=new LinearLayout(c);labels.setOrientation(1);TextView body=NativeSettings.text(c,e.image?"Ảnh chụp màn hình":e.record.optString("text"),15,PopupSkin.color(parent,"ime_key_text_color",0xffeeeeee));body.setMaxLines(4);body.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(body);TextView date=NativeSettings.text(c,android.text.format.DateFormat.format("dd/MM HH:mm",e.date()).toString(),11,PopupSkin.secondary(parent));date.setPadding(0,p/2,0,0);labels.addView(date);row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));ImageButton pin=new ImageButton(c);pin.setImageDrawable(new ClipboardExtras.PinIcon(e.pinned()));pin.setPadding(p,p,p,p);pin.setBackgroundColor(0);pin.setContentDescription(e.pinned()?"Bỏ ghim":"Ghim");row.addView(pin,new LinearLayout.LayoutParams(ClipboardExtras.dp(parent,44),ClipboardExtras.dp(parent,44)));if(!binding.selected.isEmpty()){
   pin.setImageDrawable(new SelectionMark(binding.selected.containsKey(e.id())));
   pin.setContentDescription(binding.selected.containsKey(e.id())?"Bỏ chọn":"Chọn");
  }
  pin.setOnClickListener(v->{if(binding.selected.isEmpty())pin(e);else select(binding,e);});
  row.setOnLongClickListener(v->{select(binding,e);return true;});
  row.setOnClickListener(v->{if(!binding.selected.isEmpty()){select(binding,e);return;}if(e.image)ClipboardExtras.pasteImage(e.record);else Vietnamese.commitClipboard(e.record.optString("text"));});return outer;}}
}
