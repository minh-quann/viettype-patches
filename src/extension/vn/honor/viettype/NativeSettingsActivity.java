package vn.honor.viettype;
import android.preference.*;
/** Framework Android preference screen, with platform rows, typography and switches. */
@SuppressWarnings("deprecation")
public final class NativeSettingsActivity extends PreferenceActivity {
 PreferenceCategory category;
 public void onCreate(android.os.Bundle saved){
  setTheme(android.R.style.Theme_DeviceDefault_DayNight);super.onCreate(saved);Translator.init(this);
  String module=getIntent().getStringExtra("moduleName");setTitle("SetupEmoji".equals(module)?"Biểu tượng cảm xúc":"SetupClipboard".equals(module)?"Bảng tạm":"Hỗ trợ nhập liệu");
  if(getActionBar()!=null)getActionBar().setDisplayHomeAsUpEnabled(true);
  setPreferenceScreen(getPreferenceManager().createPreferenceScreen(this));
  boolean dark=(getResources().getConfiguration().uiMode&48)==32;
  NativeSettings.populate(this,new android.widget.LinearLayout(this),dark,module);
  getListView().setClipToPadding(false);getListView().setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),0,i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});getListView().requestApplyInsets();
 }
 void section(String title){category=new PreferenceCategory(this);category.setTitle(title);getPreferenceScreen().addPreference(category);}
 void option(String key,String title,String summary,NativeSettings.Read read,NativeSettings.Write write){SwitchPreference preference=new SwitchPreference(this);preference.setKey(key);preference.setPersistent(false);preference.setTitle(title);preference.setSummary(summary);preference.setChecked(read.get());preference.setOnPreferenceChangeListener((p,value)->{write.set((Boolean)value);return true;});if(category!=null)category.addPreference(preference);else getPreferenceScreen().addPreference(preference);}
 public boolean onOptionsItemSelected(android.view.MenuItem item){if(item.getItemId()==android.R.id.home){finish();return true;}return super.onOptionsItemSelected(item);}
 protected void onResume(){super.onResume();Preference p=findPreference("screenshots");if(p instanceof SwitchPreference)((SwitchPreference)p).setChecked(ScreenshotStore.enabled());}
}
