package vn.honor.viettype;

import android.view.*;
import android.inputmethodservice.InputMethodService;
import java.util.WeakHashMap;

/** Observe the native toolbar stream; cancel its click before hiding the IME. */
public final class ToolbarSwipe {
 static final WeakHashMap<View,Gesture> gestures=new WeakHashMap<>();
 static boolean forwarding;
 static final class Gesture {float x,y;int pointer;boolean eligible,claimed;}
 public static boolean enabled(android.content.Context context){return context.getSharedPreferences("buwin_input_options",0).getBoolean("swipe_down_hide",true);}
 static boolean inToolbar(View candidate,MotionEvent e){try{
  View normal=(View)ClipboardExtras.call(candidate,"getNormalContainerRl");android.graphics.Rect bounds=new android.graphics.Rect(0,0,normal.getWidth(),normal.getHeight());((ViewGroup)candidate).offsetDescendantRectToMyCoords(normal,bounds);
  if(normal.getVisibility()==View.VISIBLE&&bounds.contains((int)e.getX(),(int)e.getY()))return true;
  // The host hides normal_container_rl while its idle toolbar is visible.
  View logo=(View)ClipboardExtras.call(candidate,"getLogoIv");if(!logo.isShown()||logo.getHeight()<=0)return false;
  bounds.set(0,0,logo.getWidth(),logo.getHeight());((ViewGroup)candidate).offsetDescendantRectToMyCoords(logo,bounds);int half=Math.max(ClipboardExtras.dp(candidate,24),bounds.height()/2);
  return e.getX()>=0&&e.getX()<candidate.getWidth()&&Math.abs(e.getY()-bounds.centerY())<=half;
 }catch(Exception ignored){return false;}}

 public static boolean touch(View candidate,MotionEvent e){
  if(forwarding)return false;
  int action=e.getActionMasked();Gesture g=gestures.get(candidate);
  if(action==MotionEvent.ACTION_DOWN){g=new Gesture();g.x=e.getX();g.y=e.getY();g.pointer=e.getPointerId(0);g.eligible=enabled(candidate.getContext())&&inToolbar(candidate,e);gestures.put(candidate,g);if(g.eligible){forwarding=true;try{candidate.dispatchTouchEvent(e);}finally{forwarding=false;}return true;}return false;}
  if(g==null)return false;
  if(g.claimed){if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)gestures.remove(candidate);return true;}
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){gestures.remove(candidate);return false;}
  if(e.getPointerCount()!=1||e.getPointerId(0)!=g.pointer||!enabled(candidate.getContext()))g.eligible=false;
  if(!g.eligible||action!=MotionEvent.ACTION_MOVE)return false;
  float dx=e.getX()-g.x,dy=e.getY()-g.y;int slop=ViewConfiguration.get(candidate.getContext()).getScaledTouchSlop();
  if(Math.abs(dx)>Math.max(slop*2,ClipboardExtras.dp(candidate,20))&&Math.abs(dx)>Math.abs(dy))g.eligible=false;
  if(!g.eligible||dy<Math.max(slop*3,ClipboardExtras.dp(candidate,36))||dy<Math.abs(dx)*1.5f)return false;
  InputMethodService service=Vietnamese.inputService();if(service==null)return false;
  g.claimed=true;MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
  forwarding=true;try{candidate.dispatchTouchEvent(cancel);}finally{forwarding=false;cancel.recycle();}
  service.requestHideSelf(0);return true;
 }
}
