package vn.honor.viettype;
import android.Manifest;import android.content.*;import android.content.pm.PackageManager;import android.database.Cursor;import android.database.ContentObserver;import android.net.Uri;import android.os.*;import android.provider.MediaStore;import android.util.AtomicFile;import org.json.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
/** Local screenshot archive, populated only after the user enables access. */
public final class ScreenshotStore {
 static Context app;static final ExecutorService io=Executors.newSingleThreadExecutor();static final Handler main=new Handler(Looper.getMainLooper());static boolean observing;
 static File dir(){File d=new File(app.getFilesDir(),"buwin-screenshots");d.mkdirs();return d;}
 static AtomicFile file(String n){return new AtomicFile(new File(dir(),n));}
 static String read(AtomicFile f,String fallback){try{byte[] b=f.readFully();return new String(b,"UTF-8");}catch(Exception e){return fallback;}}
 static void write(AtomicFile f,String s)throws Exception{FileOutputStream o=null;try{o=f.startWrite();o.write(s.getBytes("UTF-8"));f.finishWrite(o);}catch(Exception e){if(o!=null)f.failWrite(o);throw e;}}
 public static void init(Context c){app=c.getApplicationContext();if(app==null)app=c;}
 public static String permission(){return Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_IMAGES:Manifest.permission.READ_EXTERNAL_STORAGE;}
 public static boolean permitted(){return app!=null&&app.checkSelfPermission(permission())==PackageManager.PERMISSION_GRANTED;}
 public static synchronized boolean enabled(){try{return new JSONObject(read(file("config.json"),"{}")).optBoolean("enabled");}catch(Exception e){return false;}}
 public static synchronized void enable(boolean value){try{JSONObject c=new JSONObject(read(file("config.json"),"{}"));if(value&&!c.optBoolean("enabled"))c.put("since",System.currentTimeMillis()/1000);c.put("enabled",value);write(file("config.json"),c.toString());}catch(Exception e){android.util.Log.e("VietType","Screenshot setting failed",e);}kick();}
 public static void kick(){if(app==null)return;if(!observing&&permitted()){try{app.getContentResolver().registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,true,new ContentObserver(main){public void onChange(boolean self){schedule();}});observing=true;}catch(Exception e){android.util.Log.w("VietType","Screenshot observer unavailable",e);}}schedule();}
 static final Runnable task=()->io.execute(()->scan());
 static void schedule(){main.removeCallbacks(task);main.postDelayed(task,800);}
 public static boolean isScreenshot(String name,String path){String s=((name==null?"":name)+" "+(path==null?"":path)).toLowerCase(Locale.ROOT);return s.contains("screenshot")||s.contains("screen_shot")||s.contains("screen-shot")||s.contains("截屏")||s.contains("截图");}
 public static synchronized JSONArray list(){try{return new JSONArray(read(file("index.json"),"[]"));}catch(Exception e){return new JSONArray();}}
 public static void pin(String path){updatePin(path,false);}
 static void ensurePinned(String path){updatePin(path,true);}
 private static synchronized void updatePin(String path, boolean forcePinned){try{JSONArray a=list();for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(path.equals(r.optString("path"))){if(forcePinned&&r.optBoolean("pinned"))return;r.put("pinned",forcePinned||!r.optBoolean("pinned"));break;}}write(file("index.json"),a.toString());}catch(Exception e){android.util.Log.e("VietType","Screenshot pin failed",e);}}
 public static synchronized void remove(String path){try{JSONArray a=list(),b=new JSONArray();for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(path.equals(r.optString("path"))){File f=new File(path);if(f.getCanonicalFile().getParentFile().equals(dir().getCanonicalFile()))f.delete();}else b.put(r);}write(file("index.json"),b.toString());}catch(Exception e){android.util.Log.e("VietType","Screenshot deletion failed",e);}}
 public static synchronized void scan(){
  if(!enabled()||!permitted())return;
  try{long since=new JSONObject(read(file("config.json"),"{}")).optLong("since",System.currentTimeMillis()/1000);JSONArray records=list();JSONObject seen=new JSONObject(read(file("seen.json"),"{}"));
   String path=Build.VERSION.SDK_INT>=29?"relative_path":"_data";
   String selection="date_added>=?"+(Build.VERSION.SDK_INT>=29?" AND is_pending=0":"");
   try(Cursor cursor=app.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,new String[]{"_id","_display_name","date_added","mime_type",path},selection,new String[]{String.valueOf(since)},"date_added DESC")){
    int checked=0;while(cursor!=null&&cursor.moveToNext()&&checked++<200){long id=cursor.getLong(0),date=cursor.getLong(2);String key=id+":"+date,name=cursor.getString(1),mime=cursor.getString(3);if(seen.optBoolean(key)||!isScreenshot(name,cursor.getString(4)))continue;
     if(mime==null||!mime.startsWith("image/"))continue;
     File target=new File(dir(),"shot_"+id+"_"+date+(mime.equals("image/png")?".png":".jpg"));File temp=new File(target.getPath()+".tmp");
     try(InputStream in=app.getContentResolver().openInputStream(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,id));OutputStream out=new FileOutputStream(temp)){
      if(in==null)continue;byte[] buffer=new byte[16384];int n;long size=0;while((n=in.read(buffer))!=-1){size+=n;if(size>30L*1024*1024)throw new IOException("Screenshot too large");out.write(buffer,0,n);}
     }catch(Exception e){temp.delete();continue;}
     android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();options.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeFile(temp.getPath(),options);if(options.outWidth<1||options.outHeight<1){temp.delete();continue;}
     if(!temp.renameTo(target)){temp.delete();continue;}
     records.put(new JSONObject().put("key",key).put("name",name).put("path",target.getPath()).put("mime",mime).put("date",date).put("pinned",false));seen.put(key,true);
    }
   }
   List<JSONObject> sorted=new ArrayList<>();for(int i=0;i<records.length();i++)sorted.add(records.getJSONObject(i));Collections.sort(sorted,(a,b)->Long.compare(b.optLong("date"),a.optLong("date")));JSONArray kept=new JSONArray();int normal=0;for(JSONObject r:sorted){if(r.optBoolean("pinned")||normal++<50)kept.put(r);else new File(r.optString("path")).delete();}
   write(file("index.json"),kept.toString());write(file("seen.json"),seen.toString());ClipboardPanel.changed();
  }catch(Exception e){android.util.Log.w("VietType","Screenshot import failed",e);}
 }
}
