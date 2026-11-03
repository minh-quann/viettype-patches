package vn.honor.viettype;
import java.io.*;import java.util.*;import java.util.concurrent.*;import android.util.AtomicFile;import org.json.*;
/** Bounded, on-device word frequencies and next-word pairs. */
public final class UserWords {
 private final File path;private final Map<String,Integer> words=new HashMap<>(),pairs=new HashMap<>();private final ExecutorService io=Executors.newSingleThreadExecutor();private boolean saving;private long generation;
 public UserWords(File file){path=file;try{JSONObject root=new JSONObject(new String(new AtomicFile(path).readFully(),"UTF-8"));read(root.optJSONObject("words"),words);read(root.optJSONObject("pairs"),pairs);}catch(Exception ignored){}}
 static void read(JSONObject o,Map<String,Integer> out){if(o==null)return;Iterator<String> keys=o.keys();while(keys.hasNext()){String k=keys.next();out.put(k,Math.max(1,o.optInt(k,1)));}}
 static String clean(String s){if(s==null)return "";s=s.toLowerCase(Locale.ROOT).trim();return s.length()<=32&&Telex.fold(s).matches("[a-z]+")?s:"";}
 public synchronized void learn(String previous,String word){word=clean(word);previous=clean(previous);if(word.isEmpty())return;words.put(word,Math.min(100000,words.getOrDefault(word,0)+1));if(!previous.isEmpty()){String key=previous+"\t"+word;pairs.put(key,Math.min(100000,pairs.getOrDefault(key,0)+1));}trim(words,2000);trim(pairs,5000);generation++;if(!saving){saving=true;io.execute(this::save);}}
 static void trim(Map<String,Integer> map,int max){while(map.size()>max){String lowest=null;int score=Integer.MAX_VALUE;for(Map.Entry<String,Integer> e:map.entrySet())if(e.getValue()<score){lowest=e.getKey();score=e.getValue();}map.remove(lowest);}}
 void save(){while(true){String json;long version;synchronized(this){version=generation;try{json=new JSONObject().put("words",new JSONObject(words)).put("pairs",new JSONObject(pairs)).toString();}catch(Exception e){saving=false;return;}}AtomicFile f=new AtomicFile(path);FileOutputStream out=null;try{path.getParentFile().mkdirs();out=f.startWrite();out.write(json.getBytes("UTF-8"));f.finishWrite(out);}catch(Exception e){if(out!=null)f.failWrite(out);}synchronized(this){if(version==generation){saving=false;notifyAll();return;}}}}
 public synchronized List<String> predict(String previous,int limit){
  String context=clean(previous);List<String> result=new ArrayList<>();
  for(String word:words.keySet())if(word.length()>1&&pairs.getOrDefault(context+"\t"+word,0)>=3)result.add(word);
  result.sort((a,b)->{int rank=Integer.compare(pairs.get(context+"\t"+b),pairs.get(context+"\t"+a));return rank==0?a.compareTo(b):rank;});
  return new ArrayList<>(result.subList(0,Math.min(limit,result.size())));
 }
 public synchronized List<String> suggest(String prefix,String previous,int limit){String key=Telex.fold(prefix==null?"":prefix);String context=clean(previous);List<String> result=new ArrayList<>();for(String word:words.keySet())if(Telex.fold(word).startsWith(key)&&(!key.isEmpty()||(!context.isEmpty()&&pairs.getOrDefault(context+"\t"+word,0)>0)))result.add(word);result.sort((a,b)->{int sa=words.get(a)+50*pairs.getOrDefault(context+"\t"+a,0),sb=words.get(b)+50*pairs.getOrDefault(context+"\t"+b,0);int rank=Integer.compare(sb,sa);return rank==0?a.compareTo(b):rank;});if(result.size()>limit)result=new ArrayList<>(result.subList(0,limit));if(prefix!=null&&!prefix.isEmpty()&&Character.isUpperCase(prefix.charAt(0)))for(int i=0;i<result.size();i++){String w=result.get(i);result.set(i,Character.toUpperCase(w.charAt(0))+w.substring(1));}return result;}
 synchronized void awaitSaved()throws InterruptedException{long end=System.currentTimeMillis()+5000;while(saving&&System.currentTimeMillis()<end)wait(50);}
}
