package vn.honor.viettype;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import android.inputmethodservice.InputMethodService;
import android.view.inputmethod.EditorInfo;
import java.util.*;
import java.lang.reflect.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(manifest=Config.NONE, sdk=34)
public class VietnameseFixTest {
 public static class Node {
  public String type; public float height,minimum,max=99,shrink; public int lines=1; public boolean padding;
  public List<Node> children=new ArrayList<>();
  public Node(String t,float h,Node... c){type=t;height=h;children.addAll(Arrays.asList(c));}
  public boolean O(){return false;}public String u(){return type;}public int b(){return children.size();}public Node a(int i){return children.get(i);}
  public String J(){return Float.isNaN(height)?"auto":Float.toString(height);}
  public void i1(float f){}public void g1(float f){minimum=f;}public void a1(){height=Float.NaN;}public void d1(float f){max=f;}
  public void setFlexShrink(float f){shrink=f;}public void setNumberOfLines(int i){lines=i;}public void setIncludeFontPadding(boolean p){padding=p;}
 }
 public static class Request {public int cloudGeneralSearchType=4,sourceLanguage=0,targetLanguage=0;}
 @Before public void setup()throws Exception {
  ClipboardExtras.app=RuntimeEnvironment.getApplication();ClipboardExtras.app.getSharedPreferences("buwin_translation",0).edit().clear().commit();
  Field field=Translator.class.getDeclaredField("translations");field.setAccessible(true);
  Map<String,String> map=new HashMap<>();map.put("设置", "Cài đặt bàn phím tiếng Việt");field.set(null,map);
  Field labels=Translator.class.getDeclaredField("labels");labels.setAccessible(true);labels.set(null,new HashSet<String>(map.values()));
 }
 @Test public void translatedCardsGrowBeforeYogaMeasuresAndPreserveMinimum(){
  Node text=new Node("RCTText",30),icon=new Node("RCTImageView",24);
  Node card=new Node("RCTView",60,text,icon),row=new Node("RCTView",100,card),root=new Node("RCTRootView",800,row);
  AdaptiveUi.direction(card,"row");AdaptiveUi.mark(text,"Cài đặt bàn phím tiếng Việt");AdaptiveUi.layout(root);
  assertTrue(Float.isNaN(card.height));assertEquals(60,card.minimum,0);assertEquals(24,icon.height,0);assertEquals(800,root.height,0);
  assertEquals(0,text.lines);assertTrue(text.padding);assertEquals(1,text.shrink,0);
  AdaptiveUi.layout(root);assertEquals(60,card.minimum,0);
 }
 @Test public void untranslatedCardsStayFixedAndFontHasReadableFloor(){
  Node card=new Node("RCTView",60,new Node("RCTText",20));Node root=new Node("RCTRootView",800,new Node("RCTView",300,card));
  AdaptiveUi.layout(root);assertEquals(60,card.height,0);assertEquals(14.08f,AdaptiveUi.font(16),.01f);assertEquals(11,AdaptiveUi.font(12),0);assertEquals(9,AdaptiveUi.font(9),0);
 }
 private void viSession(boolean allowed)throws Exception {
  InputMethodService service=Robolectric.buildService(InputMethodService.class).create().get();
  Field f=Vietnamese.class.getDeclaredField("current");f.setAccessible(true);f.set(null,new java.lang.ref.WeakReference<InputMethodService>(service));
  for(String name:new String[]{"enabled","eligible"}){Field b=Vietnamese.class.getDeclaredField(name);b.setAccessible(true);b.setBoolean(null,allowed);}
 }
 @Test public void translationAutoDetectsSourceAndRespectsExplicitTarget()throws Exception {
  viSession(true);Request r=new Request();VietnameseFeatures.translationRequest(r);assertEquals(0,r.sourceLanguage);assertEquals(2,r.targetLanguage);
  r.targetLanguage=6;VietnameseFeatures.translationRequest(r);assertEquals(0,r.sourceLanguage);assertEquals(6,r.targetLanguage);
  r.cloudGeneralSearchType=1;r.sourceLanguage=0;r.targetLanguage=0;VietnameseFeatures.translationRequest(r);assertEquals(0,r.sourceLanguage);assertEquals(0,r.targetLanguage);
 }
 @Test public void passwordOrEnglishSessionDoesNotOverrideTranslation()throws Exception {
  viSession(false);Request r=new Request();VietnameseFeatures.translationRequest(r);assertEquals(0,r.sourceLanguage);assertEquals(0,r.targetLanguage);
 }
 @Test public void voiceSessionChangeInvalidatesPendingResults()throws Exception {
  Field f=VietnameseVoice.class.getDeclaredField("generation");f.setAccessible(true);int before=f.getInt(null);
  VietnameseVoice.cancel();assertEquals(before+1,f.getInt(null));
 }

