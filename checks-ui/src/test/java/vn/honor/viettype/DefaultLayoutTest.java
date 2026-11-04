package vn.honor.viettype;
import org.junit.*;import static org.junit.Assert.*;import java.util.*;
public class DefaultLayoutTest {
 public static class Preferences {Map<String,Boolean> flags=new HashMap<>();int layout=0,writes=0;boolean show=true;
  public boolean B(String k,boolean fallback){return flags.containsKey(k)?flags.get(k):fallback;}
  public void v3(int value){layout=value;writes++;}public void A5(boolean value){}public void J5(boolean value){show=value;}public void t3(String k,boolean v){flags.put(k,v);}}
 @Test public void freshInstallSelectsQwertyAndCompletesLayoutStep()throws Exception{Preferences p=new Preferences();DefaultLayout.configure(p,false);assertEquals(100,p.layout);assertFalse(p.show);assertTrue(p.flags.get("ime_has_choose_default_keyboard"));assertTrue(p.flags.get("ime_has_activated"));DefaultLayout.configure(p,false);assertEquals(1,p.writes);}
 @Test public void laterUserLayoutSelectionIsPreserved()throws Exception{Preferences p=new Preferences();p.layout=4;p.flags.put("ime_has_choose_default_keyboard",true);DefaultLayout.configure(p,false);assertEquals(4,p.layout);assertEquals(0,p.writes);}
 @Test public void legacyPickerEntryCompletesWithQwerty()throws Exception{Preferences p=new Preferences();p.layout=4;p.flags.put("ime_has_choose_default_keyboard",true);DefaultLayout.configure(p,true);assertEquals(100,p.layout);assertFalse(p.show);}
}
