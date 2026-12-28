package pl.packbound.arena;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.io.*;

public final class SmokeInstrumentation extends Instrumentation {
    private MainActivity activity;private ArenaView view;private boolean gameplay;
    @Override public void onCreate(Bundle args){super.onCreate(args);gameplay=args!=null&&"true".equals(args.getString("gameplay"));start();}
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
    void pause(long millis){SystemClock.sleep(millis);}
    // Curated deterministic demo scenario, using real game controls and real battle engine.
    void recordPlay()throws Exception{
        startGame();
        // Confirm the app is visible before allowing the host to begin recording.
        // On CI only, dismiss Android's first-use immersive confirmation if present.
        for(int i=0;i<8;i++){
            android.view.accessibility.AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
            if(root!=null){
                java.util.List<android.view.accessibility.AccessibilityNodeInfo> prompts=root.findAccessibilityNodeInfosByText("Viewing full screen");
                java.util.List<android.view.accessibility.AccessibilityNodeInfo> buttons=root.findAccessibilityNodeInfosByText("GOT IT");
                if(prompts.isEmpty()&&buttons.isEmpty())break;
                for(android.view.accessibility.AccessibilityNodeInfo n:buttons){if(!n.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)&&n.getParent()!=null)n.getParent().performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK);}
            }
            pause(250);
        }
        File ready=new File(getTargetContext().getFilesDir(),"gameplay-ready");
        File recording=new File(getTargetContext().getFilesDir(),"gameplay-recording");
        if(!ready.createNewFile()&&!ready.isFile())throw new AssertionError("Ready marker");
        for(int i=0;i<100&&!recording.isFile();i++)pause(100);
        if(!recording.isFile())throw new AssertionError("Recorder not started");
        pause(1400);tap(275,438);pause(1000);tap(550,578);pause(1000);
        tap(340,129);pause(700);tap(180,541);pause(1000);
        runOnMainSync(()->{
            Run demo=view.g;demo.round=4;demo.gold=20;demo.wins=2;
            demo.offers[0]=new Run.Offer(true,8);demo.offers[1]=new Run.Offer(true,1);
            demo.offers[2]=new Run.Offer(false,0);demo.offers[3]=new Run.Offer(false,4);
            view.changed();activity.notice("Scenariusz demonstracyjny • runda 4");
        });waitForIdleSync();pause(1700);
        drag(77,325,282,181);pause(900);tap(460,386);pause(850);
        tap(200,512);pause(1500);Run g=activity.load();if(g.pack.get(0).rank()!=2)throw new AssertionError("Demo upgrade");
        drag(326,450,723,251);pause(1300);tap(866,112);pause(2000);tap(220,183);pause(1000);
        tap(820,587);pause(1500);g=activity.load();if(g.pack.stream().noneMatch(it->it.kind==18&&it.rank()==2))throw new AssertionError("Demo craft");
        tap(965,514);pause(1800);tap(860,140);pause(1000);
        tapNow(410,596);pause(6500);
        if(view.g.phase==Run.Phase.BATTLE){tapNow(720,574);pause(3000);}
        if(view.g.phase==Run.Phase.BATTLE){tapNow(940,574);pause(500);}
        waitForIdleSync();g=activity.load();if(g.phase==Run.Phase.BATTLE)throw new AssertionError("Demo battle result");
        pause(1500);tap(550,376);pause(2500);tap(990,61);pause(1000);
        if(view.g.phase==Run.Phase.RESULT){tap(550,435);pause(1500);}
    }
    @Override public void onStart(){
        Bundle report=new Bundle();try{
            if(gameplay){recordPlay();report.putString("stream","\nPACKBOUND_GAMEPLAY_PASS\n");finish(Activity.RESULT_OK,report);return;}
            startGame();screenshot("01-menu");tap(275,438);if(!view.setupOpen)throw new AssertionError("Mode selector");
            screenshot("22-mode-selector");
            tap(250,280);if(view.selectedMode!=GameMode.DAILY||view.selectedDifficulty!=Difficulty.NORMAL)throw new AssertionError("Daily setup");
            tap(780,280);if(view.selectedMode!=GameMode.RANKED||view.selectedDifficulty!=Difficulty.HARD)throw new AssertionError("Local ranked setup");
            tap(780,150);tap(900,443);if(view.selectedMode!=GameMode.ENDLESS||view.selectedDifficulty!=Difficulty.NIGHTMARE)throw new AssertionError("Endless difficulty");
            tap(250,150);tap(405,443);tap(550,578);checkpoint(Run.Phase.PICK,1);tap(340,129);if(checkpoint(Run.Phase.PICK,1).playerClass!=Catalog.PlayerClass.SMITH)throw new AssertionError("Class pick");screenshot("02-starters");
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
            tap(550,376);if(!view.reportOpen||view.reportPage!=0)throw new AssertionError("Battle report");
            screenshot("15-combat-report");
            tap(910,580);if(view.reportPage!=1)throw new AssertionError("Battle journal");screenshot("16-journal");
            tap(860,61);if(!view.guideOpen)throw new AssertionError("Status guide");screenshot("17-status-guide");
            tap(990,61);if(view.guideOpen||!view.reportOpen)throw new AssertionError("Guide returns to report");
            tap(990,61);if(view.reportOpen)throw new AssertionError("Report close");
            tap(550,435);checkpoint(Run.Phase.SHOP,2);
            runOnMainSync(()->activity.finish());waitForIdleSync();startGame();tap(275,375);checkpoint(Run.Phase.SHOP,2);screenshot("07-round-two-resume");
            // Controlled shop fixture: uses actual purchase, recipe overlay, craft and expanded-row gestures.
            Run fixture=new Run(99);fixture.pick(0);fixture.round=2;fixture.gold=20;fixture.offers[2]=new Run.Offer(false,4);
            if(!fixture.buy(2))throw new AssertionError("Fixture purchase");
            runOnMainSync(()->{view.g=fixture;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(866,112);if(!view.recipesOpen)throw new AssertionError("Recipe book");screenshot("08-recipes");
            tap(220,183);if(view.recipesOpen||view.selectedUid<0)throw new AssertionError("Recipe selection");
            int craftGold=fixture.gold;tap(820,587);g=checkpoint(Run.Phase.SHOP,2);
            if(g.craftCount!=1||g.pack.size()!=1||g.pack.get(0).kind!=18||g.gold!=craftGold-1)throw new AssertionError("Craft not applied");
            screenshot("09-crafted");tap(1000,112);g=checkpoint(Run.Phase.SHOP,2);if(g.rows!=6)throw new AssertionError("Expand");
            drag(682,175,682,408);g=checkpoint(Run.Phase.SHOP,2);if(g.pack.get(0).y!=4)throw new AssertionError("Move to extended rows");
            screenshot("10-expanded");
            runOnMainSync(()->activity.finish());waitForIdleSync();startGame();tap(275,375);g=checkpoint(Run.Phase.SHOP,2);if(g.rows!=6||g.craftCount!=1||g.pack.get(0).y!=4)throw new AssertionError("Persistence");
            // The real tutorial UI must not alter a saved campaign.
            byte[] campaign=RunSave.encode(g);
            tap(1020,39);tap(170,503);
            if(view.tutorial==null||view.tutorial.step!=Tutorial.Step.RECRUIT)throw new AssertionError("Training start");
            screenshot("11-training");
            tap(200,386);if(view.tutorial.step!=Tutorial.Step.BUY_RUNE)throw new AssertionError("Training recruit");
            tap(200,512);if(view.tutorial.step!=Tutorial.Step.MOVE_RUNE)throw new AssertionError("Training rune");
            drag(863,391,723,251);if(view.tutorial.step!=Tutorial.Step.CRAFT)throw new AssertionError("Training drag");
            tap(653,181);tap(820,587);if(view.tutorial.step!=Tutorial.Step.MERGE)throw new AssertionError("Training craft");
            tap(200,386);tap(460,386);if(view.tutorial.step!=Tutorial.Step.FREEZE)throw new AssertionError("Training merge");
            tap(330,386);if(view.tutorial.step!=Tutorial.Step.FIGHT)throw new AssertionError("Training freeze");
            tapNow(410,596);screenshot("12-training-battle");if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);
            waitForIdleSync();if(view.tutorial.step!=Tutorial.Step.FINISH)throw new AssertionError("Training finish");
            tap(550,435);if(!view.menu||view.tutorial!=null||!java.util.Arrays.equals(campaign,RunSave.encode(activity.load())))throw new AssertionError("Training save isolation");
            tap(820,545);if(!view.codexOpen)throw new AssertionError("Bestiary open");screenshot("13-bestiary");
            tap(965,565);if(view.codexPage!=5)throw new AssertionError("Bestiary faction");screenshot("14-forge");
            tap(990,62);if(view.codexOpen)throw new AssertionError("Bestiary close");
            // Real class/formation/extra-slot controls and the expanded backpack.
            Run fixture4=new Run(900);fixture4.chooseClass(Catalog.PlayerClass.MAGE);fixture4.pick(0);
            fixture4.round=6;fixture4.gold=20;fixture4.offers[0]=new Run.Offer(true,1);fixture4.buy(0);
            fixture4.offers[0]=new Run.Offer(true,3);fixture4.buy(0);fixture4.offers[2]=new Run.Offer(false,4);fixture4.buy(2);
            fixture4.gold=20;fixture4.offers[0]=new Run.Offer(true,7);
            runOnMainSync(()->{view.g=fixture4;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(790,40);if(!view.formationOpen)throw new AssertionError("Formation menu");screenshot("18-formation");
            tap(831,388);if(checkpoint(Run.Phase.SHOP,6).formation!=Catalog.Formation.FLANK)throw new AssertionError("Formation selected");
            tap(905,40);g=checkpoint(Run.Phase.SHOP,6);if(g.cols!=8||g.activeSlots()!=4)throw new AssertionError("Fourth slot");
            tap(200,386);g=checkpoint(Run.Phase.SHOP,6);if(g.units()!=4)throw new AssertionError("Fourth recruit");
            drag(644,277,959,277);g=checkpoint(Run.Phase.SHOP,6);Run.Placed special=g.itemAt(6,2);
            if(special==null||special.kind!=4||!g.specialBonus(special))throw new AssertionError("Class tile placement");
            screenshot("19-fourth-slot");
            tapNow(410,596);g=checkpoint(Run.Phase.BATTLE,6);if(g.battle.kinds()[0][3]<0)throw new AssertionError("Fourth combat");
            screenshot("20-four-fighters");if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);
            waitForIdleSync();checkpoint(Run.Phase.RESULT,6);tap(550,376);if(!view.reportOpen)throw new AssertionError("Four fighter report");screenshot("21-four-report");
            // Real terminal battle writes profile once, then survives restart.
            if(activity.profile().completed()!=0)throw new AssertionError("Tutorial or partial runs credited");
            Run finishing=new Run(9001);finishing.configure(GameMode.STANDARD,Difficulty.NORMAL,0,9001,false);
            finishing.pick(0);finishing.round=16;finishing.wins=9;finishing.hearts=1;
            runOnMainSync(()->{view.g=finishing;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tapNow(410,596);checkpoint(Run.Phase.BATTLE,16);if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);
            waitForIdleSync();g=activity.load();if(!g.terminal()||!g.profileRecorded||activity.profile().completed()!=1)throw new AssertionError("Profile result recorded");
            screenshot("23-terminal-score");
            runOnMainSync(()->activity.finish());waitForIdleSync();startGame();
            if(activity.profile().completed()!=1)throw new AssertionError("Profile persistence");
            tap(820,470);if(!view.profileOpen)throw new AssertionError("Profile UI");screenshot("24-achievements");
            tap(790,61);if(view.profileTab!=1||activity.profile().leaderboard(GameMode.STANDARD,Difficulty.NORMAL).size()!=1)throw new AssertionError("Offline rankings");screenshot("25-rankings");
            tap(990,61);tap(275,375);if(!view.g.terminal()||activity.profile().completed()!=1)throw new AssertionError("Duplicate terminal reward");
            // Direct drag-to-buy, storage, rotation, and saved assortment preferences.
            Run trade=new Run(8001);trade.pick(0);trade.gold=30;trade.offers[0]=new Run.Offer(true,7);
            trade.offers[2]=new Run.Offer(false,4);trade.offers[3]=new Run.Offer(false,32);
            runOnMainSync(()->{view.g=trade;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            drag(77,325,450,180);g=checkpoint(Run.Phase.SHOP,1);if(g.team[2]==null||g.team[2].kind!=7)throw new AssertionError("Drag buy creature");
            drag(77,450,723,251);g=checkpoint(Run.Phase.SHOP,1);if(g.itemAt(1,1)==null||g.itemAt(1,1).kind!=4)throw new AssertionError("Drag buy item");
            screenshot("26-direct-trade");tap(326,450);tap(700,585);
            drag(326,450,430,271);g=checkpoint(Run.Phase.SHOP,1);if(g.stored(0)==null||g.stored(0).kind()!=32||g.stored(0).rot()!=1)throw new AssertionError("Drag buy to stash with rotation");
            int storedUid=g.stored(0).uid();tap(430,271);if(!view.stashOpen)throw new AssertionError("Stash panel");screenshot("27-stash");
            drag(77,325,793,180);g=checkpoint(Run.Phase.SHOP,1);if(g.byId(storedUid)==null||g.byId(storedUid).x!=2||g.byId(storedUid).rot!=1||g.stashCount()!=0)throw new AssertionError("Drag stash to backpack");
            drag(793,180,77,450);g=checkpoint(Run.Phase.SHOP,1);if(g.stored(2)==null||g.stored(2).uid()!=storedUid||g.byId(storedUid)!=null)throw new AssertionError("Drag to precise stash slot");
            tap(77,450);tap(700,585);g=checkpoint(Run.Phase.SHOP,1);if(g.stored(2).rot()!=2)throw new AssertionError("Rotate stashed");
            tap(793,180);g=checkpoint(Run.Phase.SHOP,1);if(g.byId(storedUid)==null||g.byId(storedUid).rot!=2)throw new AssertionError("Tap deploy stored");
            // Move the dagger away from the rune so the selected item has no crafting recipe.
            drag(793,180,933,180);tap(820,587);g=checkpoint(Run.Phase.SHOP,1);
            if(g.stored(0)==null||g.stored(0).uid()!=storedUid)throw new AssertionError("Stash button");
            int beforeSale=g.gold;tap(210,386);g=checkpoint(Run.Phase.SHOP,1);if(g.stashCount()!=0||g.gold<=beforeSale)throw new AssertionError("Stash sell");
            tap(430,271);tap(210,271);g=checkpoint(Run.Phase.SHOP,1);if(g.shopFocus!=Run.ShopFocus.CREATURES)throw new AssertionError("Shop focus");
            tap(140,596);g=checkpoint(Run.Phase.SHOP,1);int creatureOffers=0;for(Run.Offer o:g.offers)if(o.creature)creatureOffers++;
            if(creatureOffers!=3)throw new AssertionError("Focused reroll");screenshot("28-focused-shop");
            runOnMainSync(()->activity.finish());waitForIdleSync();startGame();tap(275,375);g=checkpoint(Run.Phase.SHOP,1);
            if(g.shopFocus!=Run.ShopFocus.CREATURES)throw new AssertionError("Persisted shop focus");
            // Contextual recipe guidance and a dedicated isolated forge lesson.
            Run forge=new Run(54321);forge.pick(0);forge.gold=20;forge.offers[2]=new Run.Offer(false,4);forge.buyItemAt(2,3,3,0);
            runOnMainSync(()->{view.g=forge;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(866,112);if(!view.recipesOpen)throw new AssertionError("Craft guide book");screenshot("29-craft-hints");
            tap(185,165);if(view.recipeDetail==null)throw new AssertionError("Recipe effect info");screenshot("30-recipe-info");
            tap(860,140);tap(220,183);if(view.recipesOpen||view.selectedUid<0||view.recipeHint==null||forge.suggestRecipe(view.selectedUid).state()!=Run.CraftState.SEPARATED)throw new AssertionError("Separated ingredient hint");
            screenshot("31-craft-pair");drag(863,391,723,251);g=checkpoint(Run.Phase.SHOP,1);
            if(g.readyRecipeCount()!=1)throw new AssertionError("Ready count");
            tap(965,514);if(view.itemDetailKind<0)throw new AssertionError("Item stats info");screenshot("32-item-info");tap(860,140);
            byte[] craftCampaign=RunSave.encode(activity.load());tap(866,112);tap(510,102);
            if(view.tutorial==null||!view.tutorial.forgeOnly||view.tutorial.step!=Tutorial.Step.MOVE_RUNE)throw new AssertionError("Forge tutorial");screenshot("33-forge-training");
            drag(863,391,723,251);if(view.tutorial.step!=Tutorial.Step.CRAFT)throw new AssertionError("Forge lesson pair");
            tap(653,181);tap(820,587);if(view.tutorial.step!=Tutorial.Step.FINISH)throw new AssertionError("Forge lesson crafted");screenshot("34-forge-finished");
            tap(550,502);if(view.tutorial!=null||!view.recipesOpen||!java.util.Arrays.equals(craftCampaign,RunSave.encode(activity.load())))throw new AssertionError("Forge lesson isolated");
            tap(220,183);tap(820,587);g=checkpoint(Run.Phase.SHOP,1);
            if(g.craftCount!=1||g.pack.size()!=1||g.pack.get(0).kind!=18)throw new AssertionError("Real craft after lesson");
            // Real upgrade: auto duplicate, deliberate separate purchase, merge by drag, max rank.
            Run upgraded=new Run(9003);upgraded.pick(0);upgraded.gold=30;
            upgraded.offers[2]=new Run.Offer(false,0);upgraded.offers[3]=new Run.Offer(false,0);
            runOnMainSync(()->{view.g=upgraded;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(200,512);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.size()!=1||g.pack.get(0).rank()!=2)throw new AssertionError("Auto upgrade");
            drag(326,450,793,180);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.size()!=2)throw new AssertionError("Direct copy");
            drag(793,180,653,180);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.size()!=1||g.pack.get(0).copies!=3)throw new AssertionError("Drag fuse");
            runOnMainSync(()->{view.g.offers[2]=new Run.Offer(false,0);view.changed();});waitForIdleSync();
            tap(200,512);g=checkpoint(Run.Phase.SHOP,1);if(g.pack.get(0).rank()!=3||g.pack.get(0).copies!=4)throw new AssertionError("Rank III");
            screenshot("35-upgraded-item");tap(965,514);if(view.detailCopies!=4)throw new AssertionError("Upgraded stats detail");screenshot("36-upgraded-info");
            // Special rival, actual daily economy and new creature page.
            Run daily=new Run(9004);daily.configure(GameMode.DAILY,Difficulty.NORMAL,21001,9004,false);daily.pick(0);
            daily.round=4;daily.gold=20;daily.offers[0]=new Run.Offer(true,30);
            runOnMainSync(()->{view.g=daily;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(430,97);if(!view.rivalOpen)throw new AssertionError("Rival preview");screenshot("37-special-rival");tap(550,508);if(view.rivalOpen)throw new AssertionError("Rival close");
            int beforeDaily=daily.gold;tap(200,386);g=checkpoint(Run.Phase.SHOP,4);
            if(g.team[1]==null||g.team[1].kind!=30||g.gold!=beforeDaily-5||g.modifier!=ChallengeModifier.INFLATION)throw new AssertionError("New creature and daily price");
            beforeDaily=g.gold;tap(140,596);g=checkpoint(Run.Phase.SHOP,4);if(g.gold!=beforeDaily-2)throw new AssertionError("Daily reroll");screenshot("38-daily-modifier");
            tap(1020,39);tap(820,545);if(!view.codexOpen)throw new AssertionError("New codex");tap(915,120);if(view.codexSheet!=1)throw new AssertionError("New creature page");screenshot("39-new-creatures");tap(990,62);
            // Caravan contracts: escrow, unmet objective, cancel, actual recruit, paid scouting, locked enemy after refresh.
            long contractSeed=1;for(;contractSeed<200;contractSeed++){Run probe=new Run(contractSeed);probe.round=3;if(probe.contracts().contains(Contract.ALLIANCE))break;}
            Run caravan=new Run(contractSeed);caravan.pick(0);caravan.round=3;caravan.gold=20;caravan.offers[0]=new Run.Offer(true,8);
            runOnMainSync(()->{view.g=caravan;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(475,97);if(!view.contractOpen)throw new AssertionError("Contract panel");
            tap(865,255);g=checkpoint(Run.Phase.SHOP,3);if(g.contract!=Contract.ALLIANCE||g.gold!=19)throw new AssertionError("Contract stake");
            screenshot("40-contract-unmet");tap(879,542);tap(460,596);if(!view.contractOpen)throw new AssertionError("Unmet contract battle guard");
            tap(263,542);g=checkpoint(Run.Phase.SHOP,3);if(g.contract!=null||g.gold!=20)throw new AssertionError("Contract refund");
            tap(879,542);tap(200,386);g=checkpoint(Run.Phase.SHOP,3);if(g.team[1]==null||!Contract.ALLIANCE.ready(g))throw new AssertionError("Recruit for objective");
            tap(475,97);tap(865,255);g=checkpoint(Run.Phase.SHOP,3);if(g.contract!=Contract.ALLIANCE||!g.contract.ready(g))throw new AssertionError("Ready objective");
            screenshot("41-contract-ready");tap(879,542);
            int beforeScout=g.gold;tap(326,596);if(!view.scoutOpen||view.scouted!=null)throw new AssertionError("Scout confirmation");tap(550,455);
            g=checkpoint(Run.Phase.SHOP,3);if(g.gold!=beforeScout-1||g.scoutSeed==0||view.scouted==null)throw new AssertionError("Scout payment");
            long scoutSeed=g.scoutSeed;int enemyKind=view.scouted.team[0].kind;screenshot("42-scout-report");tap(920,115);tap(140,596);
            g=checkpoint(Run.Phase.SHOP,3);if(g.scoutSeed!=scoutSeed)throw new AssertionError("Scout seed changed");
            int afterReroll=g.gold;tap(326,596);g=checkpoint(Run.Phase.SHOP,3);if(view.scouted==null||view.scouted.team[0].kind!=enemyKind||g.gold!=afterReroll)throw new AssertionError("Scout reopening");
            tap(920,115);tapNow(460,596);g=checkpoint(Run.Phase.BATTLE,3);
            if(g.battleSeed!=scoutSeed||g.battle.kinds()[1][0]!=enemyKind)throw new AssertionError("Scout actual fight");
            if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);waitForIdleSync();
            if(view.g.phase==Run.Phase.RESULT){screenshot("43-contract-result");tap(550,435);g=checkpoint(Run.Phase.SHOP,4);if(g.contract!=null||g.scoutSeed!=0)throw new AssertionError("Round reset");}
            // Active equipment: inspect cooldown, show an actual emitted item activation, open item totals.
            Run active=new Run(9005);active.pick(0);active.round=6;active.gold=20;active.team[1]=new Run.Unit(8);active.team[2]=new Run.Unit(21);
            active.pack.add(new Run.Placed(active.nextUid++,5,0,2,0));active.pack.add(new Run.Placed(active.nextUid++,4,1,1,0));
            runOnMainSync(()->{view.g=active;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(653,180);tap(965,514);if(view.itemDetailKind!=0)throw new AssertionError("Active item description");screenshot("44-active-item-info");tap(850,140);
            tapNow(460,596);g=checkpoint(Run.Phase.BATTLE,6);if(g.battleRules!=Run.CURRENT_RULES)throw new AssertionError("Active rules");
            int itemFrame=-1;for(int j=0;j<g.battle.frames().size();j++)if(g.battle.frames().get(j).event()==BattleEngine.Event.ITEM){itemFrame=j;break;}
            if(itemFrame<0)throw new AssertionError("No item activation");int index=itemFrame;
            runOnMainSync(()->{view.battleCursor=index;view.frameStart=SystemClock.uptimeMillis();view.speed=1;view.invalidate();});screenshot("45-active-item-combat");
            if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);waitForIdleSync();
            g=checkpoint(Run.Phase.RESULT,6);if(BattleReport.of(g.battle).gear.isEmpty())throw new AssertionError("Active report empty");
            tap(550,376);tap(710,61);if(view.reportPage!=-1)throw new AssertionError("Gear report tab");screenshot("46-active-item-report");tap(990,62);
            // Earned talent point, select one of three, persistent stat improvement, no duplicate spending and scout talent report.
            long talentSeed=1;for(;talentSeed<200;talentSeed++){Run probe=new Run(talentSeed);probe.round=2;if(probe.talentChoices().contains(Talent.VITALITY))break;}
            Run talented=new Run(talentSeed);talented.pick(0);talented.round=2;talented.gold=20;int hp=talented.stats(0).hp();int talentIndex=talented.talentChoices().indexOf(Talent.VITALITY);
            runOnMainSync(()->{view.g=talented;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(238,98);if(!view.talentOpen||talented.talentPoints()!=1)throw new AssertionError("Talent panel");screenshot("47-talent-choice");
            tap(900,270+109*talentIndex);g=checkpoint(Run.Phase.SHOP,2);
            if(!g.hasTalent(Talent.VITALITY)||g.talentPoints()!=0||g.stats(0).hp()!=hp+2)throw new AssertionError("Talent applied");
            screenshot("48-talent-chosen");tap(920,101);tap(1020,39);tap(275,376);g=checkpoint(Run.Phase.SHOP,2);
            if(!g.hasTalent(Talent.VITALITY)||g.stats(0).hp()!=hp+2||g.talentPoints()!=0)throw new AssertionError("Talent resume");
            tap(326,596);tap(550,455);g=checkpoint(Run.Phase.SHOP,2);if(view.scouted==null||view.scouted.talents().isEmpty())throw new AssertionError("Scout talents");
            screenshot("49-scout-talents");tap(920,115);tapNow(460,596);g=checkpoint(Run.Phase.BATTLE,2);
            if(g.battle.maxHp()[0][0]!=hp+2||g.battleRules!=Run.CURRENT_RULES)throw new AssertionError("Talent battle");
            if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);waitForIdleSync();
            // Win a real special-rival battle, claim its one-time legendary reward and verify persistence.
            Run champion=new Run(6);champion.pick(0);champion.round=4;champion.gold=4;champion.team[0]=new Run.Unit(22);champion.team[1]=new Run.Unit(25);champion.team[2]=new Run.Unit(29);
            for(Run.Unit u:champion.team)if(u!=null)u.copies=5;champion.peakRank=3;champion.pack.clear();
            for(int slot=0;slot<3;slot++){int x=slot*2;champion.pack.add(new Run.Placed(champion.nextUid++,6,x,0,0,4));champion.pack.add(new Run.Placed(champion.nextUid++,2,x+1,0,0,4));champion.pack.add(new Run.Placed(champion.nextUid++,4,x+1,1,0,4));}
            runOnMainSync(()->{view.g=champion;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(430,97);if(!view.rivalOpen||champion.rival()!=Rival.MOSS_CIRCLE)throw new AssertionError("Legendary rival preview");screenshot("50-legendary-preview");tap(550,508);
            tapNow(460,596);g=checkpoint(Run.Phase.BATTLE,4);if(g.battle.outcome()!=1)throw new AssertionError("Legendary fixture must win");
            if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);waitForIdleSync();g=checkpoint(Run.Phase.RESULT,4);
            if(g.currentLoot()!=Legendary.FOREST_HEART||g.hasPackKind(48))throw new AssertionError("Rival reward pending");screenshot("51-legendary-win");
            tap(550,435);g=checkpoint(Run.Phase.SHOP,5);if(g.pendingLoot().size()!=1)throw new AssertionError("Legendary persists to shop");
            tap(676,39);if(!view.lootOpen)throw new AssertionError("Loot modal");screenshot("52-legendary-choice");
            tap(755,535);g=checkpoint(Run.Phase.SHOP,5);if(!g.pendingLoot().isEmpty()||!g.hasPackKind(48)||!g.earnedLoot(Legendary.FOREST_HEART))throw new AssertionError("Relic received");
            screenshot("53-legendary-in-pack");tap(965,514);if(view.itemDetailKind!=48)throw new AssertionError("Relic item details");screenshot("54-legendary-info");tap(850,140);
            tap(1020,39);tap(275,376);g=checkpoint(Run.Phase.SHOP,5);if(!g.hasPackKind(48)||!g.pendingLoot().isEmpty())throw new AssertionError("Relic resume");
            // Guided equipment practice uses actual touch input and restores previous campaign byte-for-byte.
            byte[] equipmentCampaign=RunSave.encode(activity.load());tap(820,587);
            if(view.tutorial==null||!view.tutorial.equipmentOnly||view.tutorial.step!=Tutorial.Step.GEAR_MOVE)throw new AssertionError("Equipment tutorial starts");
            screenshot("55-equipment-ownership");drag(653,180,793,180);
            if(view.tutorial.step!=Tutorial.Step.GEAR_ROTATE||view.tutorial.blade().owner()!=1)throw new AssertionError("Equipment owner move");
            tap(655,585);if(view.tutorial.step!=Tutorial.Step.GEAR_LINK)throw new AssertionError("Equipment rotation");screenshot("56-equipment-rotation");
            drag(933,180,793,251);if(view.tutorial.step!=Tutorial.Step.GEAR_INFO||view.g.synergy(view.tutorial.rune())==0)throw new AssertionError("Equipment adjacency");
            screenshot("57-equipment-synergy");tap(965,514);if(view.itemDetailKind!=4||view.tutorial.step!=Tutorial.Step.GEAR_FIGHT)throw new AssertionError("Equipment Info lesson");
            screenshot("58-equipment-info");tap(850,140);tapNow(410,596);
            if(view.g.phase!=Run.Phase.BATTLE)throw new AssertionError("Equipment battle");if(view.g.phase==Run.Phase.BATTLE)tapNow(940,574);waitForIdleSync();
            if(view.tutorial.step!=Tutorial.Step.GEAR_REPORT)throw new AssertionError("Equipment report step");
            tap(550,435);if(!view.reportOpen||view.reportPage!=-1||view.tutorial.step!=Tutorial.Step.GEAR_FINISH)throw new AssertionError("Equipment report training");
            screenshot("59-equipment-tutorial-report");tap(990,62);tap(550,435);
            if(view.tutorial!=null||view.g.phase!=Run.Phase.SHOP||!java.util.Arrays.equals(equipmentCampaign,RunSave.encode(activity.load())))throw new AssertionError("Equipment tutorial preserves save");
            // Update parser, actual self APK verification, and grant-only installer provider.
            String digest="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
            org.json.JSONArray releaseList=new org.json.JSONArray();
            for(int version:new int[]{14,13,16,15,99}){
                String tag="v0.13."+version+"-alpha-build"+version;org.json.JSONObject asset=new org.json.JSONObject()
                    .put("name",ApkUpdate.APK).put("browser_download_url",version==16?"https://example.com/PackboundArena.apk":ApkUpdate.REPO+"/releases/download/"+tag+"/"+ApkUpdate.APK)
                    .put("state","uploaded").put("size",100).put("digest",version==15?"sha256:bad":"sha256:"+digest);
                releaseList.put(new org.json.JSONObject().put("tag_name",tag).put("draft",version==99).put("assets",new org.json.JSONArray().put(asset)));
            }
            ApkUpdate.Release latest=ApkUpdate.findLatest(releaseList.toString(),13);
            if(latest==null||latest.code()!=14||!ApkUpdate.official(latest)||!digest.equals(latest.sha()))throw new AssertionError("Release parser");
            if(!ApkUpdate.allowed(new java.net.URL("https://release-assets.githubusercontent.com/object"))||ApkUpdate.allowed(new java.net.URL("https://evil.example/"))||ApkUpdate.allowed(new java.net.URL("http://github.com/")))throw new AssertionError("Redirect allowlist");
            ApkUpdate.clear(activity);if(!ApkUpdate.folder(activity).mkdirs()&&!ApkUpdate.folder(activity).isDirectory())throw new AssertionError("Update folder");
            byte[] ownApk=java.nio.file.Files.readAllBytes(new File(activity.getApplicationInfo().sourceDir).toPath());String ownSha=UpdateTransfer.digest(ownApk);
            try(FileOutputStream file=new FileOutputStream(ApkUpdate.finalFile(activity))){UpdateTransfer.copyVerified(new ByteArrayInputStream(ownApk),file,ownApk.length,ownSha,n->{},()->false);}
            long installed=ApkUpdate.installed(activity);ApkUpdate.verifyArchive(activity,ApkUpdate.finalFile(activity),installed);
            boolean invalid=false;try{ApkUpdate.verifyArchive(activity,ApkUpdate.finalFile(activity),installed+1);}catch(IOException exception){invalid=true;}
            if(!invalid)throw new AssertionError("APK wrong version accepted");
            if(!ApkUpdate.prefs(activity).edit().putLong("size",ownApk.length).commit())throw new AssertionError("Update metadata");
            android.net.Uri updateUri=ApkUpdate.uri(activity);try(InputStream in=activity.getContentResolver().openInputStream(updateUri)){
                if(in==null)throw new AssertionError("APK provider");java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)md.update(b,0,n);
                if(!UpdateTransfer.hex(md.digest()).equals(ownSha))throw new AssertionError("Provider SHA mismatch");
            }
            android.content.Intent installer=ApkUpdate.installer(activity);
            if(!ApkUpdate.MIME.equals(installer.getType())||!updateUri.equals(installer.getData())||(installer.getFlags()&android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new AssertionError("Installer intent");
            try{activity.getContentResolver().openFileDescriptor(android.net.Uri.parse("content://"+activity.getPackageName()+".apkupdate/run.pba"),"r");throw new AssertionError("Provider exposed private save");}catch(FileNotFoundException expected){}
            ApkUpdate.clear(activity);
            System.out.println("PACKBOUND_UPDATE_PASS");
            // Equipment advisor recommends and applies legal moves/buys; inspect the actual set.
            Run affinity=new Run(991);affinity.pick(0);affinity.gold=20;affinity.team[1]=new Run.Unit(1);
            affinity.pack.add(new Run.Placed(affinity.nextUid++,2,2,2,0));affinity.pack.add(new Run.Placed(affinity.nextUid++,5,0,2,0));affinity.offers[2]=new Run.Offer(false,1);
            int bladeUid=affinity.pack.get(0).uid;
            runOnMainSync(()->{view.g=affinity;view.menu=false;view.resetSelection();view.changed();});waitForIdleSync();
            tap(653,180);tap(965,514);tap(680,488);
            if(!view.adviceOpen||view.advice.isEmpty()||view.advice.get(0).slot()!=1||!view.advice.get(0).paired())throw new AssertionError("Affinity advice");
            screenshot("60-affinity-advice");tap(890,248);g=checkpoint(Run.Phase.SHOP,1);
            if(g.byId(bladeUid).owner()!=1||!g.affinity(1).paired())throw new AssertionError("Advisor move applied");screenshot("61-affinity-set");
            tap(280,180);tap(700,588);if(!view.affinityOpen)throw new AssertionError("Affinity detail");screenshot("62-affinity-detail");tap(875,126);
            tap(77,450);tap(1033,514);tap(680,488);
            if(!view.adviceOpen||view.advice.get(0).slot()!=0||!view.advice.get(0).paired())throw new AssertionError("Advisor purchase match");
            screenshot("63-advisor-shop");int beforeAdvice=affinity.gold;tap(890,248);g=checkpoint(Run.Phase.SHOP,1);
            if(g.offers[2]!=null||g.gold!=beforeAdvice-3||!g.affinity(0).paired())throw new AssertionError("Advisor purchase applied");
            screenshot("64-advisor-purchase");tap(1020,39);tap(275,376);g=checkpoint(Run.Phase.SHOP,1);
            if(!g.affinity(0).paired()||!g.affinity(1).paired())throw new AssertionError("Set persisted");
            report.putString("stream","\nPACKBOUND_SMOKE_PASS\n");finish(Activity.RESULT_OK,report);
        }catch(Throwable failure){report.putString("stream","\nPACKBOUND_SMOKE_FAIL: "+android.util.Log.getStackTraceString(failure)+"\n");finish(Activity.RESULT_CANCELED,report);}
    }
}