 public static class PhraseView {android.widget.TextView title=new android.widget.TextView(RuntimeEnvironment.getApplication());private android.widget.TextView getEditCustomPhraseTitleIv(){return title;}}
 @Test public void phraseTitleFromLayoutUsesVietnameseTranslation()throws Exception{Field f=Translator.class.getDeclaredField("translations");f.setAccessible(true);Map<String,String> labels=new HashMap<>();labels.put("添加快捷发送","Thêm nội dung gửi nhanh");f.set(null,labels);PhraseView view=new PhraseView();view.title.setText("添加快捷发送");NativePanels.phrase(view);assertEquals("Thêm nội dung gửi nhanh",view.title.getText().toString());}
 @Test public void voiceIntentRequestsVietnameseAndOnlyOneResult(){
  android.content.Intent request=VietnameseVoice.request();
  assertEquals(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH,request.getAction());
  assertEquals("vi-VN",request.getStringExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE));
  assertEquals(1,request.getIntExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS,0));
 }
 @Test public void nativeLabelsFitWithoutChangingHostConstraintsOrEditableText()throws Exception {
  android.app.Activity activity=Robolectric.buildActivity(android.app.Activity.class).setup().get();
  android.widget.LinearLayout card=new android.widget.LinearLayout(activity);
  card.setLayoutParams(new android.view.ViewGroup.LayoutParams(300,60));
  android.widget.TextView label=new android.widget.TextView(activity);label.setText("Cài đặt bàn phím tiếng Việt");label.setTextSize(20);label.setMaxLines(3);
  card.addView(label,new android.view.ViewGroup.LayoutParams(280,30));
  android.widget.EditText editor=new android.widget.EditText(activity);editor.setText(label.getText());editor.setTextSize(20);card.addView(editor);
  Method m=AdaptiveUi.class.getDeclaredMethod("nativeLabels",android.view.View.class);m.setAccessible(true);m.invoke(null,card);
  assertEquals(30,label.getLayoutParams().height);assertEquals(60,card.getLayoutParams().height);assertEquals(0,card.getMinimumHeight());
  assertEquals(android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM,label.getAutoSizeTextType());assertEquals(0,editor.getAutoSizeTextType());
  m.invoke(null,card);assertEquals(60,card.getLayoutParams().height);
 }

 @Test public void virtualTextDoesNotAbortOtherCards(){
  Node span=new Node("RCTText",0){public boolean O(){return true;}public String J(){throw new AssertionError("Virtual nodes have no YogaNode");}};
  Node text=new Node("RCTText",30,span),card=new Node("RCTView",60,text);
  Node root=new Node("RCTRootView",800,new Node("RCTView",300,card));
  AdaptiveUi.mark(span,"Cài đặt bàn phím tiếng Việt");AdaptiveUi.layout(root);
  assertTrue(Float.isNaN(card.height));assertEquals(60,card.minimum,0);assertEquals(0,text.lines);
 }

 @Test public void rowLabelColumnShrinksButScrollContentDoesNot(){
  Node text=new Node("RCTText",30),column=new Node("RCTView",60,text),toggle=new Node("RCTSwitch",30);
  Node row=new Node("RCTView",60,column,toggle),page=new Node("RCTView",500,row),root=new Node("RCTRootView",800,page);
  AdaptiveUi.direction(row,"row");AdaptiveUi.mark(text,"Cài đặt bàn phím tiếng Việt");AdaptiveUi.layout(root);
  assertEquals(1,column.shrink,0);assertEquals(0,page.shrink,0);assertEquals(0,toggle.shrink,0);
 }
}
