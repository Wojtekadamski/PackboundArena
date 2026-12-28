package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;
import static pl.packbound.arena.BattleEngine.*;

public final class TacticalTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run team(int kind,int... items){
        Run r=new Run(198);r.pick(0);r.battleRules=4;r.team[0]=new Run.Unit(kind);r.pack.clear();r.rows=7;
        for(int item:items){int[] p=r.firstFit(item);if(p==null)throw new AssertionError("fixture no fit");r.pack.add(new Run.Placed(r.nextUid++,item,p[0],p[1],p[2]));}
        return r;
    }
    static Run sturdy(int kind,int... items){
        Run r=team(kind,items);
        for(int x=0;x<2;x++)for(int y=0;y<r.rows;y++)if(r.canPlace(2,x,y,0,-1))r.pack.add(new Run.Placed(r.nextUid++,2,x,y,0));
        return r;
    }
    static boolean event(Result r,Event e,String name){return r.frames().stream().anyMatch(f->f.event()==e&&f.message().contains(name));}
    static void conservation(Result r){
        BattleReport rep=BattleReport.of(r);Frame start=r.frames().get(0),end=r.frames().get(r.frames().size()-1);
        for(int s=0;s<2;s++){
            int lost=Arrays.stream(start.hp()[s]).sum()-Arrays.stream(end.hp()[s]).sum();
            check(lost==rep.sides[s].received()-rep.sides[s].healing(),"conserve HP");
            check(rep.sides[s].damage()==rep.sides[1-s].received(),"damage mirrors received");
            int side=s;check(rep.sides[s].blocked()==r.frames().stream().filter(f->f.targetSide()==side).mapToInt(Frame::blocked).sum(),"shield accounted");
        }
    }
    public static void main(String[] args)throws Exception{
        Run a=team(5),b=sturdy(0,35);
        Result poison=BattleEngine.fight(a,b,1);
        check(event(poison,Event.STATUS,"Trucizna • odporność"),"poison resistance");
        check(event(poison,Event.DOT,"Trucizna"),"poison tick");conservation(poison);
        Result bleed=BattleEngine.fight(team(12,32),sturdy(0),2);
        check(event(bleed,Event.STATUS,"Krwawienie"),"bleed");check(event(bleed,Event.DOT,"Krwawienie"),"bleed dot");conservation(bleed);
        Result combo=BattleEngine.fight(team(1,34,2,2,2),sturdy(8),3);
        check(event(combo,Event.STATUS,"Podpalenie"),"burn");check(event(combo,Event.COMBO,"szok termiczny"),"fire frost combo");conservation(combo);
        Result infection=BattleEngine.fight(team(5,32,2,2,2),sturdy(8),4);
        check(event(infection,Event.COMBO,"infekcja"),"poison bleed combo");conservation(infection);
        Result burn=BattleEngine.fight(team(8,18,2,2),sturdy(12),5);
        check(event(burn,Event.DOT,"Podpalenie"),"burn dot");conservation(burn);
        Result stun=BattleEngine.fight(team(15,33,2,2,2,2),sturdy(8,37),6);
        check(event(stun,Event.STATUS,"Ogłuszenie"),"stun");
        long recent=-99;for(Frame f:stun.frames())if(f.event()==Event.STATUS&&f.message().contains("Ogłuszenie")){check(f.tick()-recent>=7,"stun immunity");recent=f.tick();}
        conservation(stun);
        Result freeze=BattleEngine.fight(team(9,2,2,2,2),sturdy(8,37),7);
        check(event(freeze,Event.STATUS,"Zamrożenie"),"freeze");check(event(freeze,Event.CLEANSE,"Oczyszczenie"),"cleanse");conservation(freeze);
        Result marked=BattleEngine.fight(team(15,2,2,2),sturdy(4),8);
        check(event(marked,Event.STATUS,"Osłabienie • odporność"),"mark and resistance");conservation(marked);
        for(Result r:List.of(poison,bleed,combo,infection,burn,stun,freeze,marked)){
            check(r.frames().stream().anyMatch(f->f.effects()[1][0]!=0),"effect snapshots");
            check(r.frames().stream().allMatch(f->f.hp()[0][0]>=0&&f.hp()[1][0]>=0&&f.shields()[0][0]>=0&&f.shields()[1][0]>=0),"non-negative");
        }
        Run old=CraftingTest.legacy("v3-battle");
        check(old.battleRules==3&&old.battle.outcome()==-1&&old.battle.frames().size()==13,"V3 replay preserved");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{0,25,8},{22,16,24}}),"V3 opponent preserved");
        for(int round=1;round<=16;round++){
            Run x=BattleEngine.opponent(round,1234,4),y=BattleEngine.opponent(round,1234,4);
            check(Arrays.equals(RunSave.encode(x),RunSave.encode(y)),"deterministic AI");
            int cost=0;Set<String> cells=new HashSet<>();
            for(Run.Placed it:x.pack){check(it.def().tier()<=Math.min(3,1+(round-1)/5)&&it.owner()<x.units(),"AI legal gear");cost+=it.def().cost();
                for(int[] c:it.cells())check(cells.add((it.x+c[0])+":"+(it.y+c[1])),"AI no overlap");}
            check(cost<=Math.min(29,5+round*2),"AI budget");
            for(Run.Unit u:x.team)if(u!=null)check(unlockRound(u.kind)<=round,"AI legal unit");
        }
        Run v=team(5,32);v.round=6;v.team[1]=new Run.Unit(9);v.startBattle();
        Run copy=RunSave.decode(RunSave.encode(v));check(copy.battleRules==Run.CURRENT_RULES&&copy.battle.frames().size()==v.battle.frames().size(),"v4 replay");
        for(int i=0;i<v.battle.frames().size();i++){Frame x=v.battle.frames().get(i),y=copy.battle.frames().get(i);check(x.message().equals(y.message())&&Arrays.deepEquals(x.hp(),y.hp())&&Arrays.deepEquals(x.effects(),y.effects())&&x.blocked()==y.blocked(),"identical frame");}
        System.out.println("PASS "+checks+" tactical status, combo, resistance, reports, AI and migration checks");
    }
}


