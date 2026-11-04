package vn.honor.viettype;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import android.view.*;import android.widget.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(manifest=Config.NONE,sdk=34) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ToolGridTest {
 public static class Tile extends FrameLayout {TextView label;View icon;Tile(){super(RuntimeEnvironment.getApplication());label=new TextView(getContext());label.setText("Tùy chỉnh thanh công cụ");icon=new View(getContext());addView(label,new FrameLayout.LayoutParams(70,20));addView(icon,new FrameLayout.LayoutParams(24,24));}private TextView getTextTv(){return label;}private View getIconIv(){return icon;}}
 @Test public void nativeAccessorsSurviveResourceIdRemapping(){Tile tile=new Tile();ToolGrid.fit(tile);assertEquals("Thanh công cụ",tile.label.getText().toString());assertSame(tile.label.getParent(),tile.icon.getParent());assertNotSame(tile,tile.label.getParent());assertEquals(2,tile.label.getMaxLines());}

 public static class Model {FrameLayout tile;Model(){tile=new FrameLayout(RuntimeEnvironment.getApplication());TextView text=new TextView(tile.getContext());text.setId(2);text.setText("Tạo ảnh từ văn bản");ImageView icon=new ImageView(tile.getContext());icon.setId(1);tile.addView(text);tile.addView(icon);}public View d(){return tile;}}
 @Test public void menuModelKeepsNativeIdsAndShortensLabel(){Model model=new Model();ToolGrid.fitModel(model);TextView label=model.tile.findViewById(2);assertEquals("Tạo ảnh chữ",label.getText().toString());assertEquals(2,label.getMaxLines());assertNotNull(model.tile.findViewById(1));}
 @Test public void longVietnameseToolNamesFitTwoLinesWithoutCropping(){for(String name:new String[]{"Tùy chỉnh thanh công cụ","Tạo ảnh từ văn bản","Chỉnh sửa văn bản","Diễn đạt linh hoạt","Nhập chữ phồn thể"}){
  TextView text=new TextView(RuntimeEnvironment.getApplication());text.setText(name);text.setTextSize(12);text.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));ToolGrid.fitLabel(text);int w=ClipboardExtras.dp(text,68),h=text.getLayoutParams().height;text.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));text.layout(0,0,w,h);
  assertNotNull(text.getLayout());int lines=text.getLayout().getLineCount();assertTrue(name,lines<=2);assertEquals(name,ToolGrid.shortName(name).length(),text.getLayout().getLineEnd(lines-1));assertTrue(name,text.getLayout().getLineBottom(lines-1)+text.getCompoundPaddingTop()+text.getCompoundPaddingBottom()<=h);
 }}
 @Test public void relayoutIsStableAndKeepsAction(){TextView text=new TextView(RuntimeEnvironment.getApplication());text.setLayoutParams(new LinearLayout.LayoutParams(70,20));final boolean[] click={false};text.setOnClickListener(v->click[0]=true);ToolGrid.fitLabel(text);ViewGroup.LayoutParams params=text.getLayoutParams();ToolGrid.fitLabel(text);assertSame(params,text.getLayoutParams());text.performClick();assertTrue(click[0]);assertEquals(2,text.getMaxLines());}

 static final class SavedToolbar {
  private final java.util.List<Integer> tools;
  SavedToolbar(java.util.List<Integer> tools){this.tools=java.util.List.copyOf(tools);}
  public java.util.List<Integer> getToolsList(){return tools;}
  public Builder toBuilder(){return new Builder(tools);}
  static final class Builder {
   private final java.util.List<Integer> tools;
   Builder(java.util.List<Integer> tools){this.tools=new java.util.ArrayList<>(tools);}
   public void clearTools(){tools.clear();}
   public void addAllTools(Iterable<Integer> values){values.forEach(tools::add);}
   public SavedToolbar build(){return new SavedToolbar(tools);}
  }
 }

 @Test public void previouslyPinnedAiToolsAreRemovedWithoutChangingOtherToolOrder(){
  SavedToolbar saved=new SavedToolbar(java.util.List.of(4,1048576,32,67108864,8));
  SavedToolbar cleaned=(SavedToolbar)ToolGrid.filterAiToolbarConfig(saved);
  assertEquals(java.util.List.of(4,32,8),cleaned.getToolsList());
  assertSame(cleaned,ToolGrid.filterAiToolbarConfig(cleaned));
  assertEquals(5,saved.getToolsList().size());
 }
}
