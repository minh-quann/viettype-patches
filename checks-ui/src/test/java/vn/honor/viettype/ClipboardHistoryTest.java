package vn.honor.viettype;
import android.app.*;import android.widget.*;import android.view.*;import org.json.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class ClipboardHistoryTest {
 @Before public void setup(){ClipboardExtras.app=RuntimeEnvironment.getApplication();ClipboardHistory.app=ClipboardExtras.app;ClipboardHistory.file().delete();ScreenshotStore.init(ClipboardHistory.app);for(java.io.File f:ScreenshotStore.dir().listFiles())f.delete();}
 @Test public void rapidCopiesPersistAsMultipleEntriesAndSurviveReload(){ClipboardHistory.put("Một",1,false,true);ClipboardHistory.put("Hai",2,false,true);ClipboardHistory.put("Ba",3,false,true);assertEquals(3,ClipboardHistory.list().size());assertEquals("Ba",ClipboardHistory.list().get(0).optString("text"));assertEquals("Một",ClipboardHistory.list().get(2).optString("text"));ClipboardHistory.put("Hai",4,false,true);assertEquals(3,ClipboardHistory.list().size());assertEquals("Hai",ClipboardHistory.list().get(0).optString("text"));}
 @Test public void deletionDoesNotReappearWhenOldNativeRecordsAreImported(){ClipboardHistory.put("cũ",1,false,true);String key=ClipboardHistory.key("cũ");ClipboardHistory.remove(key);ClipboardHistory.put("cũ",1,false,false);assertTrue(ClipboardHistory.list().isEmpty());ClipboardHistory.put("cũ",2,false,true);assertEquals(1,ClipboardHistory.list().size());}
 @Test public void unpinIsNotUndoneByImportingANativePinnedRecord(){ClipboardHistory.put("mục ghim",1,true,false);ClipboardHistory.pin(ClipboardHistory.key("mục ghim"));assertFalse(ClipboardHistory.list().get(0).optBoolean("pinned"));ClipboardHistory.put("mục ghim",2,true,true);assertFalse(ClipboardHistory.list().get(0).optBoolean("pinned"));}
 @Test public void historyLimitNeverEvictsPinnedItems(){ClipboardHistory.put("ghim",1,true,true);for(int i=0;i<205;i++)ClipboardHistory.put("nội dung "+i,i+2,false,true);assertEquals(201,ClipboardHistory.list().size());assertEquals("ghim",ClipboardHistory.list().get(0).optString("text"));}
 @Test public void mainListIncludesAllPhotosAndTextsAndFiltersThem()throws Exception{ClipboardHistory.put("văn bản 1",100000,false,true);ClipboardHistory.put("văn bản 2",100001,true,true);JSONArray images=new JSONArray();for(int i=0;i<3;i++)images.put(new JSONObject().put("path","photo"+i).put("date",100+i).put("pinned",i==0));ScreenshotStore.write(ScreenshotStore.file("index.json"),images.toString());assertEquals(5,ClipboardPanel.entries(0).size());assertEquals(2,ClipboardPanel.entries(1).size());assertEquals(3,ClipboardPanel.entries(2).size());assertEquals(2,ClipboardPanel.entries(3).size());assertTrue(ClipboardPanel.entries(0).get(0).pinned());}
 @Test public void supportPagesRouteToNativeActivityAndPreserveModule(){Activity activity=Robolectric.buildActivity(Activity.class).setup().get();activity.getIntent().putExtra("moduleName","SetupAuxiliaryInput");assertTrue(NativeSettings.redirect(activity));android.content.Intent next=org.robolectric.Shadows.shadowOf(activity).getNextStartedActivity();assertEquals(NativeSettingsActivity.class.getName(),next.getComponent().getClassName());assertEquals("SetupAuxiliaryInput",next.getStringExtra("moduleName"));assertTrue(activity.isFinishing());Activity main=Robolectric.buildActivity(Activity.class).setup().get();main.getIntent().putExtra("moduleName","SetupMain");assertFalse(NativeSettings.redirect(main));}
 @Test public void settingsUseFrameworkPreferencesInBothOrientations(){for(String qualifier:new String[]{"port","land"}){RuntimeEnvironment.setQualifiers(qualifier);android.content.Intent intent=new android.content.Intent().putExtra("moduleName","SetupAuxiliaryInput");NativeSettingsActivity activity=Robolectric.buildActivity(NativeSettingsActivity.class,intent).setup().get();assertTrue(activity instanceof android.preference.PreferenceActivity);assertNotNull(activity.getListView());for(String key:new String[]{"caps_after_punctuation","swipe_down_hide","landscape_split"})assertTrue(activity.findPreference(key) instanceof android.preference.SwitchPreference);activity.finish();}}
 static class Panel extends FrameLayout {int I=0,K=0;View C,E,F;FrameLayout original;Panel(Activity c){super(c);LinearLayout column=new LinearLayout(c);column.setOrientation(1);addView(column,new FrameLayout.LayoutParams(-1,-1));TextView toolbar=new TextView(c);column.addView(toolbar,new LinearLayout.LayoutParams(-1,60));original=new FrameLayout(c);column.addView(original,new LinearLayout.LayoutParams(-1,0,1));}public FrameLayout getClipboardListContainerRv(){return original;}}
 @Test public void mainClipboardLoadsOnFirstDrawWithoutDependingOnHostReturnBranches()throws Exception{Activity activity=Robolectric.buildActivity(Activity.class).setup().get();Panel root=new Panel(activity);activity.setContentView(root);ClipboardHistory.put("Một",1,false,true);ClipboardHistory.put("Hai",2,false,true);ClipboardPanel.attach(root);root.getViewTreeObserver().dispatchOnPreDraw();ScreenshotStore.io.submit(()->{}).get();org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();ClipboardPanel.Binding b=ClipboardPanel.bindings.get(root);root.measure(View.MeasureSpec.makeMeasureSpec(400,1073741824),View.MeasureSpec.makeMeasureSpec(800,1073741824));root.layout(0,0,400,800);assertTrue(b.panel.getHeight()>600);assertEquals(View.GONE,b.original.getVisibility());assertTrue(b.opened);assertEquals(2,b.adapter.getCount());assertEquals(View.VISIBLE,b.panel.getVisibility());}

 @Test public void clipboardPopupThemeMatchesSystemFallbackInBothModes(){for(String mode:new String[]{"night","notnight"}){RuntimeEnvironment.setQualifiers(mode);Activity a=Robolectric.buildActivity(Activity.class).setup().get();View v=new View(a);assertEquals(mode.equals("night"),PopupSkin.dark(v));assertTrue(PopupSkin.context(v) instanceof android.view.ContextThemeWrapper);}}
 @Test public void explicitLandscapeLayoutDoesNotAffectPortraitOrManualFloating(){RuntimeEnvironment.setQualifiers("land");NativeSettings.setOption(ClipboardExtras.app,"landscape_layout_explicit",true);assertTrue(LandscapeLayout.managed());LandscapeLayout.manual(true,true);assertFalse(LandscapeLayout.managed());NativeSettings.setOption(ClipboardExtras.app,"landscape_layout_explicit",true);RuntimeEnvironment.setQualifiers("port");assertFalse(LandscapeLayout.managed());}

 @Test public void horizontalSwipesPinAndDeleteWhileVerticalAndCanceledDragsKeepTheItem() throws Exception {
  Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
  FrameLayout root = new FrameLayout(activity);
  activity.setContentView(root);
  ClipboardHistory.put("mục thử", 1, false, true);
  ClipboardPanel.Binding binding = new ClipboardPanel.Binding();
  ClipboardPanel.Adapter adapter = new ClipboardPanel.Adapter(binding);
  adapter.items = ClipboardPanel.entries(0);
  View row = adapter.getView(0, null, root);
  root.addView(row);
  root.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY));
  root.layout(0, 0, 400, 400);

  swipe(row, 130, 15, 130, 160, MotionEvent.ACTION_UP);
  swipe(row, 130, 15, 290, 15, MotionEvent.ACTION_CANCEL);
  ScreenshotStore.io.submit(() -> {}).get();
  assertFalse(ClipboardHistory.list().get(0).optBoolean("pinned"));

  swipe(row, 290, 15, 130, 15, MotionEvent.ACTION_UP);
  swipe(row, 290, 15, 130, 15, MotionEvent.ACTION_UP);
  ScreenshotStore.io.submit(() -> {}).get();
  assertTrue(ClipboardHistory.list().get(0).optBoolean("pinned"));

  swipe(row, 130, 15, 290, 15, MotionEvent.ACTION_UP);
  ScreenshotStore.io.submit(() -> {}).get();
  assertTrue(ClipboardHistory.list().isEmpty());
 }

 private static void swipe(View row, float x, float y, float endX, float endY, int finalAction) {
  long time = android.os.SystemClock.uptimeMillis();
  send(row, time, 0, MotionEvent.ACTION_DOWN, x, y);
  send(row, time, 16, MotionEvent.ACTION_MOVE, (x + endX) / 2, (y + endY) / 2);
  send(row, time, 32, MotionEvent.ACTION_MOVE, endX, endY);
  send(row, time, 48, finalAction, endX, endY);
 }

 private static void send(View view, long time, int delay, int action, float x, float y) {
  MotionEvent event = MotionEvent.obtain(time, time + delay, action, x, y, 0);
  view.dispatchTouchEvent(event);
  event.recycle();
 }

}
