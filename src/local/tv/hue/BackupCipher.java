package local.tv.hue;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class BackupCipher {
 static final int MAX_FILE_BYTES=4*1024*1024;
 private static final byte[] HEADER={'A','M','B','I','H','U','E',1};
 private static final byte[] PASSPHRASE_HEADER={'A','M','B','I','H','U','E',2};
 private static final int IV_BYTES=12;
 private static final int SALT_BYTES=16;
 private static final int KEY_BYTES=16;
 private static final int PBKDF2_ITERATIONS=100000;
 // A common format key keeps exports readable after reinstall. It is recoverable from the APK.
 private static final String FORMAT_KEY="4082d84dadfe247cf52412390c7e0df0b0c05f0e6d7383550a5e566cdff55980";

 private BackupCipher(){}

 static byte[] encrypt(byte[] payload)throws GeneralSecurityException,IOException{
  if(payload.length>MAX_FILE_BYTES-HEADER.length-IV_BYTES-16)throw new IOException("Backup too large");
  byte[] iv=new byte[IV_BYTES];
  new SecureRandom().nextBytes(iv);
  byte[] encrypted=cipher(Cipher.ENCRYPT_MODE,iv).doFinal(payload);
  byte[] file=Arrays.copyOf(HEADER,HEADER.length+iv.length+encrypted.length);
  System.arraycopy(iv,0,file,HEADER.length,iv.length);
  System.arraycopy(encrypted,0,file,HEADER.length+iv.length,encrypted.length);
  return file;
 }

 static byte[] encrypt(byte[] payload,char[] password)throws GeneralSecurityException,IOException{
  validatePassword(password);
  if(payload.length>MAX_FILE_BYTES-PASSPHRASE_HEADER.length-SALT_BYTES-IV_BYTES-16)
   throw new IOException("Backup too large");
  byte[] salt=new byte[SALT_BYTES],iv=new byte[IV_BYTES];
  SecureRandom random=new SecureRandom();random.nextBytes(salt);random.nextBytes(iv);
  byte[] key=derive(password,salt);
  try{
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
   cipher.updateAAD(PASSPHRASE_HEADER);cipher.updateAAD(salt);
   byte[] encrypted=cipher.doFinal(payload);
   byte[] file=Arrays.copyOf(PASSPHRASE_HEADER,PASSPHRASE_HEADER.length+salt.length+iv.length+encrypted.length);
   int offset=PASSPHRASE_HEADER.length;
   System.arraycopy(salt,0,file,offset,salt.length);offset+=salt.length;
   System.arraycopy(iv,0,file,offset,iv.length);offset+=iv.length;
   System.arraycopy(encrypted,0,file,offset,encrypted.length);
   return file;
  }finally{Arrays.fill(key,(byte)0);}
 }

 static byte[] decrypt(byte[] file)throws GeneralSecurityException,IOException{
  return decrypt(file,null);
 }

 static byte[] decrypt(byte[] file,char[] password)throws GeneralSecurityException,IOException{
  if(file==null||file.length<HEADER.length+IV_BYTES+16||file.length>MAX_FILE_BYTES)
   throw new IOException("Invalid backup header");
  byte[] header=Arrays.copyOf(file,HEADER.length);
  if(Arrays.equals(header,HEADER))return decryptLegacy(file);
  if(!Arrays.equals(header,PASSPHRASE_HEADER)||file.length<HEADER.length+SALT_BYTES+IV_BYTES+16)
   throw new IOException("Invalid backup header");
  validatePassword(password);
  int offset=HEADER.length;
  byte[] salt=Arrays.copyOfRange(file,offset,offset+SALT_BYTES);offset+=SALT_BYTES;
  byte[] iv=Arrays.copyOfRange(file,offset,offset+IV_BYTES);offset+=IV_BYTES;
  byte[] key=derive(password,salt);
  try{
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
   cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
   cipher.updateAAD(PASSPHRASE_HEADER);cipher.updateAAD(salt);
   return cipher.doFinal(file,offset,file.length-offset);
  }finally{Arrays.fill(key,(byte)0);}
 }

 private static byte[] decryptLegacy(byte[] file)throws GeneralSecurityException,IOException{
  if(file.length<HEADER.length+IV_BYTES+16)throw new IOException("Invalid backup header");
  int offset=HEADER.length+IV_BYTES;
  return cipher(Cipher.DECRYPT_MODE,Arrays.copyOfRange(file,HEADER.length,offset))
      .doFinal(file,offset,file.length-offset);
 }

 private static byte[] derive(char[] password,byte[] salt)throws GeneralSecurityException{
  PBEKeySpec spec=new PBEKeySpec(password,salt,PBKDF2_ITERATIONS,KEY_BYTES*8);
  try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();}
  finally{spec.clearPassword();}
 }

 private static void validatePassword(char[] password)throws IOException{
  if(password==null||password.length<12)throw new IOException("Backup passphrase must contain at least 12 characters");
 }

 private static Cipher cipher(int mode,byte[] iv)throws GeneralSecurityException{
  byte[] key=new byte[32];
  for(int i=0;i<key.length;i++)key[i]=(byte)Integer.parseInt(FORMAT_KEY.substring(2*i,2*i+2),16);
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  cipher.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
  cipher.updateAAD(HEADER);
  return cipher;
 }
}
