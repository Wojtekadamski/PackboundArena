package pl.packbound.arena;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.io.*;

public final class SmokeInstrumentation extends Instrumentation {
    private MainActivity activity;private ArenaView view;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    void startGame(){
        Intent intent=new Intent(getTargetContext(),MainActivity.class);intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity=(MainActivity)startActivitySync(intent);waitForIdleSync();
        runOnMainSync(()->view=(ArenaView)((ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0));
        for(int i=0;i<30&&view.getWidth()==0;i++){SystemClock.sleep(100);waitForIdleSync();}
        if(view.getWidth()<=0||view.getHeight()<=0)throw new AssertionError("Layout");
    }
    void event(int action,float x,float y,long down,long now){
        float s=Math.min(view.getWidth()/1100f,view.getHeight()/650f);float px=(view.getWidth()-1100*s)/2+x*s,py=(view.getHeight()-650*s)/2+y*s;
        MotionEvent e=MotionEvent.obtain(down,now,action,px,py,0);try{if(!view.dispatchTouchEvent(e))throw new AssertionError("Touch not accepted");}finally{e.recycle();}
    }
    void tapNow(float x,float y){runOnMainSync(()->{long t=SystemClock.uptimeMillis();event(MotionEvent.ACTION_DOWN,x,y,t,t);event(MotionEvent.ACTION_UP,x,y,t,t+20);});}
    void tap(float x,float y){tapNow(x,y);waitForIdleSync();SystemClock.sleep(90);waitForIdleSync();}
    void drag(float x,float y,float endX,float endY){runOnMainSync(()->{long t=SystemClock.uptimeMillis();event(MotionEvent.ACTION_DOWN,x,y,t,t);event(MotionEvent.ACTION_MOVE,endX,endY,t,t+20);event(MotionEvent.ACTION_UP,endX,endY,t,t+40);});waitForIdleSync();SystemClock.sleep(90);waitForIdleSync();}
    Run checkpoint(Run.Phase phase,int round)throws Exception{Run saved=activity.load();if(saved.phase!=phase||saved.round!=round)throw new AssertionError("Expected "+phase+" "+round+" got "+saved.phase+" "+saved.round);System.out.println("PACKBOUND CHECKPOINT "+saved.phase+" round="+saved.round+" gold="+saved.gold);return saved;}
    void screenshot(String name)throws Exception{
        Bitmap[] b=new Bitmap[1];runOnMainSync(()->{b[0]=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);view.draw(new Canvas(b[0]));});
        try(FileOutputStream file=new FileOutputStream(new File(getTargetContext().getFilesDir(),name+".png"))){if(!b[0].compress(Bitmap.CompressFormat.PNG,95,file))throw new AssertionError("PNG");}finally{b[0].recycle();}
    }
    @Override public void onStart(){
        Bundle report=new Bundle();try{
            startGame();screenshot("01-menu");tap(275,438);checkpoint(Run.Phase.PICK,1);screenshot("02-starters");
            tap(180,541);Run g=checkpoint(Run.Phase.SHOP,1);if(g.units()!=1||g.pack.size()!=1)throw new AssertionError("Starter");
            screenshot("03-shop");
            drag(653,180,793,180);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.get(0).x!=2)throw new AssertionError("Drag didn't move item");
            tap(700,585);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.get(0).rot!=1)throw new AssertionError("Rotate");
            drag(793,180,653,180);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.get(0).x!=0)throw new AssertionError("Drag back");
            int before=g.gold;tap(200,386);g=checkpoint(Run.Phase.SHOP,1);if(g.gold>=before||g.offers[0]!=null)throw new AssertionError("Buy");
            tap(330,386);g=checkpoint(Run.Phase.SHOP,1);if(g.offers[1]==null||!g.offers[1].frozen)throw new AssertionError("Freeze");
            int frozen=g.offers[1].kind;tap(140,596);g=checkpoint(Run.Phase.SHOP,1);if(g.offers[1].kind!=frozen||!g.offers[1].frozen)throw new AssertionError("Reroll");
            screenshot("04-pack");
            // Do not wait for UI idle during continuous battle animation: idle may occur only after results.
            tapNow(410,596);g=checkpoint(Run.Phase.BATTLE,1);if(g.battle==null||g.battle.frames().size()<2)throw new AssertionError("Battle");
            screenshot("05-battle");
            if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);
            waitForIdleSync();checkpoint(Run.Phase.RESULT,1);screenshot("06-result");
            tap(550,435);checkpoint(Run.Phase.SHOP,2);
            runOnMainSync(()->activity.finish());waitForIdleSync();startGame();tap(275,375);checkpoint(Run.Phase.SHOP,2);screenshot("07-round-two-resume");
            report.putString("stream","\nPACKBOUND_SMOKE_PASS\n");finish(Activity.RESULT_OK,report);
        }catch(Throwable failure){report.putString("stream","\nPACKBOUND_SMOKE_FAIL: "+android.util.Log.getStackTraceString(failure)+"\n");finish(Activity.RESULT_CANCELED,report);}
    }
}
