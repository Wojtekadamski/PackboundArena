package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class ClassTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run start(PlayerClass klass){Run r=new Run(345);check(r.chooseClass(klass)&&r.pick(0),"class selection");return r;}
    static Run.Placed add(Run r,int kind,int x,int y,int rot){check(r.canPlace(kind,x,y,rot,-1),"place fixture");Run.Placed it=new Run.Placed(r.nextUid++,kind,x,y,rot);r.pack.add(it);return it;}
    static void roundTrip(Run r)throws Exception{Run q=RunSave.decode(RunSave.encode(r));check(Arrays.equals(RunSave.encode(r),RunSave.encode(q)),"roundtrip");}
    static boolean simulate(long seed){
        Run r=new Run(seed);r.chooseClass(PlayerClass.values()[(int)(seed%5)]);r.pick((int)(seed%3));
        while(r.phase==Run.Phase.SHOP){
            if(r.canExpandTeam())r.expandTeam();
            if(r.round>=4)r.chooseFormation(r.team[0]!=null&&r.team[0].def().armor()>0?Formation.VANGUARD:Formation.FLANK);
            for(int tries=0;tries<8&&r.gold>=2;tries++){
                boolean purchased=false;
                for(int i=0;i<4;i++){Run.Offer o=r.offers[i];if(o!=null&&o.price()<=r.gold&&(o.creature||r.upgradeTarget(o.kind)>=0||r.firstFit(o.kind)!=null)){if(r.buy(i)){purchased=true;break;}}}
                if(!purchased&&!r.reroll())break;
            }
            for(Run.Placed it:new ArrayList<>(r.pack)){
                int owner=it.uid%Math.max(1,r.units());if(r.team[owner]==null)continue;boolean moved=false;
                if(r.playerClass.matches(it.def()))moved=r.move(it.uid,owner*2,2,it.rot);
                if(!moved)for(int x=owner*2;x<owner*2+2&&!moved;x++)for(int y=0;y<r.rows;y++)if(r.move(it.uid,x,y,it.rot)){moved=true;break;}
            }
            check(r.startBattle()&&r.resolveBattle(),"simulated round");
            if(r.phase==Run.Phase.RESULT)r.nextRound();
        }
        check(r.phase==Run.Phase.WON||r.phase==Run.Phase.LOST,"terminal");
        return r.phase==Run.Phase.WON;
    }
    public static void main(String[] args)throws Exception{
        for(PlayerClass klass:PlayerClass.values()){
            Run r=start(klass);check(!r.chooseClass(PlayerClass.MAGE),"class locked during campaign");
            r.pack.clear();int item=switch(klass){case SMITH->5;case ALCHEMIST->3;case DRUID->2;case MAGE->4;default->2;};
            Run.Placed it=add(r,item,0,2,0);Run.Stats before=r.stats(0);
            check(r.specialBonus(it)==(klass!=PlayerClass.ADVENTURER),"class cell activation");
            check(r.move(it.uid,0,3,0),"move off class cell");Run.Stats after=r.stats(0);
            switch(klass){case SMITH->check(before.attack()==after.attack()+2,"smith field");
                case ALCHEMIST->check(before.regeneration()==after.regeneration()+2,"alchemy field");
                case DRUID->check(before.hp()==after.hp()+3&&before.regeneration()==after.regeneration()+1,"druid field");
                case MAGE->check(before.attack()==after.attack()+3,"mage field");
                default->check(before.equals(after),"adventurer no special bonus");}
            roundTrip(r);
        }
        Run smith=start(PlayerClass.SMITH);smith.gold=20;smith.pack.clear();
        Run.Placed dagger=add(smith,32,0,0,0),rune=add(smith,4,0,2,0);
        int cost=smith.gold;check(smith.craft(dagger.uid,rune.uid)&&smith.gold==cost-1&&smith.pack.get(0).kind==38,"craft discount and new recipe");
        Run r=start(PlayerClass.MAGE);r.team[1]=new Run.Unit(1);Run.Stats front=r.stats(0),back=r.stats(1);
        check(r.chooseFormation(Formation.VANGUARD),"vanguard choose");check(r.stats(0).armor()==front.armor()+1&&r.stats(0).hp()==front.hp()+2,"vanguard actual");
        check(r.chooseFormation(Formation.FLANK),"flank choose");check(r.stats(1).attack()==back.attack()+2&&r.stats(1).hp()==back.hp()-2,"flank actual");
        check(r.chooseFormation(Formation.WARD)&&r.stats(1).guard()==3&&r.stats(1).cooldown()>=back.cooldown(),"ward actual");
        check(!r.expandTeam(),"round gate");r.round=6;r.gold=20;check(r.expandTeam()&&r.cols==8&&r.activeSlots()==4&&r.gold==12,"4th slot expansion");
        r.offers[0]=new Run.Offer(true,3);r.offers[1]=new Run.Offer(true,7);check(r.buy(0)&&r.buy(1)&&r.units()==4&&r.team[3].kind==7,"buy fourth");
        Run.Placed newGear=add(r,4,6,2,0);check(newGear.owner()==3&&r.specialBonus(newGear)&&r.stats(3).attack()>r.team[3].def().attack(),"fourth gear class bonus");
        check(!r.canPlace(1,7,0,0,-1),"extended boundary");check(r.swap(0,3)&&r.team[0].kind==7,"formation swap");
        roundTrip(r);check(r.startBattle()&&!r.chooseFormation(Formation.BALANCED),"formation locked during battle");
        check(r.battle.kinds()[0].length==4&&r.battle.kinds()[0][3]>=0,"4th enters fight");
        check(BattleReport.of(r.battle).units[0].length==4,"report includes fourth");roundTrip(r);
        Run v4=CraftingTest.legacy("v4-battle");
        check(v4.battleRules==4&&v4.cols==6&&v4.battle.outcome()==-1&&v4.battle.frames().size()==13,"old v4 replay exact");
        check(Arrays.deepEquals(v4.battle.kinds(),new int[][]{{0,25,8},{12,27,20}}),"v4 opponent unchanged");
        roundTrip(v4);
        for(int round=1;round<=16;round++){
            Run x=BattleEngine.opponent(round,100),y=BattleEngine.opponent(round,100);
            check(Arrays.equals(RunSave.encode(x),RunSave.encode(y)),"v5 AI deterministic");check(x.activeSlots()==(round>=8?4:3),"AI fourth slot gate");
            for(Run.Placed it:x.pack)for(int[] c:it.cells())check(it.x+c[0]<x.cols&&it.y+c[1]<x.rows,"AI expanded bounds");
        }
        int won=0;for(int i=1;i<=40;i++)if(simulate(i))won++;
        check(won>=1&&won<=39,"class strategy balance");
        System.out.println("PASS "+checks+" class, formation, capacity, craft, replay and AI checks; class-aware runs won "+won+"/40");
    }
}


