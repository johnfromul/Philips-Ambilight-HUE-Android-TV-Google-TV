from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]

@unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'JDK required')
class SetupLanguages(unittest.TestCase):
 def test_source_button_help(self):
  src=ROOT/'src/local/tv/hue'
  ui=(src/'RootAreasActivity.java').read_text()
  self.assertIn('if(!JointSpace.useAir(this)){showSourceOptions();return;}',ui)
  self.assertIn('updateSourceHelp(airAvailable&&!airChosen)',ui)
  self.assertIn('SetupStrings.colourHelp(this,airAvailable)',ui)
  self.assertIn(r'if(!nativeSyncOn&&running&&!areaName.isEmpty())summary+="\n"+String.format(DirectText.get(this,"active_area_summary"),areaName)',ui)
  block=ui.split('private void updateSourceHelp(',1)[1].split('private String smoothTitle',1)[0]
  for part in ('InfoBadge.attach(airSettings,14)','airSettings.setForeground(null)','airSettings.setLongClickable(false)',
               'airSettings.setOnLongClickListener(v->','"advanced_settings"','"source_options"','"air_unused_help"',
               'message.length()==0&&sourceHelpVisible&&airSettings.isEnabled()', '"calibration_help_hint"', 'v.requestFocus()'):
   self.assertIn(part,block)
  self.assertNotIn('showSourceOptions()',block)
  strings=(src/'SetupStrings.java').read_text()
  for key in ('air_unused','air_unused_help'):
   line=next(s for s in strings.splitlines() if 'TEXT.put("'+key+'"' in s)
   values=re.findall(r'"([^"]+)"',line)[1:]
   self.assertEqual(len(values),6)
   if key=='air_unused':self.assertEqual(values[1],'Air unused · Change colour source')
   else:self.assertTrue(all('OK' in s and 'JointSpace' in s for s in values))

 def test_physical_speaker_menu(self):
  menu=(ROOT/'src/local/tv/hue/SpeakerMenu.java').read_text()
  for model in ('Philips TAW6205/10 (W6205)','Philips TAW6505/10 (W6505)','Philips Fidelio TAFS1/10 (FS1)'):
   self.assertIn(model,menu)
  self.assertIn('append(MODELS)',menu)
  self.assertLess(menu.index('UiStatus.nativeActiveValue()'),menu.index('SpeakerSettings.open('))
  self.assertIn('if(ready)message.append(" ").append(String.format(text("shortcut"),text("open")))',menu)
  self.assertIn('else appendWarning(message,text("missing"))',menu)
  warning=menu.split('private static void appendWarning(',1)[1].split('}',1)[0]
  self.assertIn(r'message.append("\n\n")',warning)
  self.assertIn('message.append(warning,new ForegroundColorSpan(UiColors.YELLOW),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)',warning)
  self.assertIn('setPositiveButton(text("open"),(d,w)->open(false))',menu)
  self.assertNotIn('MenuStyle.primary(',menu)
  self.assertIn('BUTTON_NEUTRAL,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE',menu)
  self.assertIn('MenuStyle.apply(button)',menu)

 def test_pc_guide_switch_does_not_request_pin(self):
  activity=(ROOT/'src/local/tv/hue/QrPairingActivity.java').read_text()
  guide=activity.split('private void showPcGuide(',1)[1].split('private void requestPin(',1)[0]
  self.assertIn('showPcGuide(failure,true)',activity)
  self.assertIn('SetupStrings.powerShellGuide(this)',guide)
  self.assertIn('showPcGuide(previousFailure,!windows)',guide)
  self.assertIn('setOnCancelListener(d->showPinOptions(previousFailure))',guide)
  self.assertEqual(guide.count('requestPin('),1)
  self.assertIn('setPositiveButton(SetupStrings.get(this,"pin_start"),(d,w)->requestPin(true))',guide)

 def test_system_locale_and_fallback(self):
  sources = {
   'android/content/Context.java': 'package android.content; public class Context { public android.content.res.Resources getResources(){return new android.content.res.Resources();}}',
   'android/content/res/Resources.java': 'package android.content.res; public class Resources {public Configuration getConfiguration(){return new Configuration();}}',
   'android/content/res/Configuration.java': 'package android.content.res; public class Configuration {public java.util.Locale locale=java.util.Locale.getDefault();}',
   'local/tv/hue/LanguageHarness.java': '''package local.tv.hue;
public class LanguageHarness {
 public static void main(String[] args){
  android.content.Context c=new android.content.Context();
  String[] languages={"cs","en","de","fr","es","pl"};
  for(String language:languages){java.util.Locale.setDefault(java.util.Locale.forLanguageTag(language));
   for(String key:FeatureStrings.TEXT.keySet())if(FeatureStrings.get(c,key)==null||FeatureStrings.get(c,key).isEmpty())throw new AssertionError(language+key);
   String[] wifi=FeatureStrings.get(c,"speakers_wifi").split("\\n");
   if(wifi.length!=3||!wifi[1].contains("SSID")||!wifi[1].contains("19")||!wifi[2].contains("19"))
    throw new AssertionError(language+" separate SSID and password limits");
   for(String id:new String[]{"switch_blocked","native_save_help","native_reload","eco_off","speakers_native"}){
    String text=FeatureStrings.get(c,id);
    if(text.isEmpty()||text.equals(id))throw new AssertionError(language+id);
   }
   String button=FeatureStrings.get(c,"speakers_open");
   String[] recommendations={"Doporučeno","Recommended","Empfohlen","recommandé","Recomendado","Zalecane"};
   String recommendation=recommendations[java.util.Arrays.asList(languages).indexOf(language)];
   if(!button.endsWith(" ("+recommendation+")")||FeatureStrings.get(c,"speakers_assisted_open").contains(recommendation))
    throw new AssertionError(language+" recommended action");
   String wording=String.format(FeatureStrings.get(c,"speakers_shortcut"),button);
   if(!wording.contains(button)||wording.contains("%s"))throw new AssertionError(language+" matching button label");
   String speakers=FeatureStrings.get(c,"speakers_pair");
   if(wifi[0].contains("TAW")||wifi[0].contains("TAFS")||!wifi[0].contains("W6205")||!wifi[0].contains("W6505")||!wifi[0].contains("FS1")||wifi[1].contains("FS1")||wifi[2].contains("FS1"))
    throw new AssertionError(language+" TAW limits and conditional FS1 troubleshooting");
   String context=FeatureStrings.get(c,"speakers_menu");
   String missing=FeatureStrings.get(c,"speakers_missing");
   if(!missing.contains("Philips")||!missing.contains("Ambilight")||
      ("en".equals(language)&&!missing.equals("This app could not open the Philips menu on this TV. Check the TV’s Ambilight settings.")))
    throw new AssertionError(language+" unavailable speaker menu");
   for(String word:new String[]{"2019","2024","2025","2026","TPM231WW"})
    if(!context.contains(word))throw new AssertionError(language+" menu context "+word);
   if(!FeatureStrings.get(c,"speakers_intro").contains("LED")||!FeatureStrings.get(c,"speakers_intro").contains("Hue")||
      !FeatureStrings.get(c,"speakers_shortcut").contains("Philips"))throw new AssertionError(language+" introduction");
   if(speakers.contains("W6205")||speakers.contains("W6505")||speakers.contains("FS1")||!speakers.contains("Ambilight Air TV")||!speakers.contains("Hue")||("en".equals(language)&&!speakers.contains("virtual receiver for Hue synchronization with this app")))
    throw new AssertionError(language+" physical vs virtual receiver");
   String enable=String.format(FeatureStrings.get(c,"speakers_enable"),"SERVICE_LABEL");
   if(!enable.contains("SERVICE_LABEL")||FeatureStrings.get(c,"speakers_open").equals(FeatureStrings.get(c,"speakers_assisted_open")))
    throw new AssertionError(language+" optional assistance and Android service label");
   for(String key:SetupStrings.TEXT.keySet())if(SetupStrings.get(c,key)==null||SetupStrings.get(c,key).isEmpty())throw new AssertionError(language+key);
   for(String key:new String[]{"air_manual","air_receiver_help"}){
    String message=DirectText.get(c,key);
    if(!message.contains("Philips Wireless Home Speakers")||
       !(message.contains("Home")||message.contains("Accueil")||message.contains("Inicio")))
        throw new AssertionError(language+" Home fallback "+key);
   }
   String pinGuide=SetupStrings.get(c,"pin_pc_steps");
   for(String k:new String[]{"pin_pc_steps","pin_help","pin_pc_first","pin_pc_guide"})
    if(!SetupStrings.get(c,k).contains("Mac"))throw new AssertionError(language+" Mac help missing "+k);
   if(!pinGuide.contains("Term")&&!pinGuide.contains("Terminál"))throw new AssertionError(language+" Terminal");
   if(DirectText.get(c,"air_unavailable").equals(DirectText.get(c,"air_intermittent"))||
       !DirectText.get(c,"air_intermittent").contains("Ambilight Air"))throw new AssertionError(language+" Air failure reasons");
   String windows=SetupStrings.powerShellGuide(c);
   String devices=".\\\\adb.exe devices";
   String command="(Read-Host \\"TV PIN\\") | .\\\\adb.exe shell -T content write --uri content://local.tv.hue.tvapi/pin";
   if(!windows.contains("\\n"+devices+"\\n")||!windows.contains("\\n"+command+"\\n")
       ||windows.indexOf(devices)>=windows.indexOf(command)||windows.indexOf(command)>=windows.indexOf(SetupStrings.get(c,"pin_start"))
       ||!windows.contains("-s ID")||!windows.contains("30")||!windows.contains("device")||windows.contains("%")
       ||windows.contains("python3")||!SetupStrings.get(c,"pin_help").contains("PowerShell"))
    throw new AssertionError(language+" Windows guide "+windows);
   for(String required:new String[]{"python3 tools/pair_pin.py","adb devices","--serial ID","30",SetupStrings.get(c,"pin_start")})
    if(!pinGuide.contains(required))throw new AssertionError(language+" PIN guide missing "+required);
   if(!SetupStrings.get(c,"pin_prompt").contains("30")||!SetupStrings.get(c,"pin_pc_guide").contains("ADB"))
    throw new AssertionError(language+" PIN entry");
   for(String key:args){
    String value=key.startsWith("tls:")?TlsStrings.get(c,key.substring(4)):
     key.startsWith("direct:")?DirectText.get(c,key.substring(7)):Strings.get(c,key.substring(8),1,2,3);
    if(value==null||value.isEmpty())throw new AssertionError(language+" "+key);
   }
   for(String id:new String[]{"native_tv_pairing","native_registration_unknown","edit_native_only","saved_native_only","native_wait","native_reconnecting","native_reaction","native_retry_hint"}){
    String value=SetupStrings.get(c,id);
    if(value.isEmpty()||id.equals("native_wait")&&!value.contains("30"))throw new AssertionError(language+id);
   }
   if(!SetupStrings.positions(c,false,true)[9].contains("Air 10")||!SetupStrings.get(c,"air_bottom_hint").contains("10"))throw new AssertionError(language+" Air 10");
   String guide=SetupStrings.discoveryMessage(c);
   for(String word:new String[]{"V2","Pro",DirectText.get(c,"title"),"Android","1.","2.","3."})
    if(!guide.contains(word))throw new AssertionError(language+word);
   if(guide.contains("\\\\n")||!guide.contains("\\n\\n"))throw new AssertionError(language+" line breaks");
   if(SetupStrings.get(c,"native_dynamic").equals(DirectText.get(c,"dynamic_scene")))throw new AssertionError("Wrong mode");
   String usage=SetupStrings.get(c,"area_usage_help");
   String name="TV-Bereich 100%";
   String summary=String.format(DirectText.get(c,"active_area_summary"),name);
   if(!summary.contains("Hue")||!summary.contains(name)||summary.contains("\\n")||
      ("en".equals(language)&&!summary.equals("Hue Entertainment Area: "+name+" (in use by this app)")))
    throw new AssertionError(language+" active area "+summary);
   String basic=SetupStrings.colourHelp(c,false),full=SetupStrings.colourHelp(c,true);
   if(basic.contains("Air")||!basic.toLowerCase(java.util.Locale.ROOT).contains("measured")||
      !full.startsWith(basic+" ")||!full.contains("Air"))throw new AssertionError(language+" conditional Air hint");
   for(String key:new String[]{"skip_help","skip_explain","skip_example"}){
    String hint=SetupStrings.get(c,key);
    if(hint.isEmpty()||hint.equals(key)||hint.toLowerCase(java.util.Locale.ROOT).matches("(?s).*(session|sitzung|sesión|sesji|relaci).*"))
     throw new AssertionError(language+" "+key);
   }
   java.util.Set<String> labels=new java.util.HashSet<>();
   for(String key:new String[]{"area_active","area_inactive","area_ours","area_unknown"}){
    String label=DirectText.get(c,key);
    if(!labels.add(label)||!usage.contains(label+" – "))throw new AssertionError(language+" "+key);
   }
   if("en".equals(language)&&!labels.containsAll(java.util.Arrays.asList("Available","In use","In use by this app","Status unknown")))
    throw new AssertionError("Area labels");
   if(SetupStrings.positions(c).length!=10)throw new AssertionError("native angle count");
   String[] names=SetupStrings.positions(c,true),normal=SetupStrings.positions(c,false);
   for(int i=0;i<9;i++)if(!normal[i].equals(names[i]))throw new AssertionError("changed physical position");
   String hint=SetupStrings.get(c,"virtual_bottom_hint");
   if(!names[9].startsWith("B – ")||normal[9].equals(names[9])||!hint.contains("L1")||!hint.contains("R1"))
    throw new AssertionError(language+" virtual position");
  }
  java.util.Locale.setDefault(java.util.Locale.GERMAN);
  if(!SetupStrings.get(c,"native_v2_title").endsWith("im selben Netzwerk")
     ||!SetupStrings.get(c,"native_retry_start").startsWith("Hue-Bridge V2")
     ||!FeatureStrings.get(c,"active").startsWith("Nativer Philips Hue-Dienst"))
   throw new AssertionError("German native wording");
  if(!SetupStrings.get(c,"save").startsWith("Speichern"))throw new AssertionError("German save");
  java.util.Locale.setDefault(java.util.Locale.FRENCH);
  if(!SetupStrings.get(c,"recovery").startsWith("L’enregistrement"))throw new AssertionError("French recovery");
  java.util.Locale.setDefault(java.util.Locale.forLanguageTag("it"));
  if(!SetupStrings.get(c,"setup").equals("Set up Bridge and bulbs"))throw new AssertionError("fallback");
 }
}'''
  }
  with tempfile.TemporaryDirectory() as tmp:
   d=Path(tmp)
   for name, text in sources.items():
    p=d/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text)
   java_sources=ROOT/'src/local/tv/hue'
   for name in ('SetupStrings','FeatureStrings','DirectText','TlsStrings','Strings'):
    shutil.copy(java_sources/f'{name}.java', d/f'local/tv/hue/{name}.java')
   keys=['tls:title','tls:trust','tls:message']
   keys += ['direct:'+key for key in re.findall(r'case "([^"]+)":', (java_sources/'DirectText.java').read_text())]
   english=(java_sources/'Strings.java').read_text().split('private static String en(String k)',1)[1].split('private static String pl(String k)',1)[0]
   keys += ['strings:'+key for key in re.findall(r'case "([^"]+)":',english)]
   subprocess.run(['javac','-d',str(d/'classes'),*map(str,d.rglob('*.java'))],check=True,capture_output=True)
   subprocess.run(['java','-cp',str(d/'classes'),'local.tv.hue.LanguageHarness',*keys],check=True)
