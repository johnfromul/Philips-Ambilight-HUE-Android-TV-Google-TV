package local.tv.hue;
import java.util.Arrays;

/** Per-panel memory, destroyed on close. No Bundle, text field, keyboard, clipboard or log. */
final class DigitBuffer {
    private final char[] chars = new char[4];
    private int count;
    boolean enter(int n){
        if(n<0||n>9||count>=4)return false;
        chars[count++]=(char)('0'+n);
        return count==4;
    }
    void erase(){if(count>0)chars[--count]=0;}
    void clear(){Arrays.fill(chars,(char)0);count=0;}
    String take(){
        if(count!=4)throw new IllegalStateException();
        String value=new String(chars);clear();return value;
    }
    String display(){
        StringBuilder s=new StringBuilder();
        for(int i=0;i<4;i++)s.append(i<count?"●  ":"○  ");
        return s.toString();
    }
}
