"""Setup flow policy, resource and update compatibility tests (no TV needed)."""
from pathlib import Path
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / 'src/local/tv/hue'

class SetupWizardTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        temp = tempfile.TemporaryDirectory()
        cls.addClassCleanup(temp.cleanup)
        cls.work = Path(temp.name)
        harness = cls.work / 'WizardChecks.java'
        harness.write_text("""
package local.tv.hue;
import static local.tv.hue.SetupFlow.*;
import static local.tv.hue.SetupFlow.Step.*;
public class WizardChecks {
 public static void main(String[] args) {
  switch(args[0]){
   case "manual":
    assert manualBlock(false,false,false)==null;
    assert "wizard_probing".equals(manualBlock(false,false,true));
    for(boolean probing:new boolean[]{false,true}){
     assert "wizard_switching".equals(manualBlock(false,true,probing));
     for(boolean switching:new boolean[]{false,true})
      assert "busy".equals(manualBlock(true,switching,probing));
    }
    break;
   case "numbering":
    assert phase(null)==0;
    assert phase(WELCOME)==1 && phase(MODE)==1;
    assert phase(BRIDGE)==2;
    assert phase(TV)==3 && phase(SOURCE)==3 && phase(AIR)==3;
    assert phase(LIGHTS)==4;
    assert phase(START)==5 && phase(VERIFY)==5;
    assert phase(NATIVE_TV)==2 && phase(NATIVE)==3;
    assert phase(NATIVE_LIGHTS)==4 && phase(NATIVE_CHECK)==5;
    break;
   case "labels":
    String ip="192.0.2.10", details=" · Bridge ID: 1234567890abcdef · MAC: abc123456789";
    for(String name:new String[]{"Hue Bridge Pro","Hue Bridge V2","Domov · Patro"}){
     String simple=name+" · "+ip;
     for(String suffix:new String[]{""," · BSB003"+details," · BSB002"+details+" · Uloženo"," · Uloženo",details}){
      String label=name+suffix+" · "+ip;
      assert bridgeLabel(true,label,ip,"Uloženo").equals(simple);
      assert bridgeLabel(false,label,ip,"Uloženo").equals(label);
     }
    }
    break;
   case "launch":
    assert entry(true,false,false,false,null)==WELCOME;
    assert entry(true,false,true,false,null)==null; // including an offline Bridge
    assert entry(true,false,true,false,LIGHTS)==RESUME;
    assert entry(true,false,false,false,BRIDGE)==RESUME;
    for(Step s:Step.values()){
     assert entry(false,false,false,false,s)==null;
     assert entry(true,true,false,false,s)==null;
     assert entry(true,false,false,true,s)==null;
    }
    break;
   case "resume":
    assert resume(VERIFY,true,true,false,false,true,false)==START;
    assert resume(START,false,true,false,false,true,false)==BRIDGE;
    assert resume(LIGHTS,true,false,false,false,true,false)==TV;
    assert resume(START,true,true,true,false,true,false)==AIR;
    assert resume(START,true,true,true,true,false,false)==LIGHTS;
    assert resume(AIR,true,true,false,false,true,false)==SOURCE;
    assert resume(SOURCE,true,true,true,false,true,false)==SOURCE;
    assert resume(NATIVE,false,true,false,false,false,false)==NATIVE;
    assert resume(MODE,false,false,false,false,false,false)==MODE;
    assert back(LIGHTS,false)==SOURCE && back(LIGHTS,true)==AIR;
    assert back(BRIDGE,true)==MODE && back(NATIVE_TV,false)==MODE;
    assert back(NATIVE_CHECK,false)==NATIVE;
    break;
   case "direct":
    for(int bits=0;bits<16;bits++){
     boolean owned=(bits&1)!=0, fresh=(bits&2)!=0, air=(bits&4)!=0, receiving=(bits&8)!=0;
     assert verified(owned,fresh,air,receiving)==(bits==3||bits==11||bits==15);
    }
    break;
   case "native":
    assert nativeResult(false,false,"On","true")==NativeResult.ACTIVE;
    assert nativeResult(false,false,"On","unknown")==NativeResult.UNKNOWN;
    assert nativeResult(false,true,"On","unknown")==NativeResult.VISUAL;
    assert nativeResult(true,false,"unknown","unknown")==NativeResult.VISUAL;
    assert nativeResult(false,false,"unknown","true")==NativeResult.UNKNOWN;
    for(boolean legacy:new boolean[]{false,true})for(boolean limited:new boolean[]{false,true}){
     assert nativeResult(legacy,limited,"On","false")==NativeResult.UNKNOWN;
     assert nativeResult(legacy,limited,"Off","true")==NativeResult.UNKNOWN;
     assert nativeResult(legacy,limited,"Off","unknown")==NativeResult.UNKNOWN;
    }
    break;
   case "update":
    String version="1.15.1-test57-wizard";
    assert UpdateVersion.preview(version);
    assert UpdateVersion.compare(version,"1.15.1-test57")==0;
    assert UpdateVersion.compare("v1.15.1-test58",version)>0;
    assert UpdateVersion.compare("v1.15.1",version)>0;
    assert !UpdateVersion.eligible("v"+version,true,true);
    break;
   default: throw new AssertionError();
  }
 }
}
""")
        subprocess.run(['javac','-d',temp.name,SRC/'SetupFlow.java',SRC/'UpdateVersion.java',harness],check=True)

    def verify(self, name):
        subprocess.run(['java','-ea','-cp',str(self.work),'local.tv.hue.WizardChecks',name],check=True)

    def test_manual_wizard_block_reason(self): self.verify("manual")
    def test_progress(self): self.verify("numbering")
    def test_bridge_picker(self): self.verify("labels")
    def test_startup(self): self.verify("launch")
    def test_navigation(self): self.verify("resume")
    def test_direct_evidence(self): self.verify("direct")
    def test_native_evidence(self): self.verify("native")
    def test_upgrade_channel(self): self.verify("update")

    def test_return_to_running_menu(self):
        ui=(SRC/'RootAreasActivity.java').read_text()
        panel=ui.split('void wizardPanel(boolean show)',1)[1].split('void wizardTask(',1)[0]
        self.assertIn('"running".equals(state)&&DirectText.get(this,"starting").contentEquals(status.getText())',panel)
        self.assertLess(panel.index('status.setText("")'),panel.index('refreshIndicators(state)'))
        self.assertIn('mainInfo.setText(message.length()==0?"":DirectText.get(this,"info_prefix")',ui)

    def test_six_languages(self):
        def strings(lang):
            f=ROOT/'res'/('values'+lang)/'wizard.xml'
            values={node.attrib["name"]:node.text for node in ET.parse(f).getroot()}
            self.assertTrue(all(v and v.strip() for v in values.values()))
            return set(values)
        english=strings('')
        for key in ('mode','direct_info','philips','restore','resume','network','confirm','backup_notice'):
            self.assertIn('wizard_'+key,english)
        for tag in ('-cs','-fr','-de','-es','-pl'):
            self.assertEqual(english,strings(tag))

    def test_existing_setup_offers_optional_export_before_choices(self):
        wizard=(SRC/'SetupWizard.java').read_text()
        pages=wizard.split('private void render()',1)[1]
        welcome,rest=pages.split('case RESUME:',1)
        resume,mode=rest.split('case MODE:',1)
        self.assertNotIn('offerBackup()',welcome)
        self.assertLess(resume.index('if(established())offerBackup()'),resume.index('this::resume'))
        self.assertLess(mode.index('if(fromMenu&&established())offerBackup()'),mode.index('modeButton('))
        self.assertIn('.putExtra(BackupActivity.EXPORT_ONLY,true)',wizard)
        backup=(SRC/'BackupActivity.java').read_text()
        restricted=backup.split('if(exportOnly){',1)[1].split('}else if(recoveryMenu)',1)[0]
        self.assertIn('add(panel,"backup_export",this::export)',restricted)
        for unsafe in ('backup_import','backup_wipe','backup_recover','export();'):
            self.assertNotIn(unsafe,restricted)

    def test_reset_and_backup(self):
        self.assertIn('"setup_wizard"',(SRC/'SettingsReset.java').read_text())
        self.assertNotIn('"setup_wizard"',(SRC/'SettingsBackup.java').read_text())
        self.assertNotIn('SetupWizard',(SRC/'DirectBootReceiver.java').read_text())
