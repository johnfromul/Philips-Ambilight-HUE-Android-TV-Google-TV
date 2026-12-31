"""TPM191E controls must not grant access or change session state."""
from pathlib import Path
import tempfile
import subprocess
import unittest
import json
import re

SRC = Path(__file__).resolve().parents[1]/"src/local/tv/hue"


class TvFeedbackTest(unittest.TestCase):
    def run_case(self, body):
        with tempfile.TemporaryDirectory() as work:
            source = Path(work)/'Trial.java'
            source.write_text('''package local.tv.hue;
class Trial {
 public static void main(String[] args) {
  String fw="TPM191E_R.211.000.103.000";
''' + body + '\n }\n}\n')
            subprocess.run(['javac','-d',work,SRC/'TvFeedback.java',SRC/'NativeStopState.java',source],check=True)
            subprocess.run(['java','-ea','-cp',work,'local.tv.hue.Trial'],check=True)

    def test_wizard_only_reports_receiver_after_two_operations(self):
        self.run_case('''
  String config="/1/ambiair/multicast/config",light="/1/ambiair/light/state";
  for(int bits=0;bits<32;bits++){
   boolean done=TvFeedback.finishSetup((bits&1)!=0,(bits&2)!=0,(bits&4)!=0,(bits&8)!=0,(bits&16)!=0);
   assert done==(bits==15||bits==23||bits==31);
  }
  TvFeedback.Receiver r=new TvFeedback.Receiver();
  assert !r.observe("POST",light,0);
  assert !r.observe("GET",config,100);
  assert !r.detected();
  assert !r.observe("GET",light,130);
  assert r.observe("POST",light,6604);
  assert r.detected();
  assert !r.observe("POST",light,6605);
  assert r.observe("POST","/1/ambiair/multicast/clearkey",6606);
  assert !r.detected();
  assert !r.observe("GET",config,8500);
  assert !r.observe("POST",light,38501);
  assert !r.observe("GET",config,39000);
  assert r.observe("POST",light,42000);
  assert r.observe("POST",config+"ured",42200);
  assert !r.detected();
  assert !new TvFeedback.Receiver().detected();
''')

    def test_saved_switch_does_not_confirm_sync_or_retry(self):
        self.run_case('''
  NativeStopState s=new NativeStopState();
  for(String value:new String[]{"On","Off"}){
   NativeStopState.State state=s.state(true,value,"unknown",0);
   assert TvFeedback.switchOnly(fw,value,state);
   assert !TvFeedback.switchOnly("TPM231WW_R.201",value,state);
   assert !s.retryStart(value,"unknown",true,90000);
   assert !s.retry(value,"unknown",90000);
   assert NativeStopState.allowSetup(false,false,true,value,"unknown")==value.equals("Off");
   for(NativeStopState.State other:NativeStopState.State.values())
    if(other!=NativeStopState.State.UNKNOWN)assert !TvFeedback.switchOnly(fw,value,other);
  }
  assert !TvFeedback.switchOnly(fw,"unknown",NativeStopState.State.UNKNOWN);
  assert s.state(true,"On","true",100)==NativeStopState.State.ACTIVE;
  assert s.state(true,"Off","true",100)==NativeStopState.State.STOPPING;
''')

    def test_pin_selection_is_advisory(self):
        self.run_case('''
  assert !TvFeedback.preferPc(fw,null);
  assert TvFeedback.remotePin(fw,"");
  assert TvFeedback.remotePin("","TPM191E");
  assert !TvFeedback.remotePin("TPM231WW_R","TPM191E");
  assert !TvFeedback.remotePin("TPM191EX","");
  assert !TvFeedback.preferPc("tpm191e",null);
  for(String other:new String[]{null,"","TPM191EX","TPM231WW_R","TPM171E_R"}){
   assert !TvFeedback.preferPc(other,null);
   assert TvFeedback.preferPc(other,"pin_cancelled");
   assert TvFeedback.preferPc(other,"pin_timeout");
   assert !TvFeedback.preferPc(other,"pin_rejected");
  }
''')

    def test_service_label_and_strings(self):
        for name in ['AirSetupActivity','SpeakerMenu']:
            self.assertIn('enableInstructions(', (SRC/(name+'.java')).read_text())
        s=(SRC/'SetupStrings.java').read_text()
        for key in ['service_tv_label','pin_pc_first','pin_cancelled','native_switch_only',
                    'native_check_lights','air_detected','air_detected_hint','air_detected_help']:
            arr=json.loads('['+re.search('TEXT.put\\("'+key+r'",new String\[\]\{(.*?)\}\);',s,re.S)[1]+']')
            self.assertEqual(len(arr),6)
            for x in arr:
                self.assertTrue(x)
                self.assertEqual(x.count('%s'),int(key=='service_tv_label'))
                self.assertNotIn('✓',x)
