package vn.honor.viettype;

import android.content.Context;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.net.Uri;
import android.os.*;
import android.view.SurfaceControl;
import java.lang.reflect.*;

/** Run with app_process as shell. Capture and Binder transfer stay in GPU buffers. */
public final class GlassGpuServer extends Binder {
    public static final String TOKEN = "vn.honor.viettype.GpuBackdrop";
    private final int owner;
    private final GlassBackdropMonitor monitor;
    private final Object wm;
    private final Class<?> api, builderType, listenerType;
    private final Method capture;
    GlassGpuServer(int owner) throws Exception {
        this.owner = owner;
        monitor=new GlassBackdropMonitor(owner);
        Class<?> found;
        try { found=Class.forName("android.window.ScreenCaptureInternal"); }
        catch(ClassNotFoundException e){found=Class.forName(Build.VERSION.SDK_INT>=34?"android.window.ScreenCapture":"android.view.SurfaceControl");}
        api=found;
        builderType=Class.forName(api.getName()+"$CaptureArgs$Builder");
        listenerType=Class.forName(api.getName()+"$SynchronousScreenCaptureListener");
        Object service=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"window");
        wm=Class.forName("android.view.IWindowManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,service);
        capture=Class.forName("android.view.IWindowManager").getMethod("captureDisplay",int.class,
            Class.forName(api.getName()+"$CaptureArgs"),Class.forName(api.getName()+"$ScreenCaptureListener"));
    }
    @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags) {
        if(code<1 || code>4)return false;
        if(Binder.getCallingUid()!=owner)throw new SecurityException("Keyboard UID required");
        data.enforceInterface(TOKEN);
        if(code==3){
            IBinder callback=data.readStrongBinder();Rect area=Rect.CREATOR.createFromParcel(data);int interval=data.readInt();
            if(callback==null || area.isEmpty())throw new IllegalArgumentException("Invalid backdrop watcher");
            monitor.watch(callback,area,interval);reply.writeNoException();return true;
        }
        if(code==4){monitor.stop(data.readStrongBinder());reply.writeNoException();return true;}
        try {
            SurfaceControl exclude=SurfaceControl.CREATOR.createFromParcel(data);
            try {
                Object builder=builderType.getConstructor().newInstance();
                if(code==2)builderType.getMethod("setSourceCrop",Rect.class).invoke(builder,Rect.CREATOR.createFromParcel(data));
                builderType.getMethod("setFrameScale",float.class).invoke(builder,0.5f);
                builderType.getMethod("setExcludeLayers",SurfaceControl[].class).invoke(builder,(Object)new SurfaceControl[]{exclude});
                Object listener=api.getMethod("createSyncCaptureListener").invoke(null);
                capture.invoke(wm,0,builderType.getMethod("build").invoke(builder),listener);
                Object result=listenerType.getMethod("getBuffer").invoke(listener);
                if(result==null)throw new IllegalStateException("No capture buffer");
                HardwareBuffer buffer=(HardwareBuffer)result.getClass().getMethod("getHardwareBuffer").invoke(result);
                try {
                    reply.writeNoException();
                    buffer.writeToParcel(reply,0);
                } finally {buffer.close();}
                return true;
            } finally {exclude.release();}
        }catch(Throwable e){reply.writeException(new IllegalStateException("GPU capture failed",e));return true;}
    }
    private static void connect(Bundle data) throws Exception {
        String authority="com.monet.inputmethod.hyper.buwin.gpu";
        Object service=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"activity");
        Object am=Class.forName("android.app.IActivityManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,service);
        Class<?> contract=Class.forName("android.app.IActivityManager");
        IBinder token=new Binder();
        Object holder=contract.getMethod("getContentProviderExternal",String.class,int.class,IBinder.class,String.class)
            .invoke(am,authority,0,token,"BuWinGpu");
        try {
            Object provider=holder.getClass().getField("provider").get(holder);
            android.content.AttributionSource source=new android.content.AttributionSource.Builder(2000).setPackageName("com.android.shell").build();
            Class.forName("android.content.IContentProvider").getMethod("call",android.content.AttributionSource.class,
                String.class,String.class,String.class,Bundle.class).invoke(provider,source,authority,"connect",null,data);
        } finally {
            contract.getMethod("removeContentProviderExternal",String.class,IBinder.class).invoke(am,authority,token);
        }
    }
    public static void main(String[] args) throws Exception {
        Looper.prepareMainLooper();
        Object thread=Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null);
        Context system=(Context)thread.getClass().getMethod("getSystemContext").invoke(thread);
        Context context=system.createPackageContext("com.android.shell",Context.CONTEXT_IGNORE_SECURITY);
        int uid=context.getPackageManager().getApplicationInfo("com.monet.inputmethod.hyper",0).uid;
        GlassGpuServer server=new GlassGpuServer(uid);
        Handler handler=new Handler(Looper.getMainLooper());
        Runnable connect=new Runnable(){public void run(){
            try {Bundle b=new Bundle();b.putBinder("bridge",server);
                connect(b);
            }catch(Throwable e){android.util.Log.w("BuwinGlass","Reconnect GPU bridge",e);}
            handler.postDelayed(this,3000);
        }};
        handler.post(connect);
        System.out.println("BuWin GPU backdrop bridge ready, keyboard UID="+uid);
        Looper.loop();
    }
}
