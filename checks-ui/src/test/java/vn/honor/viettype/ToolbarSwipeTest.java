package vn.honor.viettype;
import android.view.*;import android.widget.*;import android.inputmethodservice.InputMethodService;import java.lang.ref.WeakReference;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class ToolbarSwipeTest {
 public static class Service extends InputMethodService {int hidden;public void requestHideSelf(int flags){hidden++;}}
 public static class Candidate extends FrameLayout {View normal;ImageView logo;int cancels;Candidate(){super(RuntimeEnvironment.getApplication());normal=new View(getContext());addView(normal);logo=new ImageView(getContext());addView(logo);layout(0,0,600,300);normal.layout(0,100,600,200);}public View getLogoIv(){return logo;}public View getNormalContainerRl(){return normal;}public boolean dispatchTouchEvent(MotionEvent e){if(ToolbarSwipe.touch(this,e))return true;if(e.getActionMasked()==3)cancels++;return true;}}
 Service service;Candidate candidate;
 @Before public void setup()throws Exception{service=Robolectric.buildService(Service.class).create().get();java.lang.reflect.Field field=Vietnamese.class.getDeclaredField("current");field.setAccessible(true);field.set(null,new WeakReference<InputMethodService>(service));candidate=new Candidate();candidate.getContext().getSharedPreferences("buwin_input_options",0).edit().clear().commit();ToolbarSwipe.gestures.clear();}
 boolean event(int a,float x,float y){MotionEvent e=MotionEvent.obtain(1,2,a,x,y,0);boolean result=ToolbarSwipe.touch(candidate,e);e.recycle();return result;}
 @Test public void downwardToolbarGestureCancelsClickAndHidesOnce(){assertTrue(event(0,200,130));assertTrue(event(2,202,240));assertEquals(1,service.hidden);assertEquals(1,candidate.cancels);assertTrue(event(2,203,260));assertTrue(event(1,203,260));assertEquals(1,service.hidden);assertTrue(ToolbarSwipe.gestures.isEmpty());}
 @Test public void horizontalSuggestionsAndTranslationHeaderNeverHide(){event(0,200,130);assertFalse(event(2,350,135));assertFalse(event(2,350,290));event(1,350,290);event(0,200,30);assertFalse(event(2,200,250));assertEquals(0,service.hidden);}
 @Test public void disabledSettingPassesThroughAndPersists(){candidate.getContext().getSharedPreferences("buwin_input_options",0).edit().putBoolean("swipe_down_hide",false).commit();event(0,200,130);assertFalse(event(2,200,260));assertFalse(event(1,200,260));assertEquals(0,service.hidden);}
 @Test public void idleToolbarStillAcceptsSwipeWhenHostHidesNormalContainer(){android.app.Activity activity=Robolectric.buildActivity(android.app.Activity.class).setup().get();activity.setContentView(candidate);candidate.layout(0,0,600,300);candidate.normal.setVisibility(View.GONE);candidate.logo.layout(20,110,60,150);assertTrue(candidate.logo.isShown());assertTrue(event(0,200,130));assertTrue(event(2,200,250));assertEquals(1,service.hidden);}

}
