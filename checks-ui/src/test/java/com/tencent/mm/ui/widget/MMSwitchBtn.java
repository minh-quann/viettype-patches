package com.tencent.mm.ui.widget;
/** JVM fixture for the host's callback ABI; the real renderer is verified on-device. */
public class MMSwitchBtn extends android.view.View {
 public interface a {void a(boolean checked);}
 private int w;
 public boolean checked;public a listener;
 public MMSwitchBtn(android.content.Context c){super(c);}
 public void setCheck(boolean value){checked=value;}
 public void setSwitchListener(a callback){listener=callback;}
 public boolean performClick(){checked=!checked;if(listener!=null)listener.a(checked);return true;}
}
