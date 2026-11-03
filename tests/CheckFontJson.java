import com.google.gson.*;import java.util.*;import java.util.zip.*;import java.io.*;
public class CheckFontJson {
 static int count;static Gson gson=new Gson();
 static void visit(JsonElement e){if(e.isJsonArray()){for(JsonElement c:e.getAsJsonArray())visit(c);}else if(e.isJsonObject()){for(Map.Entry<String,JsonElement> p:e.getAsJsonObject().entrySet()){if(p.getKey().equals("mainTextSize")){int[] sizes=gson.fromJson(p.getValue(),int[].class);for(int n:sizes)if(n<0)throw new AssertionError();count++;}visit(p.getValue());}}}
 public static void main(String[] args)throws Exception{int files=0;try(ZipFile z=new ZipFile(args[0])){for(ZipEntry e:Collections.list(z.entries())){if(e.getName().startsWith("assets/keyboard/output/")&&e.getName().endsWith(".json")){try(Reader r=new InputStreamReader(z.getInputStream(e),"UTF-8")){visit(JsonParser.parseReader(r));files++;}}}}System.out.println("PASS "+files+" keyboard layouts; "+count+" font arrays parsed as int[] using Gson");}
}
