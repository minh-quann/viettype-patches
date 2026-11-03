package vn.honor.viettype;
import android.view.inputmethod.*;
/** Move the editor selection itself; DPAD at an edge can move focus out of the editor. */
public final class SpaceCursor {
 static void move(InputConnection input,int x,int y){if(input==null||(x==0&&y==0))return;
  try{
   ExtractedTextRequest request=new ExtractedTextRequest();request.hintMaxChars=65536;request.hintMaxLines=4096;
   ExtractedText text=input.getExtractedText(request,0);
   if(text!=null&&text.text!=null&&text.selectionEnd>=0){
    int next=position(text.text,text.selectionEnd,x,y);input.setSelection(text.startOffset+next,text.startOffset+next);return;
   }
   if(android.os.Build.VERSION.SDK_INT>=31){SurroundingText textAround=input.getSurroundingText(4096,4096,0);if(textAround!=null&&textAround.getOffset()>=0){int next=position(textAround.getText(),textAround.getSelectionEnd(),x,y);int absolute=textAround.getOffset()+next;input.setSelection(absolute,absolute);}}
  }catch(RuntimeException e){android.util.Log.w("VietType","Editor did not provide cursor context",e);}
 }
 static int position(CharSequence chars,int cursor,int x,int y){String text=chars.toString();int next=Math.max(0,Math.min(text.length(),cursor));
  for(int i=0;i<Math.min(Math.abs(x),30);i++){
   if(x<0&&next>0){next=text.offsetByCodePoints(next,-1);while(next>0&&mark(text.codePointAt(next)))next=text.offsetByCodePoints(next,-1);}
   else if(x>0&&next<text.length()){next=text.offsetByCodePoints(next,1);while(next<text.length()&&mark(text.codePointAt(next)))next=text.offsetByCodePoints(next,1);}
  }
  for(int i=0;i<Math.min(Math.abs(y),8);i++){
   int lineStart=text.lastIndexOf('\n',Math.max(-1,next-1))+1,column=next-lineStart;
   if(y<0&&lineStart>0){int end=lineStart-1,start=text.lastIndexOf('\n',Math.max(-1,end-1))+1;next=Math.min(end,start+column);}
   else if(y>0){int end=text.indexOf('\n',next);if(end>=0){int start=end+1,following=text.indexOf('\n',start);next=Math.min(following<0?text.length():following,start+column);}}
  }
  // Never leave the caret inside a UTF-16 surrogate pair.
  if(next>0&&next<text.length()&&Character.isLowSurrogate(text.charAt(next))&&Character.isHighSurrogate(text.charAt(next-1)))next--;
  return next;
 }
 static boolean mark(int c){int t=Character.getType(c);return t==Character.NON_SPACING_MARK||t==Character.COMBINING_SPACING_MARK||t==Character.ENCLOSING_MARK;}
 public static void cancel(){KeyGestures.cancel();}
}
