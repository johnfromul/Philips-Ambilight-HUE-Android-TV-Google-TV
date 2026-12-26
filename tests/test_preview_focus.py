"""Model a TV that moves focus to the first row as soon as a button is disabled."""
from pathlib import Path
import subprocess
import tempfile
import unittest

SRC=Path(__file__).resolve().parents[1]/'src/local/tv/hue/HueLightPreview.java'

class Focus(unittest.TestCase):
 def test_selection_during_preview_and_on_return(self):
  source=SRC.read_text()
  registry=source[source.index(' private static final java.util.Set<View> controls'):source.index(' static void addButtons(')]
  start=source.index('  View focus=activity.getCurrentFocus();')
  callbacks=source[start:source.index('  Context context=activity.getApplicationContext();',start)]
  self.assertIn('if(previewing)return;',source[source.index(' private static void show('):start])
  code="""
class Preview {
 static class View {
  boolean enabled=true,attached=true;
  boolean isFocused(){return current==this;}
  boolean isEnabled(){return enabled;}
  void setEnabled(boolean enable){enabled=enable;if(!enable&&isFocused())current=top;}
  void setAlpha(float alpha){}
  boolean isAttachedToWindow(){return attached;}
  boolean isShown(){return true;}
  boolean hasWindowFocus(){return true;}
  void requestFocus(){if(enabled)current=this;}
 }
 static View current,top=new View();
 static class Activity {
  View getCurrentFocus(){return current;}
  boolean isFinishing(){return false;}
  boolean isDestroyed(){return false;}
 }
 """+registry+"""
 static Runnable test(Activity activity){
 """+callbacks+"""
  return finish;
 }
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  Activity activity=new Activity();
  View lamp=new View(),level=new View(),other=new View();
  register(lamp);register(level);
  for(View view:new View[]{lamp,level}){
   current=view;
   Runnable finish=test(activity);
   check(current==view && view.enabled);
   check(!(view==lamp?level:lamp).enabled);
   finish.run();
   check(current==view && lamp.enabled && level.enabled);
   finish=test(activity);
   other.requestFocus();finish.run();
   check(current==other);
  }
  current=level;
  Runnable end=test(activity);
  current=null;end.run();check(current==level);
  end=test(activity);
  current=null;level.attached=false;end.run();check(current==null);
  current=lamp;
  end=test(activity);
  lockForSave(lamp,true);end.run();check(!lamp.enabled && current==top);
  lockForSave(lamp,false);check(lamp.enabled);
 }
}
"""
  with tempfile.TemporaryDirectory() as tmp:
   path=Path(tmp)/'Preview.java'
   path.write_text(code)
   subprocess.run(['javac','-d',tmp,path],check=True)
   subprocess.run(['java','-cp',tmp,'Preview'],check=True)
