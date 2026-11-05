package vn.honor.viettype;

import android.graphics.Rect;
import android.os.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;

/** Polls composition metadata rather than screenshot pixels; sleeps between static scenes. */
final class GlassBackdropMonitor {
    private final IBinder compositor;
    private final int excludedUid;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private IBinder callback;
    private Rect crop;
    private Map<Integer,BackdropLayerState.Layer> previous;
    private long changedAt;
    private int interval=8,generation;
    private ScheduledFuture<?> next;
    GlassBackdropMonitor(int excludedUid) throws Exception {
        this.excludedUid=excludedUid;
        compositor=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"SurfaceFlinger");
        if(compositor==null)throw new IllegalStateException("No SurfaceFlinger");
    }
    synchronized void watch(IBinder callback,Rect crop,int interval){
        this.callback=callback;this.crop=new Rect(crop);this.interval=Math.max(1,Math.min(17,interval));
        previous=null;changedAt=0;int revision=++generation;
        if(next!=null)next.cancel(false);
        next=worker.schedule(()->poll(revision),0,TimeUnit.MILLISECONDS);
    }
    synchronized void stop(IBinder callback){if(this.callback==callback || (this.callback!=null && this.callback.equals(callback))){this.callback=null;previous=null;++generation;if(next!=null)next.cancel(false);}}
    private void poll(int revision){
        long started=SystemClock.uptimeMillis();IBinder target;Rect area;int period;
        synchronized(this){if(revision!=generation || callback==null || !callback.isBinderAlive())return;target=callback;area=new Rect(crop);period=interval;}
        try{
            Map<Integer,BackdropLayerState.Layer> state=BackdropLayerState.parse(metadata());
            boolean changed;
            synchronized(this){if(revision!=generation)return;changed=BackdropLayerState.changed(previous,state,excludedUid,area.left,area.top,area.right,area.bottom);previous=state;}
            if(changed){changedAt=SystemClock.uptimeMillis();notify(target,1,"");}
        }catch(Throwable error){
            notify(target,2,error.toString());
            synchronized(this){if(revision==generation){callback=null;previous=null;}}return;
        }
        long now=SystemClock.uptimeMillis();
        // At rest there are no screenshots, buffers, GPU work, or keyboard invalidations.
        // Only a small layer-state check remains to notice a new app frame without new permissions.
        long delay=now-changedAt<Math.max(12,period*3)?Math.max(1,period-(now-started)):40;
        synchronized(this){if(revision==generation && callback!=null)next=worker.schedule(()->poll(revision),delay,TimeUnit.MILLISECONDS);}
    }
    private byte[] metadata() throws IOException,RemoteException {
        ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();
        try{
            compositor.dumpAsync(pipe[1].getFileDescriptor(),new String[]{"--proto"});pipe[1].close();
            try(InputStream input=new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);ByteArrayOutputStream output=new ByteArrayOutputStream(48*1024)){
                byte[] buffer=new byte[8192];int n;
                while((n=input.read(buffer))!=-1){if(output.size()+n>4*1024*1024)throw new IOException("Layer metadata exceeds limit");output.write(buffer,0,n);}
                return output.toByteArray();
            }
        }finally{try{pipe[0].close();}catch(IOException ignored){}try{pipe[1].close();}catch(IOException ignored){}}
    }
    private static void notify(IBinder target,int code,String message){
        Parcel p=Parcel.obtain();try{p.writeInterfaceToken(GlassGpuServer.TOKEN);if(code==2)p.writeString(message);target.transact(code,p,null,IBinder.FLAG_ONEWAY);}catch(RemoteException ignored){}finally{p.recycle();}
    }
}
