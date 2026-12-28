package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.BattleEngine.*;
import static pl.packbound.arena.Catalog.*;

public final class ActiveItemTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run team(int kind,int... items){Run r=TacticalTest.team(kind,items);r.battleRules=Run.CURRENT_RULES;return r;}
    static Run sturdy(int kind,int... items){Run r=TacticalTest.sturdy(kind,items);r.battleRules=Run.CURRENT_RULES;return r;}
    static List<Frame> events(Result r,int side,int item){return r.frames().stream().filter(f->f.event()==Event.ITEM&&f.side()==side&&f.itemKind()==item).toList();}
    static boolean has(Result r,int side,int item){return !events(r,side,item).isEmpty();}
    static void equivalent(Result a,Result b){
        check(a.outcome()==b.outcome()&&a.frames().size()==b.frames().size()&&Arrays.deepEquals(a.kinds(),b.kinds()),"replay shape");
        for(int i=0;i<a.frames().size();i++){Frame x=a.frames().get(i),y=b.frames().get(i);
            check(x.tick()==y.tick()&&x.event()==y.event()&&x.itemUid()==y.itemUid()&&x.itemKind()==y.itemKind()&&x.itemCooldown()==y.itemCooldown()&&x.itemChargesLeft()==y.itemChargesLeft()&&x.message().equals(y.message())&&x.damage()==y.damage()&&x.blocked()==y.blocked()&&Arrays.deepEquals(x.hp(),y.hp())&&Arrays.deepEquals(x.shields(),y.shields())&&Arrays.deepEquals(x.effects(),y.effects()),"replay event "+i);}
    }
    static void conservation(Result result){
        BattleReport rep=BattleReport.of(result);Frame start=result.frames().get(0),end=result.frames().get(result.frames().size()-1);
        for(int side=0;side<2;side++){
            int lost=Arrays.stream(start.hp()[side]).sum()-Arrays.stream(end.hp()[side]).sum();check(lost==rep.sides[side].received()-rep.sides[side].healing(),"HP conservation");
            int s=side;List<Frame> events=result.frames().stream().filter(f->f.event()==Event.ITEM&&f.side()==s).toList();
            check(events.size()==Arrays.stream(rep.itemUses[s]).sum(),"activation count per unit");
            List<BattleReport.GearTotals> totals=rep.gear.stream().filter(t->t.side()==s).toList();
            check(totals.stream().mapToInt(BattleReport.GearTotals::activations).sum()==events.size(),"report activation count");
            check(totals.stream().mapToInt(BattleReport.GearTotals::damage).sum()==events.stream().mapToInt(f->Math.max(0,f.damage())).sum(),"report damage");
            check(totals.stream().mapToInt(BattleReport.GearTotals::healing).sum()==events.stream().mapToInt(f->Math.max(0,-f.damage())).sum(),"report healing");
            Set<String> ownerTicks=new HashSet<>();Map<Integer,Integer> uses=new HashMap<>();
            for(Frame f:events){check(ownerTicks.add(f.actor()+":"+f.tick()),"max 1 activation/owner/tick");check(f.itemUid()>0&&f.itemCooldown()>=5,"metadata");
                uses.merge(f.itemUid(),1,Integer::sum);
                if(f.itemKind()==2)check(uses.get(f.itemUid())<=1&&f.itemChargesLeft()==0,"food not consumed repeatedly");
                if(f.itemKind()==1)check(uses.get(f.itemUid())<=2,"shield limited");
            }
        }
        check(result.frames().stream().allMatch(f->Arrays.stream(f.hp()).flatMapToInt(Arrays::stream).allMatch(n->n>=0)&&Arrays.stream(f.shields()).flatMapToInt(Arrays::stream).allMatch(n->n>=0&&n<=18)),"safe HP and shield");
    }
    public static void main(String[] args)throws Exception{
        for(int k=0;k<ITEMS.size();k++){ActiveItem one=ActiveItem.of(k,1),three=ActiveItem.of(k,4);
            check(one.kind()==ITEMS.get(k).kind()&&one.power()>0&&one.cooldown()>one.firstReady()&&one.firstReady()>=2,"spec "+k);
            check(three.power()>=one.power()&&!one.description().isBlank(),"rank "+k);}
        Run blade=team(0,0,5,2,2,2,2),target=sturdy(4);
        Result attack=BattleEngine.fight(blade,target,123);
        check(has(attack,0,0),"weapon attack");check(has(attack,0,5),"adjacent tool");
        check(events(attack,0,5).stream().anyMatch(f->f.message().contains("Tępe ostrze")),"tool accelerates real neighbor");
        check(events(attack,0,0).get(0).tick()==ActiveItem.of(0,1).firstReady(),"first attack timer");
        conservation(attack);
        Run isolated=team(0,0,5,2,2);Run.Placed tool=isolated.pack.get(1);check(isolated.move(tool.uid,0,6,0),"move tool away");
        Result none=BattleEngine.fight(isolated,target,123);check(!has(none,0,5),"no tool without neighbor");
        Run shield=team(10,1,2,2,2,2,2);Result protectedFight=BattleEngine.fight(shield,sturdy(1),5);
        check(has(protectedFight,0,1),"reactive shield");check(events(protectedFight,0,1).stream().allMatch(f->f.shields()[0][0]>0),"actual shield");
        check(BattleReport.of(protectedFight).gear.stream().anyMatch(a->a.side()==0&&a.kind()==1&&a.shield()>0),"actual generated shield report");
        check(has(protectedFight,0,2),"food heals");check(events(protectedFight,0,2).stream().allMatch(f->f.damage()<0),"actual HP recovery");conservation(protectedFight);
        Run potion=team(0,3,2,2,2,2,2,2);Result cured=BattleEngine.fight(potion,sturdy(5),11);
        check(has(cured,0,3),"herb fires");check(events(cured,0,3).stream().anyMatch(f->f.message().contains("oczyszcza")),"herb cleanses");conservation(cured);
        Result arcane=BattleEngine.fight(team(0,4,2,2,2,2),sturdy(4),9);
        check(has(arcane,0,4),"rune fires");check(events(arcane,0,4).stream().anyMatch(f->f.damage()>=2||f.blocked()>0),"armor piercing pulse");conservation(arcane);
        Run inactive=team(0,0);inactive.pack.clear();int u=inactive.nextUid++;inactive.pack.add(new Run.Placed(u,4,2,0,0));inactive.stash[0]=new Run.Stored(inactive.nextUid++,0,0);
        Result deadZone=BattleEngine.fight(inactive,target,23);check(deadZone.frames().stream().noneMatch(f->f.event()==Event.ITEM&&f.side()==0),"stash and empty zone inactive");
        Run old=CraftingTest.legacy("v10-battle");check(old.battleRules==8&&old.scoutSeed==old.battleSeed&&old.battle.outcome()==-1&&old.battle.frames().size()==30,"legacy 0.10 fixture");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{0,8,21,-1},{29,2,24,-1}})&&old.battle.frames().stream().noneMatch(f->f.event()==Event.ITEM),"old combat exact");
        equivalent(old.battle,RunSave.decode(RunSave.encode(old)).battle);
        Run newRun=new Run(934);newRun.pick(0);newRun.round=4;newRun.gold=20;newRun.team[1]=new Run.Unit(8);newRun.pack.add(new Run.Placed(newRun.nextUid++,5,0,2,0));
        check(newRun.buyScout()&&newRun.startBattle(),"scout active item battle");
        Run newSaved=RunSave.decode(RunSave.encode(newRun));check(newSaved.battleRules==Run.CURRENT_RULES,"new version");equivalent(newRun.battle,newSaved.battle);conservation(newSaved.battle);
        System.out.println("PASS "+checks+" active item timing, adjacency, actual effects, reports and legacy replay checks");
    }
}
