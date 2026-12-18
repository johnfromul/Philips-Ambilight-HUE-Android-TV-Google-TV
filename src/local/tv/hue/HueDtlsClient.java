package local.tv.hue;

import java.io.Closeable;
import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.security.SecureRandom;
import java.util.Arrays;
import local.tv.hue.crypto.bc.tls.CipherSuite;
import local.tv.hue.crypto.bc.tls.DTLSClientProtocol;
import local.tv.hue.crypto.bc.tls.DTLSTransport;
import local.tv.hue.crypto.bc.tls.PSKTlsClient;
import local.tv.hue.crypto.bc.tls.ProtocolVersion;
import local.tv.hue.crypto.bc.tls.UDPTransport;
import local.tv.hue.crypto.bc.tls.crypto.impl.bc.BcTlsCrypto;

/** DTLS 1.2 PSK transport only. Never log, serialize, or put credentials on a command line. */
final class HueDtlsClient implements Closeable {
 private DTLSTransport transport;
 private DatagramSocket socket;
 private final LoungeWake wake=new LoungeWake();
 private boolean sendingFrame,dropped;
 void loungeWake(long now){wake.arm(now);}
 private static boolean permissionDenied(IOException e){
  Throwable t=e;
  for(int i=0;t!=null&&i<6;i++,t=t.getCause())
   if(t instanceof android.system.ErrnoException)
    return ((android.system.ErrnoException)t).errno==android.system.OsConstants.EPERM;
  return false;
 }

 synchronized void connect(InetAddress address,int port,byte[] identity,byte[] psk) throws IOException {
  if(transport!=null||socket!=null)throw new IOException("Already connected");
  if(address==null||port<1||port>65535||identity==null||identity.length==0||identity.length>128||psk==null||psk.length!=16)throw new IllegalArgumentException("Invalid DTLS parameters");
  final byte[] identityCopy=identity.clone(),keyCopy=psk.clone();
  try {
   socket=new DatagramSocket();socket.connect(address,port);
   PSKTlsClient client=new PSKTlsClient(new BcTlsCrypto(new SecureRandom()),identityCopy,keyCopy){
    @Override protected ProtocolVersion[] getSupportedVersions(){return new ProtocolVersion[]{ProtocolVersion.DTLSv12};}
    @Override protected int[] getSupportedCipherSuites(){return new int[]{CipherSuite.TLS_PSK_WITH_AES_128_GCM_SHA256};}
    @Override public int getHandshakeTimeoutMillis(){return 8000;}
   };
   transport=new DTLSClientProtocol().connect(client,new UDPTransport(socket,1280){
    @Override public void send(byte[] data,int off,int len)throws IOException{
     try{super.send(data,off,len);}
     catch(IOException failure){
      // A transport exception closes BC's DTLS session. Treat a short wake
      // transition as packet loss only for live frames, never for handshakes or alerts.
      if(!sendingFrame||len<=0||(data[off]&255)!=23||Thread.currentThread().isInterrupted()
         ||!wake.drop(android.os.SystemClock.elapsedRealtime(),permissionDenied(failure)))throw failure;
      dropped=true;
     }
    }
   });
  } catch(IOException|RuntimeException e){closeQuietly();throw e;}
  finally{Arrays.fill(identityCopy,(byte)0);Arrays.fill(keyCopy,(byte)0);}
 }

 synchronized boolean send(byte[] frame) throws IOException {
  if(transport==null)throw new IOException("DTLS not connected");
  if(frame==null||frame.length<59||frame.length>192)throw new IllegalArgumentException("Invalid entertainment frame");
  dropped=false;sendingFrame=true;
  try{transport.send(frame,0,frame.length);}
  catch(IOException e){sendingFrame=false;closeQuietly();throw e;}
  finally{sendingFrame=false;}
  if(dropped)return false;
  int gap=wake.recovered(android.os.SystemClock.elapsedRealtime());
  if(gap>0)Diagnostics.event("direct","direct.lounge.udp_resumed","gap_ms="+gap);
  return true;
 }
 @Override public synchronized void close() throws IOException {
  IOException error=null;try{if(transport!=null)transport.close();}catch(IOException e){error=e;}finally{transport=null;if(socket!=null)socket.close();socket=null;}
  if(error!=null)throw error;
 }
 private void closeQuietly(){try{close();}catch(IOException ignored){}}
}
