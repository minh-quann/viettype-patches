package vn.honor.viettype;
import android.Manifest;import android.content.*;import android.content.pm.PackageManager;import android.database.Cursor;import android.database.ContentObserver;import android.net.Uri;import android.os.*;import android.provider.MediaStore;import android.util.AtomicFile;import org.json.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
/** Local screenshot archive with lifecycle-aware querying matching Gboard behavior. */
public final class ScreenshotStore {
 static Context app;static final ExecutorService io=Executors.newSingleThreadExecutor();static final Handler main=new Handler(Looper.getMainLooper());
 static volatile boolean observing;static ContentObserver observer;
 static File dir(){File d=new File(app.getFilesDir(),"buwin-screenshots");d.mkdirs();return d;}
 static AtomicFile file(String n){return new AtomicFile(new File(dir(),n));}
 static String read(AtomicFile f,String fallback){try{byte[] b=f.readFully();return new String(b,"UTF-8");}catch(Exception e){return fallback;}}
 static void write(AtomicFile f,String s)throws Exception{FileOutputStream o=null;try{o=f.startWrite();o.write(s.getBytes("UTF-8"));f.finishWrite(o);}catch(Exception e){if(o!=null)f.failWrite(o);throw e;}}
 public static void init(Context c){app=c.getApplicationContext();if(app==null)app=c;}
 public static String permission(){return Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_IMAGES:Manifest.permission.READ_EXTERNAL_STORAGE;}
 public static boolean permitted(){return app!=null&&app.checkSelfPermission(permission())==PackageManager.PERMISSION_GRANTED;}
 public static synchronized boolean enabled(){try{return new JSONObject(read(file("config.json"),"{}")).optBoolean("enabled");}catch(Exception e){return false;}}
 public static synchronized void enable(boolean value){
  try{
   JSONObject c=new JSONObject(read(file("config.json"),"{}"));
   if(value&&!c.optBoolean("enabled"))c.put("since",System.currentTimeMillis()/1000);
   c.put("enabled",value);
   write(file("config.json"),c.toString());
  }catch(Exception e){android.util.Log.e("VietType","Screenshot setting failed",e);}
  if(!value)stopObserving();
  else if(Vietnamese.active())startObserving();
 }

