package pl.packbound.arena;
import java.util.*;
import static pl.packbound.arena.Catalog.*;
public class CreatureTest {
 static int n;
 static void expect(boolean b,String label){n++;if(!b)throw new AssertionError(label);}
 static void step(Tutorial t,Tutorial.Step s){t.sync();expect(t.step==s,"expected "+s+" got "+t.step);}
 public static void main(String[] args)throws Exception {
  expect(CREATURES.size()==42,"42 beasts");
  for(Faction f:Faction.values())expect(java.util.stream.IntStream.range(0,42).filter(i->faction(i)==f).count()==7,"seven members "+f);
  expect(creaturePool(1,3).size()==12&&creaturePool(3,3).size()==22&&creaturePool(6,3).size()==30,"pool gates");
  expect(creaturePool(6,2).size()==12&&creaturePool(1,1).size()==6,"legacy pool");
  Run r=new Run(42);r.pick(0);
  int hp=r.stats(0).hp();r.team[1]=new Run.Unit(8);expect(r.factionLevel(0)==1&&r.stats(0).hp()==hp+3,"two distinct bonus");
  r.team[2]=new Run.Unit(12);expect(r.factionLevel(0)==2&&r.stats(0).hp()==hp+6,"three distinct bonus");
  r.team[2]=new Run.Unit(0);expect(r.factionLevel(0)==1&&r.stats(0).hp()==hp+3,"duplicates not stacked");
  r.team[0].copies=3;expect(r.team[0].rank()==2&&r.stats(0).hp()==hp+9,"rank 2");
  r.team[0].copies=5;expect(r.team[0].rank()==3&&r.stats(0).armor()==3&&r.stats(0).cooldown()==4,"rank 3");
  for(int id=0;id<42;id++){
   Run a=new Run(5);a.pick(0);a.team[0]=new Run.Unit(id);a.team[0].copies=5;a.team[1]=new Run.Unit(8);
   Run b=new Run(7);b.pick(0);b.team[0]=new Run.Unit(22);b.team[0].copies=5;b.team[1]=new Run.Unit(24);b.team[2]=new Run.Unit(8);
   var fight=BattleEngine.fight(a,b,id+1);expect(fight.frames().size()>1&&fight.kinds()[0][0]==id,"fight creature "+id);
   expect(fight.frames().stream().allMatch(f->f.hp()[0][0]>=0),"non-negative hp");
   a.startBattle();Run copy=RunSave.decode(RunSave.encode(a));expect(copy.team[0].kind==id&&copy.battle.frames().size()==a.battle.frames().size(),"v3 replay "+id);
  }
  Run legacy=CraftingTest.legacy("v2-battle");
  expect(legacy.battleRules==2&&legacy.battle.outcome()==-1&&legacy.battle.frames().size()==13,"V2 battle preserved");
  expect(Arrays.deepEquals(legacy.battle.kinds(),new int[][]{{0,10,8},{4,4,6}}),"legacy opponents preserved");
  Tutorial t=new Tutorial();Run g=t.run;step(t,Tutorial.Step.RECRUIT);
  expect(g.buy(0),"train buy recruit");step(t,Tutorial.Step.BUY_RUNE);expect(g.factionLevel(0)==1,"training faction");
  expect(g.buy(2),"train buy rune");step(t,Tutorial.Step.MOVE_RUNE);expect(t.rune().x==3&&g.synergy(t.rune())==0,"rune needs placement");
  expect(g.move(t.rune().uid,1,1,0),"train drag");step(t,Tutorial.Step.CRAFT);
  expect(g.craft(g.pack.get(0).uid,t.rune().uid),"train craft");step(t,Tutorial.Step.MERGE);
  expect(g.buy(0),"merge A");step(t,Tutorial.Step.MERGE);expect(g.buy(1),"merge B");step(t,Tutorial.Step.FREEZE);
  expect(g.team[0].rank()==2,"training evolution");expect(g.freeze(1),"train freeze");step(t,Tutorial.Step.FIGHT);
  expect(g.startBattle(),"train battle");step(t,Tutorial.Step.FIGHT);
  expect(g.resolveBattle(),"train result");step(t,Tutorial.Step.FINISH);
  System.out.println("PASS "+n+" creature, faction, evolution, tutorial and replay checks");
 }
}

