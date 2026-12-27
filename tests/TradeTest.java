package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class TradeTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run start(){Run r=new Run(900);r.pick(0);r.gold=100;return r;}
    static void roundTrip(Run r)throws Exception{Run q=RunSave.decode(RunSave.encode(r));check(Arrays.equals(RunSave.encode(r),RunSave.encode(q)),"save roundtrip");}
    static void expectUnchanged(Run r,byte[] before)throws Exception{check(Arrays.equals(before,RunSave.encode(r)),"atomic failed action");}
    public static void main(String[] args)throws Exception{
        Run r=start();r.offers[2]=new Run.Offer(false,4);
        byte[] before=RunSave.encode(r);check(!r.buyItemAt(2,0,0,0),"reject overlap");expectUnchanged(r,before);
        check(!r.buyItemAt(2,6,0,0),"reject bounds");expectUnchanged(r,before);
        int gold=r.gold;check(r.buyItemAt(2,1,1,0)&&r.gold==gold-2&&r.itemAt(1,1).kind==4,"direct item purchase");
        check(r.synergy(r.itemAt(1,1))==1,"immediate synergy");
        int uid=r.itemAt(1,1).uid;Run.Stats equipped=r.stats(0);
        check(r.stashItem(uid,0)&&r.stored(0).uid()==uid&&r.byId(uid)==null,"stash identity");
        check(r.stats(0).attack()<equipped.attack(),"stored item bonuses inactive");
        check(r.craftOptions(r.pack.get(0).uid).isEmpty(),"stash not craft ingredient");
        before=RunSave.encode(r);check(!r.placeStored(0,0,0,0),"stored overlap");expectUnchanged(r,before);
        check(r.rotateStored(0)&&r.stored(0).rot()==1,"stored rotation");
        check(r.swapStored(0,3)&&r.stored(3).uid()==uid&&r.stored(0)==null,"stash slot swap");
        check(r.placeStored(3,1,1,1)&&r.byId(uid).rot==1&&r.stored(3)==null,"stored exact placement");
        check(r.stats(0).attack()==equipped.attack(),"restored synergy");
        r.offers[0]=new Run.Offer(true,1);before=RunSave.encode(r);check(!r.buyCreatureAt(0,0),"no replacing other creature");expectUnchanged(r,before);
        check(r.buyCreatureAt(0,2)&&r.team[2].kind==1,"direct team placement");
        r.offers[0]=new Run.Offer(true,1);check(r.buyCreatureAt(0,2)&&r.team[2].copies==2,"direct merge");
        r.offers[0]=new Run.Offer(true,1);check(r.buyCreatureAt(0,1)&&r.team[1].kind==1&&r.team[2].copies==2,"direct separate duplicate");
        r.offers[0]=new Run.Offer(true,2);before=RunSave.encode(r);check(!r.buyCreatureAt(0,3),"locked slot");expectUnchanged(r,before);
        r.offers[2]=new Run.Offer(false,7);check(r.buyToStash(2,1,3)&&r.stored(1).kind()==7&&r.stored(1).rot()==3,"buy to stash");
        r.offers[3]=new Run.Offer(false,2);before=RunSave.encode(r);check(!r.buyToStash(3,1,0),"no overwrite stored item");expectUnchanged(r,before);
        roundTrip(r);
        check(r.startBattle(),"battle with stash");before=RunSave.encode(r);
        check(!r.rotateStored(1)&&!r.sellStored(1)&&!r.placeStored(1,3,3,0)&&!r.chooseShopFocus(Run.ShopFocus.ITEMS),"no battle mutation");expectUnchanged(r,before);roundTrip(r);
        Run full=start();
        for(int x=0;x<full.cols;x++)for(int y=0;y<full.rows;y++)if(full.itemAt(x,y)==null)full.pack.add(new Run.Placed(full.nextUid++,2,x,y,0));
        check(full.firstFit(0)==null,"full backpack");
        int[] different={1,4,5,28};for(int i=0;i<Run.STASH_SLOTS;i++){full.offers[2]=new Run.Offer(false,different[i]);check(full.buy(2)&&full.stored(i)!=null,"auto stash fallback "+i);}
        full.offers[2]=new Run.Offer(false,3);before=RunSave.encode(full);check(!full.buy(2),"full stash fails");expectUnchanged(full,before);
        int refund=full.gold;check(full.sellStored(0)&&full.gold==refund+1,"stored sell refunds");
        check(full.buy(2)&&full.stored(0)!=null,"slot reused");roundTrip(full);
        Run focus=start();for(Run.ShopFocus bias:Run.ShopFocus.values()){
            check(focus.chooseShopFocus(bias)&&focus.reroll(),"reroll focus");int n=0;for(Run.Offer o:focus.offers)if(o.creature)n++;
            check(n==bias.creatures,"targeted assortment");
        }
        check(focus.freeze(0),"freeze");Run.Offer frozen=focus.offers[0];check(focus.chooseShopFocus(Run.ShopFocus.ITEMS)&&focus.reroll()&&focus.offers[0]==frozen,"focus keeps frozen");roundTrip(focus);
        Run old=CraftingTest.legacy("v6-battle");
        check(old.battleRules==6&&old.stashCount()==0&&old.shopFocus==Run.ShopFocus.BALANCED&&old.battle.outcome()==-1&&old.battle.frames().size()==10,"old v6 migrated");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{0,25,8,15},{0,2,6,1}}),"old opponent preserved");roundTrip(old);
        System.out.println("PASS "+checks+" direct purchase, stash, focus, atomicity and migration checks");
    }
}

