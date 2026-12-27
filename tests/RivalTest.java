package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;
import static pl.packbound.arena.BattleEngine.*;

public final class RivalTest {
    static int checks;static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run team(int kind,int... items){Run r=TacticalTest.team(kind,items);r.battleRules=8;return r;}
    static Run sturdy(int kind,int... items){Run r=TacticalTest.sturdy(kind,items);r.battleRules=8;return r;}
    static boolean event(Result r,Event e,String label){return r.frames().stream().anyMatch(f->f.event()==e&&f.message().contains(label));}
    static Run day(long day){Run r=new Run(day);check(r.configure(GameMode.DAILY,Difficulty.EASY,day,day,false),"daily config");r.pick(0);return r;}
    static void roundTrip(Run g)throws Exception{check(Arrays.equals(RunSave.encode(g),RunSave.encode(RunSave.decode(RunSave.encode(g)))),"stable save");}
    public static void main(String[] args)throws Exception{
        check(CREATURES.size()==42&&ITEMS.size()==48&&RECIPES.size()==20,"expanded catalog");
        check(creaturePool(1,8).size()==12&&creaturePool(3,8).size()==28&&creaturePool(6,8).size()==42,"new tier gates");
        check(creaturePool(6,7).size()==30,"legacy 30");
        Result fire=BattleEngine.fight(team(31,2,2,2,2),sturdy(8),12);
        check(event(fire,Event.STATUS,"Podpalenie"),"scorch");
        Result pierce=BattleEngine.fight(team(39,2,2,2,2),sturdy(4),13);
        check(event(pierce,Event.HIT,"przebija pancerz"),"pierce");
        Result stun=BattleEngine.fight(team(34,2,2,2,2),sturdy(8),14);
        check(event(stun,Event.STATUS,"Ogłuszenie"),"stagger");
        Run shield=sturdy(2);shield.team[1]=new Run.Unit(32);
        Result taunt=BattleEngine.fight(team(3,2,2),shield,18);
        check(taunt.frames().get(0).shields()[1][1]>=3,"taunt shield");
        check(taunt.frames().stream().filter(f->f.side()==0&&f.event()==Event.HIT).findFirst().orElseThrow().target()==1,"taunt redirects snipe");
        Result cleanse=BattleEngine.fight(team(30,2,2,2,2,2),sturdy(5),19);
        check(event(cleanse,Event.CLEANSE,"Oczyszczenie"),"cleanse creature");
        Result siphon=BattleEngine.fight(team(33,2,2,2,2),sturdy(4),20);
        check(event(siphon,Event.HEAL,"odzyskuje życie drużyny"),"siphon");
        Set<Rival> rivals=new HashSet<>();for(int i=1;i<=24;i++){Rival r=Rival.forRound(i,123);if(i%4==0){check(r!=null,"rival round");rivals.add(r);}else check(r==null,"ordinary round");}
        check(rivals.size()==6,"six rivals");
        for(Rival r:Rival.values()){
            Run rival=TacticalAI.opponent(8,42,8,Difficulty.NORMAL,GameMode.STANDARD,r);
            check(Arrays.stream(rival.team).filter(Objects::nonNull).filter(u->u.faction()==r.faction).count()>=2,"rival faction "+r);
            check(rival.formation==r.formation,"rival formation");
            Run same=TacticalAI.opponent(8,42,8,Difficulty.NORMAL,GameMode.STANDARD,r);
            check(Arrays.equals(RunSave.encode(rival),RunSave.encode(same)),"rival deterministic");
        }
        Run reward=new Run(100);reward.pick(0);reward.phase=Run.Phase.RESULT;reward.battleRules=8;reward.round=4;reward.lastOutcome=1;reward.gold=0;
        check(reward.rival()!=null&&reward.nextRound()&&reward.gold==13,"rival reward");
        Run compact=day(21000);check(compact.modifier==ChallengeModifier.TIGHT_PACK,"compact day");compact.round=6;compact.gold=20;check(!compact.expand()&&compact.canExpandTeam(),"compact limit");
        Run inflation=day(21001);check(inflation.modifier==ChallengeModifier.INFLATION&&inflation.rerollCost()==2,"inflation");
        inflation.offers[2]=new Run.Offer(false,4);int gold=inflation.gold;check(inflation.buy(2)&&inflation.gold==gold-3,"higher price");gold=inflation.gold;check(inflation.reroll()&&inflation.gold==gold-2,"reroll price");
        Run fair=day(21002);check(fair.modifier==ChallengeModifier.CRAFT_FAIR&&fair.craftFee(RECIPES.get(0))==0,"free recipe");
        fair.gold=0;fair.pack.add(new Run.Placed(fair.nextUid++,4,1,1,0));check(fair.craft(fair.pack.get(0).uid,fair.pack.get(1).uid)&&fair.gold==0,"actual free craft");
        Run flag=day(21003);check(flag.modifier==ChallengeModifier.FACTION_SPOTLIGHT,"spotlight");Faction f=flag.modifier.faction(flag.day);int creature=0;while(faction(creature)!=f)creature++;
        flag.team[0]=new Run.Unit(creature);check(flag.stats(0).hp()==flag.stats(0,7).hp()+3,"flag bonus real");
        Run rich=day(21004);check(rich.modifier==ChallengeModifier.RICH_MARKET&&rich.gold==12,"rich day");
        for(Run r:List.of(compact,inflation,fair,flag,rich))roundTrip(r);
        Run recipe=team(0,5,28);check(recipe.inspectRecipe(Catalog.recipe(5,28)).state()==Run.CraftState.READY,"screenshot gear spear recipe");
        check(recipe.craft(recipe.pack.get(0).uid,recipe.pack.get(1).uid)&&recipe.pack.get(0).kind==45,"clock spear actual");
        Run legacy=CraftingTest.legacy("v8-battle");
        check(legacy.battleRules==7&&legacy.modifier==ChallengeModifier.NONE&&legacy.battle.outcome()==-1&&legacy.battle.frames().size()==10,"v8 migration");
        check(Arrays.deepEquals(legacy.battle.kinds(),new int[][]{{0,25,8,15},{0,2,6,1}}),"prior rival unchanged");roundTrip(legacy);
        System.out.println("PASS "+checks+" rival, modifier, creature ability, recipe and migration checks");
    }
}
