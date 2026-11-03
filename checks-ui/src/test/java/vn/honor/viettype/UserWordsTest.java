package vn.honor.viettype;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.io.*;import java.util.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class UserWordsTest {
 File path;@Before public void setup(){path=new File(RuntimeEnvironment.getApplication().getFilesDir(),"learning-test.json");path.delete();}
 @Test public void selectedWordsAndNextWordsSurviveRestart()throws Exception{UserWords words=new UserWords(path);words.learn("xin","chào");words.learn("xin","chào");words.learn("","chạy");words.awaitSaved();UserWords loaded=new UserWords(path);assertEquals("chào",loaded.suggest("cha","xin",5).get(0));assertEquals("chào",loaded.suggest("","xin",5).get(0));assertEquals("Chào",loaded.suggest("Cha","xin",5).get(0));}
 @Test public void ignoresChineseAndNonWordSensitiveTokens()throws Exception{UserWords words=new UserWords(path);for(String value:new String[]{"的","hello@example.com","https://example.com","123456",""})words.learn("",value);assertTrue(words.suggest("","",10).isEmpty());}
 @Test public void frequencyRanksRepeatedWords(){UserWords words=new UserWords(path);words.learn("","chào");for(int i=0;i<4;i++)words.learn("","chạy");assertEquals("chạy",words.suggest("cha","",5).get(0));}
 @Test public void cursorStopsAtEdgesAndCanReverseWithoutLosingFocus(){assertEquals(0,SpaceCursor.position("xin chào",2,-30,0));assertEquals(8,SpaceCursor.position("xin chào",0,30,0));assertEquals(6,SpaceCursor.position("xin chào",8,-2,0));assertEquals(0,SpaceCursor.position("",0,30,0));}
 @Test public void cursorDoesNotSplitEmojiOrCombiningVietnamese(){String text="a\uD83D\uDE00e\u0301z";assertEquals(1,SpaceCursor.position(text,3,-1,0));assertEquals(3,SpaceCursor.position(text,1,1,0));assertEquals(5,SpaceCursor.position(text,3,1,0));assertEquals(3,SpaceCursor.position(text,5,-1,0));}
}
