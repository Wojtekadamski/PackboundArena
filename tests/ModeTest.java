package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class ModeTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run start(GameMode m,Difficulty d,long id,long day,boolean alt){
        Run r=new Run(id);check(r.configure(m,d,day,id,alt),"configure");check(r.pick(0),"pick");return r;
    }
    static Run terminal(GameMode m,Difficulty d,long id,long day,int round,int wins,boolean won){
        Run r=start(m,d,id,day,true);r.round=round;r.wins=wins;r.phase=won?Run.Phase.WON:Run.Phase.LOST;r.craftCount=6;r.peakRank=3;r.cols=8;return r;
    }
    static void roundTrip(Run r)throws Exception{Run q=RunSave.decode(RunSave.encode(r));check(Arrays.equals(RunSave.encode(r),RunSave.encode(q)),"roundtrip");}
    static boolean sim(int seed,Difficulty d){
        Run r=start(GameMode.STANDARD,d,seed,0,false);
        while(r.phase==Run.Phase.SHOP){
            if(r.canExpandTeam())r.expandTeam();
            if(r.round>=4)r.chooseFormation(Formation.VANGUARD);
            for(int tries=0;tries<8&&r.gold>=2;tries++){
                boolean purchased=false;for(int i=0;i<4;i++){Run.Offer o=r.offers[i];if(o!=null&&(o.creature||r.upgradeTarget(o.kind)>=0||r.firstFit(o.kind)!=null)&&r.buy(i)){purchased=true;break;}}
                if(!purchased&&!r.reroll())break;
            }
            for(Run.Placed it:new ArrayList<>(r.pack)){
                int owner=it.uid%Math.max(1,r.units());if(r.team[owner]==null)continue;boolean moved=false;
                for(int x=owner*2;x<owner*2+2&&!moved;x++)for(int y=0;y<r.rows;y++)if(r.move(it.uid,x,y,it.rot)){moved=true;break;}
            }
            check(r.startBattle()&&r.resolveBattle(),"simulated result");if(r.phase==Run.Phase.RESULT)r.nextRound();
        }
        check(r.terminal(),"finished");return r.phase==Run.Phase.WON;
    }
    public static void main(String[] args)throws Exception{
        for(Difficulty d:Difficulty.values()){
            Run r=start(GameMode.STANDARD,d,99,0,false);check(r.gold==d.startGold&&r.difficulty==d,"difficulty gold");roundTrip(r);
            Run a=TacticalAI.opponent(6,123,6,d,GameMode.STANDARD);
            check(a.activeSlots()==(6>=d.slotRound?4:3),"difficulty opponent slots");
        }
        Run dailyA=start(GameMode.DAILY,Difficulty.EASY,101,21000,true),dailyB=start(GameMode.DAILY,Difficulty.NIGHTMARE,102,21000,false);
        check(dailyA.difficulty==Difficulty.NORMAL&&dailyB.difficulty==Difficulty.NORMAL&&!dailyA.alternateStarters,"daily fixed fairness");
        check(dailyA.rng==dailyB.rng&&dailyA.runId!=dailyB.runId,"daily seed independent of request");
        for(int i=0;i<Run.OFFERS;i++)check(dailyA.offers[i].kind==dailyB.offers[i].kind,"daily offers identical");
        check(dailyA.startBattle()&&dailyB.startBattle()&&dailyA.battleSeed==dailyB.battleSeed,"daily opponent seed");
        check(Arrays.deepEquals(dailyA.battle.kinds(),dailyB.battle.kinds())&&dailyA.battle.outcome()==dailyB.battle.outcome(),"daily fight deterministic");
        roundTrip(dailyA);
        check(GameMode.dailySeed(21000)!=GameMode.dailySeed(21001),"new day new seed");
        Run ranked=start(GameMode.RANKED,Difficulty.EASY,103,0,true);check(ranked.difficulty==Difficulty.HARD&&!ranked.alternateStarters,"local rank fair");
        Run alt=new Run(104);check(alt.configure(GameMode.STANDARD,Difficulty.NORMAL,0,104,true)&&alt.pick(12),"alternate starter unlocked");
        Run locked=new Run(105);check(!locked.pick(12),"locked starter blocked");
        Run e=start(GameMode.ENDLESS,Difficulty.NORMAL,106,0,false);e.round=20;e.wins=10;e.hearts=5;check(e.threat()==2,"endless threat");
        check(e.startBattle(),"endless battle");BattleEngine.Result original=e.battle;
        e.battle=new BattleEngine.Result(1,original.kinds(),original.ranks(),original.maxHp(),original.frames());
        check(e.resolveBattle()&&e.phase==Run.Phase.RESULT&&e.wins==11,"endless not limited by win target");
        check(e.nextRound()&&e.round==21,"endless next floor");roundTrip(e);
        Run normalAI=TacticalAI.opponent(20,54,6,Difficulty.NORMAL,GameMode.STANDARD),endlessAI=TacticalAI.opponent(20,54,6,Difficulty.NORMAL,GameMode.ENDLESS);
        check(endlessAI.threat()==2&&normalAI.threat()==0,"AI ramp");
        Run legacy=CraftingTest.legacy("v5-battle");
        check(legacy.battleRules==5&&legacy.battle.outcome()==-1&&legacy.battle.frames().size()==17,"v5 replay");
        check(Arrays.deepEquals(legacy.battle.kinds(),new int[][]{{0,25,8,15},{16,5,15,26}}),"v5 opponent preserved");roundTrip(legacy);
        Profile p=new Profile();check(!p.record(ranked),"unfinished no progression");
        Run winner=terminal(GameMode.STANDARD,Difficulty.HARD,1001,0,10,10,true);
        check(p.record(winner)&&!p.record(winner),"record idempotence");
        check(p.completed()==1&&p.victories()==1&&p.totalWins()==10&&p.alternateStarters(),"progress and unlock");
        check(p.unlocked(Profile.Achievement.FORGER)&&p.unlocked(Profile.Achievement.EVOLUTION)&&p.unlocked(Profile.Achievement.SQUAD)&&p.unlocked(Profile.Achievement.VETERAN),"achievements");
        Profile q=ProfileSave.decode(ProfileSave.encode(p));check(q.seen(winner.runId)&&!q.record(winner)&&q.alternateStarters(),"persistent no duplication");
        check(Arrays.equals(ProfileSave.encode(q),ProfileSave.encode(p)),"stable profile");
        Run d1=terminal(GameMode.DAILY,Difficulty.NORMAL,1002,21000,16,6,false),d2=terminal(GameMode.DAILY,Difficulty.NORMAL,1003,21000,11,10,true);
        check(q.record(d1)&&q.record(d2)&&q.dailyBest(21000)==d2.score(),"daily best");
        check(q.leaderboard(GameMode.DAILY,Difficulty.NORMAL).size()==1,"one best per date");
        check(q.record(terminal(GameMode.ENDLESS,Difficulty.NORMAL,1004,0,22,17,false))&&q.bestEndless()==22&&q.unlocked(Profile.Achievement.SURVIVOR),"endless record");
        for(int i=0;i<6;i++)q.record(terminal(GameMode.STANDARD,Difficulty.NORMAL,2000+i,0,12,4+i,false));
        List<Profile.Entry> top=q.leaderboard(GameMode.STANDARD,Difficulty.NORMAL);check(top.size()==3&&top.get(0).score()>top.get(1).score(),"top 3 ordered");
        byte[] bad=ProfileSave.encode(q);bad[bad.length-1]^=1;boolean rejected=false;try{ProfileSave.decode(bad);}catch(Exception ex){rejected=true;}check(rejected,"profile CRC");
        check(ProfileSave.decode(ProfileSave.encode(new Profile())).completed()==0,"empty profile");
        int[] won=new int[4];for(Difficulty d:Difficulty.values())for(int i=1;i<=16;i++)if(sim(i,d))won[d.ordinal()]++;
        check(won[0]>won[3],"easy vs nightmare balance");
        System.out.println("PASS "+checks+" modes, difficulty, daily, endless, profile, unlock and replay checks; wins /16 "+Arrays.toString(won));
    }
}


