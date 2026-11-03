package vn.honor.viettype;
import org.junit.*;import static org.junit.Assert.*;
public class TelexTest {
 @Test public void shapesAndTonesCanBeEnteredBeforeOrAfterTheCoda(){
  String[][] samples={{"duongdwf","đường"},{"dduongfw","đường"},{"duowngfd","đường"},{"ddufowng","đường"},{"tuanas","tuấn"},{"giaauf","giầu"},{"nguoiwf","người"},{"tieengs","tiếng"},{"tiseeng","tiếng"},{"nguwowif","người"},{"ddawng","đăng"},{"ddoongf","đồng"},{"quawng","quăng"},{"quoocs","quốc"},{"hoachj","hoạch"},{"khuya","khuya"},{"khuyru","khuỷu"},{"ass","as"},{"aaa","aa"},{"ddd","dd"},{"uoww","uow"},{"asz","a"},{"aaz","a"},{"dduowngfz","duong"},{"ww","w"}};
  for(String[] pair:samples){assertEquals(pair[0],pair[1],Telex.render(pair[0]));}
 }
 @Test public void allVietnameseAccentShapesAndCaseRemainEditable(){for(String row:AccentPopup.ROWS)for(int i=0;i<row.length();i++){String letter=String.valueOf(row.charAt(i));assertEquals(letter,Telex.render(letter));assertEquals(letter.toUpperCase(java.util.Locale.ROOT),Telex.render(letter.toUpperCase(java.util.Locale.ROOT)));}assertEquals("thắng",Telex.render("thắng"));assertEquals("thằng",Telex.render("thắngf"));assertEquals("Tuấn",Telex.render("Tuanas"));}
 @Test public void everyPopupContainsOnlyCompleteVietnameseRows(){assertEquals(18,AccentPopup.variants('a').length());assertEquals(12,AccentPopup.variants('e').length());assertEquals(18,AccentPopup.variants('o').length());assertEquals(12,AccentPopup.variants('u').length());assertEquals("dđ",AccentPopup.variants('d'));assertEquals("YỲÝỶỸỴ",AccentPopup.variants('Y'));for(char c:new char[]{'a','e','i','o','u','y'}){String variants=AccentPopup.variants(c);assertEquals(variants.length(),variants.chars().distinct().count());assertFalse(variants.contains("ā"));assertFalse(variants.contains("ǎ"));}}
 @Test public void backspaceReplaysLateToneAndShapeKeys(){String raw="duongdwf";String[] expected={"","d","du","duo","duon","duong","đuong","đương","đường"};for(int end=0;end<=raw.length();end++)assertEquals(expected[end],Telex.render(raw.substring(0,end)));}
}
