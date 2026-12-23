package local.tv.hue;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.text.TextUtils;
final class MenuStyle {
 private static GradientDrawable shape(View v,int fill,int stroke){
  float density=v.getResources().getDisplayMetrics().density;
  GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(8*density);
  if(stroke!=0)d.setStroke(Math.max(4,Math.round(5*density)),stroke);return d;
 }
 // Both lamp editors share the same 12 units, including the two preview icons.
 static void addLampName(LinearLayout row,CheckBox box){
  box.setTextColor(Color.WHITE);
  box.setTextSize(17);
  box.setSingleLine(true);
  box.setEllipsize(TextUtils.TruncateAt.MIDDLE); // Keep the ID visible for long names.
  box.setPadding(20,8,20,8);
  box.setMinHeight(100);
  box.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.rgb(90,220,240)));
  apply(box);
  row.addView(box,new LinearLayout.LayoutParams(0,100,5.2f));
 }
 static void addLampPosition(LinearLayout row,Button position){
  position.setMaxLines(1);
  position.setAutoSizeTextTypeUniformWithConfiguration(11,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,100,2.8f);
  params.setMargins(8,0,8,0);
  row.addView(position,params);
 }
 static void apply(View v){apply(v,false);}
 static void primary(Button button){apply(button,true);button.setTextColor(Color.WHITE);}
 private static void apply(View v,boolean primary){
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{-android.R.attr.state_enabled},shape(v,Color.rgb(47,53,65),0));
  states.addState(new int[]{android.R.attr.state_pressed},shape(v,Color.rgb(65,110,160),UiColors.YELLOW));
  states.addState(new int[]{android.R.attr.state_focused},shape(v,Color.rgb(40,105,170),Color.YELLOW));
  states.addState(new int[]{},shape(v,primary?Color.rgb(16,99,111):Color.rgb(48,55,68),0));
  v.setBackgroundTintList(null);v.setBackground(states);
  if(v instanceof android.widget.Spinner)showDropdown(v);
 }
 // Menu backgrounds replace Android's spinner arrow. Keep this one inside the
 // existing view so the remote still has a single focus target.
 static void showDropdown(View v){
  int id=v.getResources().getIdentifier("ic_dropdown","drawable",v.getContext().getPackageName());
  android.graphics.drawable.Drawable arrow=v.getContext().getDrawable(id);
  int end=Math.max(v.getPaddingEnd(),arrow.getIntrinsicWidth());
  v.setPaddingRelative(v.getPaddingStart(),v.getPaddingTop(),end,v.getPaddingBottom());
  v.setForegroundGravity(android.view.Gravity.END|android.view.Gravity.CENTER_VERTICAL);
  v.setForeground(arrow);
 }
}
