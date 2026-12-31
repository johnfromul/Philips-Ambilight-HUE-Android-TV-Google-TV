package local.tv.hue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;

/** Keep the dialog buttons and their default focus usable with a D-pad. */
final class HelpPanel {
 private HelpPanel(){}
 static View body(Context c,CharSequence instructions,HelpLink link){
  float density=c.getResources().getDisplayMetrics().density;
  int pad=Math.round(12*density);
  LinearLayout root=new LinearLayout(c);
  root.setPadding(2*pad,pad/2,2*pad,pad/2);
  root.setGravity(Gravity.CENTER_VERTICAL);
  ScrollView scroll=new ScrollView(c);
  TextView text=new TextView(c);
  text.setText(instructions);
  text.setTextSize(16);
  text.setTextColor(Color.WHITE);
  text.setPadding(0,0,pad,0);
  scroll.addView(text);
  root.addView(scroll,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout column=new LinearLayout(c);
  column.setOrientation(LinearLayout.VERTICAL);
  column.setGravity(Gravity.CENTER);
  int size=Math.round(154*density);
  String caption=SetupStrings.get(c,link==HelpLink.GUIDE?"qr_pc":link==HelpLink.TOOLS?"qr_zip":"qr_philips");
  try{
   BitMatrix bits=link.code(size);
   int n=bits.getWidth();
   int[] pixels=new int[n*n];
   for(int y=0;y<n;y++)for(int x=0;x<n;x++)pixels[y*n+x]=bits.get(x,y)?Color.BLACK:Color.WHITE;
   ImageView image=new ImageView(c);
   image.setImageBitmap(Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888));
   image.setContentDescription(link.url);
   column.addView(image,n,n);
  }catch(WriterException ex){
   // A link must remain available if the QR encoder cannot render it.
   text.append("\n\n"+link.url);
   return root;
  }
  TextView label=new TextView(c);
  label.setGravity(Gravity.CENTER);
  label.setTextSize(13);
  label.setTextColor(Color.WHITE);
  label.setText(caption);
  label.setPadding(0,pad/2,0,0);
  column.addView(label,size,-2);
  root.addView(column);
  return root;
 }
}
