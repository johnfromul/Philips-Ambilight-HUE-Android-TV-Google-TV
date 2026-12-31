package local.tv.hue;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.*;
import android.view.*;
import android.widget.*;

final class PinUi {
    static final int MINT=0xff62eed4, WHITE=0xfff5f8ff, SOFT=0xffbed1e2, GOLD=0xffffc476, INK=0xff09202b;
    final Context c;
    final float scale;
    final int width,height;
    PinUi(Context c){
        this.c=c;
        DisplayMetrics dm=c.getResources().getDisplayMetrics();
        width=dm.widthPixels; height=dm.heightPixels;
        scale=Math.min(width/960f,height/540f);
    }
    int px(float n){return Math.round(scale*n);}
    GradientDrawable box(int bg,int radius,int border){
        GradientDrawable g=new GradientDrawable();g.setColor(bg);g.setCornerRadius(px(radius));
        if(border!=0)g.setStroke(Math.max(1,px(1)),border);
        return g;
    }
    LinearLayout stack(boolean vertical){
        LinearLayout l=new LinearLayout(c);
        l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    TextView label(String t,int size,int color){
        TextView v=new TextView(c);v.setText(t);v.setTextColor(color);v.setIncludeFontPadding(false);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    Button button(String t,int size){
        Button b=new Button(c);b.setAllCaps(false);b.setFocusable(true);b.setFocusableInTouchMode(true);
        b.setGravity(Gravity.CENTER);b.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        b.setText(t);b.setTextColor(WHITE);b.setPadding(0,0,0,0);b.setStateListAnimator(null);
        b.setBackground(box(0xff253b53,7,0xff445c6f));
        b.setOnFocusChangeListener((v,f)->{b.setBackground(box(f?MINT:0xff253b53,7,f?WHITE:0xff445c6f));
            b.setTextColor(f?INK:WHITE);});return b;
    }
}
