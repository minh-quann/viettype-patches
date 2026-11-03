package vn.honor.viettype;
import java.util.*;
/** Keep native protocol language IDs, including all languages known to the host. */
public final class VietnameseFeatures {
 static final LinkedHashMap<Integer,String> NAMES=new LinkedHashMap<>();
 static {int[] ids={6,2,1,3,4,5,7,8,9,10,11,12,13,14,15,16,17,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39};String[] names={"Tiếng Việt","Tiếng Anh","Tiếng Trung giản thể","Tiếng Hàn","Tiếng Nhật","Tiếng Trung phồn thể (Hồng Kông)","Tiếng Ả Rập","Tiếng Thái","Tiếng Tây Ban Nha","Tiếng Đức","Tiếng Mã Lai","Tiếng Ý","Tiếng Bồ Đào Nha","Tiếng Indonesia","Tiếng Nga","Tiếng Thổ Nhĩ Kỳ","Tiếng Pháp","Tiếng Quảng Đông","Tiếng Filipino","Tiếng Hindi","Tiếng Ba Lan","Tiếng Séc","Tiếng Hà Lan","Tiếng Khmer","Tiếng Myanmar","Tiếng Ba Tư","Tiếng Gujarati","Tiếng Urdu","Tiếng Telugu","Tiếng Marathi","Tiếng Hebrew","Tiếng Bengal","Tiếng Tamil","Tiếng Ukraina","Tiếng Tây Tạng","Tiếng Kazakh","Tiếng Mông Cổ","Tiếng Uyghur"};for(int i=0;i<ids.length;i++)NAMES.put(ids[i],names[i]);}
 static String name(int id){return id==0?"Tự nhận diện":NAMES.containsKey(id)?NAMES.get(id):"Ngôn ngữ "+id;}
 public static Object languages(Object original){if(!(original instanceof List))return original;try{
  LinkedHashMap<Integer,Object> result=new LinkedHashMap<>();Class<?> item=Class.forName("com.tencent.wetype.plugin.hld.translatingwhilewriting.m");
  for(Map.Entry<Integer,String> e:NAMES.entrySet())result.put(e.getKey(),item.getConstructor(int.class,String.class).newInstance(e.getKey(),e.getValue()));
  for(Object value:(List<?>)original){int id=((Number)ClipboardExtras.call(value,"a")).intValue();if(id>0&&!result.containsKey(id))result.put(id,value);}
  return new ArrayList<>(result.values());
 }catch(Exception e){android.util.Log.e("VietType","Cannot expand translation languages",e);return original;}}
 public static void translationRequest(Object request){if(!Vietnamese.active()||request==null)return;try{Class<?> type=request.getClass();if(type.getField("cloudGeneralSearchType").getInt(request)!=4)return;type.getField("sourceLanguage").setInt(request,WorldTranslation.source());if(type.getField("targetLanguage").getInt(request)==0)type.getField("targetLanguage").setInt(request,WorldTranslation.target());}catch(Exception e){android.util.Log.e("VietType","Cannot configure translation request",e);}}
}
