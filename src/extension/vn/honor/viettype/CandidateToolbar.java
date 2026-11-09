package vn.honor.viettype;
import android.view.*;
import android.widget.*;
import java.util.*;
/** Preserve the host controls and center the host's self-drawn candidate row. */
public final class CandidateToolbar {
 static final Map<View,State> states=new WeakHashMap<>();
 // Locked native icon geometry per candidate view: {cx, left, top, centerY, normalW, normalH}; survives hide().
 static final Map<View,int[]> geometry=new WeakHashMap<>();
 static final class State {
  android.animation.ValueAnimator transition;
  Map<String, CandidateWordMotion> wordMotions = Collections.emptyMap();
  float motionProgress = 1f;
  View logo,scroll,image,close; ViewGroup parent; ViewGroup.LayoutParams params,imageParams,scrollParams;
  int index; View.OnLayoutChangeListener layout,closeLayout,imageLayout; int imageCx=-1;int start, imageLeft, imageTop, centerY=-1;
 }
 public static void show(View candidate){try{
  View logo=(View)ClipboardExtras.call(candidate,"getLogoContainerRl");
  ViewGroup normal=(ViewGroup)ClipboardExtras.call(candidate,"getNormalContainerRl");
  View scroll=(View)ClipboardExtras.call(candidate,"getAssociationContainerRv");
  State state=states.get(candidate);
  if(state==null){
   state=new State();state.logo=logo;state.parent=(ViewGroup)logo.getParent();
   state.index=state.parent.indexOfChild(logo);state.params=logo.getLayoutParams();
   state.scroll=scroll;state.scrollParams=scroll.getLayoutParams();
   state.image=(View)ClipboardExtras.call(candidate,"getLogoIv");state.imageParams=state.image.getLayoutParams();
   // Measure the native icon only from a settled native layout; right after hide() the restored
   // params are not laid out yet, and measuring then made the row jump up/down between shows.
   int[] g=geometry.get(candidate);
   boolean settled=!normal.isLayoutRequested()&&!state.image.isLayoutRequested()&&!state.parent.isLayoutRequested()&&state.image.getTranslationX()==0;
   if(settled&&state.image.getWidth()>0&&state.image.getHeight()>0&&(g==null||g[4]!=normal.getWidth()||g[5]!=normal.getHeight())){android.graphics.Rect imageBounds=new android.graphics.Rect(0,0,state.image.getWidth(),state.image.getHeight()),normalBounds=new android.graphics.Rect(0,0,normal.getWidth(),normal.getHeight());((ViewGroup)candidate).offsetDescendantRectToMyCoords(state.image,imageBounds);((ViewGroup)candidate).offsetDescendantRectToMyCoords(normal,normalBounds);g=new int[]{imageBounds.centerX(),imageBounds.left-normalBounds.left,imageBounds.top-normalBounds.top,imageBounds.centerY()-normalBounds.top,normal.getWidth(),normal.getHeight()};geometry.put(candidate,g);}
   if(g!=null){state.imageCx=g[0];state.imageLeft=g[1];state.imageTop=g[2];state.centerY=g[3];}
   states.put(candidate,state);
   state.start=Math.max(logo.getWidth(),state.params.width);if(state.start<=0)state.start=ClipboardExtras.dp(logo,56);
   final State saved=state;state.layout=(v,l,t,r,b,ol,ot,or,ob)->center(scroll,saved.start,saved.centerY);
   scroll.addOnLayoutChangeListener(state.layout);
   state.imageLayout=(v,l,t,r,b,ol,ot,or,ob)->alignImage(candidate,saved);state.image.addOnLayoutChangeListener(state.imageLayout);normal.addOnLayoutChangeListener(state.imageLayout);state.image.post(()->alignImage(candidate,saved));
  }
  if(logo.getParent()!=normal){
   ((ViewGroup)logo.getParent()).removeView(logo);
   RelativeLayout.LayoutParams p=new RelativeLayout.LayoutParams(state.start,-1);
   p.addRule(RelativeLayout.ALIGN_PARENT_START);normal.addView(logo,p);
   // Keep the native icon dimensions and centering, including its circular artwork.
   RelativeLayout.LayoutParams icon=new RelativeLayout.LayoutParams(state.imageParams.width,state.imageParams.height);if(state.centerY>=0){icon.addRule(RelativeLayout.ALIGN_PARENT_TOP);icon.addRule(RelativeLayout.ALIGN_PARENT_LEFT);icon.leftMargin=state.imageLeft-normal.getPaddingLeft()-logo.getPaddingLeft();icon.topMargin=state.imageTop-normal.getPaddingTop()-logo.getPaddingTop();}else icon.addRule(RelativeLayout.CENTER_IN_PARENT);state.image.setLayoutParams(icon);
  }
  try{View close=(View)ClipboardExtras.call(candidate,"getCloseCandidateIv");if(state.close==null){state.close=close;final State saved=state;state.closeLayout=(v,l,t,r,b,ol,ot,or,ob)->alignClose(candidate,saved);close.addOnLayoutChangeListener(state.closeLayout);close.post(()->alignClose(candidate,saved));}close.setContentDescription("Đóng gợi ý từ");close.setOnClickListener(v->Vietnamese.dismissSuggestions());close.setBackground(new CloseCircle());ViewGroup.LayoutParams closeParams=close.getLayoutParams();int diameter=state.imageParams.width;if(diameter>0&&(closeParams.width!=diameter||closeParams.height!=diameter)){closeParams.width=closeParams.height=diameter;close.setLayoutParams(closeParams);int pad=Math.max(0,diameter/10);close.setPadding(pad,pad,pad,pad);}if(close instanceof ImageView)((ImageView)close).setColorFilter(android.graphics.Color.WHITE,android.graphics.PorterDuff.Mode.SRC_IN);}catch(Exception ignored){}
  logo.setVisibility(View.VISIBLE);logo.setAlpha(1);state.image.setAlpha(1);state.image.setVisibility(View.VISIBLE);if(state.image instanceof ImageView){((ImageView)state.image).setImageAlpha(255);((ImageView)state.image).setColorFilter(android.graphics.Color.WHITE,android.graphics.PorterDuff.Mode.SRC_IN);}center(scroll,state.start,state.centerY);
 }catch(Exception e){android.util.Log.e("VietType","Cannot preserve candidate function button",e);}}
 public static void bindClipboardDismiss(View candidate) {
  try {
   View close = (View) ClipboardExtras.call(candidate, "getCloseCandidateIv");
   View right = (View) ClipboardExtras.call(candidate, "getRightContainerLl");
   close.setContentDescription("Đóng gợi ý bảng tạm");
   close.setOnClickListener(v -> Vietnamese.dismissClipboardSuggestion((View.OnClickListener) candidate, right));
  } catch (Exception e) {
   android.util.Log.w("VietType", "Cannot bind clipboard dismiss button", e);
  }
 }
 /** Draw each native candidate root once, using the viewport instead of nested CJK layout offsets. */
 public static boolean drawCandidate(Object root,android.content.Context context,android.graphics.Canvas canvas,android.graphics.Rect parent){
  if(!Vietnamese.active())return false;try{
   if(((Number)ClipboardExtras.call(root,"n")).intValue()!=ClipboardExtras.id("candidate_item_root"))return false;
   View host=(View)ClipboardExtras.call(root,"t");
   State owner = null;
   for (State state : states.values()) if (state.scroll == host) { owner = state; break; }
   if (owner == null || host.getHeight() <= 0) return false;
   Object node=ClipboardExtras.call(root,"f",new Class<?>[]{int.class},ClipboardExtras.id("candidate_item_text"));if(node==null)return false;
   android.graphics.Rect bounds=(android.graphics.Rect)ClipboardExtras.call(root,"v",new Class<?>[]{android.graphics.Rect.class},parent);
   android.text.TextPaint paint=(android.text.TextPaint)ClipboardExtras.call(node,"o0");paint.setColor(((Number)ClipboardExtras.call(node,"m0")).intValue());
   String text = ClipboardExtras.call(node, "n0").toString();
   drawTransition(canvas, text, paint, bounds, host.getHeight(), owner);
   return true;
  }catch(Exception e){return false;}
 }
 public static int slotWidth(Object root,int original){
  int count=Vietnamese.candidateCount();
  if(!Vietnamese.active()||count<1||count>3)return original;
  try{
   if(((Number)ClipboardExtras.call(root,"n")).intValue()!=ClipboardExtras.id("candidate_item_root"))return original;
   View host=(View)ClipboardExtras.call(root,"t");
   for(State state:states.values())if(state.scroll==host&&host.getWidth()>0){
    int width=(host.getWidth()-host.getPaddingLeft()-host.getPaddingRight())/count;
    return width>0?width:original;
   }
  }catch(Exception ignored){}
  return original;
 }
 static void drawWord(android.graphics.Canvas canvas,String text,android.text.TextPaint paint,android.graphics.Rect bounds,int height){canvas.drawText(text,bounds.exactCenterX()-paint.measureText(text)/2,height/2f-(paint.ascent()+paint.descent())/2,paint);}
 public static void bindItem(Object holder,Object item){if(!Vietnamese.active())return;try{Object root=ClipboardExtras.call(holder,"b");View host=(View)ClipboardExtras.call(root,"t");boolean owned=false;for(State state:states.values())if(state.scroll==host){owned=true;break;}
  // Initial binding may precede toolbar.show; only the native association adapter uses kind 0.
  if(!owned&&((Number)ClipboardExtras.field(holder,"d")).intValue()!=0)return;
  Object node=ClipboardExtras.call(root,"f",new Class<?>[]{int.class},ClipboardExtras.id("candidate_item_text"));String text=String.valueOf(item.getClass().getField("text").get(item));ClipboardExtras.call(node,"q0",new Class<?>[]{CharSequence.class},text);
 }catch(Exception ignored){}}
 static void alignImage(View candidate,State state){if(states.get(candidate)!=state||state.imageCx<0)return;try{android.graphics.Rect r=new android.graphics.Rect(0,0,state.image.getWidth(),state.image.getHeight());((ViewGroup)candidate).offsetDescendantRectToMyCoords(state.image,r);state.image.setTranslationX(state.imageCx-r.centerX());alignClose(candidate,state);}catch(Exception ignored){}}
 static void alignClose(View candidate,State state){if(state.close==null||state.centerY<0||state.image.getWidth()==0)return;try{android.graphics.Rect icon=new android.graphics.Rect(0,0,state.image.getWidth(),state.image.getHeight()),close=new android.graphics.Rect(0,0,state.close.getWidth(),state.close.getHeight());((ViewGroup)candidate).offsetDescendantRectToMyCoords(state.image,icon);((ViewGroup)candidate).offsetDescendantRectToMyCoords(state.close,close);state.close.setTranslationX(candidate.getWidth()-icon.centerX()-state.image.getTranslationX()-close.centerX());state.close.setTranslationY(icon.centerY()-close.centerY());}catch(Exception ignored){}}
 static final class CloseCircle extends android.graphics.drawable.Drawable {
  final android.graphics.Paint paint=new android.graphics.Paint(3);
  public void draw(android.graphics.Canvas c){android.graphics.Rect r=getBounds();paint.setColor(0x22ffffff);c.drawCircle(r.exactCenterX(),r.exactCenterY(),Math.min(r.width(),r.height())/2f,paint);}
  public void setAlpha(int a){paint.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){paint.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 }
 static void center(View scroll,int start,int centerY){try{
  int height=0;
  List<?> children=(List<?>)ClipboardExtras.call(scroll,"getMChildSelfDrawViews");
  if(!children.isEmpty())height=(Integer)ClipboardExtras.call(children.get(0),"m");
  if(height<=0){Class<?> constants=Class.forName("vj.a");Object value=constants.getField("a").get(null);int units=(Integer)ClipboardExtras.call(value,"S0");height=(Integer)Class.forName("com.tencent.wetype.plugin.hld.utils.i3").getMethod("d0",int.class).invoke(null,units);}
  RelativeLayout.LayoutParams old=(RelativeLayout.LayoutParams)scroll.getLayoutParams();
  int top=centerY<0?0:Math.max(0,centerY-height/2);if(old.height==height&&old.getMarginStart()==start&&(centerY<0?old.getRule(RelativeLayout.CENTER_VERTICAL)!=0:old.getRule(RelativeLayout.ALIGN_PARENT_TOP)!=0&&old.topMargin==top))return;
  RelativeLayout.LayoutParams p=new RelativeLayout.LayoutParams(old);p.height=height;p.setMarginStart(start);
  for(int rule:new int[]{RelativeLayout.ALIGN_PARENT_TOP,RelativeLayout.ALIGN_PARENT_BOTTOM,RelativeLayout.ABOVE,RelativeLayout.BELOW,RelativeLayout.ALIGN_TOP,RelativeLayout.ALIGN_BOTTOM})p.removeRule(rule);
  p.removeRule(RelativeLayout.CENTER_VERTICAL);p.topMargin=top;p.bottomMargin=0;p.addRule(centerY<0?RelativeLayout.CENTER_VERTICAL:RelativeLayout.ALIGN_PARENT_TOP);scroll.setLayoutParams(p);
 }catch(Exception e){android.util.Log.e("VietType","Cannot center native candidates",e);}}
 static void drawTransition(android.graphics.Canvas canvas, String text, android.text.TextPaint paint,
                            android.graphics.Rect bounds, int height, State state) {
  CandidateWordMotion motion = state.wordMotions.get(text);
  if (motion == null || state.motionProgress >= 1f) {
   drawWord(canvas, text, paint, bounds, height);
   return;
  }
  int saved = canvas.save();
  try {
   canvas.clipRect(bounds.left - motion.clipExpansion, 0, bounds.right + motion.clipExpansion, height);
   float baseline = height / 2f - (paint.ascent() + paint.descent()) / 2f;
   motion.draw(canvas, paint, bounds.exactCenterX(), baseline, state.motionProgress);
  } finally {
   canvas.restoreToCount(saved);
  }
 }

