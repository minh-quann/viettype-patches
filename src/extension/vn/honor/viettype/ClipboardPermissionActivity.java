package vn.honor.viettype;
import android.app.Activity;import android.os.Bundle;import android.content.pm.PackageManager;import android.widget.*;import android.view.*;
public final class ClipboardPermissionActivity extends Activity {
 private Switch enabled;private TextView status;
 public void onCreate(Bundle b){super.onCreate(b);ScreenshotStore.init(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);int p=(int)(24*getResources().getDisplayMetrics().density);root.setPadding(p,p,p,p);root.setBackgroundColor(0xff171717);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(root);setContentView(scroll);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(p+i.getSystemWindowInsetLeft(),p+i.getSystemWindowInsetTop(),p+i.getSystemWindowInsetRight(),p+i.getSystemWindowInsetBottom());return i;});
  TextView title=new TextView(this);title.setText("Ảnh chụp màn hình trong bảng tạm");title.setTextColor(-1);title.setTextSize(22);root.addView(title);
  TextView info=new TextView(this);info.setText("Lưu cục bộ các ảnh chụp mới từ lúc bật. Khi bàn phím mở lại, ảnh chụp trong lúc bàn phím đóng cũng được cập nhật. Giữ 50 ảnh mới nhất chưa ghim; ảnh ghim được giữ lại.\n\nẢnh được hiển thị cùng văn bản trong danh sách Bảng tạm. Chạm để dán, nhấn giữ để ghim hoặc xóa; dùng nút ⋯ để lọc.");info.setTextColor(0xffcccccc);info.setTextSize(15);root.addView(info);
  enabled=new Switch(this);enabled.setText("Tự lưu ảnh chụp mới");enabled.setTextColor(-1);root.addView(enabled);enabled.setChecked(ScreenshotStore.enabled());enabled.setOnCheckedChangeListener((v,on)->{if(on&&!ScreenshotStore.permitted()){enabled.setChecked(false);requestPermissions(new String[]{ScreenshotStore.permission()},71);}else ScreenshotStore.enable(on);update();});
  status=new TextView(this);status.setTextColor(0xffcccccc);root.addView(status);
  Button permission=new Button(this);permission.setText("Cấp quyền đọc ảnh");permission.setOnClickListener(v->requestPermissions(new String[]{ScreenshotStore.permission()},71));root.addView(permission);
  Button done=new Button(this);done.setText("Xong");done.setOnClickListener(v->finish());root.addView(done);update();
 }
 private void update(){status.setText(ScreenshotStore.permitted()?"Đã có quyền đọc ảnh.":"Cần quyền đọc ảnh để tìm ảnh chụp mới. Trên Android 14+, chọn cho phép tất cả ảnh để tự lưu các ảnh chụp tiếp theo.");}
 public void onRequestPermissionsResult(int code,String[] p,int[] grants){super.onRequestPermissionsResult(code,p,grants);if(code==71&&grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED){ScreenshotStore.enable(true);enabled.setChecked(true);}update();}
}
