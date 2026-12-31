package local.tv.hue;

import android.app.Activity;
import android.content.ContentValues;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.*;
import org.json.JSONObject;

/** Local, user-triggered export. No settings, request bodies or authentication material. */
final class DiagnosticsZip {
 private static final AtomicBoolean busy=new AtomicBoolean();
 static void export(Activity a){
  if(!busy.compareAndSet(false,true))return;
  android.widget.Toast.makeText(a,SetupStrings.get(a,"export_zip")+"…",android.widget.Toast.LENGTH_SHORT).show();
  new Thread(()->{
   String result;
   try{result=write(a);}
   catch(Exception failure){
    Diagnostics.error("zip","diagnostics.export.failed",failure);
    result=SetupStrings.get(a,"save_failed");
   }finally{busy.set(false);}
   String message=result;
   a.runOnUiThread(()->{
    if(!a.isDestroyed()&&!a.isFinishing())new android.app.AlertDialog.Builder(a)
       .setTitle(SetupStrings.get(a,"export_zip")).setMessage(message).setPositiveButton(android.R.string.ok,null).show();
   });
  },"Export-Hue").start();
 }
 private static String write(Activity a)throws Exception{
  String name="Hue-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+".zip";
  if(Build.VERSION.SDK_INT<29){
   File base=a.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)==0?
       Environment.getExternalStorageDirectory():a.getExternalFilesDir(null);
   if(base==null)throw new IOException();
   File folder=new File(base,"Download/Ambilight+HUE/Diag");
   if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException();
   File file=new File(folder,name);
   if(!file.createNewFile())throw new IOException();
   try(FileOutputStream stream=new FileOutputStream(file)){pack(a,stream);}
   catch(Exception e){file.delete();throw e;}
   return file.getAbsolutePath();
  }
  String path=Environment.DIRECTORY_DOWNLOADS+"/Ambilight+HUE/Diag/";
  ContentValues values=new ContentValues();
  values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
  values.put(MediaStore.MediaColumns.RELATIVE_PATH,path);
  values.put(MediaStore.MediaColumns.MIME_TYPE,"application/zip");
  values.put(MediaStore.MediaColumns.IS_PENDING,1);
  android.content.ContentResolver resolver=a.getContentResolver();
  Uri uri=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
  if(uri==null)throw new IOException();
  try{
   try(OutputStream stream=resolver.openOutputStream(uri,"w")){
    if(stream==null)throw new IOException();
    pack(a,stream);
   }
   values.clear();values.put(MediaStore.MediaColumns.IS_PENDING,0);
   if(resolver.update(uri,values,null,null)!=1)throw new IOException();
   return path+name;
  }catch(Exception e){resolver.delete(uri,null,null);throw e;}
 }
 private static void pack(Activity a,OutputStream stream)throws Exception{
  StringBuilder summary=new StringBuilder("Ambilight + Hue ")
     .append(a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName)
     .append(" (build ").append(a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionCode).append(")")
     .append("\nTV: ").append(MainMenuFooter.model()).append("\nAndroid: ").append(Build.VERSION.RELEASE)
     .append("\nFirmware: ").append(MainMenuFooter.firmware())
     .append("\nSource: ").append(JointSpace.useAir(a)?"Air":JointSpace.selected(a)+" -> "+JointSpace.resolved(a))
     .append("\nDirect Sync: ").append(RootSyncService.state()).append('\n');
  String nativeFlags=UiStatus.tpm191eDiagnostics();
  if(!nativeFlags.isEmpty())summary.append("TPM191E at export: HueIsActive=").append(UiStatus.nativeActiveValue())
      .append(' ').append(nativeFlags).append('\n');
  DirectBridgeProfiles.Profile bridge=DirectBridgeProfiles.currentProfile(a);
  if(bridge!=null){
   try{
    RootSyncPreferences settings=new RootSyncPreferences(a,bridge.mac);
    summary.append("Saved lights: ").append(settings.loadConfiguration().size()).append('\n');
   }catch(Exception missing){summary.append("No saved selection\n");}
  }
  RgbTrace.Export rgbTrace=new RgbTrace.Export();
  TopZoneTrace.Export top=new TopZoneTrace.Export();
  Map<String,String> latest=new LinkedHashMap<>();
  try(ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(stream))){
   // Open a consistent set of descriptors before rotation, then release the log lock.
   FileInputStream[] files=new FileInputStream[Diagnostics.COUNT];
   long[] lengths=new long[files.length];
   try{
    synchronized(Diagnostics.class){
     for(int i=0;i<files.length;i++){
      files[i]=Diagnostics.open(i);
      if(files[i]!=null)lengths[i]=files[i].getChannel().size();
     }
    }
    for(int i=files.length-1;i>=0;i--){
     if(files[i]==null)continue;
     zip.putNextEntry(new ZipEntry(i==0?"current.jsonl":"previous-"+i+".jsonl"));
     byte[] data=new byte[(int)Math.min(lengths[i],Diagnostics.LIMIT)];
     new DataInputStream(files[i]).readFully(data);
     zip.write(data);
     zip.closeEntry();
     for(String line:new String(data,"UTF-8").split("\n")){
      if(!(line.contains("bridge.")||line.contains("direct.")||line.contains("setup.")||line.contains("pin.")||line.contains("native.identity")||line.contains("native.start.")||line.contains("native.bridge.")
          ||line.contains("native.tpm191e.flags")||line.contains("lights.preview.")||line.contains("native.release.")||line.contains("speakers.open")||line.contains("native.snapshot.")||line.contains("native.stop.")||line.contains("native.restore.")))continue;
      try{
       JSONObject entry=new JSONObject(line);
       String stage=entry.optString("stage");
       if(RgbTrace.EVENT.equals(stage)){
        rgbTrace.add(entry.optLong("time_ms"),entry.optString("id"),entry.optString("detail"));
        continue;
       }
       if(TopZoneTrace.EDGES.equals(stage)){
        top.addEdges(entry.optLong("time_ms"),entry.optString("id"),entry.optString("detail"));
        continue;
       }
       if(TopZoneTrace.EVENT.equals(stage)){
        top.add(entry.optLong("time_ms"),entry.optString("id"),entry.optString("detail"));
        continue;
       }
       switch(stage){
        case "bridge.response":case "bridge.resources":case "bridge.limit":case "bridge.discovery.complete":
        case "direct.mapping.owners":case "direct.bridge.ready":case "direct.failed":case "direct.offline":
        case "direct.lights.loaded":case "direct.retry.exhausted":case "setup.commit.step":
        case "pin.remote":case "pin.request.start":case "pin.request.ok":case "pin.input.expired":case "pin.granted":case "pin.verified":
        case "pin.request.failed":case "pin.grant.failed":case "native.identity":case "native.identity.compare":
        case "native.start.availability":case "direct.snapshot.blocked":case "direct.snapshot.unsupported":
        case "direct.blackout.observed":case "direct.blackout.unverified":case "direct.blackout.sent":
        case "direct.before_start":case "direct.source.selected":case "pin.stage.failed":
        case "direct.hybrid.start":case "direct.hybrid.window":case "direct.hybrid.end":case "direct.hybrid.fallback":
        case "direct.session.ended":case "direct.stream.window":case "direct.bottom":
        case "air.setup.dispatch":case "air.setup.outcome":case "air.setup.fallback":
        case "air.setup.route":case "lights.preview.restored":case "lights.preview.blocked":
        case "setup.baseline.checked":case "setup.switch.blocked":case "native.bridge.selection":
        case "native.snapshot.bound":case "native.restore.write":case "native.restore.observed":
        case "native.release.wait":case "native.release.ready":case "native.release.unverified":
        case "direct.air.wait":case "direct.air.rejoin":case "direct.air.first_frame":
        case "direct.air.startup":case "direct.air.window":case "native.tpm191e.flags":
        case "direct.eco.off":case "direct.stop.modes":case "direct.stop.modes_unavailable":case "speakers.open":
        case "native.stop.begin":case "native.stop.lights":case "native.restore.complete":case "native.restore.skipped":
         String detail=entry.optString("detail");
         String key=stage+(detail.startsWith("type=")?" "+detail.split(" ")[0]:"");
         if(stage.equals("direct.air.startup")){
          if(detail.startsWith("attempt=1 ")){
           latest.remove("direct.air.startup attempt=2");
           latest.remove("direct.air.startup attempt=3");
          }
          key+=" "+detail.split(" ")[0];
         }
         if(stage.equals("native.stop.lights")||stage.startsWith("direct.blackout."))key+=" "+detail.split(" ")[0];
         latest.put(key,stage+" ["+entry.optString("id")+"] "+detail+" time_ms="+entry.optLong("time_ms"));
         break;
       }
      }catch(org.json.JSONException ignored){}
     }
    }
   }finally{for(FileInputStream file:files)if(file!=null)file.close();}
   for(String detail:latest.values())summary.append(detail).append('\n');
   rgbTrace.write(zip,summary);
   top.write(zip,summary);
   zip.putNextEntry(new ZipEntry("summary.txt"));
   zip.write(summary.toString().getBytes("UTF-8"));zip.closeEntry();
  }
 }
}
