package vn.honor.viettype;
import java.lang.reflect.*;import java.io.*;import java.util.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class IdleSuggestionsTest {
 static Object get(String name)throws Exception{Field f=Vietnamese.class.getDeclaredField(name);f.setAccessible(true);return f.get(null);}static void set(String name,Object value)throws Exception{Field f=Vietnamese.class.getDeclaredField(name);f.setAccessible(true);f.set(null,value);}static List<?> words()throws Exception{Method m=Vietnamese.class.getDeclaredMethod("suggestions");m.setAccessible(true);return (List<?>)m.invoke(null);}
 @Before public void setup()throws Exception{((StringBuilder)get("raw")).setLength(0);set("rendered","");set("previousWord","");set("learnAllowed",true);set("lexicon",null);File file=new File(RuntimeEnvironment.getApplication().getFilesDir(),"idle-test-"+System.nanoTime()+".json");UserWords personal=new UserWords(file);personal.learn("","me");personal.learn("xin","chào");set("personal",personal);}
 @After public void clean()throws Exception{((StringBuilder)get("raw")).setLength(0);set("rendered","");set("previousWord","");set("personal",null);set("learnAllowed",false);}
 @Test public void learnedWordsDoNotAppearInUntouchedEmptyEditor()throws Exception{assertTrue(words().isEmpty());}
 @Test public void learnedWordsRemainAvailableWhileTyping()throws Exception{((StringBuilder)get("raw")).append("m");set("rendered","m");assertTrue(words().contains("me"));}
 @Test public void emptyEditorClearsPreviousContextButNextWordsStillWorkAfterTyping()throws Exception{set("previousWord","xin");assertTrue(words().contains("chào"));Vietnamese.selection(4,4,0,0,-1,-1);assertEquals("",get("previousWord"));assertTrue(words().isEmpty());}
}
