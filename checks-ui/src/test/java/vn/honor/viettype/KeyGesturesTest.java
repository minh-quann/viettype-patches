package vn.honor.viettype;
import android.app.Activity;import android.graphics.Rect;import android.inputmethodservice.InputMethodService;import android.os.*;import android.text.*;import android.view.*;import android.view.inputmethod.*;import java.lang.reflect.*;import java.lang.ref.WeakReference;import java.time.Duration;import java.util.*;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class KeyGesturesTest {
 public static class Service extends InputMethodService {InputConnection input;public InputConnection getCurrentInputConnection(){return input;}}
 public static class Key {Rect rect;String text;Key(Rect r,String t){rect=r;text=t;}Rect hit=new Rect(0,0,500,200);int mask=7;public String K(){return text.isEmpty()?"buwin_emoji":"S2_key_a";}public Rect F(){return hit;}public void n1(int value){mask=value;}public Rect t(){return rect;}public String R(){return text;}public void c1(String value){text=value;}}
 public static class Keyboard extends View {
  Map<String,Key> keys=new HashMap<>();List<Integer> nativeEvents=new ArrayList<>();boolean upper, rollingKeys;InputConnection input;
  Keyboard(Activity a){super(a);keys.put("space",new Key(new Rect(100,100,350,190)," "));keys.put("buwin_emoji",new Key(new Rect(10,100,80,190),""));keys.put("S2_key_a",new Key(new Rect(10,10,80,80),"A"));}
  public Object s1(String id,boolean copy){return copy?null:keys.get(id);}public String[] getKeyIdsForLayoutInfo(){return new String[]{"S2_key_a","S2_key_b"};}public boolean W(){return upper;}
  public boolean onTouch(View touched,MotionEvent e){if((rollingKeys&&RollingKeys.handle(this,touched,e))||KeyGestures.touch(this,touched,e))return true;nativeEvents.add(e.getActionMasked());if(e.getActionMasked()==MotionEvent.ACTION_UP){
   Key letter=keys.get("S2_key_b");
   if(letter!=null&&letter.rect.contains((int)e.getX(),(int)e.getY()))input.commitText(letter.text,1);
   else if(keys.get("space").rect.contains((int)e.getX(),(int)e.getY()))input.commitText(" ",1);
  }return true;}
 }
 Activity activity;Keyboard keyboard;Service service;Editable edit;InputConnection input;boolean writeOnlyEditor;
 @Before public void setup()throws Exception{
  KeyGestures.cancel();KeyGestures.lastTypingTouch=-1000;com.tencent.wetype.plugin.hld.key.d.a.opens=0;activity=Robolectric.buildActivity(Activity.class).setup().get();keyboard=new Keyboard(activity);activity.setContentView(keyboard);keyboard.layout(0,0,480,600);edit=new SpannableStringBuilder("xin chào");Selection.setSelection(edit,edit.length());
  input=new BaseInputConnection(keyboard,true){public Editable getEditable(){return edit;}public CharSequence getTextBeforeCursor(int length,int flags){return writeOnlyEditor?null:super.getTextBeforeCursor(length,flags);}public ExtractedText getExtractedText(ExtractedTextRequest r,int f){ExtractedText t=new ExtractedText();t.text=edit.toString();t.selectionStart=Selection.getSelectionStart(edit);t.selectionEnd=Selection.getSelectionEnd(edit);return t;}public boolean sendKeyEvent(KeyEvent event){throw new AssertionError("Cursor must never dispatch focus-navigation keys");}};
  keyboard.input=input;service=Robolectric.buildService(Service.class).create().get();service.input=input;set("current",new WeakReference<InputMethodService>(service));set("enabled",true);set("eligible",true);Vietnamese.finish();
 }
 void set(String name,Object value)throws Exception{Field f=Vietnamese.class.getDeclaredField(name);f.setAccessible(true);f.set(null,value);}
 void event(int action,float x,float y){MotionEvent e=MotionEvent.obtain(0,SystemClock.uptimeMillis(),action,x,y,0);keyboard.onTouch(keyboard,e);e.recycle();}
 @After public void cleanup(){KeyGestures.cancel();Vietnamese.finish();activity.finish();}
 @Test public void shortSpaceKeepsBalancedNativeTouchStream(){event(0,200,150);event(1,200,150);assertEquals(Arrays.asList(0,1),keyboard.nativeEvents);assertEquals("xin chào ",edit.toString());}
 @Test public void cursorHoldCancelsNativeOnceAndNeverMovesFocusAtEdges(){event(0,250,150);Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450));assertEquals(Arrays.asList(0,3),keyboard.nativeEvents);event(2,-10000,150);assertEquals(0,Selection.getSelectionEnd(edit));event(2,10000,150);assertEquals(edit.length(),Selection.getSelectionEnd(edit));event(2,9800,150);assertTrue(Selection.getSelectionEnd(edit)<edit.length());event(1,9800,150);assertEquals(Arrays.asList(0,3),keyboard.nativeEvents);assertEquals("xin chào",edit.toString());assertNull(KeyGestures.owner.get());}
 @Test public void emojiRequiresAnIntentionalReleaseAndRejectsSlideIn(){event(0,40,150);assertEquals(0,com.tencent.wetype.plugin.hld.key.d.a.opens);event(2,100,150);event(1,40,150);assertEquals(0,com.tencent.wetype.plugin.hld.key.d.a.opens);event(0,40,150);event(1,40,150);assertEquals(1,com.tencent.wetype.plugin.hld.key.d.a.opens);assertTrue(keyboard.nativeEvents.isEmpty());}
 @Test public void fastLetterToEmojiMisHitsNeverOpenThePanel(){for(int i=0;i<100;i++){event(0,40,40);event(1,40,40);event(0,40,150);event(1,40,150);}assertEquals(0,com.tencent.wetype.plugin.hld.key.d.a.opens);Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150));event(0,40,150);event(1,40,150);assertEquals(1,com.tencent.wetype.plugin.hld.key.d.a.opens);}
 @Test public void secondFingerCannotTriggerEmojiOrStealNativeTyping(){event(0,40,40);MotionEvent.PointerProperties[] props={new MotionEvent.PointerProperties(),new MotionEvent.PointerProperties()};MotionEvent.PointerCoords[] coords={new MotionEvent.PointerCoords(),new MotionEvent.PointerCoords()};for(int i=0;i<2;i++){props[i].id=i;props[i].toolType=MotionEvent.TOOL_TYPE_FINGER;coords[i].x=40;coords[i].y=i==0?40:150;coords[i].pressure=1;}MotionEvent e=MotionEvent.obtain(0,0,MotionEvent.ACTION_POINTER_DOWN|(1<<8),2,props,coords,0,0,1,1,0,0,0,0);keyboard.onTouch(keyboard,e);e.recycle();Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));event(1,40,40);assertNull(KeyGestures.owner.get());assertEquals(Arrays.asList(0,5,1),keyboard.nativeEvents);assertEquals(0,com.tencent.wetype.plugin.hld.key.d.a.opens);}
 @Test public void heldAccentsHaveAllShapesAndKeepExistingComposition(){Selection.selectAll(edit);input.commitText("",1);Vietnamese.type("th");keyboard.upper=false;NativeKeys.reset(keyboard);event(0,40,40);Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));assertNotNull(KeyGestures.popup);AccentPopup popup=KeyGestures.popup;assertEquals(18,popup.letters.length());assertEquals(18,popup.grid.getChildCount());popup.highlight(8);event(1,40,40);Vietnamese.type("ng");assertEquals("thắng",edit.toString());assertNull(KeyGestures.popup);}
 public static class SpaceKey {public int e0(){return 6;}}
 @Test public void doubleSpaceUsesAsciiDotAndOneTrailingSpace(){input.commitText(" ",1);assertTrue(Vietnamese.doubleSpace(new SpaceKey()));assertEquals("xin chào. ",edit.toString());}
 @Test public void doubleSpaceDoesNotAddAnotherPeriodAfterExistingPunctuation(){input.commitText(". ",1);assertTrue(Vietnamese.doubleSpace(new SpaceKey()));assertEquals("xin chào.  ",edit.toString());}
 @Test public void heldPeriodShowsPunctuationAndCommitsOnlyChosenSymbol()throws Exception{keyboard.keys.put("chSwitch",new Key(new Rect(360,100,430,190),"."));event(0,390,150);Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));assertNotNull(KeyGestures.popup);assertEquals(".,?!:;…@#&()",KeyGestures.popup.letters);KeyGestures.popup.highlight(3);event(1,390,150);assertEquals("xin chào!",edit.toString());assertEquals(Arrays.asList(0,3),keyboard.nativeEvents);assertNull(KeyGestures.popup);}
 @Test public void nativeHitMapExcludesEmojiWhileOwnTapBoundsStayIntact(){NativeKeys.reset(keyboard);Key key=keyboard.keys.get("buwin_emoji");assertTrue(NativeKeys.ownedEmoji(key));assertTrue(key.F().isEmpty());assertEquals(0,key.mask);assertTrue(key.t().contains(40,150));assertFalse(NativeKeys.ownedEmoji(keyboard.keys.get("S2_key_a")));}
 @Test public void shiftCaseChangesActualNativeLetterDrawings(){keyboard.upper=false;NativeKeys.reset(keyboard);assertEquals("a",keyboard.keys.get("S2_key_a").text);keyboard.upper=true;NativeKeys.update(keyboard);assertEquals("A",keyboard.keys.get("S2_key_a").text);keyboard.upper=false;NativeKeys.update(keyboard);assertEquals("a",keyboard.keys.get("S2_key_a").text);}

 @Test public void backspaceAfterSpaceReopensThePreviousTelexWord() throws Exception {
  Selection.selectAll(edit);
  input.commitText("", 1);
  Vietnamese.type("canh ");
  Vietnamese.function(1, null);
  Vietnamese.type("r");
  assertEquals("cảnh", edit.toString());
 }

 @Test public void hiddenUnderlineKeepsTelexEditableWithoutAComposingSpan() throws Exception {
  set("hideUnderline", true);
  Selection.selectAll(edit);
  input.commitText("", 1);
  Vietnamese.type("canh");
  assertEquals(-1, BaseInputConnection.getComposingSpanStart(edit));
  Vietnamese.type("r");
  assertEquals("cảnh", edit.toString());
  assertEquals(-1, BaseInputConnection.getComposingSpanStart(edit));
 }

 private void rollingEvent(int action, int[] ids, float... xs) {
  MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[ids.length];
  MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[ids.length];
  for (int i = 0; i < ids.length; i++) {
   props[i] = new MotionEvent.PointerProperties();
   props[i].id = ids[i];
   props[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
   coords[i] = new MotionEvent.PointerCoords();
   coords[i].x = xs[i];
   coords[i].y = 150;
   coords[i].pressure = 1;
  }
  MotionEvent event = MotionEvent.obtain(0,SystemClock.uptimeMillis(),action,ids.length,
   props,coords,0,0,1,1,0,0,0,0);
  keyboard.onTouch(keyboard,event);
  event.recycle();
 }

 @Test public void rollingTapsCommitBothKeysEvenWhenSecondFingerLiftsFirst() {
  keyboard.rollingKeys = true;
  rollingEvent(0,new int[]{7},150);
  rollingEvent(5 | (1 << 8),new int[]{7,11},150,250);
  rollingEvent(6 | (1 << 8),new int[]{7,11},150,250);
  rollingEvent(1,new int[]{7},150);
  assertEquals(Arrays.asList(0,1,0,1),keyboard.nativeEvents);
  assertEquals("xin chào  ",edit.toString());
 }

 @Test public void oldPointerUpCannotCommitOrCancelNewerTap() {
  keyboard.rollingKeys = true;
  rollingEvent(0,new int[]{7},150);
  rollingEvent(5 | (1 << 8),new int[]{7,11},150,250);
  rollingEvent(6,new int[]{7,11},150,250);
  rollingEvent(1,new int[]{11},250);
  assertEquals(Arrays.asList(0,1,0,1),keyboard.nativeEvents);
  assertEquals("xin chào  ",edit.toString());
 }

 @Test public void overlappingEmojiDoesNotEatFollowingNativeTap() {
  keyboard.rollingKeys = true;
  rollingEvent(0,new int[]{7},40);
  rollingEvent(5 | (1 << 8),new int[]{7,11},40,250);
  rollingEvent(6,new int[]{7,11},40,250);
  rollingEvent(1,new int[]{11},250);
  assertEquals(Arrays.asList(0,1),keyboard.nativeEvents);
  assertEquals("xin chào ",edit.toString());
  assertEquals(0,com.tencent.wetype.plugin.hld.key.d.a.opens);
 }

 @Test public void overlapSendsBothTapsBeforeEitherFingerLifts() {
  keyboard.rollingKeys = true;
  keyboard.keys.put("S2_key_b",new Key(new Rect(360,100,430,190),"b"));
  rollingEvent(0,new int[]{7},150);
  rollingEvent(5 | (1 << 8),new int[]{7,11},150,390);
  assertEquals("xin chào b",edit.toString());
  rollingEvent(6,new int[]{7,11},150,390);
  rollingEvent(1,new int[]{11},390);
  assertEquals("xin chào b",edit.toString());
 }

 @Test public void typeNullSearchEditorKeepsVietnameseTelex() {
  Selection.selectAll(edit);
  input.commitText("",1);
  EditorInfo info = new EditorInfo();
  info.inputType = android.text.InputType.TYPE_NULL;
  info.initialSelStart = info.initialSelEnd = 0;
  Vietnamese.start(service,info);
  assertTrue(Vietnamese.active());
  assertTrue(Vietnamese.type("canhr"));
  assertEquals("cảnh",edit.toString());
  assertEquals(-1,BaseInputConnection.getComposingSpanStart(edit));
 }

 @Test public void rawEditorCanApplyToneWithoutCursorTextAccess() {
  Selection.selectAll(edit);
  input.commitText("",1);
  writeOnlyEditor = true;
  EditorInfo info = new EditorInfo();
  info.inputType = android.text.InputType.TYPE_NULL;
  Vietnamese.start(service,info);
  Vietnamese.type("canh");
  Vietnamese.selection(-1,-1,-1,-1,-1,-1);
  Vietnamese.type("r");
  assertEquals("cảnh",edit.toString());
 }

 @Test public void delayedSelectionReportKeepsTheCurrentTelexWord() throws Exception {
  Selection.selectAll(edit);
  input.commitText("",1);
  set("hideUnderline",true);
  set("expected",0);
  Vietnamese.type("ca");
  Vietnamese.selection(0,0,1,1,-1,-1);
  Vietnamese.type("nhr");
  assertEquals("cảnh",edit.toString());
 }
}
