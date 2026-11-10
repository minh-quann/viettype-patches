package vn.honor.viettype;
import android.view.*;import android.widget.*;import java.util.*;
import android.inputmethodservice.InputMethodService;
import java.lang.ref.WeakReference;
import org.robolectric.util.ReflectionHelpers;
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
 public static class ClipboardCandidate extends Candidate implements View.OnClickListener {
  final ImageView close = new ImageView(getContext());
  final View right = new View(getContext());
  View clicked;
  boolean blocked;

  public ImageView getCloseCandidateIv() { return close; }
  public View getRightContainerLl() { return right; }

  @Override public void onClick(View view) {
   clicked = view;
   blocked = Vietnamese.onHostCandidateClear();
  }
 }

 @Test public void clipboardCloseLetsNativeToolbarClearWhileVietnameseIsActive() {
  InputMethodService service = new InputMethodService();
  WeakReference<?> previous = ReflectionHelpers.getStaticField(Vietnamese.class, "current");
  ReflectionHelpers.setStaticField(Vietnamese.class, "current", new WeakReference<>(service));
  try {
   ClipboardCandidate candidate = new ClipboardCandidate();
   assertTrue(Vietnamese.onHostCandidateClear());
   CandidateToolbar.bindClipboardDismiss(candidate);
   assertTrue(candidate.close.performClick());
   assertSame(candidate.right, candidate.clicked);
   assertFalse(candidate.blocked);
   assertTrue(Vietnamese.onHostCandidateClear());
  } finally {
   ReflectionHelpers.setStaticField(Vietnamese.class, "current", previous);
  }
 }
 @Test public void clipboardEntryTargetsRegisteredTabAndLeavesQuickSendAlone() {
  Object panel = new Object() {
   private final int I = 2;
   final LinearLayout tabs = new LinearLayout(RuntimeEnvironment.getApplication());
   final View clipboard = new View(tabs.getContext());
   {
    clipboard.setId(I);
    tabs.addView(clipboard);
   }
   public LinearLayout getTabContainer() { return tabs; }
   public void O(LinearLayout target, int id) { target.findViewById(id).setSelected(true); }
  };
  View clipboard = ((LinearLayout) ReflectionHelpers.getField(panel, "tabs")).findViewById(2);
  android.os.Bundle request = new android.os.Bundle();
  request.putInt("target_tab_index", 1);
  ClipboardPanel.selectRequestedClipboard(panel, request);
  assertFalse(clipboard.isSelected());
  request.putInt("target_tab_index", 0);
  ClipboardPanel.selectRequestedClipboard(panel, request);
  assertTrue(clipboard.isSelected());
 }
 @Test public void hiddenNativePreeditCannotLeakOldMeAfterClosingSuggestions(){Candidate c=new Candidate();c.strike.setText("me");c.suffix.setText("me");CandidateToolbar.clearHostPreedit(c);assertEquals("",c.strike.getText().toString());assertEquals("",c.suffix.getText().toString());assertEquals(View.GONE,c.strikeContainer.getVisibility());}
 @Test public void suggestionsKeepOriginalMenuCenteredClickableAndRestoreGeometry(){
  Candidate c=new Candidate();final boolean[] clicked={false};c.logo.setOnClickListener(v->clicked[0]=true);ViewGroup.LayoutParams before=c.scroll.getLayoutParams(),iconBefore=c.image.getLayoutParams();
  CandidateToolbar.show(c);assertSame(c.normal,c.logo.getParent());assertEquals(View.VISIBLE,c.logo.getVisibility());c.logo.performClick();assertTrue(clicked[0]);RelativeLayout.LayoutParams p=(RelativeLayout.LayoutParams)c.scroll.getLayoutParams();assertEquals(36,p.height);assertNotEquals(0,p.getRule(RelativeLayout.CENTER_VERTICAL));assertEquals(0,p.getRule(RelativeLayout.ALIGN_PARENT_TOP));assertTrue(p.getMarginStart()>0);
  CandidateToolbar.show(c);assertSame(p,c.scroll.getLayoutParams());CandidateToolbar.hide(c);assertSame(c.original,c.logo.getParent());assertSame(before,c.scroll.getLayoutParams());assertSame(iconBefore,c.image.getLayoutParams());assertTrue(CandidateToolbar.states.isEmpty());
 }
 @Test public void suggestionsNeverResizeToolbarOrNativeMenuIcon(){Candidate c=new Candidate();c.setLayoutParams(new FrameLayout.LayoutParams(300,64));ViewGroup.LayoutParams icon=c.image.getLayoutParams();CandidateToolbar.show(c);assertEquals(64,c.getLayoutParams().height);assertEquals(icon.width,c.image.getLayoutParams().width);assertEquals(icon.height,c.image.getLayoutParams().height);assertEquals(45,c.logo.getLayoutParams().width);CandidateToolbar.hide(c);assertEquals(64,c.getLayoutParams().height);}

 @Test public void hostMarginChangesCannotMoveMenuOrAccumulateOffsets(){Candidate c=new Candidate();c.layout(0,0,400,100);c.original.layout(0,0,400,100);c.normal.layout(0,0,400,100);c.logo.layout(0,0,100,100);c.image.layout(20,20,80,80);CandidateToolbar.show(c);c.normal.layout(16,0,400,100);c.logo.layout(0,0,100,100);c.image.layout(20,20,80,80);CandidateToolbar.State state=CandidateToolbar.states.get(c);CandidateToolbar.alignImage(c,state);float before=c.image.getTranslationX();for(int i=0;i<5;i++)CandidateToolbar.alignImage(c,state);assertEquals(before,c.image.getTranslationX(),0);android.graphics.Rect r=new android.graphics.Rect(0,0,60,60);c.offsetDescendantRectToMyCoords(c.image,r);assertEquals(50,r.centerX()+c.image.getTranslationX(),0);CandidateToolbar.hide(c);assertEquals(0,c.image.getTranslationX(),0);}

 @Test public void candidateIconsRemainLockedVerticallyWithoutDrift(){
  ClipboardCandidate c=new ClipboardCandidate();
  c.layout(0,0,400,100);c.original.layout(0,0,400,100);c.normal.layout(0,0,400,100);
  c.logo.layout(0,0,100,100);c.image.layout(20,20,80,80);c.close.layout(320,20,380,80);
  CandidateToolbar.show(c);
  CandidateToolbar.State state=CandidateToolbar.states.get(c);
  CandidateToolbar.alignImage(c,state);
  assertEquals(0,c.image.getTranslationY(),0);
  assertEquals(0,c.close.getTranslationY(),0);
  RelativeLayout.LayoutParams icon=(RelativeLayout.LayoutParams)c.image.getLayoutParams();
  assertNotEquals(0,icon.getRule(RelativeLayout.CENTER_VERTICAL));
  assertEquals(0,icon.getRule(RelativeLayout.ALIGN_PARENT_TOP));
  CandidateToolbar.hide(c);
 }
}