 static void animateChanges(View candidate, List<String> previous, List<String> words) {
  State state = states.get(candidate);
  if (state == null || previous.isEmpty()) return;
  Map<String, CandidateWordMotion> motions = new HashMap<>();
  int width = state.scroll.getWidth() - state.scroll.getPaddingLeft() - state.scroll.getPaddingRight();
  float cellDelta = width / (float) previous.size() - width / (float) words.size();
  for (int slot = 0; slot < words.size(); slot++) {
   String old = slot < previous.size() ? previous.get(slot) : "";
   String word = words.get(slot);
   CandidateWordMotion ongoing = state.wordMotions.get(old);
   float offset = slot < previous.size() ? (slot + .5f) * cellDelta : 0;
   CandidateWordMotion motion = ongoing == null ? new CandidateWordMotion(old, word, offset)
       : ongoing.retarget(word, state.motionProgress, offset);
   if (!motion.isStatic()) motions.put(word, motion);
  }
  if (state.transition != null) state.transition.cancel();
  if (motions.isEmpty()) return;
  state.wordMotions = motions;
  state.motionProgress = 0f;
  android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
  state.transition = animator;
  animator.setDuration(180);
  animator.setInterpolator(new android.view.animation.LinearInterpolator());
  animator.addUpdateListener(animation -> {
   state.motionProgress = (Float) animation.getAnimatedValue();
   state.scroll.invalidate();
  });
  animator.addListener(new android.animation.AnimatorListenerAdapter() {
   @Override public void onAnimationEnd(android.animation.Animator animation) {
    state.transition = null;
    state.motionProgress = 1f;
    state.wordMotions = Collections.emptyMap();
    state.scroll.invalidate();
   }
  });
  animator.start();
 }
 public static void clearHostPreedit(View candidate){for(String getter:new String[]{"getStrikeTv","getPendingInputSuffixTv"})try{Object text=ClipboardExtras.call(candidate,getter);if(text instanceof TextView)((TextView)text).setText("");}catch(Exception ignored){}try{((View)ClipboardExtras.call(candidate,"getStrikeContainerRl")).setVisibility(View.GONE);}catch(Exception ignored){}}
 public static void tint(View candidate){try{View image=(View)ClipboardExtras.call(candidate,"getLogoIv");image.setAlpha(1);if(image instanceof ImageView){((ImageView)image).setImageAlpha(255);((ImageView)image).setColorFilter(android.graphics.Color.WHITE,android.graphics.PorterDuff.Mode.SRC_IN);}}catch(Exception ignored){}}
 public static void hide(View candidate){State state=states.remove(candidate);if(state==null)return;if(state.transition!=null)state.transition.cancel();try{
  state.image.removeOnLayoutChangeListener(state.imageLayout);try{((View)ClipboardExtras.call(candidate,"getNormalContainerRl")).removeOnLayoutChangeListener(state.imageLayout);}catch(Exception ignored){}state.image.setTranslationX(0);
  if(state.close!=null){state.close.removeOnLayoutChangeListener(state.closeLayout);state.close.setTranslationX(0);state.close.setTranslationY(0);}
  state.scroll.removeOnLayoutChangeListener(state.layout);state.scroll.setLayoutParams(state.scrollParams);
  state.image.setLayoutParams(state.imageParams);((ViewGroup)state.logo.getParent()).removeView(state.logo);
  state.parent.addView(state.logo,Math.min(state.index,state.parent.getChildCount()),state.params);
 }catch(Exception ignored){}}
}
