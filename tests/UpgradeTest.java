package pl.packbound.arena;

import java.util.*;

public final class UpgradeTest {
    static int checks;static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run start(){Run r=new Run(4321);r.pick(0);r.gold=100;return r;}
    static void offer(Run r,int kind){r.offers[2]=new Run.Offer(false,kind);}
    static void roundTrip(Run r)throws Exception{check(Arrays.equals(RunSave.encode(r),RunSave.encode(RunSave.decode(RunSave.encode(r)))),"stable save");}
    public static void main(String[] args)throws Exception{
        Run r=start();Run.Placed blade=r.pack.get(0);int uid=blade.uid;int startAttack=r.stats(0).attack();
        offer(r,0);int gold=r.gold;check(r.buy(2)&&r.pack.size()==1&&blade.copies==2&&blade.rank()==2&&r.gold==gold-2,"second copy upgrades");
        check(r.stats(0).attack()==startAttack+3,"rank2 bonus real");
        offer(r,0);check(r.buy(2)&&blade.copies==3&&blade.rank()==2,"third copy progress");
        offer(r,0);check(r.buy(2)&&blade.copies==4&&blade.rank()==3&&r.stats(0).attack()==startAttack+7,"fourth rank3");
        offer(r,0);check(r.buy(2)&&r.pack.size()==2&&blade.copies==4,"max rank creates new item");
        Run.Placed extra=r.pack.get(1);check(!r.canMergeItems(extra.uid,blade.uid),"cap no copy lost");
        int before=r.gold;check(r.sellItem(uid)&&r.gold==before+4,"rank3 sale");
        Run direct=start();offer(direct,0);check(direct.buyItemAt(2,2,0,0)&&direct.pack.size()==2,"explicit empty field keeps separate");
        Run.Placed a=direct.pack.get(0),b=direct.pack.get(1);check(direct.mergeItems(b.uid,a.uid)&&a.rank()==2&&direct.pack.size()==1,"explicit duplicate merge");
        offer(direct,0);check(direct.buyItemAt(2,0,0,0)&&a.copies==3,"drag onto item upgrades");
        check(direct.stashItem(a.uid,0)&&direct.stored(0).copies()==3,"stash retains rank");
        offer(direct,0);check(direct.buy(2)&&direct.stored(0).rank()==3&&direct.stashCount()==1,"upgrade in stash");
        check(direct.rotateStored(0)&&direct.placeStored(0,0,0,1)&&direct.byId(a.uid).copies==4,"rotate and deploy preserves rank");
        roundTrip(direct);
        Run recipe=start();Run.Placed original=recipe.pack.get(0);offer(recipe,0);check(recipe.buy(2)&&original.rank()==2,"craft input upgraded");
        offer(recipe,4);check(recipe.buyItemAt(2,1,1,0),"rune buy");Run.Placed rune=recipe.itemAt(1,1);
        check(recipe.craft(original.uid,rune.uid)&&recipe.pack.get(0).kind==18&&recipe.pack.get(0).rank()==2,"craft inherits higher rank");
        check(recipe.stats(0).attack()==16&&recipe.stats(0).burn()==2,"crafted actual boosted stats");
        check(recipe.startBattle(),"upgraded real battle");roundTrip(recipe);
        Run old=CraftingTest.legacy("v7-battle");check(old.battleRules==6&&old.stored(2)!=null&&old.stored(2).copies()==1&&old.battle.frames().size()==10&&old.battle.outcome()==-1,"version7 migrate");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{0,25,8,15},{0,2,6,1}}),"prior replay unchanged");roundTrip(old);
        System.out.println("PASS "+checks+" inventory rank, upgrades, crafting inheritance, economy and migration checks");
    }
}
