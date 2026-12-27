package pl.packbound.arena;

import java.util.*;

public final class CoreTest {
    static int checks;
    static void check(boolean b,String what){checks++;if(!b)throw new AssertionError(what);}
    static Run start(long seed,int kind){Run r=new Run(seed);check(r.pick(kind),"pick");return r;}
    static void roundTrip(Run g)throws Exception{byte[] bytes=RunSave.encode(g);Run copy=RunSave.decode(bytes);check(Arrays.equals(bytes,RunSave.encode(copy)),"stable save");}
    static boolean simulate(long seed){
        Run r=new Run(seed);r.pick((int)(seed%3));
        while(r.phase==Run.Phase.SHOP){
            for(int tries=0;tries<8&&r.gold>=2;tries++){
                boolean purchased=false;
                for(int i=0;i<4;i++){Run.Offer o=r.offers[i];if(o!=null&&o.price()<=r.gold&&(o.creature||r.upgradeTarget(o.kind)>=0||r.firstFit(o.kind)!=null)){if(o.creature&&r.units()<3||!o.creature||o.creature&&r.units()==3){if(r.buy(i)){purchased=true;break;}}}}
                if(!purchased){if(!r.reroll())break;}
            }
            // Distribute items evenly if room allows.
            for(Run.Placed p:new ArrayList<>(r.pack)){int owner=p.uid%Math.max(1,r.units());if(r.team[owner]==null)continue;boolean moved=false;for(int x=owner*2;x<owner*2+2&&!moved;x++)for(int y=0;y<Run.ROWS;y++)if(r.move(p.uid,x,y,p.rot)){moved=true;break;}}
            if(!r.startBattle())throw new AssertionError("start");if(!r.resolveBattle())throw new AssertionError("resolve");
            if(r.phase==Run.Phase.RESULT)r.nextRound();
        }
        check(r.phase==Run.Phase.WON||r.phase==Run.Phase.LOST,"terminal");
        return r.phase==Run.Phase.WON;
    }
    public static void main(String[] args)throws Exception{
        check(Catalog.CREATURES.size()==42&&Catalog.ITEMS.size()==48,"catalog");
        Run r=start(42,0);check(r.units()==1&&r.phase==Run.Phase.SHOP&&r.pack.size()==1,"starter");
        Run.Placed blade=r.pack.get(0);check(r.itemAt(0,0)==blade&&r.itemAt(0,1)==blade,"shape");
        check(!r.canPlace(1,0,0,0,-1),"overlap");check(!r.canPlace(0,5,4,0,-1),"bounds");
        check(r.rotate(blade.uid)&&r.itemAt(1,0)==blade,"rotate");check(r.move(blade.uid,0,0,0),"move back");
        Run.Placed rune=new Run.Placed(r.nextUid++,4,1,1,0);check(r.canPlace(4,1,1,0,-1),"rune fits");r.pack.add(rune);
        check(r.adjacent(blade,rune)&&r.synergy(rune)==1&&r.stats(0).attack()==Catalog.CREATURES.get(0).attack()+3+1+2,"synergy real");
        check(r.move(rune.uid,5,4,0)&&r.synergy(rune)==0,"synergy removed");check(r.move(rune.uid,1,1,0),"move back");
        check(r.freeze(0),"freeze");int frozen=r.offers[0].kind,gold=r.gold;check(r.reroll()&&r.gold==gold-1&&r.offers[0].kind==frozen&&r.offers[0].frozen,"reroll preserves frozen");
        r.offers[0]=new Run.Offer(true,0);r.gold=20;check(r.buy(0),"merge1");r.offers[0]=new Run.Offer(true,0);check(r.buy(0)&&r.team[0].rank()==2,"rank2");
        r.offers[0]=new Run.Offer(true,1);check(r.buy(0)&&r.team[1].kind==1,"recruit");check(r.swap(0,1)&&r.team[0].kind==1,"reorder");
        check(r.sellUnit(0)&&!r.sellUnit(1),"keep last unit");check(r.swap(0,1),"front slot");
        roundTrip(r);check(r.startBattle(),"start battle");check(r.battle.frames().size()>1,"frames");roundTrip(r);
        Run loaded=RunSave.decode(RunSave.encode(r));check(loaded.battle.outcome()==r.battle.outcome()&&loaded.battle.frames().size()==r.battle.frames().size(),"deterministic replay");
        check(r.resolveBattle()&&!r.resolveBattle(),"no repeated rewards");roundTrip(r);
        if(r.phase==Run.Phase.RESULT){check(r.nextRound()&&r.round==2&&r.phase==Run.Phase.SHOP,"next round");roundTrip(r);}
        byte[] bad=RunSave.encode(r);bad[bad.length-1]^=1;boolean rejected=false;try{RunSave.decode(bad);}catch(Exception e){rejected=true;}check(rejected,"CRC");
        int won=0;for(int seed=1;seed<=40;seed++)if(simulate(seed))won++;
        check(won>=1&&won<=39,"balance not trivial");
        System.out.println("PASS "+checks+" checks; automated runs won "+won+"/40");
    }
}






