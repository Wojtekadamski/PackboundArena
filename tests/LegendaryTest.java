package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;
import static pl.packbound.arena.BattleEngine.*;

public final class LegendaryTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run team(int kind,int... items){Run r=TacticalTest.team(kind,items);r.battleRules=Run.CURRENT_RULES;return r;}
    static Run sturdy(int kind,int... items){Run r=TacticalTest.sturdy(kind,items);r.battleRules=Run.CURRENT_RULES;return r;}
    static Run reload(Run r)throws Exception{byte[] s=RunSave.encode(r);Run q=RunSave.decode(s);check(Arrays.equals(s,RunSave.encode(q)),"stable save");return q;}
    static Run rivalRun(Rival rival){
        for(int i=1;i<100;i++){Run r=new Run(i);r.configure(GameMode.ENDLESS,Difficulty.NORMAL,0,i,false);r.pick(0);r.round=4;r.gold=6;if(r.rival()==rival)return r;}
        throw new AssertionError("rival");
    }
    static void outcome(Run r,int outcome){
        check(r.startBattle(),"start");Result b=r.battle;r.battle=new Result(outcome,b.kinds(),b.ranks(),b.maxHp(),b.frames());check(r.resolveBattle(),"resolve");
    }
    static List<Frame> events(Result b,int id){return b.frames().stream().filter(f->f.event()==Event.ITEM&&f.side()==0&&f.itemKind()==id).toList();}
    static void checkReport(Result b,int id){
        List<Frame> events=events(b,id);check(!events.isEmpty(),"activated relic "+id);
        BattleReport rep=BattleReport.of(b);BattleReport.GearTotals totals=rep.gear.stream().filter(a->a.side()==0&&a.kind()==id).findFirst().orElseThrow();
        check(totals.activations()==events.stream().map(f->f.tick()+":"+f.itemUid()).distinct().count(),"multi-target counts once");
        check(totals.healing()==events.stream().mapToInt(f->Math.max(0,-f.damage())).sum(),"real heal");check(totals.damage()==events.stream().mapToInt(f->Math.max(0,f.damage())).sum(),"real damage");
        for(int side=0;side<2;side++){
            int lost=Arrays.stream(b.frames().get(0).hp()[side]).sum()-Arrays.stream(b.frames().get(b.frames().size()-1).hp()[side]).sum();
            check(lost==rep.sides[side].received()-rep.sides[side].healing(),"HP conservation");
        }
    }
    static Run strongRival(){
        Run r=new Run(6);r.pick(0);r.round=4;r.gold=4;r.team[0]=new Run.Unit(22);r.team[1]=new Run.Unit(25);r.team[2]=new Run.Unit(29);
        for(Run.Unit u:r.team)if(u!=null)u.copies=5;r.peakRank=3;r.pack.clear();
        for(int slot=0;slot<3;slot++){int x=slot*2;r.pack.add(new Run.Placed(r.nextUid++,6,x,0,0,4));r.pack.add(new Run.Placed(r.nextUid++,2,x+1,0,0,4));r.pack.add(new Run.Placed(r.nextUid++,4,x+1,1,0,4));}
        return r;
    }
    public static void main(String[] args)throws Exception{
        check(ITEMS.size()==54&&Legendary.values().length==6,"54 items and six relics");
        for(Legendary l:Legendary.values()){
            check(legendary(l.itemId)&&Legendary.forRival(l.rival)==l&&Legendary.forItem(l.itemId)==l&&!craftOnly(l.itemId),"unique mapping");
            Run r=rivalRun(l.rival);check(r.pendingLoot().isEmpty()&&!r.earnedLoot(l),"unearned");int count=r.pack.size();
            outcome(r,1);check(r.phase==Run.Phase.RESULT&&r.currentLoot()==l&&r.pendingLoot().equals(List.of(l))&&r.earnedLoot(l)&&r.pack.size()==count,"reward recorded, battle pack unchanged");
            check(!r.claimLoot(l)&&!r.sellLoot(l),"no mutation during replay");
            r=reload(r);check(r.nextRound()&&r.pendingLoot().contains(l),"reward next shop");
            check(r.canClaimLoot(l)&&r.claimLoot(l)&&!r.claimLoot(l)&&!r.sellLoot(l),"one claim only");
            check(r.hasPackKind(l.itemId)&&r.pendingLoot().isEmpty(),"owned relic");r=reload(r);
            Run.Placed p=r.pack.stream().filter(x->x.kind==l.itemId).findFirst().orElseThrow();
            check(p.copies==1&&r.sellItem(p.uid),"can sell owned relic (worth less than direct cash)");
            r.round=28;check(r.rival()==l.rival,"repeat rival");outcome(r,1);check(r.pendingLoot().isEmpty(),"no duplicate after sale");
            Run failure=rivalRun(l.rival);outcome(failure,-1);check(failure.pendingLoot().isEmpty(),"loss no reward");
            failure=rivalRun(l.rival);outcome(failure,0);check(failure.pendingLoot().isEmpty(),"draw no reward");
        }
        Run full=rivalRun(Rival.MOSS_CIRCLE);Legendary heart=Legendary.FOREST_HEART;outcome(full,1);full.nextRound();
        full.pack.clear();for(int x=0;x<full.cols;x++)for(int y=0;y<full.rows;y++)full.pack.add(new Run.Placed(full.nextUid++,2,x,y,0));
        for(int i=0;i<Run.STASH_SLOTS;i++)full.stash[i]=new Run.Stored(full.nextUid++,2,0);
        byte[] before=RunSave.encode(full);check(!full.canClaimLoot(heart)&&!full.claimLoot(heart)&&Arrays.equals(before,RunSave.encode(full)),"both full atomic");
        full=reload(full);check(full.sellStored(0)&&full.claimLoot(heart)&&full.stored(0).kind()==48,"stash fallback");full=reload(full);
        check(full.earnedLoot(heart)&&full.pendingLoot().isEmpty(),"stash persists");
        Run cash=rivalRun(Rival.ASH_CREW);outcome(cash,1);cash.nextRound();cash.gold=17;
        check(cash.lootGold()==3&&cash.sellLoot(Legendary.PHOENIX_CROWN)&&cash.gold==20&&!cash.sellLoot(Legendary.PHOENIX_CROWN),"cash cap/once");
        Run real=strongRival();check(real.rival()==Rival.MOSS_CIRCLE&&real.startBattle()&&real.battle.outcome()==1&&real.resolveBattle()&&real.pendingLoot().contains(heart),"actual winning match grants loot");
        real=reload(real);check(real.battle.outcome()==1&&real.nextRound()&&real.claimLoot(heart),"actual replay and claim");
        for(int i=0;i<100;i++){
            Run r=new Run(i+1);r.pick(0);r.round=8;r.gold=20;check(r.reroll(),"reroll");
            for(Run.Offer o:r.offers)check(o.creature||!legendary(o.kind),"no relic in shop");
            Run enemy=TacticalAI.opponent(12,i+1,11,Difficulty.NORMAL,GameMode.ENDLESS,Rival.ASH_CREW);check(enemy.pack.stream().noneMatch(p->legendary(p.kind)),"no ordinary AI relic");
        }
        Run forged=new Run(99);forged.pick(0);forged.gold=20;forged.offers[2]=new Run.Offer(false,48);check(!forged.buy(2),"injected shop blocked");
        Result fire=BattleEngine.fight(team(0,49,2,2,2),sturdy(4),13);checkReport(fire,49);
        check(fire.frames().stream().anyMatch(f->f.event()==Event.STATUS&&f.side()==0&&f.message().contains("Podpalenie")),"phoenix burns");
        Run forest=team(0,48,2,2,2,2);check(forest.stats(0).regeneration()>=2,"forest passive");Result heal=BattleEngine.fight(forest,sturdy(1),15);checkReport(heal,48);check(events(heal,48).stream().allMatch(f->f.damage()<0),"forest heals");
        Run tide=team(0,50,2,2,2,2,2);tide.team[1]=new Run.Unit(8);Result wave=BattleEngine.fight(tide,sturdy(25),17);checkReport(wave,50);
        check(events(wave,50).stream().allMatch(f->f.damage()<0)&&events(wave,50).stream().mapToInt(Frame::tick).distinct().count()<=2,"limited wave");
        Run sky=team(0,51,2,2,2,2);sky.team[1]=new Run.Unit(4);Result breeze=BattleEngine.fight(sky,sturdy(4),18);checkReport(breeze,51);check(events(breeze,51).stream().anyMatch(f->f.message().contains("przyspiesza ataki")),"feather speeds");
        Result astral=BattleEngine.fight(team(0,52,2,2,2),sturdy(4),19);checkReport(astral,52);check(astral.frames().stream().anyMatch(f->f.event()==Event.STATUS&&f.side()==0&&f.message().contains("Osłabienie")),"prism marks");
        Run clock=team(0,53,4,4,2,2,2,2);Result gears=BattleEngine.fight(clock,sturdy(4),20);checkReport(gears,53);check(events(gears,53).stream().anyMatch(f->f.message().contains("przyspiesza")),"clock neighbors");
        Map<Integer,Long> perTick=new HashMap<>();for(Frame f:events(gears,53))perTick.merge(f.tick(),1L,Long::sum);check(perTick.values().stream().allMatch(n->n<=2),"max two neighbors");
        Run old=CraftingTest.legacy("v12-battle");check(old.battleRules==10&&old.battle.outcome()==1&&old.battle.frames().size()==31&&old.talents().equals(List.of(Talent.VITALITY))&&old.pendingLoot().isEmpty(),"v12 save and replay");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{0,8,-1,-1},{22,34,-1,-1}}),"prior AI preserved");
        System.out.println("PASS "+checks+" legendary rewards, unique loot, all six effects, report and legacy replay checks");
    }
}
