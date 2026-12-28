package pl.packbound.arena;

import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.util.*;
import static pl.packbound.arena.Catalog.*;

final class ArenaView extends View {
    private static final int CREAM=0xfffff2ce,TEAL=0xff1d5749,DARK=0xff163930,GOLD=0xffffc65e,MUTED=0xffc7d9c9,RED=0xffd76c58,GREEN=0xff8dde93;
    static final float BX=618,BY=146,CELL=70;
    final MainActivity host;final ArenaArt art;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final ArrayList<Hit> hits=new ArrayList<>();
    Run g,previousGame;Tutorial tutorial;boolean menu=true,previousMenu,previousRecipes,previousStash;int previousRecipePage;Recipe recipeHint,recipeDetail;int itemDetailKind=-1,detailOwner=-1,detailCopies=1;final HashSet<Integer> readyUids=new HashSet<>();int selectedUid=-1,selectedUnit=-1,focus=-1,dragUid=-1,grabX,grabY,battleCursor,speed=1,craftIndex;
    boolean dragged,recipesOpen,codexOpen,reportOpen,guideOpen,formationOpen,setupOpen,profileOpen,alternatePage,stashOpen,rivalOpen,contractOpen,scoutOpen,talentOpen,lootOpen,adviceOpen,affinityOpen;Run scouted;int lootIndex;List<Run.GearAdvice> advice=List.of();
    int selectedOffer=-1,selectedStored=-1,offerRot,dragOffer=-1,dragStored=-1,dragRot;
    static final RectF STASH_TARGET=new RectF(323,257,544,286);
    GameMode selectedMode=GameMode.STANDARD,rankMode=GameMode.STANDARD;Difficulty selectedDifficulty=Difficulty.NORMAL,rankDifficulty=Difficulty.NORMAL;int profileTab;int codexPage,codexSheet,reportPage,recipePage,gearPage;float downX,downY,dragX,dragY,scale=1,ox,oy;long frameStart;Canvas c;
    record Hit(RectF rect,Runnable action){}
    ArenaView(MainActivity host){super(host);this.host=host;art=new ArenaArt(host);setFocusable(true);setFocusableInTouchMode(true);setContentDescription("Packbound Arena");}
    void suspend(){if(g!=null&&tutorial==null)host.store(g);}
    void back(){if(adviceOpen){adviceOpen=false;advice=List.of();invalidate();return;}if(affinityOpen){affinityOpen=false;invalidate();return;}if(lootOpen){lootOpen=false;invalidate();return;}if(talentOpen){talentOpen=false;invalidate();return;}if(scoutOpen){scoutOpen=false;scouted=null;invalidate();return;}if(contractOpen){contractOpen=false;invalidate();return;}if(rivalOpen){rivalOpen=false;invalidate();return;}if(itemDetailKind>=0){itemDetailKind=-1;invalidate();return;}if(recipeDetail!=null){recipeDetail=null;invalidate();return;}if(recipesOpen){recipesOpen=false;invalidate();return;}if(setupOpen){setupOpen=false;invalidate();return;}if(profileOpen){profileOpen=false;invalidate();return;}if(formationOpen){formationOpen=false;invalidate();return;}if(guideOpen){guideOpen=false;invalidate();return;}if(reportOpen){reportOpen=false;invalidate();return;}if(codexOpen){codexOpen=false;invalidate();return;}if(tutorial!=null){exitTutorial();return;}if(stashOpen){stashOpen=false;selectedStored=-1;invalidate();return;}if(recipesOpen){recipesOpen=false;invalidate();return;}if(menu){host.finish();return;}menu=true;suspend();invalidate();}
    void changed(){focus=-1;if(tutorial!=null){tutorial.sync();invalidate();return;}if(g!=null)host.completeRun(g);if(g!=null&&!host.store(g))host.notice("Nie udało się zapisać gry.");invalidate();}
    void startTutorial(){startTraining(false);}
    void startEquipmentTutorial(){startTraining(false,true);}
    void startForgeTutorial(){startTraining(true);}
    void startTraining(boolean forgeOnly){startTraining(forgeOnly,false);}
    void startTraining(boolean forgeOnly,boolean equipmentOnly){previousGame=g;previousMenu=menu;previousRecipes=recipesOpen;previousStash=stashOpen;previousRecipePage=recipePage;
        tutorial=new Tutorial(forgeOnly,equipmentOnly);g=tutorial.run;menu=false;resetSelection();resetAnimation();invalidate();}
    void exitTutorial(){if(tutorial!=null){tutorial=null;g=previousGame;previousGame=null;menu=previousMenu;resetSelection();
        if(g!=null&&g.phase==Run.Phase.SHOP){recipesOpen=previousRecipes;stashOpen=previousStash;recipePage=previousRecipePage;}invalidate();}}
    void tutorialHeader(){
        round(12,9,1076,61,14,0xff194739);text(tutorial.equipmentOnly?"PLECAK "+tutorial.equipmentStep()+"/6":tutorial.forgeOnly?"KUŹNIA "+(tutorial.step==Tutorial.Step.MOVE_RUNE?"1":"2")+"/2":"TRENING "+(tutorial.step.ordinal()+1)+"/8",27,32,19,GOLD,true);
        coin(44,52);text(""+g.gold,62,58,18,GOLD,true);
        wrap(tutorial.instruction(),170,32,750,18,CREAM,2);
        button("Zakończ",961,18,107,43,true,false,this::exitTutorial);
    }
    void action(boolean ok){if(ok)changed();else host.notice("Ta akcja jest teraz niedostępna.");}
    void rectangle(float x,float y,float w,float h,int color){p.setColor(color);c.drawRect(x,y,x+w,y+h,p);}
    void round(float x,float y,float w,float h,float r,int color){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
    void outline(float x,float y,float w,float h,float r,int color,float stroke){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);c.drawRoundRect(x,y,x+w,y+h,r,r,p);p.setStyle(Paint.Style.FILL);}
    void panel(float x,float y,float w,float h,int color,int line){round(x+3,y+5,w,h,12,0x990c271e);round(x,y,w,h,12,color);outline(x,y,w,h,12,line,2);}
    void text(String v,float x,float y,float size,int color,boolean bold){p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);p.setColor(color);c.drawText(v,x,y,p);}
    void centered(String v,float x,float y,float size,int color,boolean bold){p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);while(p.measureText(v)>x*2&&size>10)p.setTextSize(--size);text(v,x-p.measureText(v)/2,y,size,color,bold);}
    void wrap(String s,float x,float y,float max,float size,int color,int lines){p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextSize(size);String line="";int n=0;for(String word:s.split(" ")){String next=line.isEmpty()?word:line+" "+word;if(p.measureText(next)>max&&!line.isEmpty()){text(line,x,y,size,color,false);y+=size*1.25f;line=word;if(++n>=lines)return;}else line=next;}if(n<lines&&!line.isEmpty())text(line,x,y,size,color,false);}
    void hit(float x,float y,float w,float h,Runnable r){hits.add(new Hit(new RectF(x,y,x+w,y+h),r));}
    void button(String label,float x,float y,float w,float h,boolean enabled,boolean primary,Runnable r){
        int col=enabled?(primary?0xffd89a39:0xff2e715e):0xff6d8077;panel(x,y,w,h,col,primary?0xfff2d578:0xff9fbaa3);
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));float size=18;p.setTextSize(size);while(p.measureText(label)>w-10&&size>10)p.setTextSize(--size);text(label,x+(w-p.measureText(label))/2,y+h*.54f+size*.22f,size,CREAM,true);if(enabled)hit(x,y,w,h,r);
    }
    void bar(float x,float y,float w,float h,int value,int max,int col){round(x,y,w,h,3,0xff142e29);float ratio=Math.max(0,Math.min(1,value/(float)Math.max(1,max)));if(ratio>0)round(x+1,y+1,(w-2)*ratio,h-2,2,col);}
    void coin(float x,float y){p.setColor(GOLD);c.drawCircle(x,y,13,p);p.setColor(0xffa46e28);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(x,y,9,p);p.setStyle(Paint.Style.FILL);text("G",x-5,y+5,14,0xff704a20,true);}
    void heart(float x,float y,boolean alive){p.setColor(alive?0xffee8b7b:0xff667c71);Path path=new Path();path.moveTo(x,y+11);path.cubicTo(x-25,y-3,x-11,y-20,x,y-8);path.cubicTo(x+11,y-20,x+25,y-3,x,y+11);path.close();c.drawPath(path,p);}
    void header(){
        if(tutorial!=null){tutorialHeader();return;}
        round(12,9,1076,61,14,0xf21a473a);text("PACKBOUND • "+g.mode.title,30,34,16,CREAM,true);
        text("Runda "+g.round+"/"+(g.mode==GameMode.ENDLESS?"∞":Run.MAX_ROUNDS)+" • "+g.difficulty.title,30,55,13,MUTED,false);
        coin(240,39);text(""+g.gold,258,45,22,GOLD,true);
        for(int i=0;i<5;i++)heart(337+i*31,39,i<g.hearts);
        boolean hasLoot=g.phase==Run.Phase.SHOP&&!g.pendingLoot().isEmpty();
        text((hasLoot?"W: ":"Wygrane ")+g.wins+(g.mode==GameMode.ENDLESS?"":"/"+Run.WIN_TARGET),520,45,hasLoot?18:22,CREAM,true);
        if(hasLoot)button("Łup "+g.pendingLoot().size(),623,18,106,43,true,true,()->{lootIndex=0;lootOpen=true;focus=-1;invalidate();});
        if(g.phase==Run.Phase.SHOP){
            button(g.formation.title,735,18,110,43,true,false,()->{formationOpen=true;invalidate();});
            button(g.cols==Run.MAX_COLS?"4 sloty":"4. slot • "+(g.round<6?"r.6":"8 G"),851,18,112,43,g.canExpandTeam(),true,()->action(g.expandTeam()));
        }
        button("MENU",969,18,101,43,true,false,()->{menu=true;suspend();invalidate();});
    }
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);c=canvas;scale=Math.min(getWidth()/1100f,getHeight()/650f);ox=(getWidth()-1100*scale)/2;oy=(getHeight()-650*scale)/2;c.drawColor(DARK);c.save();c.translate(ox,oy);c.scale(scale,scale);hits.clear();art.background(c);
        if(setupOpen)setup();else if(profileOpen)profileScreen();else if(guideOpen)statusGuide();else if(reportOpen)report();else if(codexOpen)codex();else if(menu||g==null)main();else switch(g.phase){case PICK->pick();case SHOP->{shop();if(recipesOpen)recipeBook();if(formationOpen)formationMenu();if(rivalOpen)rivalPanel();if(contractOpen)contractPanel();if(talentOpen)talentPanel();if(lootOpen)lootPanel();if(scoutOpen)scoutPanel();if(itemDetailKind>=0)itemInfoPanel();if(adviceOpen)advisorPanel();if(affinityOpen)affinityPanel();if(tutorial!=null&&itemDetailKind<0)guideShop();}case BATTLE->battle();case RESULT,WON,LOST->result();}
        if(focus>=0&&focus<hits.size()){RectF r=hits.get(focus).rect();outline(r.left,r.top,r.width(),r.height(),5,GOLD,4);}c.restore();
    }
    void main(){
        rectangle(0,0,1100,650,0x55182c20);
        for(int id=0;id<3;id++)art.creature(c,id,640+id*173,330,190,false,false);
        panel(38,95,475,510,0xef1c5041,GOLD);
        text("PACKBOUND",64,167,47,CREAM,true);text("ARENA",64,215,42,GOLD,true);
        wrap("Zbierz kompanię stworzeń. Ułóż plecak. Wygraj automatyczne bitwy.",64,255,424,23,CREAM,3);
        button("KONTYNUUJ",64,345,422,56,host.hasSave(),true,()->{try{g=host.load();menu=false;resetSelection();resetAnimation();changed();}catch(Exception e){host.notice("Nie można odczytać zapisu.");}});
        button("NOWA ROZGRYWKA",64,412,422,56,true,false,()->{selectedMode=GameMode.STANDARD;selectedDifficulty=Difficulty.NORMAL;setupOpen=true;focus=-1;invalidate();});
        button("SAMOUCZEK",64,480,205,46,true,true,this::startTutorial);
        button("AKTUALIZACJE",280,480,206,46,true,false,host::checkUpdates);
        button("SAMOUCZEK PLECAKA",64,535,422,44,true,true,this::startEquipmentTutorial);
        text("Offline • "+host.versionLabel(),64,594,15,MUTED,false);
        button("POSTĘPY • "+host.profile().achievementCount()+"/"+Profile.Achievement.values().length,680,448,320,49,true,true,()->{profileOpen=true;profileTab=0;focus=-1;invalidate();});
        button("BESTIARIUSZ • 42",680,510,320,49,true,false,()->{codexOpen=true;codexPage=0;codexSheet=0;focus=-1;invalidate();});
        button("EFEKTY I KONTRY",680,572,320,47,true,false,()->{guideOpen=true;focus=-1;invalidate();});
    }
    long utcDay(){return java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay();}
    void setup(){
        rectangle(0,0,1100,650,0xd015392e);panel(24,22,1052,608,0xfff0e2bf,0xffac854c);
        text("NOWA ROZGRYWKA",45,65,30,DARK,true);
        button("Anuluj",930,40,120,43,true,false,()->{setupOpen=false;invalidate();});
        for(int i=0;i<GameMode.values().length;i++){
            GameMode m=GameMode.values()[i];float x=43+(i%2)*506,y=91+(i/2)*139;
            panel(x,y,492,126,selectedMode==m?0xffd0e7c1:0xffe6ebd0,selectedMode==m?0xff558d54:0xff9aa778);
            text(m.title,x+13,y+33,24,DARK,true);
            wrap(m==GameMode.DAILY?ChallengeModifier.forDay(utcDay()).label(utcDay())+" — "+ChallengeModifier.forDay(utcDay()).description:m.description,x+13,y+61,462,17,DARK,2);
            if(m==GameMode.DAILY)text("UTC "+java.time.LocalDate.ofEpochDay(utcDay())+" • rekord "+host.profile().dailyBest(utcDay()),x+13,y+110,15,0xff437744,true);
            else if(m==GameMode.RANKED)text("Rywalizujesz z AI, bez rankingu online.",x+13,y+110,15,0xff437744,true);
            hit(x,y,492,126,()->{selectedMode=m;selectedDifficulty=m.difficulty(selectedDifficulty);focus=-1;invalidate();});
        }
        text("POZIOM TRUDNOŚCI",45,403,20,DARK,true);
        for(int i=0;i<Difficulty.values().length;i++){Difficulty d=Difficulty.values()[i];button(d.title,44+i*253,418,241,50,!selectedMode.fixedDifficulty(),selectedDifficulty==d,()->{selectedDifficulty=d;invalidate();});}
        wrap(selectedDifficulty.description+(selectedMode.fixedDifficulty()?" • poziom ustalony dla tego trybu.":""),45,497,990,18,DARK,2);
        button("ROZPOCZNIJ",366,550,368,56,true,true,()->host.newRun(()->{
            long id=System.nanoTime()^System.currentTimeMillis();if(id==0)id=1;
            g=new Run(id);g.configure(selectedMode,selectedDifficulty,utcDay(),id,host.profile().alternateStarters());
            setupOpen=false;menu=false;resetSelection();changed();
        }));
    }
    void profileScreen(){
        Profile p=host.profile();rectangle(0,0,1100,650,0xd015392e);panel(24,22,1052,608,0xfff0e2bf,0xffac854c);
        text("POSTĘPY • PROFIL LOKALNY",45,65,28,DARK,true);
        button("Osiągnięcia",565,40,145,43,true,profileTab==0,()->{profileTab=0;invalidate();});
        button("Rekordy",720,40,145,43,true,profileTab==1,()->{profileTab=1;invalidate();});
        button("Zamknij",930,40,120,43,true,false,()->{profileOpen=false;invalidate();});
        if(profileTab==0){
            text("Wyprawy "+p.completed()+" • zwycięstwa "+p.victories()+" • wygrane bitwy "+p.totalWins()+" • receptury "+p.crafted(),45,104,19,DARK,true);
            Profile.Achievement[] all=Profile.Achievement.values();
            for(int i=0;i<all.length;i++){Profile.Achievement a=all[i];float x=43+(i%2)*506,y=121+(i/2)*92;boolean unlocked=p.unlocked(a);
                panel(x,y,492,82,unlocked?0xffd1e8c3:0xffe6d9bb,unlocked?0xff659b59:0xffbda56c);
                text(unlocked?"★":"◇",x+12,y+30,22,unlocked?0xff579854:0xffb27d38,true);text(a.title,x+46,y+27,18,DARK,true);
                wrap(a.description,x+46,y+48,365,13,DARK,2);
                text(Math.min(p.progress(a),a.target)+"/"+a.target,x+420,y+28,13,DARK,true);
                bar(x+46,y+69,410,7,(int)Math.min(p.progress(a),a.target),a.target,0xff69ac64);
            }
            text("Nagrody są lokalne. Samouczek nie wpływa na profil.",45,606,15,DARK,false);
        }else{
            for(int i=0;i<GameMode.values().length;i++){GameMode m=GameMode.values()[i];button(m.title,43+i*253,92,241,42,true,rankMode==m,()->{rankMode=m;rankDifficulty=m.difficulty(rankDifficulty);invalidate();});}
            for(int i=0;i<Difficulty.values().length;i++){Difficulty d=Difficulty.values()[i];button(d.title,43+i*253,144,241,42,!rankMode.fixedDifficulty(),rankDifficulty==d,()->{rankDifficulty=d;invalidate();});}
            text("TOP 3 • "+rankMode.title+" • "+rankDifficulty.title+" • tylko na tym urządzeniu",45,221,22,DARK,true);
            List<Profile.Entry> rows=p.leaderboard(rankMode,rankDifficulty);
            for(int i=0;i<3;i++){float y=242+i*100;panel(43,y,1000,90,0xffe6ebd0,0xff9aa778);
                text("#"+(i+1),61,y+41,25,0xffa57627,true);
                if(i>=rows.size()){text("Brak wyniku",119,y+46,21,DARK,false);continue;}
                Profile.Entry e=rows.get(i);text(e.score()+" pkt",120,y+35,25,DARK,true);
                text(PlayerClass.values()[e.playerClass().ordinal()].title+" • "+e.rounds()+" rund • "+e.wins()+" wygranych"+(e.won()?" • zwycięstwo":""),120,y+65,17,DARK,false);
                if(e.mode()==GameMode.DAILY)text(java.time.LocalDate.ofEpochDay(e.day()).toString(),855,y+45,18,DARK,true);
            }
            text("Najdłuższe przetrwanie: "+p.bestEndless()+" rund • rekord dnia: "+p.dailyBest(utcDay())+" pkt",45,571,17,DARK,true);
            text("Ranking lokalny. Wyniki nie są przesyłane do internetu.",45,604,15,DARK,false);
        }
    }
    void codex(){
        rectangle(0,0,1100,650,0xcd15392e);
        panel(24,22,1052,608,0xfff0e2bf,0xffac854c);
        Faction f=Faction.values()[codexPage];text("BESTIARIUSZ • "+f.title,45,65,30,DARK,true);
        wrap("2 różne stworzenia tej frakcji: "+f.bonus+" dla każdego. 3 różne: podwójna, 4: potrójna. 3 kopie = ranga 2, 5 = ranga 3.",45,92,690,15,DARK,2);
        button("Zamknij",930,40,120,43,true,false,()->{codexOpen=false;invalidate();});
        ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<CREATURES.size();i++)if(faction(i)==f)ids.add(i);
        int maxPage=(ids.size()-1)/5;
        if(codexSheet>maxPage)codexSheet=0;
        button("‹",747,107,64,28,codexSheet>0,false,()->{codexSheet--;invalidate();});
        text(""+(codexSheet+1)+"/"+(maxPage+1),830,127,17,DARK,true);
        button("›",884,107,64,28,codexSheet<maxPage,false,()->{codexSheet++;invalidate();});
        for(int i=codexSheet*5;i<Math.min(ids.size(),codexSheet*5+5);i++){
            int id=ids.get(i);Creature d=CREATURES.get(id);float x=43+(i%5)*202;
            panel(x,142,194,365,0xffe6ebd0,0xff9aa778);art.creature(c,id,x+97,230,150,false,false);
            wrap(d.name(),x+10,320,174,19,DARK,2);
            text(d.role()+" • "+d.cost()+" G",x+10,361,15,DARK,true);text("HP "+d.hp()+" • ATK "+d.attack(),x+10,383,15,DARK,true);
            text("Pancerz "+d.armor()+" • tempo "+d.cooldown(),x+10,405,13,DARK,false);
            wrap(d.description(),x+10,426,174,14,DARK,3);
            text("✦ "+Affinity.of(id).title,x+10,478,13,0xff437744,true);text("Od rundy "+unlockRound(id)+" • "+Affinity.kindName(Affinity.of(id).primary),x+10,493,12,DARK,false);
        }
        for(int i=0;i<Faction.values().length;i++){int index=i;button(Faction.values()[i].title,43+i*168,538,158,53,true,i==codexPage,()->{codexPage=index;codexSheet=0;focus=-1;invalidate();});}
    }
    void statusGuide(){
        rectangle(0,0,1100,650,0xd015392e);panel(24,22,1052,608,0xfff0e2bf,0xffac854c);
        text("EFEKTY I KONTRY",45,65,30,DARK,true);
        button("Zamknij",930,40,120,43,true,false,()->{guideOpen=false;invalidate();});
        BattleEngine.Status[] statuses=BattleEngine.Status.values();String[] counter={"Puszcza • Odtrutka","Żar • Płaszcz termiczny","Fala • Odtrutka","Wiatr • odporność po ogłuszeniu","Runy • Płaszcz termiczny","Kuźnia"};
        for(int i=0;i<statuses.length;i++){
            BattleEngine.Status st=statuses[i];float x=43+(i%2)*506,y=91+(i/2)*125;
            panel(x,y,492,113,0xffe6ebd0,0xff9aa778);round(x+12,y+12,66,33,8,st.color);text(st.shortName,x+22,y+35,17,DARK,true);
            text(st.title,x+89,y+34,22,DARK,true);wrap(st.description,x+14,y+60,464,16,DARK,2);
            text("Skraca efekt: "+counter[i],x+14,y+98,15,0xff437744,true);
        }
        panel(43,474,1000,133,0xffdce7cf,0xffa88953);
        text("KOMBINACJE",60,504,20,DARK,true);
        wrap("Ogień + mróz = szok termiczny (4 obrażenia, osłona chroni). Trucizna + krwawienie = infekcja (3 HP, omija osłonę). Kombinacja zużywa oba efekty.",60,530,963,16,DARK,2);
        wrap("Dzwon oczyszczenia usuwa jeden negatywny efekt co 3 akcje. Osłona, leczenie i regeneracja nadal działają podczas walki.",60,578,963,16,DARK,2);
    }
    void resetSelection(){recipeHint=recipeDetail=null;itemDetailKind=-1;adviceOpen=false;affinityOpen=false;advice=List.of();selectedUid=selectedUnit=dragUid=selectedOffer=selectedStored=dragOffer=dragStored=-1;stashOpen=false;offerRot=0;dragged=false;craftIndex=0;recipesOpen=false;reportOpen=false;guideOpen=false;formationOpen=false;rivalOpen=false;contractOpen=false;talentOpen=false;lootOpen=false;lootIndex=0;scoutOpen=false;scouted=null;recipePage=0;alternatePage=false;}
    void resetAnimation(){battleCursor=0;frameStart=SystemClock.uptimeMillis();speed=1;}
    void pick(){
        header();panel(30,84,1040,70,0xec205748,0xff9fbda4);
        text("KLASA: "+g.playerClass.title,42,104,17,GOLD,true);
        wrap(g.playerClass.description,253,103,g.alternateStarters?635:790,15,CREAM,1);
        if(g.alternateStarters)button(alternatePage?"Podstawowi":"Nowi ★",913,84,143,25,true,false,()->{alternatePage=!alternatePage;invalidate();});
        for(int i=0;i<PlayerClass.values().length;i++){PlayerClass pc=PlayerClass.values()[i];button(pc.title,42+i*204,112,194,35,true,g.playerClass==pc,()->action(g.chooseClass(pc)));}
        for(int i=0;i<3;i++){int id=alternatePage&&g.alternateStarters?12+i:i,kind=id;Creature d=CREATURES.get(id);float x=30+i*352;
            panel(x,163,335,420,0xf1f1e7cc,0xffbe9858);
            art.creature(c,id,x+167,304,230,false,false);
            centered(d.name(),x+167,421,27,DARK,true);centered(d.role()+" • HP "+d.hp()+" • ATK "+d.attack(),x+167,449,18,DARK,true);
            wrap(d.description(),x+17,477,302,17,DARK,2);
            button("WYBIERZ",x+17,519,301,47,true,true,()->action(g.pick(kind)));
        }
    }
    float cellSize(){return Math.min(Math.min(CELL,350f/g.rows),420f/g.cols);}
    float packLeft(){return BX+(420-g.cols*cellSize())*.5f;}
    int cellX(float x){return (int)Math.floor((x-packLeft())/cellSize());}
    int cellY(float y){return (int)Math.floor((y-BY)/cellSize());}
    boolean inPack(float x,float y){return g!=null&&x>=packLeft()&&x<packLeft()+g.cols*cellSize()&&y>=BY&&y<BY+g.rows*cellSize();}
    void chooseOffer(int i){recipeHint=null;
        if(selectedOffer!=i)offerRot=0;selectedOffer=i;selectedStored=selectedUid=selectedUnit=-1;invalidate();
    }
    void chooseStored(int i){recipeHint=null;selectedStored=i;selectedOffer=selectedUid=selectedUnit=-1;invalidate();}
    void choosePack(int uid){recipeHint=null;selectedUid=uid;selectedStored=selectedOffer=selectedUnit=-1;craftIndex=0;}
    void toggleStash(){stashOpen=!stashOpen;selectedOffer=selectedStored=-1;invalidate();}
    int offerCard(float x,float y,boolean contentOnly){
        for(int i=0;i<Run.OFFERS;i++){float l=32+(i%2)*257,t=290+(i/2)*126;if(x>=l&&x<l+245&&y>=t&&y<t+(contentOnly?78:118))return i;}return -1;
    }
    int teamSlot(float x,float y){int slots=g.activeSlots();float w=slots==3?160:121,d=slots==3?171:130;
        for(int i=0;i<slots;i++)if(x>=32+i*d&&x<32+i*d+w&&y>=113&&y<232)return i;return -1;}
    void buyAuto(int index){int old=g.stashCount();Run.Offer offer=g.offers[index];int upgrade=offer!=null&&!offer.creature?g.upgradeTarget(offer.kind):-1;
        if(g.buy(index)){selectedOffer=-1;if(upgrade>=0){selectUpgraded(upgrade);host.notice("Ulepszono • "+rankLabel(g.itemCopies(upgrade)));}else if(g.stashCount()>old)host.notice("Kupiono do magazynu • nie działa w walce.");changed();}
        else action(false);
    }
    String rankLabel(int copies){return switch(Run.itemRank(copies)){case 3->"III • MAX";case 2->"II • "+copies+"/4";default->"I • 1/2";};}
    void selectUpgraded(int uid){Run.Placed p=g.byId(uid);if(p!=null)choosePack(uid);else{int slot=g.storedSlotForUid(uid);if(slot>=0){stashOpen=true;chooseStored(slot);}}}
    boolean mergeUpgrade(int source,int target){
        if(!g.mergeItems(source,target))return false;selectUpgraded(target);host.notice("Ulepszono • "+rankLabel(g.itemCopies(target)));changed();return true;
    }
    void stashSelected(int slot){
        Run.Stored target=g.stored(slot);if(target!=null&&g.canMergeItems(selectedUid,target.uid())){mergeUpgrade(selectedUid,target.uid());return;}
        if(g.stashItem(selectedUid,slot)){selectedUid=selectedUnit=-1;selectedOffer=-1;host.notice("Przedmiot schowany; nie działa podczas walki.");changed();}else action(false);
    }
    void shop(){
        rectangle(0,76,1100,574,0x9b14392f);header();
        panel(20,81,535,163,0xeaf0e7ce,0xffa88953);
        Rival rival=g.rival();
        boolean contracts=tutorial==null&&!g.contracts().isEmpty();
        boolean talentVisible=tutorial==null&&g.round>=2;
        wrap("DRUŻYNA • "+g.playerClass.title+(g.modifier!=ChallengeModifier.NONE?" • "+g.modifier.label(g.day):""),32,104,talentVisible?141:contracts?(rival!=null?200:330):rival!=null?285:512,14,DARK,1);
        if(talentVisible)button(g.talentPoints()>0?"Talenty +"+g.talentPoints():"Talenty "+g.talents().size()+"/5",178,85,121,25,true,g.talentPoints()>0,()->{talentOpen=true;focus=-1;invalidate();});
        if(rival!=null)button("★ "+rival.title,contracts?(talentVisible?305:229):323,85,contracts?(talentVisible?96:172):220,25,true,true,()->{rivalOpen=true;invalidate();});
        if(contracts)button(g.contract==null?"Kontrakty":g.contract.ready(g)?"Kontrakt ✓":"Kontrakt !",407,85,136,25,true,g.contract!=null&&g.contract.ready(g),()->{contractOpen=true;focus=-1;invalidate();});
        int slots=g.activeSlots();float cardW=slots==3?160:121,spacing=slots==3?171:130;
        for(int i=0;i<slots;i++){int slot=i;float x=32+i*spacing;Run.Unit u=g.team[i];panel(x,113,cardW,119,selectedUnit==i?0xffffe0a0:0xffdce7d2,selectedUnit==i?GOLD:0xff9ab297);
            text(i==0?"PRZÓD":i==slots-1?"TYŁ":"ŚRODEK "+i,x+8,132,11,DARK,true);
            if(u!=null&&tutorial==null){Affinity.Match m=g.affinity(i);text(m.paired()?"◆ ZESTAW":m.active()?"✦ BONUS":"◇",x+cardW-(m.paired()?65:m.active()?55:15),132,10,m.active()?0xff347642:0xff9a805c,true);}
            if(u==null){centered("+",x+cardW/2,187,38,0xff6b9b80,true);text("Wolne miejsce",x+15,217,12,DARK,false);}
            else{Run.Stats st=g.stats(i);float artSize=slots==3?90:65,tx=x+(slots==3?84:60);art.creature(c,u.kind,x+artSize/2,180,artSize,false,false);
                wrap(u.def().name(),tx,153,cardW-(tx-x)-3,slots==3?12:11,DARK,2);text("★"+u.rank()+" "+u.faction().title,tx-3,182,10,g.factionLevel(i)>0?0xff347642:0xffa57627,true);
                text("HP "+st.hp(),tx,196,13,DARK,true);text("ATK "+st.attack(),tx,212,13,DARK,true);}
            if(dragged&&dragOffer>=0&&g.offers[dragOffer]!=null&&g.offers[dragOffer].creature)outline(x,113,cardW,119,6,g.canBuyCreatureAt(dragOffer,slot)?GREEN:RED,4);
            hit(x,113,cardW,119,()->{if(selectedOffer>=0&&g.offers[selectedOffer]!=null&&g.offers[selectedOffer].creature){if(g.buyCreatureAt(selectedOffer,slot)){selectedOffer=-1;selectedUnit=slot;changed();}else action(false);return;}selectedStored=-1;selectedOffer=-1;if(selectedUnit>=0&&selectedUnit!=slot){action(g.swap(selectedUnit,slot));selectedUnit=-1;selectedUid=-1;}else{selectedUnit=selectedUnit==slot?-1:slot;selectedUid=-1;invalidate();}});}
        panel(20,254,535,305,0xf0f0e7ce,0xffa88953);
        if(tutorial!=null){text("SKLEP",32,280,22,DARK,true);text("Kupuj i zamrażaj oferty",211,280,14,0xff557466,false);}
        else if(stashOpen){text("MAGAZYN "+g.stashCount()+"/4",32,280,19,DARK,true);button("Wróć do sklepu",323,257,221,29,true,false,this::toggleStash);}
        else{text("SKLEP",32,280,22,DARK,true);
            button("Oferty: "+g.shopFocus.title,126,257,188,29,true,false,()->{Run.ShopFocus[] values=Run.ShopFocus.values();action(g.chooseShopFocus(values[(g.shopFocus.ordinal()+1)%values.length]));host.notice("Następne odświeżenie: "+g.shopFocus.title);});
            button("Magazyn "+g.stashCount()+"/4",323,257,221,29,true,false,this::toggleStash);
            if(dragged&&(dragUid>0||dragOffer>=0&&g.offers[dragOffer]!=null&&!g.offers[dragOffer].creature))outline(323,257,221,29,6,g.freeStash()>=0?GREEN:RED,4);}
        if(stashOpen)drawStash();else for(int i=0;i<Run.OFFERS;i++){int idx=i;float x=32+(i%2)*257,y=290+(i/2)*126;Run.Offer o=g.offers[i];panel(x,y,245,118,selectedOffer==i?0xffffe0a0:o!=null&&o.frozen?0xffc7e9ef:0xffe7e1c9,selectedOffer==i?GOLD:0xffad9465);if(o==null){centered("Sprzedane",x+122,y+68,18,DARK,false);continue;}int cost=g.offerPrice(o);
            if(o.creature)art.creature(c,o.kind,x+44,y+54,88,false,false);else{round(x+8,y+12,68,68,9,ArenaArt.color(ITEMS.get(o.kind).kind()));art.item(c,o.kind,x+10,y+14,64);}
            wrap(o.title(),x+87,y+24,145,16,DARK,2);String stat=o.creature?"HP "+CREATURES.get(o.kind).hp()+" • ATK "+CREATURES.get(o.kind).attack():"Rozmiar "+ITEMS.get(o.kind).shape().length+" pól";
            text(stat,x+87,y+53,13,DARK,false);if(o.creature)text(faction(o.kind).title+" • "+CREATURES.get(o.kind).role(),x+87,y+70,11,0xff42745d,true);
            button(o.frozen?"Zamroż.":"Zamroź",x+8,y+80,92,32,true,false,()->action(g.freeze(idx)));
            button((!o.creature&&g.upgradeTarget(o.kind)>=0?"Ulepsz • ":"Kup • ")+cost+" G",x+106,y+80,131,32,g.gold>=cost,true,()->buyAuto(idx));
            hit(x+6,y+5,232,72,()->chooseOffer(idx));
        }
        if(stashOpen)button("SKLEP",20,568,244,56,true,false,this::toggleStash);else button("Odśwież • "+g.rerollCost()+" G",20,568,244,56,g.gold>=g.rerollCost(),false,()->{selectedOffer=-1;action(g.reroll());});
        if(tutorial==null)button(g.scoutSeed!=0?"Zwiad ✓":"Zwiad • "+g.scoutCost()+" G",274,568,106,56,true,false,()->{scouted=g.scoutOpponent();scoutOpen=true;focus=-1;invalidate();});
        button(g.contract!=null&&!g.contract.ready(g)?"Sprawdź kontrakt":"WALCZ",tutorial==null?390:274,568,tutorial==null?165:281,56,g.units()>0,true,()->{if(g.contract!=null&&!g.contract.ready(g)){contractOpen=true;focus=-1;invalidate();return;}if(g.startBattle()){resetSelection();resetAnimation();changed();}});
        pack();
    }
    void drawStash(){
        for(int i=0;i<Run.STASH_SLOTS;i++){int slot=i;float x=32+(i%2)*257,y=290+(i/2)*126;Run.Stored item=g.stored(i);
            panel(x,y,245,118,selectedStored==i?0xffffe0a0:item==null?0xffd5ddd0:0xffe7e1c9,selectedStored==i?GOLD:0xffad9465);
            if(dragged&&(dragUid>0||dragStored>=0))outline(x,y,245,118,7,item==null||dragStored>=0?GREEN:RED,4);
            if(item==null){centered("+",x+122,y+49,36,0xff769e7d,true);centered("Wolne miejsce",x+122,y+80,16,DARK,false);
                if(selectedUid>0)hit(x,y,245,118,()->stashSelected(slot));continue;}
            round(x+8,y+12,68,68,9,ArenaArt.color(item.def().kind()));art.item(c,item.kind(),x+10,y+14,64);
            wrap(item.def().name(),x+87,y+24,145,16,DARK,2);text("Nieaktywny • "+(legendary(item.kind())?"LEGENDARNY":rankLabel(item.copies())),x+87,y+63,12,DARK,false);
            button("Umieść",x+8,y+80,113,32,true,true,()->{if(g.placeStoredAuto(slot)){choosePack(item.uid());changed();}else action(false);});
            button("Sprzedaj • "+Math.max(1,item.def().cost()*item.copies()/2)+" G",x+128,y+80,109,32,true,false,()->{if(g.sellStored(slot)){selectedStored=-1;changed();}});
            hit(x+6,y+5,232,72,()->chooseStored(slot));
        }
    }
    String itemInfo(Item i){return i.description()+switch(i.kind()){
        case TOOL->" • sąsiad z bronią: −1 czasu";
        case SHIELD->" • sąsiad z narzędziem: +1 pancerza";
        case FOOD->" • sąsiad z tarczą: +2 HP";
        default->"";
    };}
    void pack(){
        panel(567,81,513,543,0xf0f1e4c4,0xffa88953);text("PLECAK "+(g.cols*g.rows)+" pól",585,108,21,DARK,true);
        text(g.playerClass==PlayerClass.ADVENTURER?"Punkt zaczepienia wskazuje właściciela":"✦ Pole klasy: "+g.playerClass.title,585,129,12,DARK,false);
        int ready=0;readyUids.clear();for(Recipe r:RECIPES){Run.CraftHint h=g.inspectRecipe(r);if(h.state()==Run.CraftState.READY){ready++;readyUids.add(h.firstUid());readyUids.add(h.secondUid());}}button(ready>0?"Receptury • "+ready:"Receptury",810,92,116,43,true,ready>0,()->{recipesOpen=true;recipePage=0;recipeDetail=null;invalidate();});
        String expansion=g.modifier==ChallengeModifier.TIGHT_PACK?"Limit dzienny":g.rows>=Run.MAX_ROWS?"MAX":g.round<g.expansionRound()?"Od r. "+g.expansionRound():"+6 pól • "+g.expansionCost()+" G";
        button(expansion,936,92,130,43,g.canExpand(),true,()->action(g.expand()));
        float side=cellSize(),left=packLeft();int[] zone={0xffa4c99d,0xffc4c6a5,0xffa7c7d6,0xffc6afd8};
        for(int lane=0;lane<g.activeSlots();lane++){String owner=laneOwner(lane);float w=2*side-7;
            p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextSize(11);
            while(p.measureText(owner)>w&&owner.length()>4)owner=owner.substring(0,owner.length()-2)+"…";
            text(owner,left+lane*2*side+4,144,11,g.team[lane]==null?0xff927d68:DARK,true);}
        for(int x=0;x<g.cols;x++)for(int y=0;y<g.rows;y++){float px=left+x*side,py=BY+y*side;round(px+1,py+1,side-3,side-3,5,g.specialTile(x,y)?g.playerClass.color:zone[x/2]);outline(px+1,py+1,side-3,side-3,5,g.specialTile(x,y)?0xffc58a27:0xff788e79,g.specialTile(x,y)?3:1);if(g.specialTile(x,y))text("✦",px+4,py+16,16,DARK,true);final int a=x,b=y;hit(px,py,side,side,()->tapCell(a,b));}
        Run.Placed sel=g.byId(selectedUid);List<Run.CraftOption> opts=g.craftOptions(selectedUid);
        if(craftIndex>=opts.size())craftIndex=0;
        Run.CraftOption option=opts.isEmpty()?null:opts.get(craftIndex);
        Run.CraftHint hint=sel==null?null:recipeHint!=null&&(recipeHint.first()==sel.kind||recipeHint.second()==sel.kind)?g.inspectRecipe(recipeHint,sel.uid):g.suggestRecipe(sel.uid);
        for(Run.Placed it:g.pack)drawItem(it,it.x,it.y,it.uid==selectedUid,false,option!=null&&it.uid==option.secondUid());
        if(hint!=null&&option==null&&hint.state()==Run.CraftState.SEPARATED){
            int other=hint.firstUid()==sel.uid?hint.secondUid():hint.firstUid();Run.Placed partner=g.byId(other);
            if(partner!=null)for(int[] a:partner.cells())outline(left+(partner.x+a[0])*side+2,BY+(partner.y+a[1])*side+2,side-4,side-4,5,GOLD,4);
        }
        if(dragged&&inPack(dragX,dragY)){
            if(dragUid>0){Run.Placed it=g.byId(dragUid),target=g.itemAt(cellX(dragX),cellY(dragY));if(it!=null){if(tutorial==null&&target!=null&&g.canMergeItems(it.uid,target.uid))mergePreview(target,it.copies);else ghost(it.kind,it.uid,cellX(dragX)-grabX,cellY(dragY)-grabY,it.rot,g.canPlace(it.kind,cellX(dragX)-grabX,cellY(dragY)-grabY,it.rot,it.uid));}}
            else if(dragOffer>=0&&g.offers[dragOffer]!=null&&!g.offers[dragOffer].creature){Run.Placed target=g.itemAt(cellX(dragX),cellY(dragY));if(target!=null&&g.canUpgradeOffer(dragOffer,target.uid))mergePreview(target,1);else ghost(g.offers[dragOffer].kind,-1,cellX(dragX),cellY(dragY),dragRot,g.canBuyItemAt(dragOffer,cellX(dragX),cellY(dragY),dragRot));}
            else if(dragStored>=0&&g.stored(dragStored)!=null){Run.Stored it=g.stored(dragStored);Run.Placed target=g.itemAt(cellX(dragX),cellY(dragY));if(target!=null&&g.canMergeItems(it.uid(),target.uid))mergePreview(target,it.copies());else ghost(it.kind(),-1,cellX(dragX),cellY(dragY),it.rot(),g.canPlace(it.kind(),cellX(dragX),cellY(dragY),it.rot(),-1));}
        }
        if(dragged&&dragOffer>=0&&g.offers[dragOffer]!=null&&g.offers[dragOffer].creature)art.creature(c,g.offers[dragOffer].kind,dragX,dragY,72,false,false);

        if(sel!=null){
            int partner=g.mergePartner(sel.uid);wrap(sel.def().name()+" "+(legendary(sel.kind)?"★":rankLabel(sel.copies))+" → "+laneOwner(sel.owner()),585,519,partner>=0&&option!=null?265:351,16,DARK,1);
            if(partner>=0&&option!=null&&tutorial==null)button("Ulepsz",850,500,82,28,true,true,()->mergeUpgrade(partner,sel.uid));
            if(tutorial==null||tutorial.equipmentOnly)button("Info",937,500,58,28,true,false,()->openItemInfo(sel.kind,sel.owner(),sel.copies));
            if(option!=null){text("Połącz z: "+g.byId(option.secondUid()).def().name()+"  →  "+option.recipe().name()+" • "+rankLabel(Math.max(sel.copies,g.byId(option.secondUid()).copies)),585,540,14,0xff386e42,true);
                wrap("Koszt "+g.craftFee(option.recipe())+" G • strefa "+(option.x()/2+1)+" • "+ITEMS.get(option.recipe().result()).description(),585,556,476,11,DARK,1);
                if(opts.size()>1)button("› "+(craftIndex+1)+"/"+opts.size(),1001,500,65,28,true,false,()->{craftIndex=(craftIndex+1)%opts.size();invalidate();});
            }else{
                wrap(statLine(sel.def(),sel.copies)+(g.specialBonus(sel)?" • POLE KLASY":"")+(g.synergy(sel)>0?" • SYNERGIA ×"+g.synergy(sel):"")+(g.team[sel.owner()]==null?" • brak towarzysza":"")+" • "+itemInfo(sel.def()),585,540,478,12,DARK,1);
                wrap(hint==null?(g.team[sel.owner()]==null?"Brak właściciela • wybierz Info → Dopasuj.":affinityItemLabel(sel)+" • Info → Dopasuj") :hintText(hint),585,556,478,12,hint!=null?0xff875b18:DARK,1);
            }
            button("Obróć ↻",585,568,145,43,true,false,()->action(g.rotate(selectedUid)));
            if(option!=null)button("Połącz • "+g.craftFee(option.recipe())+" G",740,568,160,43,g.gold>=g.craftFee(option.recipe()),true,()->{if(g.craft(option.firstUid(),option.secondUid())){choosePack(g.nextUid-1);changed();}});
            else if(tutorial==null&&partner>=0)button("Ulepsz • "+rankLabel(sel.copies+g.itemCopies(partner)),740,568,160,43,true,true,()->mergeUpgrade(partner,sel.uid));else if(tutorial==null)button("Schowaj",740,568,160,43,g.freeStash()>=0,false,()->stashSelected(g.freeStash()));else button("Połącz",740,568,160,43,false,false,()->{});
            button("Sprzedaj",910,568,145,43,true,false,()->{if(g.sellItem(selectedUid)){selectedUid=-1;craftIndex=0;changed();}});
        }else if(selectedOffer>=0&&g.offers[selectedOffer]!=null){
            Run.Offer o=g.offers[selectedOffer];text(o.title()+" • "+g.offerPrice(o)+" G"+(o.creature?"":" • "+(offerRot*90)+"°"),585,519,18,DARK,true);
            if(o.creature){wrap(CREATURES.get(o.kind).description()+" • przeciągnij na wybrane miejsce drużyny.",585,542,478,13,DARK,2);
                button("Kup automatycznie",585,568,470,43,g.gold>=g.offerPrice(o),true,()->buyAuto(selectedOffer));}
            else{if(tutorial==null)button("Info",1001,500,65,28,true,false,()->openItemInfo(o.kind,-1,1));wrap(itemInfo(ITEMS.get(o.kind))+(g.upgradeTarget(o.kind)>=0?" • Duplikat: kup auto ulepsza, puste pole zachowuje osobno.":" • wybierz pole w plecaku."),585,541,478,13,DARK,2);
                button("Obróć ↻",585,568,145,43,true,false,()->{offerRot=(offerRot+1)%4;invalidate();});
                button("Kup do magazynu",740,568,160,43,g.gold>=g.offerPrice(o)&&g.freeStash()>=0,true,()->{if(g.buyToStash(selectedOffer,g.freeStash(),offerRot)){selectedOffer=-1;changed();host.notice("Kupiono do magazynu.");}else action(false);});
                button(g.upgradeTarget(o.kind)>=0?"Ulepsz auto":"Kup auto",910,568,145,43,g.gold>=g.offerPrice(o),false,()->buyAuto(selectedOffer));}
        }else if(selectedStored>=0&&g.stored(selectedStored)!=null){
            Run.Stored it=g.stored(selectedStored);wrap(it.def().name()+" "+(legendary(it.kind())?"★":rankLabel(it.copies()))+" • MAGAZYN",585,519,410,17,DARK,1);button("Info",1001,500,65,28,true,false,()->openItemInfo(it.kind(),-1,it.copies()));wrap(itemInfo(it.def())+" • nieaktywny aż do umieszczenia.",585,542,478,13,DARK,2);
            button("Obróć ↻",585,568,145,43,true,false,()->action(g.rotateStored(selectedStored)));
            int partner=g.mergePartner(it.uid());if(partner>=0)button("Ulepsz",740,568,160,43,true,true,()->mergeUpgrade(partner,it.uid()));else button("Umieść auto",740,568,160,43,true,true,()->{if(g.placeStoredAuto(selectedStored)){choosePack(it.uid());changed();}else action(false);});
            button("Sprzedaj",910,568,145,43,true,false,()->{if(g.sellStored(selectedStored)){selectedStored=-1;changed();}});
        }else if(selectedUnit>=0&&g.team[selectedUnit]!=null){Run.Unit u=g.team[selectedUnit];Run.Stats st=g.stats(selectedUnit);text(u.def().name()+" ★"+u.rank()+" • "+u.copies+"/5 kopii",585,519,17,DARK,true);text("HP "+st.hp()+" • ATK "+st.attack()+" • pancerz "+st.armor()+" • odstęp "+st.cooldown(),585,539,14,DARK,true);wrap("Specjalizacja: "+Affinity.of(u.kind).title+" • "+Affinity.kindName(Affinity.of(u.kind).primary)+" + "+Affinity.kindName(Affinity.of(u.kind).secondary),585,555,478,12,DARK,1);
            button("Specjalizacja",585,568,230,43,true,true,()->{affinityOpen=true;focus=-1;invalidate();});
            button("Sprzedaj towarzysza",825,568,230,43,g.units()>1,false,()->{if(g.sellUnit(selectedUnit)){selectedUnit=-1;changed();}});}
        else{wrap(tutorial!=null?(tutorial.equipmentOnly?"Jedno pole zaczepienia wskazuje właściciela. Złota ramka wskazuje miejsce następnego kroku.":"Przeciągaj i obracaj. Ułóż zgodne składniki obok siebie i naciśnij Połącz."):"Przeciągnij zakupy na plecak lub drużynę. Każde dwie kolumny to jedna strefa.",585,527,477,15,DARK,2);
            if(tutorial==null)button("Jak działa plecak?",585,568,470,43,true,false,this::startEquipmentTutorial);}
    }
    void mergePreview(Run.Placed target,int copies){
        float side=cellSize(),left=packLeft();for(int[] a:target.cells())outline(left+(target.x+a[0])*side+2,BY+(target.y+a[1])*side+2,side-4,side-4,5,GREEN,5);
        text("ULEPSZ → "+rankLabel(target.copies+copies),585,499,15,0xff347642,true);
    }
    void ghost(int kind,int uid,int x,int y,int rot,boolean valid){
        Run.Placed probe=new Run.Placed(uid,kind,x,y,rot);drawItem(probe,x,y,true,true,false);
        float side=cellSize(),left=packLeft();for(int[] a:probe.cells()){int tx=x+a[0],ty=y+a[1];if(tx>=0&&tx<g.cols&&ty>=0&&ty<g.rows)outline(left+tx*side+2,BY+ty*side+2,side-4,side-4,5,valid?GREEN:RED,4);}
        if(valid){String hint="Strefa "+(x/2+1)+(g.specialBonus(probe)?" • pole klasy":"");
            if(tutorial==null&&g.team[x/2]!=null){Affinity a=Affinity.of(g.team[x/2].kind);int bonus=a.placementScore(g,x/2,probe);if(bonus>=10)hint+=" • ◆ zestaw";else if(bonus>0)hint+=" • pasuje do "+a.title;}
            wrap(hint,585,499,477,14,0xff347642,1);}
    }
    void drawItem(Run.Placed it,int x,int y,boolean sel,boolean ghost,boolean partner){
        float side=cellSize(),left=packLeft();int[][] cells=it.cells();
        boolean readyItem=!ghost&&tutorial==null&&readyUids.contains(it.uid);
        for(int[] cell:cells){float px=left+(x+cell[0])*side,py=BY+(y+cell[1])*side;
            if(px<left||py<BY||px>=left+g.cols*side||py>=BY+g.rows*side)continue;
            int color=ArenaArt.color(it.def().kind());if(ghost)color=(color&0x00ffffff)|0xaa000000;
            round(px+3,py+3,side-7,side-7,7,color);
            outline(px+3,py+3,side-7,side-7,7,sel?GOLD:partner||readyItem?GREEN:legendary(it.kind)?0xffffc84b:craftOnly(it.kind)?0xffffd66b:0xfff3e7c7,sel||partner||readyItem||legendary(it.kind)?3:1.6f);}
        float inset=side*.08f,ix=left+(x+cells[0][0])*side+inset,iy=BY+(y+cells[0][1])*side+inset;
        if(ix>=left&&iy>=BY&&ix<left+g.cols*side&&iy<BY+g.rows*side){
            art.item(c,it.kind,ix,iy,side*.84f);
            if(craftOnly(it.kind)||legendary(it.kind)){round(ix-3,iy-3,18,18,8,GOLD);text(legendary(it.kind)?"★":"✦",ix,iy+11,13,DARK,true);}
            if(g.specialBonus(it)){round(ix-3,iy-3,18,18,8,g.playerClass.color);text("✦",ix,iy+11,13,DARK,true);}
            if(g.synergy(it)>0){round(ix+side*.44f,iy-6,21,21,9,GREEN);text("+"+g.synergy(it),ix+side*.44f+3,iy+9,12,DARK,true);}
            if(it.copies>=2){round(ix,iy+side*.54f,28,18,6,it.rank()==3?0xffe6b357:0xffccdbea);text(it.rank()==3?"III":"II",ix+5,iy+side*.54f+13,11,DARK,true);}
            if(!ghost&&tutorial==null&&g.team[it.owner()]!=null){Affinity.Match m=g.affinity(it.owner());if(m!=null&&m.paired()&&m.contains(it.uid)){round(ix+side*.48f,iy+side*.50f,20,20,7,0xff87d8cf);text("◆",ix+side*.48f+3,iy+side*.50f+15,14,DARK,true);}}

        }
    }
    void tapCell(int x,int y){Run.Placed p=g.itemAt(x,y);
        if(p!=null&&selectedOffer>=0&&g.canUpgradeOffer(selectedOffer,p.uid)){if(g.upgradeOffer(selectedOffer,p.uid)){selectUpgraded(p.uid);changed();}return;}
        if(p!=null&&selectedStored>=0&&g.stored(selectedStored)!=null&&g.canMergeItems(g.stored(selectedStored).uid(),p.uid)){mergeUpgrade(g.stored(selectedStored).uid(),p.uid);return;}
        if(p!=null){int uid=selectedUid==p.uid?-1:p.uid;choosePack(uid);invalidate();}
        else if(selectedOffer>=0&&g.offers[selectedOffer]!=null&&!g.offers[selectedOffer].creature){if(g.buyItemAt(selectedOffer,x,y,offerRot)){choosePack(g.nextUid-1);changed();}else action(false);}
        else if(selectedStored>=0&&g.stored(selectedStored)!=null){Run.Stored it=g.stored(selectedStored);if(g.placeStored(selectedStored,x,y,it.rot())){choosePack(it.uid());changed();}else action(false);}
        else if(selectedUid>0){Run.Placed s=g.byId(selectedUid);if(s!=null&&(tutorial==null||tutorial.canDrop(s,x,y)))action(g.move(s.uid,x,y,s.rot));}}
    String statLine(Item item){return statLine(item,1);}
    String statLine(Item item,int copies){
        ArrayList<String> stats=new ArrayList<>();if(item.hp()>0)stats.add("+"+Run.upgradedStat(item.hp(),copies)+" HP");if(item.attack()>0)stats.add("+"+Run.upgradedStat(item.attack(),copies)+" ATK");
        if(item.armor()>0)stats.add("+"+Run.upgradedStat(item.armor(),copies)+" pancerza");if(item.speed()>0)stats.add("−"+Run.upgradedSpeed(item.speed(),copies)+" odstępu ataku");
        return stats.isEmpty()?"Efekt specjalny":String.join(" • ",stats);
    }
    void openItemInfo(int kind,int owner,int copies){if(tutorial!=null)tutorial.viewEquipmentInfo(kind);itemDetailKind=kind;detailOwner=owner;detailCopies=copies;focus=-1;invalidate();}
    void itemInfoPanel(){
        hits.clear();Item item=ITEMS.get(itemDetailKind);rectangle(0,0,1100,650,0xd017352b);panel(160,105,780,425,0xfff3e5c4,0xffb58746);
        text(item.name()+" • "+(legendary(itemDetailKind)?"LEGENDARNY":rankLabel(detailCopies)),184,145,25,DARK,true);button("Zamknij",798,119,118,43,true,false,()->{itemDetailKind=-1;invalidate();});
        round(195,180,158,158,12,ArenaArt.color(item.kind()));art.item(c,itemDetailKind,202,187,144);
        text("STATYSTYKI",380,205,20,DARK,true);wrap(statLine(item,detailCopies),380,231,520,20,DARK,2);
        text("PASYWNE",380,290,20,DARK,true);wrap(itemInfo(item),380,316,520,16,DARK,3);
        Run.Placed equipped=g.byId(selectedUid);ActiveItem active=equipped!=null&&equipped.kind==itemDetailKind&&equipped.owner()==detailOwner?g.activeSpec(equipped):ActiveItem.of(itemDetailKind,detailCopies);text("AKTYWACJA • "+active.label()+(!active.equals(ActiveItem.of(itemDetailKind,detailCopies))?" • ✦ Premie":""),184,366,18,0xff347642,true);wrap(active.description(),184,388,707,14,DARK,3);
        String owner=detailOwner<0?"Premia działa dopiero po umieszczeniu w plecaku.":laneOwner(detailOwner)+(g.team[detailOwner]==null?" • Przedmiot nieaktywny, brak towarzysza.":" • Ten towarzysz otrzymuje bonus.");
        wrap(owner,184,445,707,14,DARK,1);
        if(tutorial==null){
            button("Wróć",184,467,250,43,true,false,()->{itemDetailKind=-1;invalidate();});
            button("DOPASUJ DO DRUŻYNY",446,467,470,43,true,true,this::openAdvisor);
        }else button("Wróć",360,467,380,43,true,true,()->{itemDetailKind=-1;invalidate();});
    }
    String affinityItemLabel(Run.Placed p){
        Affinity.Match m=g.affinity(p.owner());if(m==null)return "Brak właściciela";
        if(m.paired()&&m.contains(p.uid))return "◆ Zestaw "+m.affinity().title;
        if(m.active()&&m.primaryUid()==p.uid)return "✦ "+m.affinity().bonus();
        if(p.def().kind()==m.affinity().primary||p.def().kind()==m.affinity().secondary)return "Pasuje do: "+m.affinity().title;
        return "Przedmiot daje zwykłe statystyki";
    }
    void openAdvisor(){
        int uid=selectedUid;if(uid<=0&&selectedStored>=0&&g.stored(selectedStored)!=null)uid=g.stored(selectedStored).uid();
        advice=g.adviseGear(itemDetailKind,detailCopies,uid);adviceOpen=true;focus=-1;invalidate();
    }
    String gainLabel(Run.Stats d){
        ArrayList<String> values=new ArrayList<>();if(d.hp()!=0)values.add(signed(d.hp())+" HP");if(d.attack()!=0)values.add(signed(d.attack())+" ATK");if(d.armor()!=0)values.add(signed(d.armor())+" pancerza");
        if(d.cooldown()!=0)values.add(signed(d.cooldown())+" odstępu");if(d.guard()!=0)values.add(signed(d.guard())+" osłony");if(d.regeneration()!=0)values.add(signed(d.regeneration())+" regen.");
        return values.isEmpty()?"Tylko aktywacja / efekt specjalny":String.join(" • ",values);
    }
    String signed(int n){return n>0?"+"+n:""+n;}
    void applyAdvice(Run.GearAdvice a){
        if(!a.fits())return;int uid=selectedUid;boolean ok=false;
        if(uid>0&&g.byId(uid)!=null)ok=g.move(uid,a.x(),a.y(),a.rot());
        else if(selectedStored>=0&&g.stored(selectedStored)!=null){uid=g.stored(selectedStored).uid();ok=g.placeStored(selectedStored,a.x(),a.y(),a.rot());}
        else if(selectedOffer>=0&&g.offers[selectedOffer]!=null&&!g.offers[selectedOffer].creature){uid=g.nextUid;ok=g.buyItemAt(selectedOffer,a.x(),a.y(),a.rot());}
        if(ok){adviceOpen=false;advice=List.of();itemDetailKind=-1;stashOpen=false;choosePack(uid);changed();host.notice("Wyposażono strefę "+(a.slot()+1)+(a.paired()?" • zestaw aktywny":""));}
        else action(false);
    }
    void advisorPanel(){
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(90,65,920,525,0xfff3e5c4,0xffb58746);
        round(115,82,58,58,7,ArenaArt.color(ITEMS.get(itemDetailKind).kind()));art.item(c,itemDetailKind,117,84,54);
        wrap("DOPASUJ • "+ITEMS.get(itemDetailKind).name(),185,111,660,23,DARK,1);
        button("Wróć",856,80,128,42,true,false,()->{adviceOpen=false;advice=List.of();focus=-1;invalidate();});
        wrap("Porównaj zysk właściciela względem braku tego przedmiotu. Uwzględniam miejsce, obrót, pozycję i aktywne zestawy. Przeniesienie zabiera premię poprzedniemu właścicielowi. Zakup tworzy osobną kopię.",115,161,865,15,DARK,2);
        for(int i=0;i<advice.size();i++){
            Run.GearAdvice a=advice.get(i);Run.Unit u=g.team[a.slot()];Affinity special=Affinity.of(u.kind);float y=208+i*88;
            panel(115,y,869,79,i==0&&a.fits()?0xffd7eac6:0xffe6d9bb,i==0&&a.fits()?0xff548854:0xffad9465);
            art.creature(c,u.kind,154,y+39,69,false,false);
            text((i==0&&a.fits()?"★ ":"")+"Strefa "+(a.slot()+1)+" • "+u.def().name()+" • "+special.title,196,y+20,17,DARK,true);
            text(Affinity.kindName(special.primary)+" + "+Affinity.kindName(special.secondary)+(a.paired()?" • ◆ ZESTAW":a.primary()?" • pasuje do bonusu":a.secondary()?" • składnik zestawu":""),196,y+40,13,0xff347642,true);
            wrap(a.fits()?gainLabel(a.gain())+" • aktywacja "+a.active().power()+" / "+a.active().cooldown()+" tyk.":"Brak miejsca w tej strefie (także po obrocie).",196,y+60,550,13,DARK,1);
            boolean affordable=selectedOffer<0||g.offers[selectedOffer]!=null&&g.gold>=g.offerPrice(g.offers[selectedOffer]);
            button(selectedOffer>=0?"Kup osobno":"Umieść",810,y+19,159,43,a.fits()&&affordable,i==0,()->applyAdvice(a));
        }
    }
    void affinityPanel(){
        if(selectedUnit<0||g.team[selectedUnit]==null){affinityOpen=false;return;}
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(140,90,820,460,0xfff3e5c4,0xffb58746);
        Run.Unit u=g.team[selectedUnit];Affinity.Match m=g.affinity(selectedUnit);Affinity a=m.affinity();
        text("SPECJALIZACJA • "+u.def().name(),165,130,26,DARK,true);button("Zamknij",820,105,116,43,true,false,()->{affinityOpen=false;invalidate();});
        art.creature(c,u.kind,270,258,180,false,false);
        text(a.title,400,199,30,DARK,true);
        wrap("Podstawowy bonus: "+Affinity.kindName(a.primary)+" → "+a.bonus(),400,237,505,20,DARK,2);
        wrap("Zestaw: "+Affinity.kindName(a.primary)+" + "+Affinity.kindName(a.secondary)+" obok siebie w strefie tego stworzenia → "+a.setBonus()+" głównego przedmiotu.",400,298,505,19,DARK,4);
        centered(m.paired()?"◆ Zestaw aktywny":m.active()?"✦ Bonus aktywny • brakuje sąsiadującego składnika":"◇ Brakuje głównego przedmiotu",550,415,21,m.active()?0xff347642:0xff875b18,true);
        wrap("Dotknij sprzętu i wybierz Info → Dopasuj do drużyny, aby zobaczyć możliwe miejsca.",180,454,743,17,DARK,2);
        button("Wróć",365,490,370,42,true,true,()->{affinityOpen=false;invalidate();});
    }
    String laneOwner(int lane){Run.Unit u=g.team[lane];return "Strefa "+(lane+1)+" • "+(u==null?"wolna":u.def().name());}
    String missingIngredients(Recipe r){
        ArrayList<String> missing=new ArrayList<>();for(int k:new int[]{r.first(),r.second()})if(!g.hasPackKind(k)&&!g.hasStoredKind(k))missing.add(ITEMS.get(k).name());return String.join(" + ",missing);
    }
    String hintText(Run.CraftHint h){
        Recipe r=h.recipe();return switch(h.state()){
            case READY->"Gotowe: "+r.name()+" • "+h.fee()+" G";
            case GOLD->"Brakuje "+Math.max(0,h.fee()-g.gold)+" G na "+r.name();
            case SEPARATED->"Przysuń składniki bokiem: "+ITEMS.get(r.first()).name()+" + "+ITEMS.get(r.second()).name();
            case NO_ROOM->"Składniki stykają się, ale brakuje miejsca na wynik.";
            case STASH->"Wyjmij brakujący składnik z magazynu i ułóż bokiem.";
            case MISSING->"Brakuje: "+missingIngredients(r);
        };
    }
    String shortStatus(Run.CraftHint h){return switch(h.state()){
        case READY->"GOTOWE • "+h.fee()+" G";case GOLD->"BRAK "+Math.max(0,h.fee()-g.gold)+" G";
        case SEPARATED->"PRZYSUŃ";case NO_ROOM->"BRAK MIEJSCA";case STASH->"W MAGAZYNIE";case MISSING->"BRAK SKŁADNIKA";
    };}
    void selectRecipe(Run.CraftHint h){
        int uid=h.firstUid()>=0?h.firstUid():h.secondUid();if(uid<0){recipeDetail=h.recipe();invalidate();return;}
        choosePack(uid);recipeHint=h.recipe();if(h.option()!=null){List<Run.CraftOption> opts=g.craftOptions(uid);craftIndex=opts.indexOf(h.option());if(craftIndex<0)craftIndex=0;}
        recipesOpen=false;recipeDetail=null;invalidate();
    }
    void recipeBook(){
        hits.clear();rectangle(0,0,1100,650,0xc717352b);panel(52,68,996,559,0xfff3e5c4,0xffb58746);
        text("KUŹNIA KARAWANY",74,105,27,DARK,true);text("Gotowe na górze • dotknij obrazka wyniku, aby zobaczyć jego działanie.",74,127,13,DARK,false);
        button("Samouczek",435,80,150,43,true,true,this::startForgeTutorial);
        button("Zamknij",911,80,112,43,true,false,()->{recipesOpen=false;recipeDetail=null;invalidate();});
        button("‹",610,80,74,43,recipePage>0,false,()->{recipePage--;invalidate();});
        text((recipePage+1)+"/"+((RECIPES.size()+9)/10),701,108,20,DARK,true);
        button("›",755,80,74,43,(recipePage+1)*10<RECIPES.size(),false,()->{recipePage++;invalidate();});
        ArrayList<Run.CraftHint> hints=new ArrayList<>();for(Recipe r:RECIPES)hints.add(g.inspectRecipe(r));
        hints.sort(Comparator.comparingInt(h->h.state().ordinal()));
        for(int i=recipePage*10;i<Math.min(hints.size(),(recipePage+1)*10);i++){
            int k=i%10;Run.CraftHint h=hints.get(i);Recipe r=h.recipe();float x=74+(k%2)*480,y=142+(k/2)*92;
            boolean ready=h.state()==Run.CraftState.READY;panel(x,y,466,83,ready?0xffd1e8c3:0xffe6d9bb,ready?0xff659b59:0xffbda56c);
            int[] ids={r.first(),r.second(),r.result()};for(int j=0;j<3;j++){float px=x+8+j*44;round(px,y+10,38,38,5,ArenaArt.color(ITEMS.get(ids[j]).kind()));art.item(c,ids[j],px+1,y+11,36);}
            round(x+123,y+9,13,13,4,0xff173930);text("i",x+127,y+20,10,CREAM,true);
            text(ITEMS.get(r.result()).name(),x+148,y+20,17,DARK,true);wrap(ITEMS.get(r.first()).name()+" + "+ITEMS.get(r.second()).name(),x+148,y+37,302,12,DARK,2);
            wrap(ITEMS.get(r.result()).description(),x+148,y+62,302,11,DARK,2);
            text(shortStatus(h),x+8,y+74,12,ready?0xff347642:DARK,true);
            hit(x+96,y+7,42,45,()->{recipeDetail=r;invalidate();});
            hit(x,y,466,83,()->selectRecipe(h));
        }
        if(recipeDetail!=null)recipeInfoPanel();
    }
    void recipeInfoPanel(){
        hits.clear();Recipe r=recipeDetail;Run.CraftHint h=g.inspectRecipe(r);Item result=ITEMS.get(r.result());
        rectangle(0,0,1100,650,0xb517352b);panel(160,105,780,425,0xfff3e5c4,0xffb58746);
        text(result.name(),184,145,27,DARK,true);button("Wróć",798,119,118,43,true,false,()->{recipeDetail=null;invalidate();});
        int[] ids={r.first(),r.second(),r.result()};for(int i=0;i<3;i++){float x=240+i*225;round(x,175,112,112,9,ArenaArt.color(ITEMS.get(ids[i]).kind()));art.item(c,ids[i],x+4,179,104);centered(ITEMS.get(ids[i]).name(),x+56,310,17,DARK,true);}
        centered("+",408,238,30,DARK,true);centered("→",633,238,30,DARK,true);
        int copies=Math.max(1,Math.max(g.itemCopies(h.firstUid()),g.itemCopies(h.secondUid())));text("W WALCE • "+rankLabel(copies)+" • "+statLine(result,copies),184,346,16,DARK,true);wrap(result.description(),184,373,707,19,DARK,3);
        wrap(hintText(h)+" • koszt "+h.fee()+" G",184,437,707,17,h.state()==Run.CraftState.READY?0xff347642:DARK,2);
        button("Pokaż składniki",360,467,380,43,h.firstUid()>=0||h.secondUid()>=0,true,()->selectRecipe(h));
    }
    void rivalPanel(){
        Rival r=g.rival();if(r==null){rivalOpen=false;invalidate();return;}
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(162,100,776,450,0xfff3e5c4,0xffb58746);
        centered("SPECJALNY RYWAL",550,143,24,DARK,true);centered(r.title,550,180,34,0xff8c5f28,true);
        ArrayList<Integer> ids=new ArrayList<>();for(int id:creaturePool(g.round,8))if(faction(id)==r.faction)ids.add(id);
        for(int j=0;j<Math.min(3,ids.size());j++)art.creature(c,ids.get(j),350+j*200,283,150,false,false);
        centered("Frakcja: "+r.faction.title+" • formacja: "+r.formation.title,550,365,19,DARK,true);
        wrap(r.description+" Generuje drużynę i sprzęt według tego stylu, z legalnej puli rundy.",225,398,650,18,DARK,2);
        Legendary relic=Legendary.forRival(r);
        if(relic!=null&&!g.earnedLoot(relic)){
            round(193,441,37,37,6,GOLD);art.item(c,relic.itemId,195,443,33);
            text("Nagroda: +2 G i wybór łupu "+relic.title,240,464,17,0xff347642,true);
        }else centered("Nagroda za zwycięstwo: +2 G w następnej rundzie.",550,463,18,0xff347642,true);
        button("Wróć do przygotowań",330,486,440,44,true,true,()->{rivalOpen=false;invalidate();});
    }
    void scoutPanel(){
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(90,80,920,490,0xfff3e5c4,0xffb58746);
        text("ZWIAD PRZED WALKĄ",116,121,26,DARK,true);
        button("Zamknij",856,94,128,42,true,false,()->{scoutOpen=false;scouted=null;focus=-1;invalidate();});
        if(scouted==null){
            centered("Poznaj drużynę rywala przed walką",550,208,29,DARK,true);
            wrap("Zwiadowca ujawni przeciwników, ich wyposażenie, formację i statystyki. Rywal nie zmieni się nawet po odświeżeniu sklepu. Raport będzie dostępny aż do walki.",195,260,710,21,DARK,4);
            centered("Koszt: "+g.scoutCost()+" G • bez premii do statystyk",550,381,20,0xff875b18,true);
            button("Wyślij zwiadowcę • "+g.scoutCost()+" G",320,428,460,55,g.canScout(),true,()->{if(g.buyScout()){scouted=g.scoutOpponent();changed();}else action(false);});
            return;
        }
        centered("Formacja: "+scouted.formation.title+"  •  Klasa: "+scouted.playerClass.title,550,157,18,DARK,true);
        int slots=scouted.activeSlots();float w=slots==4?207:278,step=w+10;
        for(int i=0;i<slots;i++){
            float x=116+i*step;Run.Unit u=scouted.team[i];panel(x,176,w,334,0xffdce7d2,0xff9ab297);
            text(i==0?"PRZÓD":i==slots-1?"TYŁ":"ŚRODEK "+i,x+12,199,13,DARK,true);
            if(u==null){centered("Wolne miejsce",x+w/2,340,18,DARK,false);continue;}
            Run.Stats st=scouted.stats(i);art.creature(c,u.kind,x+w/2,258,108,false,false);
            centered(u.def().name()+" ★"+u.rank(),x+w/2,316,16,DARK,true);
            centered(u.faction().title+" • "+u.def().role(),x+w/2,335,13,DARK,false);
            centered("HP "+st.hp()+"  •  ATK "+st.attack(),x+w/2,357,16,DARK,true);
            centered("Pancerz "+st.armor()+" • Osłona "+st.guard(),x+w/2,377,13,DARK,false);
            wrap(u.def().description(),x+10,399,w-20,12,DARK,2);
            int k=0;
            for(Run.Placed it:scouted.pack)if(it.owner()==i&&k<10){float a=x+10+(k%5)*37,b=430+(k/5)*34;
                round(a,b,32,32,4,ArenaArt.color(it.def().kind()));art.item(c,it.kind,a,b,32);text(""+it.rank(),a+25,b+30,10,DARK,true);k++;}
        }
        if(!scouted.talents().isEmpty()){
            wrap("Talenty rywala: "+scouted.talents().stream().map(t->t.title).collect(java.util.stream.Collectors.joining(" • ")),116,530,866,14,DARK,2);
        }else centered("Raport aktualny do walki • możesz przegrupować drużynę.",550,540,17,DARK,true);
    }
    void lootPanel(){
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(114,77,872,502,0xfff3e5c4,0xffb58746);
        text("LEGENDARNE ŁUPY",140,116,29,DARK,true);
        button("Zamknij",835,89,125,43,true,false,()->{lootOpen=false;focus=-1;invalidate();});
        List<Legendary> loot=g.pendingLoot();if(loot.isEmpty()){centered("Wszystkie łupy odebrane.",550,320,26,DARK,true);return;}
        lootIndex=Math.max(0,Math.min(loot.size()-1,lootIndex));Legendary l=loot.get(lootIndex);Item item=l.item();ActiveItem spec=ActiveItem.of(l.itemId,1);
        text("★ "+l.title,390,182,28,0xff8c5f28,true);
        text("Rywal: "+l.rival.title,393,211,17,DARK,false);
        panel(145,166,208,210,0xffe6d9bb,0xffd49a37);art.item(c,l.itemId,151,172,196);
        text("Rozmiar: "+item.shape().length+" pola",151,407,15,DARK,true);
        for(int[] cell:item.shape()){float x=172+cell[0]*28,y=418+cell[1]*28;round(x,y,25,25,4,0xffe4bd70);outline(x,y,25,25,4,0xffb58746,1);}
        wrap(statLine(item),392,249,555,20,DARK,2);
        wrap(item.description(),392,287,555,16,DARK,3);
        text("AKTYWACJA • "+spec.label(),392,361,18,0xff347642,true);
        wrap(spec.description(),392,385,555,17,DARK,4);
        centered(g.canClaimLoot(l)?"Odbierz relikt albo zamień go na złoto.":"Brak miejsca w plecaku i magazynie. Łup poczeka.",550,486,15,DARK,true);
        button("‹",140,513,50,45,lootIndex>0,false,()->{lootIndex--;invalidate();});
        centered((lootIndex+1)+"/"+loot.size(),222,541,17,DARK,true);
        button("›",257,513,50,45,lootIndex+1<loot.size(),false,()->{lootIndex++;invalidate();});
        button("Złoto +"+g.lootGold()+" G",322,513,220,45,g.lootGold()>0,false,()->{if(g.sellLoot(l)){changed();if(g.pendingLoot().isEmpty())lootOpen=false;}else action(false);});
        button("ODBIERZ RELIKT",552,513,408,45,g.canClaimLoot(l),true,()->{if(g.claimLoot(l)){
            int uid=g.nextUid-1;if(g.byId(uid)!=null){choosePack(uid);stashOpen=false;}else{stashOpen=true;chooseStored(g.storedSlotForUid(uid));}
            changed();lootOpen=false;host.notice("Odebrano legendarny relikt.");
        }else action(false);});
    }
    void talentPanel(){
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(90,65,920,525,0xfff3e5c4,0xffb58746);
        text("TALENTY WYPRAWY",114,106,28,DARK,true);
        button("Zamknij",856,80,128,42,true,false,()->{talentOpen=false;focus=-1;invalidate();});
        wrap("Punkty w rundach 2, 5, 8, 11 i 14. Wybór jest trwały w tej wyprawie. Niewydane punkty możesz zachować na później.",114,139,845,16,DARK,2);
        panel(114,180,280,385,0xffe6d9bb,0xffad9465);
        text("WYBRANE "+g.talents().size()+"/5",129,207,20,DARK,true);
        if(g.talents().isEmpty())wrap("Nie wybrano jeszcze żadnego talentu.",129,239,250,16,DARK,3);
        int j=0;for(Talent t:g.talents()){
            float y=220+j++*55;round(126,y,254,48,7,t.path.color);text(t.title,136,y+17,15,DARK,true);wrap(t.description,136,y+30,234,11,DARK,2);hit(126,y,254,48,()->host.notice(t.title+": "+t.description));
        }
        int next=Talent.nextRound(g.round);
        text(g.talentPoints()>0?"Dostępne punkty: "+g.talentPoints():next<0?"Limit punktów tej wyprawy":"Następny punkt: runda "+next,129,548,15,DARK,true);
        List<Talent> choices=g.talentChoices();
        if(choices.isEmpty()){
            centered("Brak wolnych punktów",695,324,24,DARK,true);
            wrap(next<0?"Wszystkie talenty tej wyprawy zostały wybrane.":"Wróć tutaj po rozpoczęciu kolejnej rundy z punktem.",451,363,516,19,DARK,3);
            return;
        }
        text("WYBIERZ JEDEN Z TRZECH",417,207,20,DARK,true);
        for(int i=0;i<choices.size();i++){Talent t=choices.get(i);float y=220+i*109;
            panel(415,y,568,99,0xffe6ebd0,t.path.color);round(425,y+9,12,81,4,t.path.color);
            text(t.path.title.toUpperCase(java.util.Locale.ROOT),447,y+22,12,0xff42745d,true);
            text(t.title,447,y+42,21,DARK,true);wrap(t.description,447,y+64,367,14,DARK,2);
            button("Wybierz",833,y+29,135,43,true,true,()->{action(g.chooseTalent(t));});
        }
    }
    void contractPanel(){
        hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(114,77,872,502,0xfff3e5c4,0xffb58746);
        text("KONTRAKTY KARAWANY",140,116,26,DARK,true);
        button("Zamknij",835,89,125,43,true,false,()->{contractOpen=false;focus=-1;invalidate();});
        wrap("Wybierz jedno opcjonalne zlecenie. Wpłacasz stawkę, a po zwycięstwie otrzymasz wypłatę w kolejnej rundzie (limit 20 G). Przed walką możesz zrezygnować i odzyskać stawkę.",140,146,810,15,DARK,3);
        List<Contract> options=g.contracts();
        for(int i=0;i<options.size();i++){
            Contract option=options.get(i);boolean active=g.contract==option,ready=option.ready(g);float y=208+i*102;
            panel(140,y,820,92,active?0xffd7eac6:0xffe6d9bb,active?0xff548854:0xffad9465);
            text(option.title,155,y+24,22,DARK,true);
            wrap(option.description,155,y+47,535,15,DARK,2);
            text((ready?"✓ Gotowe":"Warunek: "+Math.min(option.target,option.progress(g))+"/"+option.target)+"  •  stawka "+option.stake+" G  •  wypłata "+option.reward+" G",155,y+79,14,ready?0xff347642:0xff875b18,true);
            button(active?"Wybrano":"Przyjmij",789,y+25,151,43,!active&&g.canChooseContract(option),active,()->{action(g.chooseContract(option));});
        }
        button("Anuluj kontrakt",140,521,250,42,g.contract!=null,false,()->action(g.cancelContract()));
        centered(g.contract==null?"Bez zlecenia możesz walczyć normalnie.":"Wybrany: "+g.contract.title,551,546,15,DARK,true);
        button("Wróć",798,521,162,42,true,true,()->{contractOpen=false;focus=-1;invalidate();});
    }
    void formationMenu(){
        hits.clear();rectangle(0,0,1100,650,0xc717352b);panel(137,90,826,471,0xfff3e5c4,0xffb58746);
        text("WYBIERZ FORMACJĘ",162,128,26,DARK,true);
        button("Zamknij",824,105,112,43,true,false,()->{formationOpen=false;invalidate();});
        for(int i=0;i<Formation.values().length;i++){Formation formation=Formation.values()[i];float y=154+i*94;
            panel(163,y,774,81,g.formation==formation?0xffd1e8c3:0xffe6d9bb,0xff9ab297);
            text(formation.title,181,y+30,22,DARK,true);text(formation.description,181,y+56,17,DARK,false);
            button(g.formation==formation?"Aktywna":"Wybierz",747,y+20,171,43,true,g.formation==formation,()->{formationOpen=false;action(g.chooseFormation(formation));});
        }
    }
    void updateFrame(){
        if(g.battle==null)g.battle=BattleEngine.fight(g,g.battleSeed);
        long now=SystemClock.uptimeMillis();long interval=210/speed;
        if(now-frameStart>=interval&&battleCursor<g.battle.frames().size()-1){battleCursor++;frameStart=now;}
        if(battleCursor>=g.battle.frames().size()-1&&now-frameStart>650/speed){g.resolveBattle();changed();}
    }
    boolean fourFighters(){return g.battle.kinds()[0].length>3&&(g.battle.kinds()[0][3]>=0||g.battle.kinds()[1][3]>=0);}
    float fighterX(int side,int slot){int delta=fourFighters()?110:150;return side==0?433-slot*delta:667+slot*delta;}
    void drawFight(BattleEngine.Frame fr,boolean anim){
        header();panel(20,82,1060,46,0xd91b5144,0xffb6cfae);centered((g.rival()!=null?"★ "+g.rival().title+" • ":"")+fr.message(),550,112,fr.itemKind()>=0?19:22,CREAM,true);
        if(fr.itemKind()>=0){round(33,88,36,36,5,ArenaArt.color(ITEMS.get(fr.itemKind()).kind()));art.item(c,fr.itemKind(),35,90,32);}
        if(anim){centered("Tyk "+fr.tick()+(fr.itemKind()>=0?" • AKTYWACJA • "+(fr.itemChargesLeft()==0?"zużyty w tej walce":"odnowienie "+fr.itemCooldown()+" tyk."+(fr.itemChargesLeft()>0?" • użycia "+fr.itemChargesLeft():"")):""),550,151,15,CREAM,true);}
        for(int side=0;side<2;side++)for(int i=0;i<g.battle.kinds()[side].length;i++){int id=g.battle.kinds()[side][i];if(id<0)continue;int hp=fr.hp()[side][i],max=g.battle.maxHp()[side][i];float x=fighterX(side,i),y=323;float sprite=fourFighters()?110:168,w=sprite*.79f;
            if(anim&&fr.side()==side&&fr.actor()==i&&hp>0&&fr.itemKind()<0){float t=Math.min(1,(SystemClock.uptimeMillis()-frameStart)/(float)Math.max(1,210/speed));x+=(side==0?1:-1)*34*(float)Math.sin(t*Math.PI);}
            p.setColor(0x80243624);c.drawOval(x-w/2,402,x+w/2,424,p);
            if(fr.shields()[side][i]>0){p.setColor(0x709ad8f8);c.drawCircle(x,y,sprite*.46f,p);outline(x-sprite*.46f,y-sprite*.46f,sprite*.92f,sprite*.92f,sprite*.46f,0xff93d4fa,3);}
            if(g.battle.ranks()[side][i]>1){int rank=g.battle.ranks()[side][i];outline(x-sprite/2,y-sprite/2,sprite,sprite,sprite/2,rank==3?GOLD:0xffa7d6fa,3);}
            art.creature(c,id,x,y,sprite,side==1,hp<=0);
            if(anim&&fr.itemKind()>=0&&fr.side()==side&&fr.actor()==i){
                round(x-22,252,44,44,7,0xfff0d47a);outline(x-22,252,44,44,7,0xffffe29a,3);art.item(c,fr.itemKind(),x-20,254,40);
            }
            round(x-w/2,428,w,71,8,0xe71a473a);centered(CREATURES.get(id).name()+" ★"+g.battle.ranks()[side][i],x,448,sprite<150?10:15,CREAM,true);
            bar(x-w/2+5,455,w-10,12,hp,max,hp>0?GREEN:RED);centered(hp+" / "+max+" HP",x,485,14,CREAM,true);
            int mask=fr.effects()[side][i],nEffects=Integer.bitCount(mask),index=0;
            for(BattleEngine.Status status:BattleEngine.Status.values())if((mask&status.bit())!=0){
                float sx=x-nEffects*11.5f+index++*23;round(sx,183,22,23,4,status.color);text(status.shortName,sx+1,199,11,DARK,true);
                hit(sx-2,180,24,26,()->host.notice(status.title+": "+status.description));
            }
            if(anim&&fr.targetSide()==side&&fr.target()==i&&fr.blocked()>0)text("Osłona "+fr.blocked(),x-31,221,13,0xff9adcf4,true);
            if(anim&&fr.targetSide()==side&&fr.target()==i&&fr.damage()!=0){text((fr.damage()>0?"−":"+")+Math.abs(fr.damage()),x-15,240,30,fr.damage()>0?RED:GREEN,true);}
        }
    }
    void battle(){
        updateFrame();if(g.phase!=Run.Phase.BATTLE){result();return;}
        BattleEngine.Frame fr=g.battle.frames().get(Math.min(battleCursor,g.battle.frames().size()-1));drawFight(fr,true);
        panel(20,519,1060,110,0xe71a473a,0xffb6cfae);text("AUTOMATYCZNA WALKA",42,551,20,CREAM,true);
        bar(42,567,530,16,battleCursor+1,g.battle.frames().size(),GOLD);
        button("Tempo ×"+speed,625,543,190,60,true,false,()->{speed=speed==1?2:speed==2?4:1;invalidate();});
        button("Pomiń",831,543,228,60,true,true,()->{if(g.resolveBattle())changed();});postInvalidateOnAnimation();
    }
    void result(){
        if(g.battle!=null)drawFight(g.battle.frames().get(g.battle.frames().size()-1),false);else header();
        rectangle(0,75,1100,575,0x9a102b25);panel(286,170,528,332,0xf21d5547,GOLD);
        String title=g.phase==Run.Phase.WON?"MISTRZ ARENY!":g.phase==Run.Phase.LOST?"KONIEC WYPRAWY":g.lastOutcome>0?"ZWYCIĘSTWO!":g.lastOutcome<0?"PORAŻKA":"REMIS";
        centered(title,550,231,34,g.lastOutcome>0?GOLD:CREAM,true);centered("Wygrane "+g.wins+(g.mode==GameMode.ENDLESS?"":" / 10")+" • Życia "+g.hearts+" • Runda "+g.round,550,278,20,CREAM,true);
        wrap(g.phase==Run.Phase.RESULT?(g.rival()!=null&&g.lastOutcome>0?"Rywal pokonany! +2 G w następnej rundzie.":g.mode==GameMode.ENDLESS?"Bez końca • zagrożenie "+g.threat()+" • przygotuj następną rundę.":"Przegrupuj towarzyszy, kup wyposażenie i przygotuj następną rundę."):(g.mode.title+" • "+g.score()+" pkt • "+(g.profileRecorded?"wynik zapisany":"wynik końcowy")),326,320,450,19,CREAM,2);
        if(g.battle!=null)button("RAPORT WALKI",326,355,448,42,true,false,()->{reportOpen=true;reportPage=0;gearPage=0;focus=-1;invalidate();});
        if(g.phase==Run.Phase.RESULT&&g.currentLoot()!=null&&g.lastOutcome>0){
            panel(250,510,600,60,0xf21d5547,GOLD);art.item(c,g.currentLoot().itemId,260,516,48);
            centered("★ "+g.currentLoot().title+" • odbierz w następnej rundzie",573,547,18,GOLD,true);
        }
        if(g.contract!=null)centered(g.phase==Run.Phase.RESULT?(g.contractReward()>0?"Kontrakt: +"+g.contractReward()+" G w następnej rundzie":"Kontrakt: stawka utracona"):"Kontrakt: wyprawa zakończona",550,486,15,g.contractReward()>0?GREEN:CREAM,true);
        if(tutorial!=null){
            if(tutorial.equipmentOnly&&tutorial.step==Tutorial.Step.GEAR_REPORT)button("RAPORT EKWIPUNKU",326,407,448,60,true,true,()->{reportOpen=true;reportPage=-1;gearPage=0;tutorial.viewEquipmentReport();invalidate();});
            else button("ZAKOŃCZ TRENING",326,407,448,60,true,true,this::exitTutorial);return;
        }
        button(g.phase==Run.Phase.RESULT?"NASTĘPNA RUNDA":"MENU GŁÓWNE",326,407,448,60,true,true,()->{if(g.phase==Run.Phase.RESULT){resetSelection();int before=g.talentPoints();if(g.nextRound()){changed();if(!g.pendingLoot().isEmpty())host.notice("Legendarny łup czeka w przycisku Łup.");else if(g.talentPoints()>before)host.notice("Nowy punkt talentu! Otwórz Talenty w panelu drużyny.");}else action(false);}else{menu=true;suspend();invalidate();}});
    }
    void report(){
        if(g==null||g.battle==null){reportOpen=false;return;}
        BattleReport result=BattleReport.of(g.battle);
        rectangle(0,0,1100,650,0xe015392e);panel(24,22,1052,608,0xfff0e2bf,0xffac854c);
        text("RAPORT WALKI • "+result.ticks+" tyknięć",45,64,28,DARK,true);
        button("Ekwipunek",628,40,162,43,true,reportPage==-1,()->{reportPage=-1;gearPage=0;if(tutorial!=null)tutorial.viewEquipmentReport();focus=-1;invalidate();});
        button("Efekty",800,40,120,43,true,false,()->{guideOpen=true;invalidate();});
        button("Zamknij",930,40,120,43,true,false,()->{reportOpen=false;invalidate();});
        int perPage=11,pages=(result.log.size()+perPage-1)/perPage;
        if(reportPage==0){
            for(int side=0;side<2;side++){
                float x=42+side*508;BattleReport.Totals total=result.sides[side];
                panel(x,90,494,94,side==0?0xffdbead1:0xffebd8c6,0xffa88953);
                text(side==0?"TWOJA DRUŻYNA":"PRZECIWNIK",x+12,114,19,DARK,true);
                text("DMG "+total.damage()+"   OTRZ. "+total.received()+"   LECZ. "+total.healing()+"   BLOK "+total.blocked(),x+12,140,17,DARK,true);
                text("Efekty "+total.effects()+" • Kombinacje "+total.combos(),x+12,164,15,DARK,false);
                for(int i=0;i<g.battle.kinds()[side].length;i++){int id=g.battle.kinds()[side][i];if(id<0)continue;float y=189+i*83;BattleReport.Totals stats=result.units[side][i];
                    panel(x,y,494,78,0xffe6ebd0,0xff9aa778);art.creature(c,id,x+42,y+39,69,side==1,false);
                    text(CREATURES.get(id).name()+" ★"+g.battle.ranks()[side][i],x+87,y+21,18,DARK,true);
                    text("DMG "+stats.damage()+" • OTRZ. "+stats.received()+" • LECZ. "+stats.healing()+" • BLOK "+stats.blocked(),x+87,y+43,15,DARK,false);
                    text("Efekty "+stats.effects()+" • Kombo "+stats.combos()+" • Przedmioty "+result.itemUses[side][i],x+87,y+65,14,0xff437744,true);
                }
            }
            text("DMG: utracone HP wroga • BLOK: obrażenia przejęte przez osłonę (od 0.4).",45,528,15,DARK,false);
        }else if(reportPage==-1){
            gearReport(result);return;
        }else{
            int from=(reportPage-1)*perPage,to=Math.min(result.log.size(),from+perPage);
            text("TYK",48,112,15,DARK,true);text("ZDARZENIE",112,112,15,DARK,true);text("HP / OSŁONA",850,112,15,DARK,true);
            for(int j=from;j<to;j++){BattleEngine.Frame fr=result.log.get(j);float y=124+(j-from)*35;
                round(43,y,1000,31,5,j%2==0?0xffe7e9d1:0xffeee0c1);
                int color=fr.event()==BattleEngine.Event.COMBO?0xff9b5427:fr.side()==0?0xff347642:fr.side()==1?0xff9a5037:DARK;
                text(""+fr.tick(),48,y+21,15,DARK,true);
                if(fr.itemKind()>=0){art.item(c,fr.itemKind(),112,y+2,27);wrap(fr.message(),145,y+21,690,14,color,1);}
                else text(fr.message(),112,y+21,17,color,true);
                if(fr.damage()!=0||fr.blocked()>0)text((fr.damage()<0?"+":fr.damage()>0?"−":"")+Math.abs(fr.damage())+" HP • "+fr.blocked()+" BLOK",849,y+21,15,DARK,true);
            }
        }
        button("Podsumowanie",45,555,220,50,reportPage!=0,reportPage==0,()->{reportPage=0;invalidate();});
        button("‹",280,555,100,50,reportPage>1,false,()->{reportPage--;invalidate();});
        centered(reportPage==0?"Statystyki stw.":"Dziennik "+reportPage+"/"+pages,550,585,20,DARK,true);
        button("›",720,555,100,50,reportPage>0&&reportPage<pages,false,()->{reportPage++;invalidate();});
        button("Dziennik",835,555,207,50,reportPage==0,reportPage>0,()->{reportPage=1;invalidate();});
    }
    void gearReport(BattleReport result){
        int pages=Math.max(1,(result.gear.size()+9)/10);gearPage=Math.min(gearPage,pages-1);
        text("AKTYWACJE PRZEDMIOTÓW • rzeczywiste efekty",45,108,20,DARK,true);
        if(result.gear.isEmpty())centered("Brak aktywacji przedmiotów w tym starciu.",550,320,22,DARK,true);
        for(int index=gearPage*10;index<Math.min(result.gear.size(),(gearPage+1)*10);index++){
            BattleReport.GearTotals a=result.gear.get(index);float y=122+(index%10)*41;
            panel(43,y,1000,37,a.side()==0?0xffdbead1:0xffebd8c6,0xffa88953);
            art.item(c,a.kind(),50,y+2,33);text(a.side()==0?"TY":"AI",93,y+25,14,DARK,true);
            text(ITEMS.get(a.kind()).name(),143,y+25,17,DARK,true);
            text("Aktywacje "+a.activations()+"   DMG "+a.damage()+"   Lecz. "+a.healing()+"   Osłona +"+a.shield()+"   Zbita "+a.blocked(),476,y+25,15,DARK,false);
        }
        button("Podsumowanie",45,555,220,50,true,false,()->{reportPage=0;invalidate();});
        button("‹",280,555,100,50,gearPage>0,false,()->{gearPage--;invalidate();});
        centered("Ekwipunek "+(gearPage+1)+"/"+pages,550,585,20,DARK,true);
        button("›",720,555,100,50,gearPage+1<pages,false,()->{gearPage++;invalidate();});
        button("Dziennik",835,555,207,50,true,false,()->{reportPage=1;invalidate();});
    }
    boolean tutorialDrag(Run.Placed item){return tutorial==null||tutorial.canDrag(item);}
    void highlight(float x,float y,float w,float h){outline(x,y,w,h,7,GOLD,5);}
    void guideShop(){
        if(tutorial.forgeOnly&&tutorial.step==Tutorial.Step.FINISH){
            hits.clear();rectangle(0,0,1100,650,0xd017352b);panel(200,111,700,432,0xfff3e5c4,0xffb58746);
            centered("UDAŁO SIĘ POŁĄCZYĆ!",550,163,32,DARK,true);art.item(c,18,466,187,168);
            centered("Żarowe ostrze",550,383,26,DARK,true);
            wrap("+6 ataku i podpalenie wrogów. Efekt dostaje stworzenie przypisane do strefy, w której znajduje się ostrze. Trening nie zmienia Twojej gry.",242,414,616,18,DARK,3);
            button("WRÓĆ DO RECEPTUR",300,480,500,44,true,true,this::exitTutorial);return;
        }
        // Retain only the lesson's valid actions. This avoids a player selling or
        // rerolling away a required ingredient and works with controller navigation.
        ArrayList<RectF> allowed=new ArrayList<>();allowed.add(new RectF(960,17,1070,62));
        switch(tutorial.step){
            case RECRUIT: allowed.add(new RectF(138,370,269,402));highlight(137,369,133,34);break;
            case BUY_RUNE: allowed.add(new RectF(138,496,269,528));highlight(137,495,133,34);break;
            case MOVE_RUNE:
                Run.Placed rune=tutorial.rune();if(rune!=null){float s=cellSize(),l=packLeft();RectF from=new RectF(l+rune.x*s,BY+rune.y*s,l+(rune.x+1)*s,BY+(rune.y+1)*s);
                    RectF to=new RectF(l+s,BY+s,l+2*s,BY+2*s);allowed.add(from);allowed.add(to);
                    highlight(from.left+2,from.top+2,s-4,s-4);highlight(to.left+2,to.top+2,s-4,s-4);}break;
            case CRAFT:
                for(Run.Placed it:g.pack)for(int[] a:it.cells()){float s=cellSize(),x=packLeft()+(it.x+a[0])*s,y=BY+(it.y+a[1])*s;allowed.add(new RectF(x,y,x+s,y+s));highlight(x+2,y+2,s-4,s-4);}
                allowed.add(new RectF(740,568,900,611));highlight(738,566,164,47);break;
            case MERGE:
                for(int i=0;i<2;i++)if(g.offers[i]!=null){float x=138+257*i;allowed.add(new RectF(x,370,x+131,402));highlight(x-1,369,133,34);}break;
            case FREEZE: allowed.add(new RectF(297,370,389,402));highlight(296,369,94,34);break;
            case FIGHT: allowed.add(new RectF(274,568,555,624));highlight(273,567,283,58);break;
            case GEAR_MOVE:case GEAR_LINK:{
                Run.Placed item=tutorial.step==Tutorial.Step.GEAR_MOVE?tutorial.blade():tutorial.rune();
                if(item!=null){float s=cellSize(),l=packLeft();for(int[] a:item.cells()){
                    float x=l+(item.x+a[0])*s,y=BY+(item.y+a[1])*s;allowed.add(new RectF(x,y,x+s,y+s));highlight(x+2,y+2,s-4,s-4);}
                    int targetY=tutorial.step==Tutorial.Step.GEAR_MOVE?0:1;float x=l+2*s,y=BY+targetY*s;allowed.add(new RectF(x,y,x+s,y+s));highlight(x+2,y+2,s-4,s-4);
                    if(tutorial.step==Tutorial.Step.GEAR_MOVE)highlight(x+2,y+s+2,s-4,s-4);
                }break;
            }
            case GEAR_ROTATE:{
                Run.Placed item=tutorial.blade();if(item!=null)for(int[] a:item.cells()){float s=cellSize(),x=packLeft()+(item.x+a[0])*s,y=BY+(item.y+a[1])*s;allowed.add(new RectF(x,y,x+s,y+s));}
                allowed.add(new RectF(585,568,730,611));highlight(583,566,149,47);break;
            }
            case GEAR_INFO:{
                Run.Placed item=tutorial.rune();if(item!=null){float s=cellSize(),x=packLeft()+item.x*s,y=BY+item.y*s;allowed.add(new RectF(x,y,x+s,y+s));highlight(x+2,y+2,s-4,s-4);}
                allowed.add(new RectF(937,500,995,528));highlight(935,498,62,32);break;
            }
            case GEAR_FIGHT:allowed.add(new RectF(274,568,555,624));highlight(273,567,283,58);break;
            case GEAR_REPORT:case GEAR_FINISH:break;
            case FINISH:break;
        }
        hits.removeIf(h->{for(RectF r:allowed)if(r.contains(h.rect().centerX(),h.rect().centerY()))return false;return true;});
    }
    void clearDrag(){dragUid=dragOffer=dragStored=-1;dragged=false;}
    boolean dragActive(){return dragUid>0||dragOffer>=0||dragStored>=0;}
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;int k=e.getActionMasked();
        if(k==MotionEvent.ACTION_DOWN){
            requestFocus();downX=x;downY=y;clearDrag();
            if(!menu&&g!=null&&g.phase==Run.Phase.SHOP&&!recipesOpen&&!formationOpen&&!rivalOpen&&!contractOpen&&!talentOpen&&!lootOpen&&!scoutOpen&&!adviceOpen&&!affinityOpen&&itemDetailKind<0){
                if(inPack(x,y)){Run.Placed it=g.itemAt(cellX(x),cellY(y));if(it!=null&&tutorialDrag(it)){dragUid=it.uid;grabX=cellX(x)-it.x;grabY=cellY(y)-it.y;}}
                else if(tutorial==null){int i=offerCard(x,y,true);if(i>=0){if(stashOpen&&g.stored(i)!=null)dragStored=i;else if(!stashOpen&&g.offers[i]!=null){dragOffer=i;dragRot=selectedOffer==i?offerRot:0;}}}
            }return true;
        }
        if(k==MotionEvent.ACTION_MOVE&&dragActive()){
            if(Math.hypot(x-downX,y-downY)>8)dragged=true;dragX=x;dragY=y;if(dragged)invalidate();return true;
        }
        if(k==MotionEvent.ACTION_UP){focus=-1;
            if(dragged&&dragActive()){
                if(dragUid>0){Run.Placed it=g.byId(dragUid);if(it!=null){
                    choosePack(it.uid);
                    if(inPack(x,y)&&(tutorial==null||tutorial.canDrop(it,cellX(x)-grabX,cellY(y)-grabY))){
                        Run.Placed target=g.itemAt(cellX(x),cellY(y));if(tutorial==null&&target!=null&&g.canMergeItems(it.uid,target.uid))mergeUpgrade(it.uid,target.uid);
                        else action(g.move(it.uid,cellX(x)-grabX,cellY(y)-grabY,it.rot));}
                    else if(tutorial==null){int slot=stashOpen?offerCard(x,y,false):STASH_TARGET.contains(x,y)?g.freeStash():-2;if(slot!=-2&&(!stashOpen||slot>=0))stashSelected(slot);}
                }}else if(dragOffer>=0&&g.offers[dragOffer]!=null){
                    Run.Offer o=g.offers[dragOffer];chooseOffer(dragOffer);offerRot=dragRot;
                    if(o.creature){int slot=teamSlot(x,y);if(slot>=0){if(g.buyCreatureAt(dragOffer,slot)){selectedOffer=-1;selectedUnit=slot;changed();}else action(false);}}
                    else if(inPack(x,y)){Run.Placed target=g.itemAt(cellX(x),cellY(y));int uid=target!=null&&g.canUpgradeOffer(dragOffer,target.uid)?target.uid:g.nextUid;
                        if(g.buyItemAt(dragOffer,cellX(x),cellY(y),dragRot)){choosePack(uid);changed();}else action(false);}
                    else if(STASH_TARGET.contains(x,y)){if(g.buyToStash(dragOffer,g.freeStash(),dragRot)){selectedOffer=-1;changed();host.notice("Kupiono do magazynu.");}else action(false);}
                }else if(dragStored>=0&&g.stored(dragStored)!=null){
                    Run.Stored it=g.stored(dragStored);chooseStored(dragStored);
                    if(inPack(x,y)){Run.Placed target=g.itemAt(cellX(x),cellY(y));if(target!=null&&g.canMergeItems(it.uid(),target.uid))mergeUpgrade(it.uid(),target.uid);
                        else if(g.placeStored(dragStored,cellX(x),cellY(y),it.rot())){choosePack(it.uid());changed();}else action(false);}
                    else{int slot=offerCard(x,y,false);Run.Stored target=g.stored(slot);if(target!=null&&g.canMergeItems(it.uid(),target.uid()))mergeUpgrade(it.uid(),target.uid());else if(slot>=0&&g.swapStored(dragStored,slot)){selectedStored=slot;changed();}}
                }
                clearDrag();invalidate();performClick();return true;
            }
            clearDrag();for(Hit h:new ArrayList<>(hits))if(h.rect().contains(x,y)){h.action().run();performClick();break;}return true;
        }
        if(k==MotionEvent.ACTION_CANCEL){clearDrag();invalidate();}return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int key,KeyEvent e){if(hits.isEmpty())return super.onKeyDown(key,e);
        switch(key){case KeyEvent.KEYCODE_DPAD_RIGHT:case KeyEvent.KEYCODE_DPAD_DOWN:focus=(focus+1)%hits.size();invalidate();return true;case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_DPAD_UP:focus=Math.floorMod(focus-1,hits.size());invalidate();return true;case KeyEvent.KEYCODE_BUTTON_A:case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:if(focus>=0&&focus<hits.size())hits.get(focus).action().run();return true;case KeyEvent.KEYCODE_BUTTON_B:back();return true;default:return super.onKeyDown(key,e);}}
}






