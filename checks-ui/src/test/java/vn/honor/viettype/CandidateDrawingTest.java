package vn.honor.viettype;
import android.graphics.*;import android.text.TextPaint;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CandidateDrawingTest {
 @Test public void sharedLettersMoveWithoutFadingAndNewAccentsArriveTogether() {
  TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  paint.setTextSize(28);
  CandidateWordMotion motion = new CandidateWordMotion("ca", "ca\u0301ch");
  motion.buildTracks(paint);

  CandidateWordMotion.Sample start = sample(motion, "c", 0f);
  CandidateWordMotion.Sample middle = sample(motion, "c", .35f);
  CandidateWordMotion.Sample end = sample(motion, "c", 1f);
  assertTrue(end.x < middle.x && middle.x < start.x);
  assertEquals(1f, middle.alpha, .001f);
  CandidateWordMotion.Sample accented = sample(motion, "á", .35f);
  assertTrue(accented.alpha > 0f && accented.alpha < 1f);
  assertEquals(3, motion.frame(1f).stream().map(CandidateWordMotion.Sample::text)
      .filter(glyph -> !glyph.equals("á")).count());
 }

 @Test public void rapidInputStartsAtTheCurrentGlyphPositions() {
  TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  paint.setTextSize(28);
  CandidateWordMotion motion = new CandidateWordMotion("cá", "cách");
  motion.buildTracks(paint);
  CandidateWordMotion.Sample previousFrame = sample(motion, "c", .27f);

  CandidateWordMotion updated = motion.retarget("cạnh", .27f, 0);
  updated.buildTracks(paint);
  CandidateWordMotion.Sample firstFrame = sample(updated, "c", 0f);
  assertEquals(previousFrame.x, firstFrame.x, .001f);
  assertEquals(previousFrame.alpha, firstFrame.alpha, .001f);
  assertEquals(previousFrame.xVelocity, firstFrame.xVelocity, .001f);
 }

 @Test public void wordSlidesWhenSuggestionCountChangesItsCellCenter() {
  TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  paint.setTextSize(28);
  CandidateWordMotion motion = new CandidateWordMotion("cách", "cách", -90);
  assertFalse(motion.isStatic());
  motion.buildTracks(paint);
  assertEquals(90f, sample(motion, "c", 1f).x - sample(motion, "c", 0f).x, .001f);
  CandidateWordMotion changesAccent = new CandidateWordMotion("cach", "cách", -90);
  changesAccent.buildTracks(paint);
  float c = sample(changesAccent, "c", .4f).x;
  assertTrue(Math.abs(sample(changesAccent, "á", .4f).x - c) < paint.getTextSize());
  assertTrue(Math.abs(sample(changesAccent, "a", .4f).x - c) < paint.getTextSize());
 }

 @Test public void unchangedWordKeepsTheNativeRenderingDuringMotion() {
  Bitmap rendered = Bitmap.createBitmap(240, 60, Bitmap.Config.ARGB_8888);
  Bitmap expected = Bitmap.createBitmap(240, 60, Bitmap.Config.ARGB_8888);
  TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  paint.setColor(Color.WHITE);
  paint.setTextSize(28);
  CandidateToolbar.State state = new CandidateToolbar.State();
  state.wordMotions = java.util.Collections.singletonMap("mới", new CandidateWordMotion("cũ", "mới"));
  state.motionProgress = .45f;
  Rect first = new Rect(0, 0, 120, 60);
  Rect second = new Rect(120, 0, 240, 60);
  CandidateToolbar.drawTransition(new Canvas(rendered), "mới", paint, first, 60, state);
  CandidateToolbar.drawTransition(new Canvas(rendered), "giữ", paint, second, 60, state);
  assertEquals(255, paint.getAlpha());
  CandidateToolbar.drawWord(new Canvas(expected), "giữ", paint, second, 60);
  assertTrue(Bitmap.createBitmap(rendered, 120, 0, 120, 60)
      .sameAs(Bitmap.createBitmap(expected, 120, 0, 120, 60)));
 }

 private static CandidateWordMotion.Sample sample(CandidateWordMotion motion, String text, float time) {
  return motion.frame(time).stream().filter(glyph -> glyph.text().equals(text)).findFirst().get();
 }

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
