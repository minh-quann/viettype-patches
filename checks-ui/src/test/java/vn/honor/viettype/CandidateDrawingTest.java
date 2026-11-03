package vn.honor.viettype;
import android.graphics.*;import android.text.TextPaint;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CandidateDrawingTest {
 @Test public void vietnameseAccentsFitViewportAtSystemFontScalesWithoutAnyPill(){
  for(float scale:new float[]{1f,1.3f,1.6f})for(String word:new String[]{"cách","nào","tưởng","được","quyền","ự"}){
   int height=140,width=500;Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);paint.setColor(Color.WHITE);paint.setTextSize(42*scale);
   // Native nested nodes can report a bottom far outside their visible viewport.
   CandidateToolbar.drawWord(new Canvas(bitmap),word,paint,new Rect(0,80,width,260),height);
   int minY=height,maxY=-1,count=0;for(int y=0;y<height;y++)for(int x=0;x<width;x++)if(Color.alpha(bitmap.getPixel(x,y))>0){minY=Math.min(minY,y);maxY=Math.max(maxY,y);count++;}
   assertTrue(word,count>0);assertTrue(word+" top",minY>5);assertTrue(word+" bottom",maxY<height-6);assertTrue(word+" center",Math.abs((minY+maxY)/2f-height/2f)<16);
   assertEquals(0,bitmap.getPixel(5,height/2));assertEquals(0,bitmap.getPixel(width-5,height/2));bitmap.recycle();
  }
 }
}
