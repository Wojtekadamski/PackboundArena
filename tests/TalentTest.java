package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;
import static pl.packbound.arena.BattleEngine.*;

public final class TalentTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run team(int round,long seed){
        Run r=new Run(seed);r.pick(0);r.round=round;r.gold=20;r.team[1]=new Run.Unit(8);return r;
    }
    static Run pick(Talent t){
        for(int i=1;i<2000;i++){Run r=team(2,i);if(r.talentChoices().contains(t))return r;}throw new AssertionError("not offered "+t);
    }
    static Run.Placed put(Run r,int kind,int x,int y,int rot,int copies){
        check(r.canPlace(kind,x,y,rot,-1),"legal fixture");Run.Placed p=new Run.Placed(r.nextUid++,kind,x,y,rot,copies);r.pack.add(p);return p;
    }
    static Run reload(Run r)throws Exception{
        byte[] s=RunSave.encode(r);Run q=RunSave.decode(s);check(Arrays.equals(s,RunSave.encode(q)),"stable save");return q;
    }
    static boolean sim(int seed,Difficulty d,boolean use){
        Run r=new Run(seed);r.configure(GameMode.STANDARD,d,0,seed,false);r.pick(0);
        while(r.phase==Run.Phase.SHOP){
            if(r.canExpandTeam())r.expandTeam();
            if(r.round>=4)r.chooseFormation(Formation.VANGUARD);
            for(int tries=0;tries<8&&r.gold>=2;tries++){
                boolean purchased=false;for(int i=0;i<4;i++){Run.Offer o=r.offers[i];if(o!=null&&(o.creature||r.upgradeTarget(o.kind)>=0||r.firstFit(o.kind)!=null)&&r.buy(i)){purchased=true;break;}}
                if(!purchased&&!r.reroll())break;
            }
            for(Run.Placed it:new ArrayList<>(r.pack)){
                int owner=it.uid%Math.max(1,r.units());if(r.team[owner]==null)continue;boolean moved=false;
                for(int x=owner*2;x<owner*2+2&&!moved;x++)for(int y=0;y<r.rows;y++)if(r.move(it.uid,x,y,it.rot)){moved=true;break;}
            }
            if(use)while(r.talentPoints()>0){
                Talent t=r.talentChoices().stream().max(Comparator.comparingInt(x->switch(x){
                    case SHARPNESS->(int)r.pack.stream().filter(p->p.def().kind()==Kind.BLADE).count()+1;
                    case MEDIC,RENEWAL->(int)r.pack.stream().filter(p->p.def().kind()==Kind.HERB||p.def().kind()==Kind.FOOD).count();
                    case VITALITY,FLANKER->r.units()+2;
                    case LINK->r.pack.size();
                    default->2;})).orElseThrow();if(!r.chooseTalent(t))throw new AssertionError("sim choice");}
            if(!r.startBattle()||!r.resolveBattle())throw new AssertionError("sim battle");if(r.phase==Run.Phase.RESULT)r.nextRound();
        }
        return r.phase==Run.Phase.WON;
    }
    public static void main(String[] args)throws Exception{
        Set<Talent> seen=new HashSet<>();
        for(int seed=1;seed<=60;seed++){
            Run r=team(1,seed);check(r.talentPoints()==0&&r.talentChoices().isEmpty(),"round one");
            for(int round:new int[]{2,5,8,11,14,20,60}){
                r.round=round;long rng=r.rng;
                if(round>14){r.mode=GameMode.ENDLESS;check(r.talentPoints()==0&&r.talents().size()==5,"endless cap");continue;}
                check(r.talentPoints()==1&&r.talentChoices().size()==3,"milestone choices");
                List<Talent> options=r.talentChoices();seen.addAll(options);
                check(options.stream().map(t->t.path).distinct().count()==3&&r.rng==rng&&options.equals(r.talentChoices()),"three stable disciplines");
                Talent t=options.get(seed%3);check(r.chooseTalent(t)&&r.talentPoints()==0&&!r.chooseTalent(t),"one point spent once");
            }
            check(new HashSet<>(r.talents()).size()==5,"no duplicate");
            r=reload(r);check(r.talents().size()==5,"five saved");
        }
        check(seen.size()==Talent.values().length,"all talents occur");
        Run a=team(8,101),b=team(8,999);a.mode=b.mode=GameMode.DAILY;a.day=b.day=21001;
        check(a.talentChoices().equals(b.talentChoices())&&a.talentPoints()==3,"daily stable despite different id");
        Talent t=a.talentChoices().get(0);check(a.chooseTalent(t)&&b.chooseTalent(t)&&a.talentChoices().equals(b.talentChoices()),"second deterministic");
        a=reload(a);check(a.talentPoints()==2,"banked points saved");
        Run locked=team(2,31);Talent available=locked.talentChoices().get(0);locked.startBattle();check(!locked.chooseTalent(available),"cannot choose during combat");
        for(Talent talent:Talent.values()){
            Run r=pick(talent);Run.Placed blade=r.pack.get(0),shield=put(r,1,0,2,0,1),food=put(r,2,1,0,0,1),herb=put(r,3,1,1,0,1),rune=put(r,4,0,3,0,1),tool=put(r,5,1,3,0,1),forged=put(r,18,2,0,0,1);
            Run.Stats first=r.stats(0,11),second=r.stats(1,11);ActiveItem[] before={r.activeSpec(blade,11),r.activeSpec(shield,11),r.activeSpec(food,11),r.activeSpec(herb,11),r.activeSpec(rune,11),r.activeSpec(tool,11),r.activeSpec(forged,11)};
            check(r.chooseTalent(talent),"chosen "+talent);
            Run.Stats x=r.stats(0,11),y=r.stats(1,11);
            switch(talent){
                case SHARPNESS->check(x.attack()==first.attack()+1&&y.attack()==second.attack()+1,"weapon owners");
                case FLANKER->check(x.attack()==first.attack()&&y.attack()==second.attack()+1,"back line");
                case RUNES->check(r.activeSpec(rune,11).power()==before[4].power()+1,"rune pulse");
                case FORTRESS->check(x.hp()==first.hp()+2&&x.armor()==first.armor()+1&&y.hp()==second.hp(),"front");
                case VITALITY->check(x.hp()==first.hp()+2&&y.hp()==second.hp()+2,"all HP");
                case FORTIFY->check(x.guard()==first.guard()+2&&r.activeSpec(shield,11).power()==before[1].power()+1,"shield");
                case MEDIC->check(r.activeSpec(food,11).power()==before[2].power()+2&&r.activeSpec(herb,11).power()==before[3].power()+2,"healing");
                case RENEWAL->check(x.regeneration()==first.regeneration()+1,"regen");
                case ELIXIR->check(x.hp()==first.hp()+3&&y.hp()==second.hp(),"herb HP");
                case ENGINEER->check(r.activeSpec(tool,11).power()==before[5].power()+1&&r.activeSpec(tool,11).cooldown()==before[5].cooldown()-1,"tool");
                case ARTISAN->check(r.activeSpec(forged,11).power()==before[6].power()+1&&r.activeSpec(blade,11).power()==before[0].power(),"crafted only");
                case LINK->{check(r.activeSpec(blade,11).cooldown()==before[0].cooldown()-1,"adjacency timer");check(r.move(blade.uid,0,3,0)==false,"can't overlap");}
            }
            check(r.stats(0,9).equals(first)&&r.activeSpec(blade,9).equals(before[0]),"legacy unaffected "+talent);
            r=reload(r);check(r.hasTalent(talent),"persist "+talent);
        }
        for(Difficulty d:Difficulty.values())for(int round:new int[]{1,2,5,8,11,14,20}){
            Run r=TacticalAI.opponent(round,77,10,d,GameMode.ENDLESS);int n=Math.max(0,Talent.earned(round)-(d==Difficulty.EASY?1:0));
            check(r.talents().size()==n,"AI talents "+d+"/"+round);
            Run q=TacticalAI.opponent(round,77,10,d,GameMode.ENDLESS);check(r.talents().equals(q.talents())&&Arrays.equals(RunSave.encode(r),RunSave.encode(q)),"AI deterministic");
            check(TacticalAI.opponent(round,77,9,d,GameMode.ENDLESS).talents().isEmpty(),"legacy AI");
        }
        Run old=CraftingTest.legacy("v11-battle");
        check(old.battleRules==9&&old.talents().isEmpty()&&old.battle.outcome()==1&&old.battle.frames().size()==31,"v11 old replay");
        check(Arrays.deepEquals(old.battle.kinds(),new int[][]{{0,8,-1,-1},{22,34,-1,-1}})&&old.battle.frames().stream().filter(f->f.event()==Event.ITEM).count()==10,"old active gear exact");
        Run r=pick(Talent.VITALITY);check(r.chooseTalent(Talent.VITALITY)&&r.buyScout(),"selected and scouted");
        Run enemy=r.scoutOpponent();check(r.startBattle(),"start talent battle");
        check(r.battle.maxHp()[0][0]==r.stats(0).hp()&&r.battle.maxHp()[1][0]==enemy.stats(0).hp(),"real combat stats match scout");
        Run replay=reload(r);check(replay.battleRules==Run.CURRENT_RULES&&replay.talents().equals(r.talents())&&replay.battle.outcome()==r.battle.outcome()&&replay.battle.frames().size()==r.battle.frames().size(),"talent replay");
        for(int i=0;i<r.battle.frames().size();i++){Frame f=r.battle.frames().get(i),g=replay.battle.frames().get(i);check(f.message().equals(g.message())&&Arrays.deepEquals(f.hp(),g.hp())&&f.tick()==g.tick(),"talent frame "+i);}
        int[] without=new int[4],with=new int[4];for(Difficulty d:Difficulty.values())for(int seed=1;seed<=12;seed++){if(sim(seed,d,false))without[d.ordinal()]++;if(sim(seed,d,true))with[d.ordinal()]++;}
        check(with[0]>with[3],"difficulty retained");check(Arrays.stream(with).sum()>=Arrays.stream(without).sum(),"talents reward strategy overall");
        System.out.println("PASS "+checks+" talent, AI, save and replay checks; wins /12 without="+Arrays.toString(without)+" with="+Arrays.toString(with));
    }
}
