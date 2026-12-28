package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;
import static pl.packbound.arena.BattleEngine.*;

public final class AffinityTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static int item(Kind k){return switch(k){case BLADE->0;case SHIELD->1;case FOOD->2;case HERB->3;case ARCANE->4;case TOOL->5;};}
    static Run team(int kind){Run r=new Run(432);r.pick(0);r.team[0]=new Run.Unit(kind);r.pack.clear();r.gold=20;return r;}
    static Run.Placed add(Run r,int kind,int x,int y,int rot,int copies){
        check(r.canPlace(kind,x,y,rot,-1),"legal fixture");Run.Placed p=new Run.Placed(r.nextUid++,kind,x,y,rot,copies);r.pack.add(p);return p;
    }
    static int[] adjacentFit(Run r,Run.Placed a,int kind,int owner,int uid){
        for(int rot=0;rot<4;rot++)for(int x=owner*2;x<owner*2+2;x++)for(int y=0;y<r.rows;y++)
            if(r.canPlace(kind,x,y,rot,uid)&&r.adjacent(a,new Run.Placed(uid,kind,x,y,rot)))return new int[]{x,y,rot};
        throw new AssertionError("no adjacent fit "+a.kind+"/"+kind);
    }
    public static void main(String[] args)throws Exception{
        Set<Affinity> mapped=new HashSet<>();for(int i=0;i<CREATURES.size();i++){Affinity a=Affinity.of(i);mapped.add(a);check(a.primary!=a.secondary&&!a.description().isBlank(),"species "+i);}
        check(mapped.size()==12,"12 specialties");
        for(Affinity a:Affinity.values()){
            int unit=0;while(Affinity.of(unit)!=a)unit++;
            Run r=team(unit);r.team[1]=new Run.Unit(8);Run.Placed p=add(r,item(a.primary),0,0,0,1);
            Run.Stats old=r.stats(0,11),now=r.stats(0);
            check(now.hp()==old.hp()+a.hp&&now.attack()==old.attack()+a.attack&&now.armor()==old.armor()+a.armor&&now.guard()==old.guard()+a.guard&&now.regeneration()==old.regeneration()+a.regen,"primary exactly once "+a);
            check(r.affinity(0).active()&&!r.affinity(0).paired(),"only primary");
            // Cross-zone adjacency is not sufficient even when the footprint borders the primary.
            Run.Placed q=add(r,item(a.secondary),2,0,0,1);
            check(!r.affinity(0).paired(),"other owner cannot complete");
            int[] spot=adjacentFit(r,p,q.kind,0,q.uid);check(r.move(q.uid,spot[0],spot[1],spot[2]),"same-owner adjacency");
            Affinity.Match m=r.affinity(0);check(m.paired()&&m.primaryUid()==p.uid&&m.secondaryUid()==q.uid,"set active "+a);
            ActiveItem before=r.activeSpec(p,11),after=r.activeSpec(p);
            check(after.power()==before.power()+a.power&&after.cooldown()==Math.max(4,before.cooldown()-a.cooldown),"active effect "+a);
            check(r.activeSpec(q).equals(r.activeSpec(q,11)),"only primary modified");
            // Another primary must not stack the stat or power bonus.
            int rankSlot=-1;for(int y=0;y<r.rows&&rankSlot<0;y++)if(r.canPlace(p.kind,0,y,0,-1))rankSlot=y;
            if(rankSlot>=0){Run.Placed extra=add(r,p.kind,0,rankSlot,0,4);Run.Stats base=r.stats(0,11),with=r.stats(0);
                check(with.hp()==base.hp()+a.hp&&with.attack()==base.attack()+a.attack&&with.armor()==base.armor()+a.armor&&with.guard()==base.guard()+a.guard&&with.regeneration()==base.regeneration()+a.regen,"no passive stacking");
                int powered=0;for(Run.Placed it:r.pack)if(it.owner()==0&&(!r.activeSpec(it).equals(r.activeSpec(it,11))))powered++;
                check(powered==1,"one boosted primary only");}
            // Empty lane and stored item never contribute.
            check(r.stashItem(q.uid,0)&&!r.affinity(0).paired(),"stash removes set");
            check(r.affinity(2)==null,"empty owner");
            byte[] save=RunSave.encode(r);check(Arrays.equals(save,RunSave.encode(RunSave.decode(save))),"affinity computed after save");
        }
        // A blade better suits Berserker with adjacent food than the original Guardian.
        Run r=new Run(99);r.pick(0);r.team[1]=new Run.Unit(1);Run.Placed blade=r.pack.get(0);add(r,2,2,2,0,1);
        byte[] before=RunSave.encode(r);List<Run.GearAdvice> hints=r.adviseGear(0,1,blade.uid);
        check(hints.size()==2&&hints.get(0).slot()==1&&hints.get(0).paired(),"advisor finds best owner and set");
        check(Arrays.equals(before,RunSave.encode(r)),"advisor read only");
        Run.GearAdvice advice=hints.get(0);Run.Stats baseline=r.stats(1);
        check(r.move(blade.uid,advice.x(),advice.y(),advice.rot()),"recommended move legal");
        check(r.stats(1).attack()-baseline.attack()==advice.gain().attack()&&r.activeSpec(blade).equals(advice.active()),"preview actual");
        r.offers[2]=new Run.Offer(false,1);add(r,5,0,0,0,1);before=RunSave.encode(r);
        Run.GearAdvice shield=r.adviseGear(1,1,-1).get(0);check(shield.slot()==0&&shield.paired()&&shield.fits(),"shop recommended sentinel");
        check(Arrays.equals(before,RunSave.encode(r))&&r.buyItemAt(2,shield.x(),shield.y(),shield.rot()),"purchase only on action");
        check(r.affinity(0).paired(),"bought set active");
        Run.Placed purchased=r.byId(r.nextUid-1);check(r.stashItem(purchased.uid,0),"store");
        Run.GearAdvice fromStash=r.adviseGear(purchased.kind,purchased.copies,purchased.uid).get(0);
        check(r.placeStored(0,fromStash.x(),fromStash.y(),fromStash.rot())&&r.affinity(0).paired(),"stored advice legal");
        Run full=team(0);full.team[1]=new Run.Unit(1);for(int x=0;x<2;x++)for(int y=0;y<full.rows;y++)add(full,2,x,y,0,1);
        List<Run.GearAdvice> blocked=full.adviseGear(0,1,-1);check(blocked.get(0).slot()==1&&blocked.stream().anyMatch(a->a.slot()==0&&!a.fits()),"full lane never suggested");
        for(int q=1;q<=16;q++){
            Run x=TacticalAI.opponent(q,99+q,12,Difficulty.NORMAL,GameMode.STANDARD),y=TacticalAI.opponent(q,99+q,12,Difficulty.NORMAL,GameMode.STANDARD);
            check(Arrays.equals(RunSave.encode(x),RunSave.encode(y)),"AI deterministic");
            for(Run.Placed it:x.pack)check(it.owner()<x.units(),"AI legal ownership");
        }
        Run old=CraftingTest.legacy("v13-battle");check(old.battleRules==11&&old.battle.outcome()==1&&old.battle.frames().size()==9,"0.13 replay exact");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{22,25,29,-1},{1,13,0,-1}})&&old.hasPackKind(48)&&old.battle.frames().stream().filter(f->f.event()==Event.ITEM).count()==4,"previous relic stats and replay");
        check(r.buyScout()&&r.startBattle(),"scout battle");Run replay=RunSave.decode(RunSave.encode(r));
        check(replay.battleRules==12&&r.battle.outcome()==replay.battle.outcome()&&r.battle.frames().size()==replay.battle.frames().size(),"affinity replay");
        for(int j=0;j<r.battle.frames().size();j++){Frame f=r.battle.frames().get(j),g=replay.battle.frames().get(j);check(f.message().equals(g.message())&&Arrays.deepEquals(f.hp(),g.hp())&&f.tick()==g.tick(),"frame exact");}
        System.out.println("PASS "+checks+" equipment affinity, legal recommendation, no stacking, AI and legacy replay checks"); 
    }
}
