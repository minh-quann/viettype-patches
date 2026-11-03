package vn.honor.viettype;
/** An explicit landscape layout takes precedence over automatic floating mode. */
public final class LandscapeLayout {
 public static boolean managed(){android.content.Context app=ClipboardExtras.app;return app!=null&&app.getResources().getConfiguration().orientation==2&&NativeSettings.option(app,"landscape_layout_explicit",false);}
 public static void ensure(){if(!managed())return;try{Class<?> c=Class.forName("com.tencent.wetype.plugin.hld.float.f");Object manager=c.getField("a").get(null);if((Boolean)ClipboardExtras.call(manager,"V"))apply(manager,true);}catch(Exception e){ClipboardExtras.error(e);}}
 public static boolean apply(Object manager,boolean floating){if(!floating)return false;try{Class<?> model=Class.forName("com.tencent.wetype.plugin.hld.model.h1");Object singleton=model.getField("a").get(null);String target=(String)ClipboardExtras.call(singleton,"S1");ClipboardExtras.call(manager,"j0",new Class<?>[]{boolean.class,boolean.class,String.class},false,false,target);return true;}catch(Exception e){ClipboardExtras.error(e);return false;}}
 public static void manual(boolean floating,boolean user){if(floating&&user&&ClipboardExtras.app!=null)NativeSettings.setOption(ClipboardExtras.app,"landscape_layout_explicit",false);}
}
