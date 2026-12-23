from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]

@unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'JDK required')
class SetupLanguages(unittest.TestCase):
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
   String speakers=FeatureStrings.get(c,"speakers_pair");
   if(!speakers.contains("W6205")||!speakers.contains("Ambilight Air TV"))
    throw new AssertionError(language+" physical vs virtual receiver");
   String enable=String.format(FeatureStrings.get(c,"speakers_enable"),"SERVICE_LABEL");
   if(!enable.contains("SERVICE_LABEL")||FeatureStrings.get(c,"speakers_open").equals(FeatureStrings.get(c,"speakers_assisted_open")))
    throw new AssertionError(language+" optional assistance and Android service label");
   for(String key:SetupStrings.TEXT.keySet())if(SetupStrings.get(c,key)==null||SetupStrings.get(c,key).isEmpty())throw new AssertionError(language+key);
   for(String key:args){
    String value=key.startsWith("tls:")?TlsStrings.get(c,key.substring(4)):
     key.startsWith("direct:")?DirectText.get(c,key.substring(7)):Strings.get(c,key.substring(8),1,2,3);
    if(value==null||value.isEmpty())throw new AssertionError(language+" "+key);
   }
   for(String id:new String[]{"native_wait","native_reconnecting","native_reaction","native_retry_hint"}){
    String value=SetupStrings.get(c,id);
    if(value.isEmpty()||id.equals("native_wait")&&!value.contains("30"))throw new AssertionError(language+id);
   }
   String guide=SetupStrings.discoveryMessage(c);
   for(String word:new String[]{"V2","Pro","20","Android","1.","2.","3."})
    if(!guide.contains(word))throw new AssertionError(language+word);
   if(guide.contains("\\\\n")||!guide.contains("\\n\\n"))throw new AssertionError(language+" line breaks");
   if(SetupStrings.get(c,"native_dynamic").equals(DirectText.get(c,"dynamic_scene")))throw new AssertionError("Wrong mode");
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
