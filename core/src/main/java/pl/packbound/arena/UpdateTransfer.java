package pl.packbound.arena;

import java.io.*;
import java.security.*;
import java.util.Locale;
import java.util.function.*;

/** Bounded, cancellable streaming and SHA-256 verification; no Android dependency. */
public final class UpdateTransfer {
    public static final long MAX_APK=100L*1024*1024;
    private UpdateTransfer(){}
    public static boolean validSha(String sha){return sha!=null&&sha.matches("[0-9a-fA-F]{64}");}
    public static boolean validSize(long length){return length>0&&length<=MAX_APK;}
    private static MessageDigest sha256(){try{return MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}}
    public static String hex(byte[] data){
        StringBuilder out=new StringBuilder(data.length*2);for(byte b:data)out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();
    }
    public static String digest(byte[] data){return hex(sha256().digest(data));}
    public static void copyVerified(InputStream in,OutputStream out,long size,String sha,LongConsumer progress,BooleanSupplier cancelled)throws IOException{
        if(!validSize(size)||!validSha(sha))throw new IOException("Nieprawidłowe metadane APK.");
        MessageDigest md=sha256();byte[] buffer=new byte[32768];long read=0;int emptyReads=0;progress.accept(0);
        while(true){
            if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Anulowano pobieranie.");
            int n=in.read(buffer);if(n<0)break;if(n==0){if(++emptyReads>3)throw new IOException("Pobieranie nie postępuje.");continue;}emptyReads=0;
            read+=n;if(read>size)throw new IOException("Pobrany plik jest za duży.");
            md.update(buffer,0,n);out.write(buffer,0,n);progress.accept(read);
        }
        if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Anulowano pobieranie.");
        if(read!=size)throw new EOFException("Pobrano tylko "+read+" z "+size+" bajtów.");
        if(!hex(md.digest()).equalsIgnoreCase(sha))throw new IOException("Suma SHA-256 APK nie zgadza się.");
        out.flush();
    }
}
