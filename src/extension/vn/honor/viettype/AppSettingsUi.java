package vn.honor.viettype;
import android.app.Activity;import android.content.Context;import android.content.res.ColorStateList;import android.graphics.Typeface;import android.graphics.drawable.*;import android.preference.*;import android.view.*;import android.widget.*;
/** Native settings controls styled consistently with the existing app settings. */
@SuppressWarnings("deprecation")
final class AppSettingsUi {
 static boolean dark(Context c){return (c.getResources().getConfiguration().uiMode&48)==32;}
 static int background(Context c){return dark(c)?0xff000000:0xfffafafa;}
 static int text(Context c){return dark(c)?0xffffffff:0xff202124;}
 static int secondary(Context c){return dark(c)?0xffb4b4b8:0xff67676b;}
 static int px(Context c,int n){return NativeSettings.px(c,n);}
 static void surface(Activity a,String title){
  if(a.getActionBar()!=null)a.getActionBar().hide();a.getWindow().setStatusBarColor(background(a));a.getWindow().setNavigationBarColor(background(a));
  if(android.os.Build.VERSION.SDK_INT>=30&&a.getWindow().getInsetsController()!=null)a.getWindow().getInsetsController().setSystemBarsAppearance(dark(a)?0:24,24);
  LinearLayout page=new LinearLayout(a);page.setOrientation(1);page.setBackgroundColor(background(a));page.setFitsSystemWindows(true);
  FrameLayout header=new FrameLayout(a);TextView heading=NativeSettings.text(a,title,16,text(a));heading.setTypeface(null,Typeface.BOLD);heading.setGravity(Gravity.CENTER);heading.setPadding(px(a,52),0,px(a,52),0);header.addView(heading,new FrameLayout.LayoutParams(-1,-1));ImageButton back=new ImageButton(a);back.setImageDrawable(new NativeSettings.Back(text(a)));back.setBackgroundColor(0);back.setContentDescription("Quay lại");back.setOnClickListener(v->a.finish());header.addView(back,new FrameLayout.LayoutParams(px(a,52),-1,Gravity.START));page.addView(header,new LinearLayout.LayoutParams(-1,px(a,56)));
  ListView list=new ListView(a);list.setId(android.R.id.list);list.setPadding(px(a,16),0,px(a,16),px(a,16));list.setClipToPadding(false);list.setDivider(new ColorDrawable(0));list.setDividerHeight(px(a,10));list.setSelector(new ColorDrawable(0));page.addView(list,new LinearLayout.LayoutParams(-1,0,1));TextView empty=new TextView(a);empty.setId(android.R.id.empty);empty.setVisibility(View.GONE);page.addView(empty);a.setContentView(page);
 }
 static final class Section extends PreferenceCategory {
  Section(Context c){super(c);setSelectable(false);}
  protected void onBindView(View view){super.onBindView(view);TextView label=view.findViewById(android.R.id.title);if(label!=null){label.setTextColor(secondary(getContext()));label.setTextSize(13);label.setTypeface(null,Typeface.NORMAL);}view.setPadding(px(getContext(),4),px(getContext(),14),0,px(getContext(),4));}
 }
 static GradientDrawable track(Context c,int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(px(c,14));d.setSize(px(c,50),px(c,28));return d;}
 static final class Toggle extends SwitchPreference {
  Toggle(Context c){super(c);}
  protected void onBindView(View view){super.onBindView(view);Context c=getContext();GradientDrawable card=new GradientDrawable();card.setColor(dark(c)?0xff1c1c1e:0xffeeeeef);card.setCornerRadius(px(c,16));view.setBackground(card);view.setPadding(px(c,16),px(c,14),px(c,16),px(c,14));view.setMinimumHeight(px(c,76));TextView title=view.findViewById(android.R.id.title);if(title!=null){title.setTextColor(text(c));title.setTextSize(14);title.setTypeface(null,Typeface.BOLD);title.setSingleLine(false);title.setMaxLines(4);}TextView summary=view.findViewById(android.R.id.summary);if(summary!=null){summary.setTextColor(secondary(c));summary.setTextSize(12);summary.setSingleLine(false);summary.setMaxLines(5);}int id=c.getResources().getIdentifier("switch_widget","id","android");View widget=view.findViewById(id);if(widget instanceof Switch){Switch toggle=(Switch)widget;toggle.setThumbTintList(null);toggle.setTrackTintList(null);StateListDrawable track=new StateListDrawable();track.addState(new int[]{android.R.attr.state_checked},track(c,0xff18c593));track.addState(new int[]{},track(c,dark(c)?0xff505054:0xffb7b7bb));toggle.setTrackDrawable(track);GradientDrawable thumb=new GradientDrawable();thumb.setShape(GradientDrawable.OVAL);thumb.setColor(-1);thumb.setSize(px(c,22),px(c,22));toggle.setThumbDrawable(new InsetDrawable(thumb,px(c,1)));toggle.setSwitchMinWidth(px(c,50));toggle.setSplitTrack(false);toggle.setShowText(false);}}
 }
}
