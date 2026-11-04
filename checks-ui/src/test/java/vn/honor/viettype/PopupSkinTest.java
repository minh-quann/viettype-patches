package vn.honor.viettype;
import android.graphics.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PopupSkinTest {
 public static class Key {public int j(){return 30;}public String R(){return "a";}}
 public static class Preview {public String getFloatViewType(){return "SYMBOL_SINGLE";}}
 public static class Other {public String getFloatViewType(){return "STICKER";}}
 @Test public void instantPreviewUsesPressedKeyCornersAndKeepsAnchor(){PopupSkin.captureKey(new Key());assertEquals(40.5f,PopupSkin.corner(24),0.1f);assertFalse(PopupSkin.connected(new Preview(),false));assertFalse(PopupSkin.connected(new Other(),false));}
 @Test public void longPopupHasRoundedBodyAndPointerAtHeldKey(){Bitmap image=Bitmap.createBitmap(260,160,Bitmap.Config.ARGB_8888);PopupSkin.Anchored background=new PopupSkin.Anchored(0xff777777,0xff999999,24,140,45,9);background.setBounds(0,0,260,160);background.draw(new Canvas(image));assertEquals(0,Color.alpha(image.getPixel(1,1)));assertTrue(Color.alpha(image.getPixel(130,70))>0);assertTrue(Color.alpha(image.getPixel(45,155))>0);assertEquals(0,Color.alpha(image.getPixel(100,155)));}
}
