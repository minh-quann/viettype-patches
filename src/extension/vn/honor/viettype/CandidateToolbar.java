package vn.honor.viettype;
import android.view.*;
import android.widget.*;
import java.util.*;
/** Preserve the host controls and center the host's self-drawn candidate row. */
public final class CandidateToolbar {
 static final Map<View,State> states=new WeakHashMap<>();
 static final class State {
  View logo,scroll,image; ViewGroup parent; ViewGroup.LayoutParams params,imageParams,scrollParams;
  int index; View.OnLayoutChangeListener layout; ViewGroup.LayoutParams candidateParams;int originalHeight;
 }
 public static void show(View candidate){try{
  View logo=(View)ClipboardExtras.call(candidate,"getLogoContainerRl");
  ViewGroup normal=(ViewGroup)ClipboardExtras.call(candidate,"getNormalContainerRl");
  View scroll=(View)ClipboardExtras.call(candidate,"getAssociationContainerRv");
  State state=states.get(candidate);
  if(state==null){
   state=new State();state.candidateParams=candidate.getLayoutParams();state.originalHeight=state.candidateParams==null?-1:state.candidateParams.height;state.logo=logo;state.parent=(ViewGroup)logo.getParent();
   state.index=state.parent.indexOfChild(logo);state.params=logo.getLayoutParams();
   state.scroll=scroll;state.scrollParams=scroll.getLayoutParams();
   state.image=(View)ClipboardExtras.call(candidate,"getLogoIv");state.imageParams=state.image.getLayoutParams();
   states.put(candidate,state);
   state.layout=(v,l,t,r,b,ol,ot,or,ob)->center(scroll);
   scroll.addOnLayoutChangeListener(state.layout);
  }
  if(logo.getParent()!=normal){
   ((ViewGroup)logo.getParent()).removeView(logo);
   RelativeLayout.LayoutParams p=new RelativeLayout.LayoutParams(ClipboardExtras.dp(logo,48),-1);
   p.addRule(RelativeLayout.ALIGN_PARENT_START);normal.addView(logo,p);
   RelativeLayout.LayoutParams icon=new RelativeLayout.LayoutParams(Math.max(ClipboardExtras.dp(logo,32),state.imageParams.width),Math.max(ClipboardExtras.dp(logo,32),state.imageParams.height));
   icon.addRule(RelativeLayout.CENTER_IN_PARENT);state.image.setLayoutParams(icon);
  }
  try{((View)ClipboardExtras.call(candidate,"getCloseCandidateIv")).setOnClickListener(v->Vietnamese.dismissSuggestions());}catch(Exception ignored){}
  compact(candidate,state);
  logo.setVisibility(View.VISIBLE);logo.setAlpha(1);state.image.setAlpha(1);if(state.image instanceof ImageView){((ImageView)state.image).setImageAlpha(255);((ImageView)state.image).setColorFilter(android.graphics.Color.WHITE,android.graphics.PorterDuff.Mode.SRC_IN);}center(scroll);
 }catch(Exception e){android.util.Log.e("VietType","Cannot preserve candidate function button",e);}}
 public static boolean drawText(Object node,android.content.Context context,android.graphics.Canvas canvas,android.graphics.Rect rect){if(!Vietnamese.active())return false;try{if(((Number)ClipboardExtras.call(node,"n")).intValue()!=ClipboardExtras.id("candidate_item_text"))return false;android.graphics.Rect content=(android.graphics.Rect)ClipboardExtras.call(node,"l",new Class<?>[]{android.graphics.Rect.class},rect);String text=ClipboardExtras.call(node,"n0").toString();android.text.TextPaint paint=(android.text.TextPaint)ClipboardExtras.call(node,"o0");paint.setColor(((Number)ClipboardExtras.call(node,"m0")).intValue());canvas.drawText(text,content.exactCenterX()-paint.measureText(text)/2,content.exactCenterY()-(paint.ascent()+paint.descent())/2,paint);return true;}catch(Exception e){return false;}}
 static void compact(View view,State state){ViewGroup.LayoutParams p=view.getLayoutParams();if(p==null)return;if(state.originalHeight<=0&&view.getHeight()>0)state.originalHeight=view.getHeight();int original=state.originalHeight;if(original<=0)return;int height=Math.max(ClipboardExtras.dp(view,40),original-ClipboardExtras.dp(view,4));if(p.height!=height){p.height=height;view.setLayoutParams(p);}}
 static void center(View scroll){try{
  int height=0;
  List<?> children=(List<?>)ClipboardExtras.call(scroll,"getMChildSelfDrawViews");
  if(!children.isEmpty())height=(Integer)ClipboardExtras.call(children.get(0),"m");
  if(height<=0){Class<?> constants=Class.forName("vj.a");Object value=constants.getField("a").get(null);int units=(Integer)ClipboardExtras.call(value,"S0");height=(Integer)Class.forName("com.tencent.wetype.plugin.hld.utils.i3").getMethod("d0",int.class).invoke(null,units);}
  RelativeLayout.LayoutParams old=(RelativeLayout.LayoutParams)scroll.getLayoutParams();
  int start=ClipboardExtras.dp(scroll,48);
  if(old.height==height&&old.getMarginStart()==start&&old.getRule(RelativeLayout.CENTER_VERTICAL)!=0)return;
  RelativeLayout.LayoutParams p=new RelativeLayout.LayoutParams(old);p.height=height;p.setMarginStart(start);
  for(int rule:new int[]{RelativeLayout.ALIGN_PARENT_TOP,RelativeLayout.ALIGN_PARENT_BOTTOM,RelativeLayout.ABOVE,RelativeLayout.BELOW,RelativeLayout.ALIGN_TOP,RelativeLayout.ALIGN_BOTTOM})p.removeRule(rule);
  p.topMargin=p.bottomMargin=0;p.addRule(RelativeLayout.CENTER_VERTICAL);scroll.setLayoutParams(p);
 }catch(Exception e){android.util.Log.e("VietType","Cannot center native candidates",e);}}
 public static void clearHostPreedit(View candidate){for(String getter:new String[]{"getStrikeTv","getPendingInputSuffixTv"})try{Object text=ClipboardExtras.call(candidate,getter);if(text instanceof TextView)((TextView)text).setText("");}catch(Exception ignored){}try{((View)ClipboardExtras.call(candidate,"getStrikeContainerRl")).setVisibility(View.GONE);}catch(Exception ignored){}}
 public static void tint(View candidate){try{View image=(View)ClipboardExtras.call(candidate,"getLogoIv");image.setAlpha(1);if(image instanceof ImageView){((ImageView)image).setImageAlpha(255);((ImageView)image).setColorFilter(android.graphics.Color.WHITE,android.graphics.PorterDuff.Mode.SRC_IN);}}catch(Exception ignored){}}
 public static void hide(View candidate){State state=states.remove(candidate);if(state==null)return;try{
  if(state.candidateParams!=null&&state.originalHeight>0){state.candidateParams.height=state.originalHeight;candidate.setLayoutParams(state.candidateParams);}
  state.scroll.removeOnLayoutChangeListener(state.layout);state.scroll.setLayoutParams(state.scrollParams);
  state.image.setLayoutParams(state.imageParams);((ViewGroup)state.logo.getParent()).removeView(state.logo);
  state.parent.addView(state.logo,Math.min(state.index,state.parent.getChildCount()),state.params);
 }catch(Exception ignored){}}
}
