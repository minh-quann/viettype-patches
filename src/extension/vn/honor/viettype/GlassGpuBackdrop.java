package vn.honor.viettype;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.view.*;
import app.buwin.glass.LiquidGlass;
import java.util.WeakHashMap;
import java.util.concurrent.*;

/** VSync-driven GPU receiver. One request in flight; only capture the padded keyboard region. */
public final class GlassGpuBackdrop extends Drawable implements Choreographer.FrameCallback {
    private static final WeakHashMap<View,GlassGpuBackdrop> bindings=new WeakHashMap<>();
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static long frames,captureNanos,firstFrameNanos,damageEvents;
    static int bufferWidth,bufferHeight;
    static String lastError="";
    private final View host;
    private final LiquidGlass glass;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Choreographer choreographer=Choreographer.getInstance();
    private final SharedPreferences nativeSettings,settings;
    private final RenderNode node=new RenderNode("BuWin GPU glass");
    private final int[] location=new int[2];
    private final android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
    private boolean pending,scheduled,dirty=true,blurSuppressed;
    private Bitmap frame;
    private long retry;
    private SurfaceControl surface;
    private Rect region,watchRegion;
    private IBinder watchedBridge;
    private boolean needsCapture=true,watchPending;
    private final java.util.concurrent.atomic.AtomicBoolean callbackQueued=new java.util.concurrent.atomic.AtomicBoolean();
    private final Binder watcher=new Binder(){
        @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags){
            if(code!=1 && code!=2)return false;
            data.enforceInterface(GlassGpuServer.TOKEN);
            if(code==2){String message=data.readString();main.post(()->{lastError="Backdrop monitoring: "+message;watchedBridge=null;retry=SystemClock.uptimeMillis()+2000;});return true;}
            if(callbackQueued.compareAndSet(false,true))main.post(()->{
                callbackQueued.set(false);
                if(host.getForeground()==GlassGpuBackdrop.this && host.isAttachedToWindow() && host.isShown()){
                    damageEvents++;needsCapture=true;wake();
                }
            });
            return true;
        }
    };
    private java.util.function.Supplier<SurfaceControl> surfaceSource;
    private final SharedPreferences.OnSharedPreferenceChangeListener changed=(p,k)->{dirty=true;needsCapture=true;invalidateSelf();wake();};
    public static void bind(View host,java.util.function.Supplier<SurfaceControl> source){
        GlassGpuBackdrop b=bindings.get(host);
        if(!LiquidGlass.refractionEnabled(host.getContext())){
            if(b!=null){b.stop();if(host.getForeground()==b)host.setForeground(null);}
            return;
        }
        if(b==null){b=new GlassGpuBackdrop(host);bindings.put(host,b);}
        b.surfaceSource=source;b.dirty=true;b.needsCapture=true;
        if(host.getForeground()!=b)host.setForeground(b);
        b.schedule();
    }
    private GlassGpuBackdrop(View host){
        this.host=host;glass=new LiquidGlass(host.getContext());glass.setBackdropAnchor(host);
        nativeSettings=host.getContext().getSharedPreferences("wetype_settings",0);
        settings=LiquidGlass.preferences(host.getContext());
        nativeSettings.registerOnSharedPreferenceChangeListener(changed);
        settings.registerOnSharedPreferenceChangeListener(changed);
        host.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){if(GlassGpuProvider.bridge!=null)schedule();}
            public void onViewDetachedFromWindow(View v){stop();surface=null;}
        });
        host.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if(GlassGpuProvider.bridge==null)return;
            if(host.getForeground()==GlassGpuBackdrop.this && host.isAttachedToWindow() && host.isShown()){
                if(!scheduled && (frame==null || needsCapture)) wake();
            } else if (!host.isShown() && (frame!=null || watchedBridge!=null)){
                stop();
            }
        });
    }
    public static void wakeAll(){
        for(GlassGpuBackdrop b:bindings.values()){
            if(b!=null && b.host.isAttachedToWindow() && b.host.isShown()) b.wake();
        }
    }
    public static void stopAll(){
        for(GlassGpuBackdrop b:bindings.values()){
            if(b!=null) b.stop();
        }
    }
    private void schedule(){schedule(0);}
    private void schedule(long delay){if(!scheduled){scheduled=true;if(delay==0)choreographer.postFrameCallback(this);else choreographer.postFrameCallbackDelayed(this,delay);}}
    private void wake(){choreographer.removeFrameCallback(this);scheduled=false;schedule();}
    private void stop(){
        unwatch();
        choreographer.removeFrameCallback(this);scheduled=false;
        frame=null;region=null;needsCapture=true;node.discardDisplayList();glass.backdrop(null,0,0,0,0,false);
        suppressBlur(false);
    }
    @Override public void doFrame(long now){
        scheduled=false;
        if(host.getForeground()!=this || !host.isAttachedToWindow())return;
        if(!host.isShown()){
            if(frame!=null || watchedBridge!=null)stop();
            // Do not loop Choreographer when keyboard is hidden to eliminate CPU polling wakeups
            return;
        }
        IBinder bridge=GlassGpuProvider.bridge;
        if(bridge==null || !bridge.isBinderAlive()){
            watchedBridge=null;
            if(frame!=null){frame=null;node.discardDisplayList();glass.backdrop(null,0,0,0,0,false);suppressBlur(false);invalidateSelf();}
            return;
        }
        if(pending || watchPending || SystemClock.uptimeMillis()<retry)return;
        try{
            if(surface==null || !surface.isValid())surface=surfaceSource.get();
            if(surface==null || !surface.isValid() || host.getWidth()==0 || host.getHeight()==0)return;
            host.getLocationOnScreen(location);
            host.getDisplay().getRealMetrics(metrics);
            float density=metrics.density;
            int pad=(int)Math.ceil((settings.getInt("AMOUNT",22)+settings.getInt("HEIGHT",16))*density
                +2*nativeSettings.getInt("blur_radius",0));
            Rect crop=new Rect(Math.max(0,location[0]-pad),Math.max(0,location[1]-pad),
                Math.min(metrics.widthPixels,location[0]+host.getWidth()+pad),
                Math.min(metrics.heightPixels,location[1]+host.getHeight()+pad));
            if(crop.isEmpty())return;
            if(watchedBridge==null || !watchedBridge.equals(bridge) || !crop.equals(watchRegion)){
                watchPending=true;needsCapture=true;watchRegion=new Rect(crop);
                int interval=Math.max(1,Math.round(1000f/host.getDisplay().getRefreshRate()));
                worker.execute(()->watch(bridge,crop,interval));
                return;
            }
            if(!needsCapture)return;
            needsCapture=false;pending=true;
            final SurfaceControl exclude=surface;
            worker.execute(()->capture(bridge,exclude,crop));
        }catch(Throwable error){retry=SystemClock.uptimeMillis()+2000;lastError=error.toString();android.util.Log.w("BuwinGlass","Get IME region",error);}
    }
    private void watch(IBinder bridge,Rect crop,int interval){
        Parcel request=Parcel.obtain(),reply=Parcel.obtain();
        try{
            request.writeInterfaceToken(GlassGpuServer.TOKEN);request.writeStrongBinder(watcher);crop.writeToParcel(request,0);request.writeInt(interval);
            if(!bridge.transact(3,request,reply,0))throw new IllegalStateException("Update the GPU helper for on-demand capture");
            reply.readException();
            main.post(()->{watchPending=false;watchedBridge=bridge;needsCapture=true;if(host.getForeground()!=this || !host.isAttachedToWindow() || !host.isShown())unwatch();else wake();});
        }catch(Throwable error){main.post(()->{watchPending=false;watchedBridge=null;retry=SystemClock.uptimeMillis()+2000;lastError=error.toString();});}
        finally{request.recycle();reply.recycle();}
    }
    private void unwatch(){
        IBinder bridge=watchedBridge;watchedBridge=null;watchRegion=null;
        if(bridge==null || !bridge.isBinderAlive())return;
        worker.execute(()->{Parcel request=Parcel.obtain(),reply=Parcel.obtain();try{
            request.writeInterfaceToken(GlassGpuServer.TOKEN);request.writeStrongBinder(watcher);bridge.transact(4,request,reply,0);reply.readException();
        }catch(Exception ignored){}finally{request.recycle();reply.recycle();}});
    }
    private void capture(IBinder bridge,SurfaceControl exclude,Rect crop){
        long started=System.nanoTime();
        Parcel request=Parcel.obtain(),reply=Parcel.obtain();
        try{
            request.writeInterfaceToken(GlassGpuServer.TOKEN);exclude.writeToParcel(request,0);crop.writeToParcel(request,0);
            if(!bridge.transact(2,request,reply,0))throw new IllegalStateException("Update the GPU helper");
            reply.readException();
            HardwareBuffer buffer=HardwareBuffer.CREATOR.createFromParcel(reply);
            Bitmap next;
            try{next=Bitmap.wrapHardwareBuffer(buffer,ColorSpace.get(ColorSpace.Named.SRGB));}
            finally{buffer.close();}
            if(next==null)throw new IllegalStateException("Cannot wrap GPU buffer");
            long elapsed=System.nanoTime()-started;
            main.post(()->{
                pending=false;
                if(host.getForeground()!=this || !host.isAttachedToWindow() || !host.isShown()){next.recycle();return;}
                if(firstFrameNanos==0)firstFrameNanos=System.nanoTime();
                frames++;captureNanos+=elapsed;bufferWidth=next.getWidth();bufferHeight=next.getHeight();lastError="";
                frame=next;region=crop;dirty=true;
                glass.backdropRegion(next,crop.left,crop.top,crop.width(),crop.height());
                suppressBlur(true);
                invalidateSelf();
                if(needsCapture)wake();
            });
        }catch(Throwable error){
            main.post(()->{pending=false;needsCapture=true;retry=SystemClock.uptimeMillis()+2000;lastError=error.toString();});
            android.util.Log.w("BuwinGlass","GPU backdrop capture",error);
        }finally{request.recycle();reply.recycle();}
    }
    /** A compositor blur under an opaque, already-blurred GPU image does redundant GPU work. */
    private void suppressBlur(boolean suppress){
        if(blurSuppressed==suppress)return;
        blurSuppressed=suppress;
        updateBlur(host.getBackground(),suppress?0:nativeSettings.getInt("blur_radius",60));
    }
    private static void updateBlur(Drawable drawable,int radius){
        if(drawable instanceof LayerDrawable){LayerDrawable layers=(LayerDrawable)drawable;for(int i=0;i<layers.getNumberOfLayers();i++)updateBlur(layers.getDrawable(i),radius);}
        else if(drawable!=null && drawable.getClass().getName().endsWith("BackgroundBlurDrawable")){
            try{drawable.getClass().getMethod("setBlurRadius",int.class).invoke(drawable,radius);}catch(ReflectiveOperationException ignored){}
        }
    }
    @Override protected void onBoundsChange(Rect b){dirty=true;needsCapture=true;wake();}
    @Override public void draw(Canvas canvas){
        if(frame==null || !canvas.isHardwareAccelerated())return;
        Rect b=getBounds();
        if(dirty || !node.hasDisplayList()){
            glass.setAppearance(nativeSettings.getInt("corner_radius",28),nativeSettings.getInt("blur_radius",0));
            glass.setTint(0x16ffffff);
            glass.setEdgeAlpha(settings.getBoolean("glass_edge_enabled",false)?170:0);
            glass.layout(0,0,b.width(),b.height());
            node.setPosition(0,0,b.width(),b.height());
            RecordingCanvas recording=node.beginRecording(b.width(),b.height());glass.draw(recording);node.endRecording();dirty=false;
        }
        canvas.save();canvas.translate(b.left,b.top);canvas.drawRenderNode(node);canvas.restore();
    }
    public void setAlpha(int a){}
    public void setColorFilter(ColorFilter f){}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
