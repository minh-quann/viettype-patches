package vn.honor.viettype;
import android.view.View;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class NativeHintsTest {
 static class Popup extends View {String type;Popup(String t){super(RuntimeEnvironment.getApplication());type=t;}public String getFloatViewType(){return type;}}
 @Test public void removedSpaceVoiceAndChineseSpacingTutorialsNeverShow(){for(int mode:new int[]{18,19,22,23,31})assertTrue(NativeHints.obsolete(mode));for(int mode:new int[]{10,15,21,24,25,27,29,30,32})assertFalse(NativeHints.obsolete(mode));}
 @Test public void undoAndClearUseTheSameCompactIconWidth(){Popup undo=new Popup("RECALL"),clear=new Popup("CLEAR_ALL");assertEquals(ClipboardExtras.dp(undo,44),PopupSkin.actionWidth(undo));assertEquals(PopupSkin.actionWidth(undo),PopupSkin.actionWidth(clear));}
 @Test public void deleteGesturePopupsShowTheCorrectIconAndHideTheLabel() {
  for (String type : new String[]{"CLEAR_ALL", "RECALL"}) {
   Popup popup = new Popup(type);
   android.widget.FrameLayout item = new android.widget.FrameLayout(popup.getContext());
   android.widget.TextView label = new android.widget.TextView(popup.getContext());
   class Icon extends android.widget.ImageView {
    int resource;
    Icon() { super(popup.getContext()); }
    @Override public void setImageResource(int id) { resource = id; }
   }
   Icon icon = new Icon();
   label.setId(1);
   icon.setId(3);
   item.addView(label);
   item.addView(icon);
   Object holder = new Object() { public View a() { return item; } };
   PopupSkin.bindAction(popup, holder);
   assertEquals(View.GONE, label.getVisibility());
   assertEquals(View.VISIBLE, icon.getVisibility());
   assertEquals(type.equals("CLEAR_ALL") ? 2131231198 : 2131231208, icon.resource);
  }
 }
 @Test public void actionWidthDoesNotChangeLetterOrSymbolPopups(){assertEquals(0,PopupSkin.actionWidth(new Popup("SYMBOL")));assertEquals(0,PopupSkin.actionWidth(new Popup("KEY_PREVIEW")));}
 @Test public void selectedDeleteActionsCannotRequestTheirLabelsAgain() {
  assertFalse(PopupSkin.showActionLabel(2131231198, true));
  assertFalse(PopupSkin.showActionLabel(2131231208, true));
  assertTrue(PopupSkin.showActionLabel(-1, true));
 }
 @Test public void movedDeletePopupKeepsItsOriginalGestureThreshold() {
  Popup popup = new Popup("RECALL");
  popup.setTranslationX(45);
  popup.setTranslationY(-100);
  assertEquals(145f, PopupSkin.deleteHitCoordinate(popup, 100, false), .001f);
  assertEquals(400f, PopupSkin.deleteHitCoordinate(popup, 500, true), .001f);
  assertEquals(500f, PopupSkin.deleteHitCoordinate(new Popup("SYMBOL"), 500, true), .001f);
 }
}
