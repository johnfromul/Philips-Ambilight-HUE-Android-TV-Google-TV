package local.tv.hue;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Mirrors only the input expected by the stock Philips name reader. No pairing or credentials. */
final class NativeDescription {
 private NativeDescription(){}
 static boolean local(String host){
  if(host==null||!host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))return false;
  try{
   InetAddress ip=InetAddress.getByName(host);
   return ip.isSiteLocalAddress()&&host.equals(ip.getHostAddress())&&!host.endsWith(".255");
  }catch(IOException invalid){return false;}
 }
 static boolean unsafe(int status,String body){
  if(status>=300&&status<400)return true;
  if(status<200||status>=300)return false;
  int start=body.indexOf("<friendlyName>");
  if(start<0)return true;
  start+="<friendlyName>".length();
  int end=body.indexOf('<',start);
  return end<start||end-start>100;
 }
 static int probe(String host)throws IOException{
  if(!local(host))return 0;
  HttpURLConnection conn=(HttpURLConnection)new URL("http://"+host+"/description.xml").openConnection(Proxy.NO_PROXY);
  try{
   conn.setInstanceFollowRedirects(false);
   conn.setUseCaches(false);
   conn.setConnectTimeout(500);
   conn.setReadTimeout(600);
   int status=conn.getResponseCode();
   if(status<200||status>=300)return unsafe(status,"")?status:0;
   byte[] buffer=new byte[16384];
   int size=0;
   long until=System.nanoTime()+700000000L;
   try(InputStream input=conn.getInputStream()){
    while(size<buffer.length&&System.nanoTime()<until){
     int n=input.read(buffer,size,buffer.length-size);
     if(n<0)break;
     size+=n;
    }
   }
   return unsafe(status,new String(buffer,0,size,StandardCharsets.ISO_8859_1))?status:0;
  }finally{conn.disconnect();}
 }
}
