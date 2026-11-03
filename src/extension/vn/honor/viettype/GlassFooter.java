package vn.honor.viettype;
import android.inputmethodservice.InputMethodService;import android.os.Build;import android.view.*;import java.lang.ref.WeakReference;
/** Let the existing full-window glass carrier show beneath the system IME controls. */
public final class GlassFooter {
 public static void attach(InputMethodService service,View root){WeakReference<InputMethodService> ref=new WeakReference<>(service);root.getViewTreeObserver().addOnGlobalLayoutListener(()->{InputMethodService s=ref.get();if(s!=null)apply(s);});root.post(()->apply(service));}
 public static void apply(InputMethodService service){try{if(service==null||service.getWindow()==null)return;Window window=service.getWindow().getWindow();if(window==null)return;LandscapeLayout.ensure();clear(window);window.getDecorView().post(()->clear(window));}catch(Exception ignored){}}
 static void clear(Window window){if(window.getNavigationBarColor()!=0)window.setNavigationBarColor(0);if(Build.VERSION.SDK_INT>=28&&window.getNavigationBarDividerColor()!=0)window.setNavigationBarDividerColor(0);if(Build.VERSION.SDK_INT>=29&&window.isNavigationBarContrastEnforced())window.setNavigationBarContrastEnforced(false);clearSystemBackdrop(window.getDecorView());}
 static void clearSystemBackdrop(View view){clearSystemBackdrop(view,view.getResources().getIdentifier("navigationBarBackground","id","android"));}
 static void clearSystemBackdrop(View view,int nav){String name=view.getClass().getName();if(name.startsWith("android.inputmethodservice.navigationbar.")||(nav!=0&&view.getId()==nav)){android.graphics.drawable.Drawable background=view.getBackground();if(background!=null&&!(background instanceof android.graphics.drawable.ColorDrawable&&((android.graphics.drawable.ColorDrawable)background).getColor()==0))view.setBackgroundColor(0);}if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)clearSystemBackdrop(group.getChildAt(i),nav);}}
}
