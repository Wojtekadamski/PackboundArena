package pl.packbound.arena;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import java.util.concurrent.atomic.AtomicBoolean;
import java.io.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private ArenaView view;private Profile profile=new Profile();private boolean profileReadable=true;
    private static final int INSTALL_PERMISSION=4813;
    private final ExecutorService updates=Executors.newSingleThreadExecutor();
    private boolean checking;private AtomicBoolean downloadCancel;private AlertDialog downloadDialog;
    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive();loadProfile();view=new ArenaView(this);setContentView(view);}
    private void immersive(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus){immersive();if(view!=null)view.requestFocus();}}
    @Override protected void onPause(){super.onPause();if(view!=null)view.suspend();}
    @Override protected void onDestroy(){if(downloadCancel!=null)downloadCancel.set(true);if(downloadDialog!=null)downloadDialog.dismiss();updates.shutdownNow();super.onDestroy();}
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
    String versionLabel(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "alpha";}}
    void notice(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
    private boolean alive(){return !isFinishing()&&!isDestroyed();}
    private static String detail(Exception e){String msg=e.getMessage();return msg==null||msg.trim().isEmpty()?"Sprawdź połączenie z internetem.":msg.length()>180?msg.substring(0,177)+"…":msg;}
    void checkUpdates(){
        if(checking){notice("Aktualizacja jest już sprawdzana lub pobierana.");return;}
        if(!"pl.packbound.arena".equals(getPackageName())){
            new AlertDialog.Builder(this).setTitle("Wersja deweloperska").setMessage("Kompilacja debug ma osobny pakiet i podpis. Aktualizacje w grze są dostępne w wydaniu podpisanym.").setPositiveButton("GitHub",(d,w)->open(ApkUpdate.REPO+"/releases")).setNegativeButton("Zamknij",null).show();return;
        }
        checking=true;notice("Sprawdzam GitHub…");
        updates.execute(()->{
            ApkUpdate.Release cached=null,next=null;String error=null;
            try{cached=ApkUpdate.cached(this);if(cached==null)next=ApkUpdate.latest(this);}catch(Exception e){error=detail(e);}
            ApkUpdate.Release ready=cached,available=next;String message=error;
            runOnUiThread(()->{
                checking=false;if(!alive())return;
                if(ready!=null){showReady(ready);return;}
                if(available==null){new AlertDialog.Builder(this).setTitle("Aktualizacje").setMessage(message==null?"Nie ma nowszego wydania.":"Nie udało się sprawdzić aktualizacji. "+message)
                        .setPositiveButton("OK",null).setNeutralButton("GitHub",(d,w)->open(ApkUpdate.REPO+"/releases")).show();return;}
                new AlertDialog.Builder(this).setTitle("Nowa wersja "+available.version())
                    .setMessage(String.format(java.util.Locale.ROOT,"APK: %.2f MB. Pobieranie i sprawdzenie pliku odbędzie się w grze. Następnie Android poprosi o instalację. Zapis gry pozostanie.",available.size()/1048576.0))
                    .setPositiveButton("Pobierz",(d,w)->downloadUpdate(available)).setNegativeButton("Później",null)
                    .setNeutralButton("GitHub",(d,w)->open(available.url())).show();
            });
        });
    }
    private void downloadUpdate(ApkUpdate.Release release){
        if(checking||!alive())return;checking=true;AtomicBoolean cancelled=new AtomicBoolean();downloadCancel=cancelled;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);int padding=(int)(24*getResources().getDisplayMetrics().density);box.setPadding(padding,padding,padding,0);
        TextView status=new TextView(this);status.setText("Łączenie…");box.addView(status);
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);box.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Pobieranie "+release.version()).setView(box)
            .setNegativeButton("Anuluj",(d,w)->cancelled.set(true)).create();dialog.setOnCancelListener(d->cancelled.set(true));dialog.setCanceledOnTouchOutside(false);downloadDialog=dialog;dialog.show();
        updates.execute(()->{
            String error=null;
            try{ApkUpdate.download(this,release,bytes->runOnUiThread(()->{
                if(alive()&&downloadDialog==dialog&&!cancelled.get()){
                    bar.setProgress((int)Math.min(1000,bytes*1000/release.size()));
                    status.setText(String.format(java.util.Locale.ROOT,"%.2f / %.2f MB%s",bytes/1048576.0,release.size()/1048576.0,bytes==release.size()?" • weryfikacja…":""));
                }
            }),cancelled::get,i->runOnUiThread(()->{
                if(alive()&&downloadDialog==dialog&&!cancelled.get()){bar.setProgress(0);status.setText("Próba "+i+"/3 • łączenie…");}
            }));}catch(Exception e){error=detail(e);}
            String message=error;
            runOnUiThread(()->{
                checking=false;downloadCancel=null;downloadDialog=null;if(dialog.isShowing())dialog.dismiss();if(!alive())return;
                if(cancelled.get()){notice("Pobieranie anulowane.");return;}
                if(message==null){showReady(release);return;}
                new AlertDialog.Builder(this).setTitle("Nie udało się pobrać APK")
                    .setMessage(message+" Możesz ponowić pobieranie lub skorzystać z GitHuba.")
                    .setPositiveButton("Ponów",(d,w)->downloadUpdate(release)).setNeutralButton("GitHub",(d,w)->open(release.url())).setNegativeButton("Zamknij",null).show();
            });
        });
    }
    private void showReady(ApkUpdate.Release release){
        if(!alive())return;new AlertDialog.Builder(this).setTitle("APK gotowe do instalacji")
            .setMessage("Wersja "+release.version()+" została pobrana w całości. Rozmiar, SHA-256, pakiet, numer wersji i podpis są zgodne. Android wyświetli potwierdzenie instalacji.")
            .setPositiveButton("Zainstaluj",(d,w)->beginInstall()).setNegativeButton("Później",null).show();
    }
    private void beginInstall(){
        if(checking||!alive())return;checking=true;notice("Weryfikuję APK…");
        updates.execute(()->{
            ApkUpdate.Release ready=null;String error=null;
            try{ready=ApkUpdate.cached(this);}catch(Exception e){error=detail(e);}
            ApkUpdate.Release a=ready;String err=error;
            runOnUiThread(()->{
                checking=false;if(!alive())return;
                if(a==null){notice(err==null?"Nie ma zweryfikowanego APK. Pobierz ponownie.":err);return;}
                if(!getPackageManager().canRequestPackageInstalls()){
                    new AlertDialog.Builder(this).setTitle("Zezwól na instalowanie aktualizacji")
                        .setMessage("Android wymaga jednorazowego zezwolenia „Instaluj nieznane aplikacje” dla Packbound Arena. Po jego włączeniu wróć do gry. Instalacja nadal będzie wymagała potwierdzenia.")
                        .setPositiveButton("Ustawienia",(d,w)->{
                            try{startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())),INSTALL_PERMISSION);}
                            catch(ActivityNotFoundException ex){notice("Włącz instalację z tego źródła w ustawieniach aplikacji.");}
                        }).setNegativeButton("Później",null).show();return;
                }
                try{if(view!=null)view.suspend();startActivity(ApkUpdate.installer(this));}
                catch(ActivityNotFoundException|SecurityException ex){new AlertDialog.Builder(this).setTitle("Instalator niedostępny").setMessage("Nie udało się uruchomić instalatora. APK zostaje w grze; możesz ponowić próbę lub pobrać je z GitHuba.").setPositiveButton("OK",null).setNeutralButton("GitHub",(d,w)->open(a.url())).show();}
            });
        });
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==INSTALL_PERMISSION&&alive()){
            if(getPackageManager().canRequestPackageInstalls())beginInstall();
            else notice("Instalacja nie została włączona. APK pozostaje gotowe.");
        }
    }
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){notice(url);}}
}
