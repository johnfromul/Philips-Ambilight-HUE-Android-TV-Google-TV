package local.tv.hue;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import org.json.JSONObject;

/** Provisioning requires Android DUMP permission (ADB shell), never an ordinary app. */
public class TvApiConfigProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 @Override public Bundle call(String method,String arg,Bundle extras){
  getContext().enforceCallingOrSelfPermission("android.permission.DUMP","ADB provisioning only");
  if("diagnostic-native".equals(method)){
   Context c=getContext();Diagnostics.init(c);
   return NativeSession.inspect(c,Diagnostics.id());
  }
  if("diagnostic-zones".equals(method)){
   // Read-only comparison. Never change the TV source, the saved choice or the bridge.
   Context c=getContext();Diagnostics.init(c);String id=Diagnostics.id();
   Bundle result=new Bundle();result.putString("id",id);
   try{
    if(RootSyncService.sessionActive())throw new IllegalStateException("Sync active");
    NativeDiscovery.report(c,id);
    TvApiClient tv=new TvApiClient(c,id);tv.limitOperationTime(3500);
    int[] sizes=JointSpace.topology(tv.getAmbilightTopology());
    JointSpace.Sample measured=JointSpace.measuredProbe(c,sizes,"auto");
    JointSpace.Sample processed=JointSpace.sample(c,sizes,true);
    result.putString("measured",measured.toString());
    result.putString("processed",processed.toString());
    result.putString("auto",JointSpace.choose("auto",measured,processed));
    result.putBoolean("known_black",JointSpace.knownBlack());
    NativeSession.timing(c,id);
   }catch(Exception e){Diagnostics.error(id,"diagnostic.zones.error",e);result.putString("error",e.getClass().getSimpleName());}
   return result;
  }
  if("diagnostic-check".equals(method)){
   Diagnostics.init(getContext());String id=Diagnostics.id();Diagnostics.network(getContext(),id);
   Bundle result=new Bundle();result.putString("id",id);
   try{result.putString("saved_power",new TvApiClient(getContext(),id).getPower());try{result.putString("ambilight_power",new TvApiClient(getContext(),id).getAmbilightPower());}catch(Exception e){result.putString("ambilight_power","unknown");Diagnostics.error(id,"ambilight.read.failed",e);}}
   catch(Exception e){Diagnostics.error(id,"diagnostic-check.error",e);result.putString("error_type",e.getClass().getName());}
   return result;
  }
  if("diagnostics".equals(method)){Diagnostics.init(getContext());Bundle result=new Bundle();try{result.putString("log",Diagnostics.export());}catch(java.io.IOException e){throw new IllegalStateException("Cannot read diagnostics");}return result;}
  if("status".equals(method)){Bundle status=new Bundle();status.putString("host","127.0.0.1");status.putString("certificate",getContext().getSharedPreferences(TvApiClient.PREFS,Context.MODE_PRIVATE).getString("certificate",""));return status;}
  if(!"configure".equals(method))throw new IllegalArgumentException("Unknown provisioning operation");
  try {
   JSONObject value=new JSONObject(arg);String user=value.getString("user"),password=value.getString("password"),certificate=value.getString("certificate"),host=value.getString("host");
   if(!host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))throw new IllegalArgumentException("Invalid host");
   if(user.isEmpty()||password.isEmpty()||!certificate.matches("[a-f0-9]{64}"))throw new IllegalArgumentException("Invalid configuration");
   boolean ok=getContext().getSharedPreferences(TvApiClient.PREFS,Context.MODE_PRIVATE).edit().putString("user",user).putString("password",password).putString("certificate",certificate).putString("host","127.0.0.1").commit();
   Bundle result=new Bundle();result.putBoolean("configured",ok);return result;
  }catch(org.json.JSONException e){throw new IllegalArgumentException("Invalid configuration");}
 }
 @Override public android.os.ParcelFileDescriptor openFile(Uri uri,String mode)throws java.io.FileNotFoundException{
  getContext().enforceCallingOrSelfPermission("android.permission.DUMP","ADB only");
  if(!"/pin".equals(uri.getPath())||!"w".equals(mode))throw new java.io.FileNotFoundException();
  return PcPinInput.open();
 }
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new UnsupportedOperationException();}
 public String getType(Uri u){return null;}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
