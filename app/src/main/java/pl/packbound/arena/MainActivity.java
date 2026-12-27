package pl.packbound.arena;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.regex.*;

public final class MainActivity extends Activity {
    private ArenaView view;private Profile profile=new Profile();private boolean profileReadable=true;
    private static final String REPO="https://github.com/Wojtekadamski/PackboundArena";
    private final ExecutorService updates=Executors.newSingleThreadExecutor();
    private boolean checking;
    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive();loadProfile();view=new ArenaView(this);setContentView(view);}
    private void immersive(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus){immersive();if(view!=null)view.requestFocus();}}
    @Override protected void onPause(){super.onPause();if(view!=null)view.suspend();}
    @Override protected void onDestroy(){updates.shutdownNow();super.onDestroy();}
    @Override public void onBackPressed(){if(view!=null)view.back();else super.onBackPressed();}
    Profile profile(){return profile;}
    File profileFile(){return new File(getFilesDir(),"profile.pbp");}
    void loadProfile(){
        File file=profileFile();if(!file.isFile())return;
        try{if(file.length()>ProfileSave.MAX_BYTES)throw new IOException("Size");profile=ProfileSave.decode(java.nio.file.Files.readAllBytes(file.toPath()));}
        catch(IOException e){profileReadable=false;notice("Nie można odczytać profilu. Oryginalny plik zachowano.");}
    }
    boolean storeProfile(Profile next){
        File file=profileFile(),tmp=new File(getFilesDir(),"profile.tmp");
        try{
            if(!profileReadable&&file.isFile()){File backup=new File(getFilesDir(),"profile-damaged-"+System.currentTimeMillis()+".pbp");
                java.nio.file.Files.copy(file.toPath(),backup.toPath());}
            byte[] data=ProfileSave.encode(next);try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);out.getFD().sync();}
            try{java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}
            catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
            profile=next;profileReadable=true;return true;
        }catch(IOException e){tmp.delete();return false;}
    }
    void completeRun(Run run){
        if(!run.terminal()||run.profileRecorded)return;
        if(profile.seen(run.runId)){run.profileRecorded=true;return;}
        try{Profile next=ProfileSave.decode(ProfileSave.encode(profile));if(next.record(run)&&storeProfile(next))run.profileRecorded=true;
            else notice("Nie udało się zapisać wyniku do profilu.");
        }catch(IOException e){notice("Nie udało się zapisać wyniku do profilu.");}
    }
    File saveFile(){return new File(getFilesDir(),"run.pba");}
    boolean hasSave(){return saveFile().isFile();}
    Run load()throws IOException{File f=saveFile();if(!f.isFile()||f.length()>RunSave.MAX_BYTES)throw new IOException("Invalid run");return RunSave.decode(java.nio.file.Files.readAllBytes(f.toPath()));}
    boolean store(Run g){
        File file=saveFile(),tmp=new File(getFilesDir(),"run.tmp");
        try{byte[] bytes=RunSave.encode(g);try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);out.getFD().sync();}
            try{java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}return true;
        }catch(IOException e){tmp.delete();return false;}
    }
    void newRun(Runnable start){if(!hasSave()){start.run();return;}try{Run old=load();if(old.terminal()&&old.profileRecorded){start.run();return;}}catch(IOException ignored){}new AlertDialog.Builder(this).setTitle("Rozpocząć nową rozgrywkę?").setMessage("Obecna drużyna i wynik zostaną zastąpione.").setPositiveButton("Rozpocznij",(d,w)->start.run()).setNegativeButton("Anuluj",null).show();}
    void notice(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
    void checkUpdates(){
        if(checking)return;checking=true;notice("Sprawdzam GitHub…");
        updates.execute(()->{
            String next=null;HttpURLConnection con=null;String error=null;
            try{
                long installed=android.os.Build.VERSION.SDK_INT>=28?getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode():getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
                con=(HttpURLConnection)new URL("https://api.github.com/repos/Wojtekadamski/PackboundArena/releases?per_page=20").openConnection();
                con.setConnectTimeout(10000);con.setReadTimeout(10000);con.setInstanceFollowRedirects(false);con.setRequestProperty("Accept","application/vnd.github+json");con.setRequestProperty("User-Agent","PackboundArena");
                if(con.getResponseCode()!=200)throw new IOException("HTTP");
                String body;try(InputStream in=con.getInputStream();ByteArrayOutputStream output=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(output.size()+n>1024*1024)throw new IOException("Size");output.write(b,0,n);}body=output.toString("UTF-8");}
                org.json.JSONArray list=new org.json.JSONArray(body);Pattern tag=Pattern.compile("v[0-9]+\\.[0-9]+\\.[0-9]+(?:-alpha|-beta)?-build([0-9]+)");long best=installed;
                for(int i=0;i<list.length();i++){org.json.JSONObject release=list.getJSONObject(i);if(release.optBoolean("draft"))continue;String t=release.optString("tag_name");Matcher m=tag.matcher(t);if(!m.matches())continue;long code=Long.parseLong(m.group(1));if(code<=best)continue;
                    org.json.JSONArray assets=release.optJSONArray("assets");if(assets==null)continue;String exact=REPO+"/releases/download/"+t+"/PackboundArena.apk";
                    for(int j=0;j<assets.length();j++)if(exact.equals(assets.getJSONObject(j).optString("browser_download_url"))){best=code;next=exact;break;}}
            }catch(Exception e){error="Nie udało się sprawdzić aktualizacji.";}finally{if(con!=null)con.disconnect();}
            String url=next,err=error;runOnUiThread(()->{checking=false;if(isFinishing()||isDestroyed())return;new AlertDialog.Builder(this).setTitle("Aktualizacje").setMessage(url!=null?"Dostępna jest nowsza podpisana wersja.":err==null?"Nie ma nowszego wydania.":err).setPositiveButton(url!=null?"Pobierz":"OK",(d,w)->{if(url!=null)open(url);}).setNeutralButton("GitHub",(d,w)->open(REPO+"/releases")).show();});
        });
    }
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){notice(url);}}
}

