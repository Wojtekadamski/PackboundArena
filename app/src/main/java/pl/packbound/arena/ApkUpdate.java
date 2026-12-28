package pl.packbound.arena;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.function.*;
import java.util.regex.*;

/** Official GitHub release only. A complete, matching APK is published atomically in private storage. */
final class ApkUpdate {
    static final String REPO="https://github.com/Wojtekadamski/PackboundArena";
    static final String API="https://api.github.com/repos/Wojtekadamski/PackboundArena/releases?per_page=20";
    static final String APK="PackboundArena.apk",MIME="application/vnd.android.package-archive";
    static final Pattern TAG=Pattern.compile("v([0-9]+\\.[0-9]+\\.[0-9]+(?:-alpha|-beta)?)-build([0-9]+)");
    record Release(long code,String version,String url,long size,String sha){}
    private ApkUpdate(){}
    static long code(PackageInfo info){return Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;}
    static long installed(Context c)throws PackageManager.NameNotFoundException{return code(c.getPackageManager().getPackageInfo(c.getPackageName(),0));}
    static Release findLatest(String json,long installed)throws Exception{
        JSONArray list=new JSONArray(json);Release best=null;boolean unverified=false;
        for(int i=0;i<list.length();i++){
            JSONObject release=list.optJSONObject(i);if(release==null||release.optBoolean("draft"))continue;
            String tag=release.optString("tag_name");Matcher m=TAG.matcher(tag);if(!m.matches())continue;
            long code;try{code=Long.parseLong(m.group(2));}catch(NumberFormatException e){continue;}
            if(code<=installed||best!=null&&code<=best.code())continue;
            JSONArray assets=release.optJSONArray("assets");if(assets==null)continue;String exact=REPO+"/releases/download/"+tag+"/"+APK;
            for(int j=0;j<assets.length();j++){
                JSONObject a=assets.optJSONObject(j);if(a==null||!APK.equals(a.optString("name"))||!exact.equals(a.optString("browser_download_url")))continue;
                String digest=a.optString("digest");long size=a.optLong("size",-1);
                if(!"uploaded".equals(a.optString("state"))||!digest.startsWith("sha256:")||!UpdateTransfer.validSha(digest.substring(7))||!UpdateTransfer.validSize(size)){unverified=true;continue;}
                best=new Release(code,m.group(1),exact,size,digest.substring(7));break;
            }
        }
        if(best==null&&unverified)throw new IOException("Nowsze wydanie nie ma jeszcze kompletnego, weryfikowalnego APK.");
        return best;
    }
    static boolean allowed(URL u){
        String host=u.getHost().toLowerCase(Locale.ROOT);
        return "https".equals(u.getProtocol())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)
            &&(host.equals("github.com")||host.equals("api.github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")||host.equals("github-releases.githubusercontent.com"));
    }
    static boolean official(Release a){
        if(a==null||a.code()<=0||!UpdateTransfer.validSize(a.size())||!UpdateTransfer.validSha(a.sha()))return false;
        String t="v"+a.version()+"-build"+a.code();
        return TAG.matcher(t).matches()&&(REPO+"/releases/download/"+t+"/"+APK).equals(a.url());
    }
    static HttpURLConnection connect(String address,String accept)throws IOException{
        URL url=new URL(address);
        for(int redirect=0;redirect<=5;redirect++){
            if(!allowed(url))throw new IOException("Nieoczekiwany adres pobierania.");
            HttpURLConnection con=(HttpURLConnection)url.openConnection();
            con.setConnectTimeout(12000);con.setReadTimeout(15000);con.setInstanceFollowRedirects(false);
            con.setRequestProperty("Accept",accept);con.setRequestProperty("Accept-Encoding","identity");con.setRequestProperty("User-Agent","PackboundArena-Android");
            int status;
            try{status=con.getResponseCode();}catch(IOException e){con.disconnect();throw e;}
            if(status==200)return con;
            String location=con.getHeaderField("Location");con.disconnect();
            if((status==301||status==302||status==303||status==307||status==308)&&location!=null){url=new URL(url,location);continue;}
            throw new IOException("GitHub zwrócił HTTP "+status+".");
        }
        throw new IOException("Za dużo przekierowań pobierania.");
    }
    static Release latest(Context c)throws Exception{
        HttpURLConnection con=connect(API,"application/vnd.github+json");
        try(InputStream in=con.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>1024*1024)throw new IOException("Za duża odpowiedź GitHub.");out.write(buf,0,n);}
            return findLatest(out.toString("UTF-8"),installed(c));
        }finally{con.disconnect();}
    }
    static File folder(Context c){return new File(c.getFilesDir(),"app-update");}
    static File finalFile(Context c){return new File(folder(c),APK);}
    static File tempFile(Context c){return new File(folder(c),"PackboundArena.part.apk");}
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("apk_update_v1",Context.MODE_PRIVATE);}
    static void clear(Context c){prefs(c).edit().clear().apply();finalFile(c).delete();tempFile(c).delete();}
    static Release cached(Context c)throws Exception{
        SharedPreferences p=prefs(c);
        Release a=new Release(p.getLong("code",-1),p.getString("version",""),p.getString("url",""),p.getLong("size",-1),p.getString("sha",""));
        if(!official(a)||a.code()<=installed(c)||!finalFile(c).isFile()){clear(c);return null;}
        try{verifyFile(c,a,finalFile(c));return a;}catch(Exception e){clear(c);return null;}
    }
    static String[] signers(PackageInfo p){
        Signature[] sig=Build.VERSION.SDK_INT>=28?p.signingInfo==null?null:p.signingInfo.getApkContentsSigners():p.signatures;
        if(sig==null)return new String[0];String[] result=new String[sig.length];for(int i=0;i<sig.length;i++)result[i]=UpdateTransfer.digest(sig[i].toByteArray());Arrays.sort(result);return result;
    }
    static void verifyArchive(Context c,File file,long expected)throws Exception{
        PackageManager pm=c.getPackageManager();int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        PackageInfo apk=pm.getPackageArchiveInfo(file.getAbsolutePath(),flags);
        if(apk==null||!c.getPackageName().equals(apk.packageName)||code(apk)!=expected)throw new IOException("APK ma inny pakiet lub numer wersji.");
        String[] old=signers(pm.getPackageInfo(c.getPackageName(),flags)),next=signers(apk);
        if(old.length==0||!Arrays.equals(old,next))throw new IOException("Podpis APK nie zgadza się z zainstalowaną grą.");
    }
    static void verifyFile(Context c,Release a,File file)throws Exception{
        if(!file.isFile()||file.length()!=a.size())throw new IOException("APK jest niekompletne.");
        try(InputStream in=new FileInputStream(file);OutputStream discard=new OutputStream(){public void write(int b){}public void write(byte[] b,int off,int len){}}){
            UpdateTransfer.copyVerified(in,discard,a.size(),a.sha(),n->{},()->false);
        }
        verifyArchive(c,file,a.code());
    }
    static void download(Context c,Release a,LongConsumer progress,BooleanSupplier cancelled,IntConsumer attempt)throws Exception{
        if(!official(a)||a.code()<=installed(c))throw new IOException("Nieprawidłowa wersja aktualizacji.");
        if(!folder(c).isDirectory()&&!folder(c).mkdirs())throw new IOException("Nie można przygotować folderu APK.");
        File tmp=tempFile(c);Exception last=null;
        for(int i=1;i<=3;i++){
            attempt.accept(i);if(cancelled.getAsBoolean())throw new InterruptedIOException("Anulowano.");
            HttpURLConnection con=null;tmp.delete();
            try{
                con=connect(a.url(),"application/octet-stream");long announced=con.getContentLengthLong();
                if(announced>=0&&announced!=a.size())throw new IOException("Serwer podał niewłaściwy rozmiar APK.");
                try(InputStream in=con.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
                    UpdateTransfer.copyVerified(in,out,a.size(),a.sha(),progress,cancelled);out.getFD().sync();
                }
                // Validate package/version/signing before any file is exposed to the installer.
                verifyArchive(c,tmp,a.code());if(cancelled.getAsBoolean())throw new InterruptedIOException("Anulowano.");
                try{java.nio.file.Files.move(tmp.toPath(),finalFile(c).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}
                catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(tmp.toPath(),finalFile(c).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
                if(!prefs(c).edit().putLong("code",a.code()).putString("version",a.version()).putString("url",a.url()).putLong("size",a.size()).putString("sha",a.sha()).commit())throw new IOException("Nie udało się zapisać metadanych APK.");
                return;
            }catch(InterruptedIOException e){if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw e;last=e;}
            catch(Exception e){last=e;}
            finally{if(con!=null)con.disconnect();tmp.delete();}
            if(i<3){if(cancelled.getAsBoolean())throw new InterruptedIOException("Anulowano.");Thread.sleep(750L*i);}
        }
        throw last==null?new IOException("Pobieranie nie powiodło się."):last;
    }
    static Uri uri(Context c){return Uri.parse("content://"+c.getPackageName()+".apkupdate/"+APK);}
    static Intent installer(Context c){Uri uri=uri(c);Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,MIME);
        intent.setClipData(ClipData.newRawUri("Packbound Arena APK",uri));intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);return intent;}
}
