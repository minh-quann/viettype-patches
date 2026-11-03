package vn.honor.viettype;
import android.view.View;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class NativeHintsTest {
 static class Popup extends View {String type;Popup(String t){super(RuntimeEnvironment.getApplication());type=t;}public String getFloatViewType(){return type;}}
 @Test public void removedSpaceVoiceAndChineseSpacingTutorialsNeverShow(){for(int mode:new int[]{18,19,22,23,31})assertTrue(NativeHints.obsolete(mode));for(int mode:new int[]{10,15,21,24,25,27,29,30,32})assertFalse(NativeHints.obsolete(mode));}
 @Test public void undoAndClearWidthFitsTheirShortLabelAndIcon(){Popup undo=new Popup("RECALL"),clear=new Popup("CLEAR_ALL");int width=PopupSkin.actionWidth(undo);assertTrue(width>=ClipboardExtras.dp(undo,96));assertTrue(width<ClipboardExtras.dp(undo,160));assertTrue(PopupSkin.actionWidth(clear)<=width);}
 @Test public void actionWidthDoesNotChangeLetterOrSymbolPopups(){assertEquals(0,PopupSkin.actionWidth(new Popup("SYMBOL")));assertEquals(0,PopupSkin.actionWidth(new Popup("KEY_PREVIEW")));}
}
