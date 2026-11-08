package vn.honor.viettype;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;

/** Only shell/root may install the GPU backdrop bridge. No exported image access. */
public final class GlassGpuProvider extends ContentProvider {
    static volatile IBinder bridge;
    public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        int uid = Binder.getCallingUid();
        if (uid != 2000 && uid != 0) throw new SecurityException("ADB bridge requires shell");
        if ("repair".equals(method)) {
            int removed=0;
            java.io.File folder=new java.io.File(getContext().getCacheDir(),"npatch/com.xposed.wetypehook");
            java.io.File[] files=folder.listFiles();
            if(files!=null)for(java.io.File file:files)if(file.getName().endsWith(".apk")){
                boolean valid=false;
                try(java.util.zip.ZipFile archive=new java.util.zip.ZipFile(file)){
                    valid=archive.getEntry("AndroidManifest.xml")!=null && archive.getEntry("classes.dex")!=null;
                }catch(java.io.IOException ignored){}
                if(!valid && file.delete())removed++;
            }
            Bundle result=new Bundle();result.putInt("repaired",removed);return result;
        }
        if ("status".equals(method)) {
            Bundle result=new Bundle();result.putBoolean("connected",bridge!=null && bridge.isBinderAlive());
            result.putLong("frames",GlassGpuBackdrop.frames);
            result.putLong("damageEvents",GlassGpuBackdrop.damageEvents);
            result.putLong("captureNanos",GlassGpuBackdrop.captureNanos);
            result.putInt("width",GlassGpuBackdrop.bufferWidth);result.putInt("height",GlassGpuBackdrop.bufferHeight);
            result.putString("error",GlassGpuBackdrop.lastError);
            return result;
        }
        if ("configure".equals(method)) {
            android.content.SharedPreferences.Editor edit=app.buwin.glass.LiquidGlass.preferences(getContext()).edit();
            edit.putBoolean("refraction_enabled", extras.getBoolean("enabled",true));
            for(String key:new String[]{"HEIGHT","AMOUNT","DISPERSION"})if(extras.containsKey(key))edit.putInt(key,extras.getInt(key));
            if(extras.containsKey("edge"))edit.putBoolean("glass_edge_enabled",extras.getBoolean("edge"));
            edit.commit();
            if(extras.containsKey("blur"))getContext().getSharedPreferences("wetype_settings",0).edit().putInt("blur_radius",extras.getInt("blur")).commit();
            return Bundle.EMPTY;
        }
        if (!"connect".equals(method) || extras == null) throw new IllegalArgumentException("connect");
        IBinder next=extras.getBinder("bridge");
        if(next==null)throw new IllegalArgumentException("Missing GPU bridge");
        if(!next.equals(bridge))android.util.Log.i("BuwinGlass", "GPU backdrop bridge connected");
        bridge = next;
        new Handler(Looper.getMainLooper()).post(GlassGpuBackdrop::wakeAll);
        return Bundle.EMPTY;
    }
    public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;}
    public String getType(Uri u){return null;}
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
