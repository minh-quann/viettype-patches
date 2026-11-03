package vn.honor.viettype;
import android.graphics.*;import android.os.*;import android.view.*;import android.view.inputmethod.InputConnection;import java.lang.ref.WeakReference;
/** Observe normal native taps; take over the complete stream only after a hold. */
public final class KeyGestures {
 static WeakReference<View> owner=new WeakReference<>(null);static InputConnection input;static int pointer=-1,kind; // 1 space, 2 accents, 3 emoji
 static long lastTypingTouch=-1000;static boolean owned,draining,forwarding,valid;static float originX,originY,lastX,lastY;static Rect bounds;static char letter;static AccentPopup popup;
 static final Handler main=new Handler(Looper.getMainLooper());
 static final Runnable hold=()->{View view=owner.get();if(view==null||input==null||kind==3)return;takeOver(view);if(kind==1)Vietnamese.finish();owned=true;lastX=originX;lastY=originY;view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);if(kind==2)try{popup=new AccentPopup(view,letter,bounds);}catch(RuntimeException e){android.util.Log.e("VietType","Cannot open Vietnamese accents",e);cancel();}};
 static Rect keyRect(Object key)throws Exception{Object r=ClipboardExtras.call(key,"t");if(r instanceof Rect)return new Rect((Rect)r);if(r instanceof RectF){Rect out=new Rect();((RectF)r).roundOut(out);return out;}return new Rect();}
 static Object key(Object keyboard,String id)throws Exception{return ClipboardExtras.call(keyboard,"s1",new Class<?>[]{String.class,boolean.class},id,false);}
 public static boolean touch(Object keyboard,View touched,MotionEvent event){if(forwarding||!(keyboard instanceof View)||event==null)return false;View view=(View)keyboard;int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){cancel();if(Vietnamese.inputService()==null)return false;input=Vietnamese.inputService().getCurrentInputConnection();if(input==null)return false;
   try{
    Object found=key(keyboard,"buwin_emoji");Rect rect=found==null?new Rect():keyRect(found);if(rect.contains((int)event.getX(),(int)event.getY())){kind=3;owned=true;bounds=rect;}
    else {found=key(keyboard,"space");rect=found==null?new Rect():keyRect(found);if(rect.contains((int)event.getX(),(int)event.getY())){kind=1;bounds=rect;}
     else {java.util.List<String> ids=new java.util.ArrayList<>(java.util.Arrays.asList("chSwitch","enSwitch"));String[] nativeIds=(String[])ClipboardExtras.call(keyboard,"getKeyIdsForLayoutInfo");if(nativeIds!=null)ids.addAll(java.util.Arrays.asList(nativeIds));for(String id:ids){found=key(keyboard,id);if(found==null)continue;String label=(String)ClipboardExtras.call(found,"R");if(label.length()!=1||AccentPopup.variants(label.charAt(0)).isEmpty()||(!Vietnamese.active()&&!label.equals(".")))continue;rect=keyRect(found);if(rect.contains((int)event.getX(),(int)event.getY())){kind=2;PopupSkin.captureKey(found);letter=label.charAt(0);bounds=rect;break;}}}}
   }catch(Exception e){cancel();return false;}
   if(kind!=3)lastTypingTouch=SystemClock.uptimeMillis();if(kind==0){cancel();return false;}owner=new WeakReference<>(view);pointer=event.getPointerId(0);valid=kind!=3||SystemClock.uptimeMillis()-lastTypingTouch>=120;originX=lastX=event.getX();originY=lastY=event.getY();if(!owned)main.postDelayed(hold,kind==1?450:400);return owned;
  }
  if(owner.get()!=view)return false;
  if(!owned){if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL||event.getPointerCount()>1){cancel();return false;}if(action==MotionEvent.ACTION_MOVE){float slop=ViewConfiguration.get(view.getContext()).getScaledTouchSlop();if(Math.abs(event.getX()-originX)>slop||Math.abs(event.getY()-originY)>slop)cancel();}return false;}
  if(action==MotionEvent.ACTION_CANCEL){cancel();return true;}
  if(event.getPointerCount()>1&&kind==3)valid=false;
  int index=event.findPointerIndex(pointer);if(index>=0&&!draining){float x=event.getX(index),y=event.getY(index);
   if(action==MotionEvent.ACTION_MOVE){
    if(kind==1){float step=14*view.getResources().getDisplayMetrics().density,vertical=36*view.getResources().getDisplayMetrics().density;int dx=(int)((x-lastX)/step),dy=(int)((y-lastY)/vertical);SpaceCursor.move(input,dx,dy);lastX+=dx*step;lastY+=dy*vertical;}
    else if(kind==2&&popup!=null){int[] pos=new int[2];view.getLocationInWindow(pos);popup.move(x+pos[0],y+pos[1]);}
    else if(kind==3){float slop=ViewConfiguration.get(view.getContext()).getScaledTouchSlop();if(!bounds.contains((int)x,(int)y)||Math.abs(x-originX)>slop||Math.abs(y-originY)>slop)valid=false;}
   }
   if(action==MotionEvent.ACTION_UP||(action==MotionEvent.ACTION_POINTER_UP&&event.getPointerId(event.getActionIndex())==pointer)){
    if(kind==2&&popup!=null){String value=popup.chosen();if(value!=null&&!Vietnamese.type(value))input.commitText(value,1);popup.dismiss();popup=null;}
    if(kind==3&&valid&&bounds.contains((int)x,(int)y)){try{Vietnamese.finish();Class<?> listener=Class.forName("com.tencent.wetype.plugin.hld.key.d");Object instance=listener.getField("a").get(null);ClipboardExtras.call(instance,"O",new Class<?>[]{int.class,Object.class},22,null);}catch(Exception e){android.util.Log.e("VietType","Cannot open emoji",e);}}
    draining=true;
   }
  }
  if(action==MotionEvent.ACTION_UP)cancel();return true;
 }
 static void takeOver(View view){MotionEvent event=MotionEvent.obtain(SystemClock.uptimeMillis(),SystemClock.uptimeMillis(),MotionEvent.ACTION_CANCEL,originX,originY,0);try{forwarding=true;ClipboardExtras.call(view,"onTouch",new Class<?>[]{View.class,MotionEvent.class},view,event);}catch(Exception e){android.util.Log.w("VietType","Cannot cancel native hold",e);}finally{forwarding=false;event.recycle();}}
 public static void cancel(){main.removeCallbacks(hold);if(popup!=null)popup.dismiss();popup=null;owner.clear();input=null;pointer=-1;kind=0;owned=draining=valid=false;}
}
