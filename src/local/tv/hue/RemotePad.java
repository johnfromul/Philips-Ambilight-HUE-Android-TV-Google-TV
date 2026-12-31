package local.tv.hue;

import android.view.*;
import android.widget.*;
import android.content.Context;
import android.os.SystemClock;
import static local.tv.hue.PinUi.*;

final class RemotePad extends LinearLayout {
    final QrPairingActivity host;
    final long run;
    final DigitBuffer digits=new DigitBuffer();
    private final TextView dots;
    private final Button[] keys=new Button[11];
    private boolean ended;
    RemotePad(Context context,QrPairingActivity h,long r){
        super(context);host=h;run=r;
        PinUi u=new PinUi(h);
        setSaveEnabled(false);setSaveFromParentEnabled(false);
        setOrientation(VERTICAL);setBackground(u.box(0xff102636,11,MINT));
        setPadding(u.px(12),u.px(7),u.px(12),u.px(11));
        LinearLayout labels=u.stack(false);
        labels.addView(u.label("Ambilight + Hue    /    "+h.variant()+"    ·    TV PIN",14,MINT),new LayoutParams(0,-1,1));
        dots=u.label(digits.display(),16,WHITE);
        labels.addView(dots,u.px(106),-1);
        labels.addView(u.label("← →   OK   ·   "+SetupStrings.get(h,"pin_pad_back"),13,SOFT),-2,-1);
        addView(labels,-1,u.px(34));
        LinearLayout row=u.stack(false);
        for(int j=0;j<keys.length;j++){
            final int number=j==10?-1:(j+1)%10;
            Button b=u.button(j==10?"⌫":String.valueOf(number),j==10?14:19);
            b.setId(View.generateViewId());
            b.setOnClickListener(v->press(number));keys[j]=b;
            LayoutParams p=new LayoutParams(0,-1,j==10?1.6f:1f);
            if(j>0)p.leftMargin=u.px(6);
            row.addView(b,p);
        }
        for(int i=0;i<keys.length;i++){
            keys[i].setNextFocusLeftId(keys[(i+10)%11].getId());
            keys[i].setNextFocusRightId(keys[(i+1)%11].getId());
        }
        addView(row,-1,u.px(45));keys[0].requestFocus();
    }
    private void press(int d){
        if(ended||!hasWindowFocus()||!host.accepts(this))return;
        if(d<0)digits.erase();
        else if(digits.enter(d)){
            ended=true;String value=digits.take();host.entered(this,value);return;
        }
        dots.setText(digits.display());
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(ended||!hasWindowFocus())return super.dispatchKeyEvent(e);
        int k=e.getKeyCode(),d=k-KeyEvent.KEYCODE_0;
        if(d<0||d>9)d=k-KeyEvent.KEYCODE_NUMPAD_0;
        boolean down=e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0;
        if(d>=0&&d<=9){if(down)press(d);return true;}
        if(k==KeyEvent.KEYCODE_DEL||k==KeyEvent.KEYCODE_DPAD_UP){if(down)press(-1);return true;}
        if(k==KeyEvent.KEYCODE_BACK){if(e.getAction()==KeyEvent.ACTION_UP)host.cancel(run,"CANCELLED");return true;}
        return super.dispatchKeyEvent(e);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(!ended)host.focus(this,focused);
    }
    void dispose(){ended=true;digits.clear();dots.setText("");}
    @Override protected void onDetachedFromWindow(){
        boolean notify=!ended;dispose();super.onDetachedFromWindow();
        if(notify)host.cancel(run,"DETACHED");
    }
}
