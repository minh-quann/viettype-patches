package vn.honor.viettype;
import android.graphics.Color;import android.view.*;import android.widget.*;import java.util.*;
/** A bounded grid containing every Vietnamese shape and tone for the held letter. */
public final class AccentPopup {
 static final String[] ROWS={"aàáảãạ","ăằắẳẵặ","âầấẩẫậ","eèéẻẽẹ","êềếểễệ","iìíỉĩị","oòóỏõọ","ôồốổỗộ","ơờớởỡợ","uùúủũụ","ưừứửữự","yỳýỷỹỵ","dđ"};
 PopupWindow window;GridLayout grid;String letters;int left,top,cell,columns,selected=0;android.graphics.Rect anchor;
 static String variants(char c){if(c=='.')return ".,?!:;…@#&()";char lower=Character.toLowerCase(c);String group="";
  for(String row:ROWS)if(row.indexOf(lower)>=0){char base=row.charAt(0);group=("aăâ".indexOf(base)>=0)?ROWS[0]+ROWS[1]+ROWS[2]:("eê".indexOf(base)>=0)?ROWS[3]+ROWS[4]:("oôơ".indexOf(base)>=0)?ROWS[6]+ROWS[7]+ROWS[8]:("uư".indexOf(base)>=0)?ROWS[9]+ROWS[10]:row;break;}
  return Character.isUpperCase(c)?group.toUpperCase(Locale.ROOT):group;
 }
 AccentPopup(View keyboard,char c,android.graphics.Rect key){letters=variants(c);cell=ClipboardExtras.dp(keyboard,40);columns=Math.min(6,letters.length());int rows=(letters.length()+columns-1)/columns;
  grid=new GridLayout(keyboard.getContext());grid.setColumnCount(columns);grid.setRowCount(rows);int pad=ClipboardExtras.dp(keyboard,6);grid.setPadding(pad,pad,pad,pad);
  for(int i=0;i<letters.length();i++){TextView text=new TextView(keyboard.getContext());text.setText(String.valueOf(letters.charAt(i)));text.setTextColor(PopupSkin.color(keyboard,"ime_key_text_color",Color.WHITE));text.setTextSize(21);text.setGravity(Gravity.CENTER);text.setIncludeFontPadding(true);GridLayout.LayoutParams p=new GridLayout.LayoutParams(GridLayout.spec(i/columns),GridLayout.spec(i%columns));p.width=p.height=cell;grid.addView(text,p);}
  int width=cell*columns+pad*2,body=cell*rows+pad*2,height=body+ClipboardExtras.dp(keyboard,12);int[] pos=new int[2];keyboard.getLocationInWindow(pos);anchor=new android.graphics.Rect(key);anchor.offset(pos[0],pos[1]);int screen=keyboard.getRootView().getWidth();left=Math.max(0,Math.min(screen-width,pos[0]+key.centerX()-width/2));top=Math.max(0,pos[1]+key.top-height-ClipboardExtras.dp(keyboard,2));
  FrameLayout frame=new FrameLayout(keyboard.getContext());frame.setBackground(PopupSkin.anchored(keyboard,body,anchor.centerX()-left));frame.addView(grid,new FrameLayout.LayoutParams(-1,body));window=new PopupWindow(frame,width,height,false);window.setTouchable(false);window.setClippingEnabled(true);window.setElevation(ClipboardExtras.dp(keyboard,8));window.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);window.showAtLocation(keyboard,Gravity.TOP|Gravity.LEFT,left,top);highlight(0);
 }
 void move(float x,float y){int pad=grid.getPaddingLeft(),col=(int)Math.floor((x-left-pad)/cell),row=(int)Math.floor((y-top-pad)/cell);int index=row*columns+col;highlight(col>=0&&col<columns&&row>=0&&index<letters.length()?index:anchor.contains((int)x,(int)y)?0:-1);}
 void highlight(int index){if(selected==index&&grid.getChildAt(0).getBackground()!=null)return;selected=index;for(int i=0;i<grid.getChildCount();i++)grid.getChildAt(i).setBackground(i==index?ClipboardExtras.pill(0xff3489ff):null);}
 String chosen(){return selected>=0?String.valueOf(letters.charAt(selected)):null;}
 void dismiss(){if(window!=null)window.dismiss();}
}
