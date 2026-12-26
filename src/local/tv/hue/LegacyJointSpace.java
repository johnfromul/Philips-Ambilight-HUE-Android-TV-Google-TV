package local.tv.hue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Read-only JointSpace 5 client for the TV on which the app runs. */
final class LegacyJointSpace {
 private static final int LIMIT=65536;
 private final int port;
 LegacyJointSpace(){this(1925);}
 LegacyJointSpace(int port){
  if(port<1||port>65535)throw new IllegalArgumentException("Invalid JointSpace port");
  this.port=port;
 }
 String topology()throws IOException{return get("/5/ambilight/topology");}
 String frame(boolean processed)throws IOException{
  return get(processed?"/5/ambilight/processed":"/5/ambilight/measured");
 }
 private String get(String path)throws IOException{
  HttpURLConnection connection=(HttpURLConnection)new URL("http","127.0.0.1",port,path).openConnection();
  connection.setConnectTimeout(2500);
  connection.setReadTimeout(2500);
  connection.setInstanceFollowRedirects(false);
  try{
   int code=connection.getResponseCode();
   if(code!=200)throw new IOException("JointSpace 5 returned HTTP "+code);
   try(InputStream input=connection.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
    byte[] buffer=new byte[4096];int count;
    while((count=input.read(buffer))!=-1){
     if(count>LIMIT-data.size())throw new IOException("JointSpace 5 response too large");
     data.write(buffer,0,count);
    }
    return data.toString("UTF-8");
   }
  }finally{connection.disconnect();}
 }
}
