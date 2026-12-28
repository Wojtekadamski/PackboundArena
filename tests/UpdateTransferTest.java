package pl.packbound.arena;

import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class UpdateTransferTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    interface Checked{void run()throws Exception;}
    static void rejects(Checked op,String label)throws Exception{boolean thrown=false;try{op.run();}catch(IOException e){thrown=true;}check(thrown,label);}
    public static void main(String[] args)throws Exception{
        byte[] data=new byte[140003];new Random(442).nextBytes(data);String sha=UpdateTransfer.digest(data);
        check(UpdateTransfer.validSha(sha)&&UpdateTransfer.validSize(data.length),"metadata");
        check(UpdateTransfer.digest("abc".getBytes(java.nio.charset.StandardCharsets.UTF_8)).equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),"known SHA");
        List<Long> progress=new ArrayList<>();ByteArrayOutputStream out=new ByteArrayOutputStream();
        UpdateTransfer.copyVerified(new ByteArrayInputStream(data),out,data.length,sha,progress::add,()->false);
        check(Arrays.equals(data,out.toByteArray())&&progress.get(0)==0&&progress.get(progress.size()-1)==data.length,"complete exact stream");
        for(int i=1;i<progress.size();i++)check(progress.get(i)>progress.get(i-1),"monotonic progress");
        rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(Arrays.copyOf(data,100)),new ByteArrayOutputStream(),data.length,sha,n->{},()->false),"partial file");
        rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(data),new ByteArrayOutputStream(),data.length-1,sha,n->{},()->false),"oversize");
        byte[] changed=data.clone();changed[0]^=1;
        rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(changed),new ByteArrayOutputStream(),data.length,sha,n->{},()->false),"wrong hash");
        rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(data),new ByteArrayOutputStream(),UpdateTransfer.MAX_APK+1,sha,n->{},()->false),"max limit");
        rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(data),new ByteArrayOutputStream(),data.length,"bad",n->{},()->false),"bad digest");
        AtomicBoolean cancel=new AtomicBoolean();rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(data),new ByteArrayOutputStream(),data.length,sha,n->{if(n>30000)cancel.set(true);},cancel::get),"cancel during transfer");
        rejects(()->UpdateTransfer.copyVerified(new ByteArrayInputStream(data),new ByteArrayOutputStream(),data.length,sha,n->{},()->true),"cancel before transfer");
        rejects(()->UpdateTransfer.copyVerified(new InputStream(){public int read(){return 0;}public int read(byte[] b,int off,int len){return 0;}},new ByteArrayOutputStream(),data.length,sha,n->{},()->false),"stalled stream");
        System.out.println("PASS "+checks+" update streaming, digest, size, cancellation and progress checks");
    }
}
