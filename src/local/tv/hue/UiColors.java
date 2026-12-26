package local.tv.hue;
import android.content.Context;import android.graphics.Color;import android.text.*;import android.text.style.ForegroundColorSpan;
final class UiColors {
 static final int YELLOW=Color.rgb(255,217,92),GREEN=Color.rgb(100,225,140),RED=Color.rgb(255,112,112);
 static android.widget.ArrayAdapter<String> bridgePicker(Context context,java.util.List<String> labels){
  return new android.widget.ArrayAdapter<String>(context,android.R.layout.simple_spinner_dropdown_item,labels){
   @Override public android.view.View getView(int position,android.view.View convert,android.view.ViewGroup parent){
    android.widget.TextView selected=(android.widget.TextView)super.getView(position,convert,parent);
    selected.setTextColor(YELLOW);
    return selected;
   }
  };
 }
 static CharSequence marks(String value){SpannableString text=new SpannableString(value);for(int i=0;i<value.length();i++){char ch=value.charAt(i);if(ch=='✓'||ch=='✕')text.setSpan(new ForegroundColorSpan(ch=='✓'?GREEN:RED),i,i+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}return text;}
 // The stored switch is neutral. Only a confirmed service state is green.
 static CharSequence nativeSummary(Context c,String summary,NativeStopState.State state,String extra,boolean switchOnly){
  int color=Color.WHITE;
  String label;
  switch(state){
   case OFF: label=SetupStrings.get(c,"native_off");break;
   case STARTING: label=SetupStrings.get(c,"native_wait");color=YELLOW;break;
   case RECOVERING: label=SetupStrings.get(c,"native_reconnecting");color=YELLOW;break;
   case RETRY: label=SetupStrings.get(c,"native_retry_hint");color=Color.rgb(255,166,78);break;
   case REACTING: label=FeatureStrings.get(c,"active")+". "+SetupStrings.get(c,"native_reaction");color=GREEN;break;
   case STOPPING: label=DirectText.get(c,"stopping");color=YELLOW;break;
   case ACTIVE: label=FeatureStrings.get(c,"active");color=GREEN;break;
   case INACTIVE: label=SetupStrings.get(c,"native_unconfirmed");color=Color.rgb(255,166,78);break;
   case ERROR: label=SetupStrings.get(c,"native_read_error");color=RED;break;
   case UNPAIRED: return marks(summary+extra);
   default:
    if(switchOnly)label=SetupStrings.get(c,"native_switch_only");
    else{label=FeatureStrings.get(c,"service_unknown");color=YELLOW;}
  }
  SpannableString text=new SpannableString(marks(summary+"\n"+label+extra));
  int start=summary.length()+1;
  text.setSpan(new ForegroundColorSpan(color),start,start+label.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  text.setSpan(new ForegroundColorSpan(YELLOW),0,summary.indexOf('\n'),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  return text;
 }
}
