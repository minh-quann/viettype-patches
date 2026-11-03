package vn.honor.viettype;
import android.view.*;import android.widget.*;
/** Show the unmodified clipboard text in the existing keyboard panel. */
public final class ClipboardPreview {
 public static boolean render(Object keyboard){try{
  View root=(View)keyboard;ScrollView scroll=(ScrollView)ClipboardExtras.field(keyboard,"v");LinearLayout content=(LinearLayout)ClipboardExtras.field(keyboard,"w");String text=(String)ClipboardExtras.field(keyboard,"z");
  content.removeAllViews();content.setOrientation(LinearLayout.VERTICAL);int pad=ClipboardExtras.dp(root,16);content.setPadding(pad,pad,pad,pad);scroll.setOnTouchListener(null);scroll.setFillViewport(false);
  TextView body=new TextView(root.getContext());body.setText(text==null?"":text);body.setTextSize(16);body.setTextColor(PopupSkin.color(root,"ime_key_text_color",0xffeeeeee));body.setIncludeFontPadding(true);body.setSingleLine(false);body.setMaxLines(Integer.MAX_VALUE);body.setGravity(Gravity.START|Gravity.TOP);body.setLineSpacing(ClipboardExtras.dp(root,3),1);content.addView(body,new LinearLayout.LayoutParams(-1,-2));
  TextView title=(TextView)ClipboardExtras.call(keyboard,"getMDescTitleText");title.setText("Nội dung đầy đủ");title.setTextSize(16);return true;
 }catch(Exception e){android.util.Log.e("VietType","Cannot render full clipboard preview",e);return false;}}
 public static float candidateSize(){android.content.res.Resources resources=ClipboardExtras.app==null?android.content.res.Resources.getSystem():ClipboardExtras.app.getResources();return android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,16,resources.getDisplayMetrics());}
}