 /** Lifecycle hook: start observing only when keyboard is shown (matching Gboard). */
 public static synchronized void startObserving(){
  if(app==null||!enabled()||!permitted()||observing)return;
  try{
   observer=new ContentObserver(main){
    public void onChange(boolean self){schedule();}
    public void onChange(boolean self,Uri uri){if(uri!=null)onContentChanged(uri);else schedule();}
   };
   app.getContentResolver().registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,true,observer);
   observing=true;
  }catch(Exception e){android.util.Log.w("VietType","Screenshot observer unavailable",e);}
  schedule();
 }

 /** Lifecycle hook: immediately unregister observer when keyboard is hidden/closed. */
 public static synchronized void stopObserving(){
  main.removeCallbacks(task);
  if(observing&&app!=null&&observer!=null){
   try{app.getContentResolver().unregisterContentObserver(observer);}catch(Exception ignored){}
  }
  observer=null;
  observing=false;
 }

 /** Backwards compatibility kick: schedule a debounced scan only if currently active. */
 public static void kick(){if(observing)schedule();}
 static final Runnable task=()->io.execute(()->scan());
 static void schedule(){main.removeCallbacks(task);main.postDelayed(task,800);}

 /** Targeted query for single changed URI, matching Gboard ClipboardDataHandler logic. */
 static void onContentChanged(Uri uri){
  if(!enabled()||!permitted()||app==null)return;
  io.execute(()->{
   try{
    String pathCol=Build.VERSION.SDK_INT>=29?"relative_path":"_data";
    try(Cursor cursor=app.getContentResolver().query(uri,new String[]{"_id","_display_name","date_added","mime_type",pathCol},null,null,null)){
     if(cursor!=null&&cursor.moveToFirst()){
      long id=cursor.getLong(0);String name=cursor.getString(1);long date=cursor.getLong(2);String mime=cursor.getString(3);String path=cursor.getString(4);
      if(mime==null||!mime.startsWith("image/")||!isScreenshot(name,path))return;
      importSingle(id,name,date,mime,ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,id));
     }
    }
   }catch(Exception ignored){}
  });
 }

 private static synchronized void importSingle(long id,String name,long date,String mime,Uri uri){
  if(!enabled()||!permitted()||app==null)return;
  try{
   String key=id+":"+date;
   JSONObject seen=new JSONObject(read(file("seen.json"),"{}"));
   if(seen.optBoolean(key))return;
   File target=new File(dir(),"shot_"+id+"_"+date+(mime.equals("image/png")?".png":".jpg"));
   File temp=new File(target.getPath()+".tmp");
   try(InputStream in=app.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(temp)){
    if(in==null)return;
    byte[] buffer=new byte[16384];int n;long size=0;
    while((n=in.read(buffer))!=-1){size+=n;if(size>30L*1024*1024)throw new IOException("Screenshot too large");out.write(buffer,0,n);}
   }catch(Exception e){temp.delete();return;}
   android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
   options.inJustDecodeBounds=true;
   android.graphics.BitmapFactory.decodeFile(temp.getPath(),options);
   if(options.outWidth<1||options.outHeight<1){temp.delete();return;}
   if(!temp.renameTo(target)){temp.delete();return;}
   JSONArray records=list();
   records.put(new JSONObject().put("key",key).put("name",name).put("path",target.getPath()).put("mime",mime).put("date",date).put("pinned",false));
   seen.put(key,true);
   saveRecordsAndPrune(records,seen);
   ClipboardPanel.changed();
  }catch(Exception e){android.util.Log.w("VietType","Screenshot single import failed",e);}
 }

 public static boolean isScreenshot(String name,String path){String s=((name==null?"":name)+" "+(path==null?"":path)).toLowerCase(Locale.ROOT);return s.contains("screenshot")||s.contains("screen_shot")||s.contains("screen-shot")||s.contains("截屏")||s.contains("截图");}
 public static synchronized JSONArray list(){try{return new JSONArray(read(file("index.json"),"[]"));}catch(Exception e){return new JSONArray();}}
 public static void pin(String path){updatePin(path,false);}
 static void ensurePinned(String path){updatePin(path,true);}
 private static synchronized void updatePin(String path, boolean forcePinned){try{JSONArray a=list();for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(path.equals(r.optString("path"))){if(forcePinned&&r.optBoolean("pinned"))return;r.put("pinned",forcePinned||!r.optBoolean("pinned"));break;}}write(file("index.json"),a.toString());}catch(Exception e){android.util.Log.e("VietType","Screenshot pin failed",e);}}
 public static synchronized void remove(String path){try{JSONArray a=list(),b=new JSONArray();for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(path.equals(r.optString("path"))){File f=new File(path);if(f.getCanonicalFile().getParentFile().equals(dir().getCanonicalFile()))f.delete();}else b.put(r);}write(file("index.json"),b.toString());}catch(Exception e){android.util.Log.e("VietType","Screenshot deletion failed",e);}}

 private static void saveRecordsAndPrune(JSONArray records,JSONObject seen)throws Exception{
  List<JSONObject> sorted=new ArrayList<>();
  for(int i=0;i<records.length();i++)sorted.add(records.getJSONObject(i));
  Collections.sort(sorted,(a,b)->Long.compare(b.optLong("date"),a.optLong("date")));
  JSONArray kept=new JSONArray();int normal=0;
  for(JSONObject r:sorted){
   if(r.optBoolean("pinned")||normal++<50)kept.put(r);
   else new File(r.optString("path")).delete();
  }
  write(file("index.json"),kept.toString());
  write(file("seen.json"),seen.toString());
 }

 public static synchronized void scan(){
  if(!enabled()||!permitted())return;
  try{
   long since=new JSONObject(read(file("config.json"),"{}")).optLong("since",System.currentTimeMillis()/1000);
   JSONArray records=list();
   JSONObject seen=new JSONObject(read(file("seen.json"),"{}"));
   String path=Build.VERSION.SDK_INT>=29?"relative_path":"_data";
   String selection="date_added>=?"+(Build.VERSION.SDK_INT>=29?" AND is_pending=0":"");
   int imported=0;
   try(Cursor cursor=app.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,new String[]{"_id","_display_name","date_added","mime_type",path},selection,new String[]{String.valueOf(since)},"date_added DESC")){
    int checked=0;while(cursor!=null&&cursor.moveToNext()&&checked++<200){
     long id=cursor.getLong(0),date=cursor.getLong(2);
     String key=id+":"+date,name=cursor.getString(1),mime=cursor.getString(3);
     if(seen.optBoolean(key)||!isScreenshot(name,cursor.getString(4)))continue;
     if(mime==null||!mime.startsWith("image/"))continue;
     File target=new File(dir(),"shot_"+id+"_"+date+(mime.equals("image/png")?".png":".jpg"));File temp=new File(target.getPath()+".tmp");
     try(InputStream in=app.getContentResolver().openInputStream(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,id));OutputStream out=new FileOutputStream(temp)){
      if(in==null)continue;byte[] buffer=new byte[16384];int n;long size=0;while((n=in.read(buffer))!=-1){size+=n;if(size>30L*1024*1024)throw new IOException("Screenshot too large");out.write(buffer,0,n);}
     }catch(Exception e){temp.delete();continue;}
     android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();options.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeFile(temp.getPath(),options);if(options.outWidth<1||options.outHeight<1){temp.delete();continue;}
     if(!temp.renameTo(target)){temp.delete();continue;}
     records.put(new JSONObject().put("key",key).put("name",name).put("path",target.getPath()).put("mime",mime).put("date",date).put("pinned",false));seen.put(key,true);
     imported++;
    }
   }
   if(imported>0){
    saveRecordsAndPrune(records,seen);
    ClipboardPanel.changed();
   }
  }catch(Exception e){android.util.Log.w("VietType","Screenshot import failed",e);}
 }
}
