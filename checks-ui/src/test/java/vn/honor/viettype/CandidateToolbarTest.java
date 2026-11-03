package vn.honor.viettype;
import android.view.*;import android.widget.*;import java.util.*;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34)
public class CandidateToolbarTest {
 public static class Item {public int m(){return 36;}}
 public static class Scroll extends View {Scroll(){super(RuntimeEnvironment.getApplication());}public List<Item> getMChildSelfDrawViews(){return Arrays.asList(new Item());}}
 public static class Candidate extends RelativeLayout {
  RelativeLayout original=new RelativeLayout(getContext()),normal=new RelativeLayout(getContext()),logo=new RelativeLayout(getContext());ImageView image=new ImageView(getContext());Scroll scroll=new Scroll();
  Candidate(){super(RuntimeEnvironment.getApplication());addView(original);addView(normal);original.addView(logo,new RelativeLayout.LayoutParams(45,60));logo.addView(image,new RelativeLayout.LayoutParams(25,25));RelativeLayout.LayoutParams p=new RelativeLayout.LayoutParams(200,60);p.addRule(ALIGN_PARENT_TOP);normal.addView(scroll,p);}
  TextView strike=new TextView(getContext()),suffix=new TextView(getContext());RelativeLayout strikeContainer=new RelativeLayout(getContext());public View getStrikeTv(){return strike;}public View getPendingInputSuffixTv(){return suffix;}public View getStrikeContainerRl(){return strikeContainer;}
  public View getLogoContainerRl(){return logo;}public View getNormalContainerRl(){return normal;}public View getAssociationContainerRv(){return scroll;}public View getLogoIv(){return image;}
 }
 @Test public void hiddenNativePreeditCannotLeakOldMeAfterClosingSuggestions(){Candidate c=new Candidate();c.strike.setText("me");c.suffix.setText("me");CandidateToolbar.clearHostPreedit(c);assertEquals("",c.strike.getText().toString());assertEquals("",c.suffix.getText().toString());assertEquals(View.GONE,c.strikeContainer.getVisibility());}
 @Test public void suggestionsKeepOriginalMenuCenteredClickableAndRestoreGeometry(){
  Candidate c=new Candidate();final boolean[] clicked={false};c.logo.setOnClickListener(v->clicked[0]=true);ViewGroup.LayoutParams before=c.scroll.getLayoutParams(),iconBefore=c.image.getLayoutParams();
  CandidateToolbar.show(c);assertSame(c.normal,c.logo.getParent());assertEquals(View.VISIBLE,c.logo.getVisibility());c.logo.performClick();assertTrue(clicked[0]);RelativeLayout.LayoutParams p=(RelativeLayout.LayoutParams)c.scroll.getLayoutParams();assertEquals(36,p.height);assertNotEquals(0,p.getRule(RelativeLayout.CENTER_VERTICAL));assertEquals(0,p.getRule(RelativeLayout.ALIGN_PARENT_TOP));assertTrue(p.getMarginStart()>0);
  CandidateToolbar.show(c);assertSame(p,c.scroll.getLayoutParams());CandidateToolbar.hide(c);assertSame(c.original,c.logo.getParent());assertSame(before,c.scroll.getLayoutParams());assertSame(iconBefore,c.image.getLayoutParams());assertTrue(CandidateToolbar.states.isEmpty());
 }
}
