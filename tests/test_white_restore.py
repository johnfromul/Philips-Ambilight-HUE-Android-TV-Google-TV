"""Offline regression for a delayed return to XY after a warm-white session."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT=Path(__file__).resolve().parents[1]
SDK=Path(os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT") or "/nonexistent")
HARNESS=r"""
package local.tv.hue;
import android.content.Context;
import java.io.*;
import java.util.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

class Diagnostics {
 static String summary;
 static void event(String id,String stage,String text){if(stage.equals("direct.stop.white"))summary=text;}
}
class BridgeTransport {
 static final String UUID="12345678-9999-8888-2222-111111111111";
 static final String AREA="12345678-2222-3333-4444-111111111111";
 static final String BRIDGE="aabbcc112233";
 static int writes,reads;
 static String scenario;
 static boolean allow;
 static JSONObject live,v2;
 static void check(boolean b){if(!b)throw new AssertionError(scenario);}
 BridgeTransport(Context c,boolean https){check(https);}
 String observedPin(String h){return "";}
 HttpsURLConnection verifyMove(String a,String b){throw new AssertionError();}
 HttpURLConnection open(String host,String path)throws Exception{
  return new HttpsURLConnection(new URL("https://127.0.0.1")){
   final ByteArrayOutputStream body=new ByteArrayOutputStream();
   public OutputStream getOutputStream(){return body;}
   public int getResponseCode(){return 200;}
   public InputStream getInputStream()throws IOException {
    try{
     Object reply;
     JSONArray data=new JSONArray();
     String url="/clip/v2/resource/light/"+UUID;
     if(method.equals("PUT")){
      check(path.equals(url)&&++writes==1);
      JSONObject cmd=new JSONObject(body.toString("UTF-8"));
      check(cmd.length()==1&&cmd.getJSONObject("color_temperature").length()==1);
      check(cmd.getJSONObject("color_temperature").getInt("mirek")==369);
      if(!scenario.equals("ignored"))live.put("ct",369).put("colormode","ct");
      data.put(new JSONObject().put("rid",UUID));
     }else{
      check(method.equals("GET"));
      if(path.equals("/api/config"))return json(new JSONObject().put("mac",scenario.equals("wrongBridge")?"ffeecc112233":BRIDGE));
      if(path.equals("/api/fixture123/lights")){
       reads++;
       if(scenario.startsWith("duringWrite")&&reads<=2)
        return json(new JSONObject("{'25':{'state':{'on':true,'bri':254,'mode':'homeautomation','reachable':true,'effect':'none','colormode':'xy','ct':369,'xy':[0.459,0.4103]}}}"));
       if(scenario.equals("duringWriteManual")&&reads==4)live.put("bri",200);
       if(scenario.equals("midRound")&&reads==1)
        return json(new JSONObject("{'25':{'state':{'on':true,'bri':254,'mode':'homeautomation','reachable':true,'effect':'none','colormode':'xy','ct':369,'xy':[0.459,0.4103]}}}"));
       if(scenario.startsWith("late")&&reads<=2)
        return json(new JSONObject("{'25':{'state':{'on':true,'bri':52,'mode':'homeautomation','reachable':true,'effect':'none','colormode':'xy','ct':153,'xy':[0.3034,0.3954]}}}"));
       if(scenario.equals("lateManual")&&reads==4)live.put("bri",64);
       if(reads==2&&scenario.equals("moving"))live.put("xy",new JSONArray("[0.4589,0.4102]"));
       if(reads==2&&scenario.equals("offline"))throw new SocketTimeoutException();
       return json(new JSONObject().put("25",new JSONObject().put("state",live)));
      }
      if(path.equals("/api/fixture123/lights/25"))return json(new JSONObject().put("state",live));
      if(path.equals("/clip/v2/resource/light")||path.equals(url)){
       if(path.equals(url)&&scenario.equals("cancel"))allow=false;
       data.put(v2);
      }else if(path.equals("/clip/v2/resource/entertainment_configuration/"+AREA)){
       data.put(new JSONObject().put("id",AREA).put("status",scenario.equals("busy")?"active":"inactive"));
      }else throw new AssertionError(path);
     }
     return json(new JSONObject().put("data",data).put("errors",new JSONArray()));
    }catch(JSONException bad){throw new AssertionError(bad);}
   }
   InputStream json(JSONObject value)throws IOException{return new ByteArrayInputStream(value.toString().getBytes("UTF-8"));}
   public void connect(){} public void disconnect(){} public boolean usingProxy(){return false;}
   public String getCipherSuite(){return "";}
   public java.security.cert.Certificate[] getLocalCertificates(){return null;}
   public java.security.cert.Certificate[] getServerCertificates(){return null;}
  };
 }
 static void run(String name)throws Exception{
  scenario=name;allow=true;writes=reads=0;Diagnostics.summary=null;
  live=new JSONObject("{'on':true,'bri':254,'effect':'none','xy':[0.459,0.4103],'ct':369,'colormode':'ct','mode':'homeautomation','reachable':true}");
  v2=new JSONObject("{'id_v1':'/lights/25','mode':'normal','on':{'on':true},'dimming':{'brightness':100},'effects':{'status':'no_effect'},'dynamics':{'status':'none'},'color':{'xy':{'x':0.459,'y':0.4103}},'color_temperature':{'mirek_valid':true,'mirek':369}}").put("id",UUID);
  if(name.startsWith("originalOff")){live.put("on",false);v2.getJSONObject("on").put("on",false);}
  if(name.equals("originalXY"))live.put("colormode","xy");
  HueEntertainmentApi api=new HueEntertainmentApi(null,"127.0.0.1","fixture123");
  Map<Integer,String> saved=Collections.singletonMap(25,new HueLightRestorer(api).capture(25));
  if(name.equals("originalXY")){check(!HueWhiteRestore.hasWhite(saved));return;}
  check(HueWhiteRestore.hasWhite(saved));
  live.put("colormode","xy").put("ct",368).put("xy",new JSONArray("[0.4588,0.4102]"));
  v2.getJSONObject("color").put("xy",new JSONObject("{'x':0.4588,'y':0.4102}"));
  v2.put("color_temperature",new JSONObject("{'mirek_valid':false}"));
  switch(name){
   case "originalOffWake":live.put("on",true);v2.getJSONObject("on").put("on",true);break;
   case "originalOffV2Wake":v2.getJSONObject("on").put("on",true);break;
   case "originalOffChanged":live.put("ct",315);break;
   case "originalOffNewSession":allow=false;break;
   case "already":live.put("colormode","ct").put("ct",369);break;
   case "off":live.put("on",false);break;
   case "colour":live.put("xy",new JSONArray("[0.461,0.4102]"));break;
   case "otherWhite":live.put("ct",364);break;
   case "brightness":live.put("bri",253);break;
   case "effect":live.put("effect","colorloop");break;
   case "unreachable":live.put("reachable",false);break;
   case "busyLamp":live.put("mode","streaming");break;
   case "changedId":v2.put("id_v1","/lights/26");break;
   case "changedUuid":v2.put("id",AREA);break;
   case "dynamic":v2.getJSONObject("dynamics").put("status","dynamic_palette");break;
   case "effectNow":v2.getJSONObject("effects").put("status","candle");break;
   case "gradient":v2.put("gradient",new JSONObject());break;
   case "stream":v2.put("mode","streaming");break;
   case "offNow":v2.getJSONObject("on").put("on",false);break;
   case "dimmer":v2.getJSONObject("dimming").put("brightness",98);break;
   case "otherXY":v2.getJSONObject("color").getJSONObject("xy").put("x",.52);break;
   case "duringWrite":case "duringWriteManual":case "midRound":case "late":case "lateManual":case "bridgeXY":v2.getJSONObject("color_temperature").put("mirek_valid",true).put("mirek",368);break;
   case "otherCT":v2.getJSONObject("color_temperature").put("mirek_valid",true).put("mirek",369);break;
   case "validCT":v2.getJSONObject("color_temperature").put("mirek_valid",true);break;
  }
  List<Long> pauses=new ArrayList<>();
  try{
   HueWhiteRestore.check("unit",api.forStop(),BRIDGE,AREA,saved,()->allow,ms->pauses.add(ms));
   check(!name.equals("wrongBridge")&&!name.equals("offline"));
  }catch(IOException expected){check(name.equals("wrongBridge")||name.equals("offline"));}
  if(name.equals("duringWrite")){
   check(writes==1&&reads==5&&pauses.equals(Arrays.asList(4700L,650L,650L,550L)));
   check(Diagnostics.summary.endsWith("verified=1"));
  }else if(name.equals("late")||name.equals("midRound")){
   check(writes==1&&reads==5&&pauses.equals(Arrays.asList(4700L,650L,5300L,650L,550L)));
   check(Diagnostics.summary.endsWith("verified=1"));
  }else if(name.equals("rounding")||name.equals("bridgeXY")||name.equals("ignored")||name.equals("originalOff")){
   if(name.equals("originalOff"))check(!live.getBoolean("on")&&live.getString("colormode").equals("ct"));
   check(writes==1&&reads==3&&pauses.equals(Arrays.asList(4700L,650L,550L)));
   check(Diagnostics.summary.endsWith(name.equals("ignored")?"verified=0":"verified=1"));
  }else check(writes==0);
 }
 public static void main(String[] args)throws Exception{
  scenario="native guard";
  check(HueWhiteRestore.nativeIdle("false",()->{throw new AssertionError();}));
  check(!HueWhiteRestore.nativeIdle("true",()->{throw new AssertionError();}));
  check(HueWhiteRestore.nativeIdle("unknown",()->true));
  check(!HueWhiteRestore.nativeIdle("unknown",()->false));
  check(!HueWhiteRestore.nativeIdle(null,()->true));
  String[] cases={"rounding","ignored","originalOff","originalOffWake","originalOffV2Wake","originalOffChanged",
     "originalOffNewSession","originalXY","already","off","colour","otherWhite",
     "brightness","effect","unreachable","busyLamp","changedId","changedUuid","dynamic","effectNow",
     "gradient","stream","offNow","dimmer","otherXY","duringWrite","duringWriteManual","midRound","late","lateManual","validCT","bridgeXY","otherCT","busy","cancel","moving","offline","wrongBridge"};
  for(String name:cases)run(name);
  System.out.println("PASS "+cases.length+" post-stop white checks");
 }
}
"""

class WhiteRestoreTests(unittest.TestCase):
    def test_ct_after_manual_stop(self):
        sources = sorted((SDK / 'sources').glob('android-*/org/json/JSONObject.java'))
        platforms = sorted((SDK / 'platforms').glob('android-*/android.jar'))
        if not sources or not platforms:
            self.skipTest('Android SDK platform and Android SDK sources required')
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp)
            # Compile the actual Android JSON implementation for the JVM. SDK annotations
            # such as libcore.util.NonNull describe the framework build only.
            json_files = []
            for source in sources[-1].parent.glob('*.java'):
                lines = [line for line in source.read_text().splitlines()
                         if not line.startswith(('import android.', 'import libcore.', 'import static android.'))
                         and not line.strip().startswith(('@UnsupportedAppUsage', '@SystemApi'))]
                copy = out / source.name
                copy.write_text('\n'.join(lines).replace('@NonNull ', '').replace('@Nullable ', ''))
                json_files.append(copy)
            harness = out / 'BridgeTransport.java'
            harness.write_text(HARNESS)
            code = ROOT / 'src/local/tv/hue'
            names = ('EntertainmentAreaSelection', 'HueEntertainmentApi', 'EntertainmentLease', 'AreaUsage',
                     'EntertainmentMapping', 'RootSyncCore', 'HueStreamV2Frame',
                     'HueWhiteRestore', 'HueLightRestorer', 'HueV2RestorePlan', 'BrightnessCheck')
            jar = str(platforms[-1])
            subprocess.run(['javac', '-cp', jar, '-d', tmp, *json_files, *[code / (n+'.java') for n in names], harness], check=True)
            subprocess.run(['java', '-cp', os.pathsep.join((tmp, jar)), 'local.tv.hue.BridgeTransport'], check=True)
