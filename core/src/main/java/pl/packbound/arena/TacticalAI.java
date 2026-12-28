package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

/** Deterministic fair opponent: no extra stats, available tier and a bounded equipment budget. */
final class TacticalAI {
    private TacticalAI(){}
    enum Strategy { BALANCED, FACTION, CONTROL, OFFENSE }
    static int prefer(Creature d,Kind kind){
        if(kind==Kind.SHIELD||kind==Kind.FOOD||kind==Kind.HERB)return d.hp()+2*d.armor();
        if(kind==Kind.BLADE||kind==Kind.ARCANE)return 2*d.attack()+Math.max(0,5-d.cooldown());
        return d.cooldown()+d.attack();
    }
    static Run opponent(int round,long seed,int rules){return opponent(round,seed,rules,Difficulty.NORMAL,GameMode.STANDARD);}
    static Run opponent(int round,long seed,int rules,Difficulty difficulty,GameMode mode){return opponent(round,seed,rules,difficulty,mode,null);}
    static Run opponent(int round,long seed,int rules,Difficulty difficulty,GameMode mode,Rival rival){
        Run r=new Run(seed^0x6a09e667f3bcc909L);r.phase=Run.Phase.SHOP;r.round=round;r.gold=0;r.battleRules=rules;r.difficulty=difficulty;r.mode=mode;r.rows=round>=9?7:round>=5?6:5;
        int count=round<3?1+round/2:Math.min(3,2+(round>=5?1:0));
        if(rules>=5&&round>=4){
            r.playerClass=PlayerClass.values()[r.random(PlayerClass.values().length)];
            r.formation=Formation.values()[r.random(Formation.values().length)];
            if(round>=(rules>=6?difficulty.slotRound:8)){r.cols=Run.MAX_COLS;count=4;}
        }
        List<Integer> pool=creaturePool(round,rules>=8?8:4);
        Strategy style=round<4?Strategy.BALANCED:Strategy.values()[r.random(Strategy.values().length)];
        Faction chosen=Faction.values()[r.random(Faction.values().length)];if(rules>=8&&rival!=null){style=Strategy.FACTION;chosen=rival.faction;r.formation=rival.formation;}
        Set<Integer> picked=new HashSet<>();
        for(int i=0;i<count;i++){
            int best=-1,score=Integer.MIN_VALUE;
            for(int id:pool){Creature d=CREATURES.get(id);int value=r.random(10);
                if(round>=3){if(i==0)value+=(d.hp()+2*d.armor())/4;else value+=d.attack()/2+(d.ability()==Ability.HEAL||d.ability()==Ability.RENEW?2:0);
                    if(picked.contains(id))value-=4;
                    if(style==Strategy.FACTION&&faction(id)==chosen)value+=rival!=null?12:7;
                    if(style==Strategy.CONTROL&&(d.ability()==Ability.POISON||d.ability()==Ability.FROST||d.ability()==Ability.MARK))value+=4;
                    if(style==Strategy.OFFENSE&&(d.ability()==Ability.BURST||d.ability()==Ability.CLEAVE||d.ability()==Ability.EXECUTE))value+=4;}
                if(value>score){best=id;score=value;}}
            r.team[i]=new Run.Unit(best);picked.add(best);
            r.team[i].copies=Math.min(5,1+Math.max(0,(round-3+(rules>=6?difficulty.rankOffset:0))/3)*2);
        }
        int tier=Math.min(3,1+(round-1)/5),limit=Math.min(10,round+1),budget=Math.max(2,Math.min(rules>=5&&count==4?34:29,5+Math.min(round,100)*2)+(rules>=6?difficulty.budget+Math.min(20,r.threat()):0)+(rules>=8&&rival!=null?2:0));
        ArrayList<Integer> available=new ArrayList<>();for(int k=0;k<(rules<5?V4_ITEM_COUNT:V12_ITEM_COUNT);k++)if((!craftOnly(k)||rules>=8&&rival!=null&&round>=8&&ITEMS.get(k).kind()==rival.gear)&&ITEMS.get(k).tier()<=tier)available.add(k);
        for(int j=0;j<limit&&budget>=2;j++){
            int best=-1,bx=0,by=0,br=0,bestScore=Integer.MIN_VALUE;
            // Evaluate a few offers, choosing positions that favor real owners and adjacent synergies.
            for(int option=0;option<4;option++){
                int kind=available.get(r.random(available.size()));Item item=ITEMS.get(kind);if(item.cost()>budget)continue;
                for(int owner=0;owner<count;owner++){
                    int owned=0;for(Run.Placed p:r.pack)if(p.owner()==owner)owned++;
                    for(int rot=0;rot<4;rot++)for(int x=owner*2;x<owner*2+2;x++)for(int y=0;y<r.rows;y++){
                        if(!r.canPlace(kind,x,y,rot,-1))continue;
                        Run.Placed probe=new Run.Placed(-1,kind,x,y,rot);
                        int score=2*prefer(r.team[owner].def(),item.kind())/5+2*r.synergy(probe)-4*owned-item.cost()+r.random(3);
                        // Avoid wasting cells in empty companion zones if a shorter placement exists.
                        for(int[] cell:probe.cells())if((x+cell[0])/2>=count)score-=2;
                        if(rules>=5&&r.specialBonus(probe))score+=4;if(rules>=12){int affinity=Affinity.of(r.team[owner].kind).placementScore(r,owner,probe);score+=difficulty==Difficulty.EASY?affinity/2:affinity;}if(rules>=8&&rival!=null&&item.kind()==rival.gear)score+=5;
                        if(score>bestScore){bestScore=score;best=kind;bx=x;by=y;br=rot;}
                    }
                }
            }
            if(best<0)break;
            Run.Placed upgrade=null;if(rules>=7&&round>=4)for(Run.Placed it:r.pack)if(it.kind==best&&it.owner()==bx/2&&it.copies<4&&(upgrade==null||it.copies>upgrade.copies))upgrade=it;
            if(upgrade!=null)upgrade.copies++;else r.pack.add(new Run.Placed(r.nextUid++,best,bx,by,br));budget-=ITEMS.get(best).cost();
        }
        if(rules>=10){
            int countTalents=Math.max(0,Talent.earned(round)-(difficulty==Difficulty.EASY?1:0));
            for(int i=0;i<countTalents;i++){
                Talent choice=null;int bestScore=Integer.MIN_VALUE;
                for(Talent t:r.talentChoices()){
                    int score=0;for(Run.Placed it:r.pack){Kind kind=it.def().kind();score+=switch(t){
                        case SHARPNESS->kind==Kind.BLADE?2:0;case RUNES->kind==Kind.ARCANE?2:0;case FORTIFY->kind==Kind.SHIELD?2:0;
                        case MEDIC,RENEWAL->kind==Kind.FOOD||kind==Kind.HERB?2:0;case ELIXIR->kind==Kind.HERB?3:0;
                        case ARTISAN->craftOnly(it.kind)?3:0;case ENGINEER->kind==Kind.TOOL?3:0;
                        case LINK->r.pack.stream().anyMatch(other->r.adjacent(it,other))?1:0;default->0;};}
                    if(t==Talent.VITALITY||t==Talent.FLANKER)score+=count;
                    if(t==Talent.FORTRESS)score+=3;
                    if(score>bestScore){bestScore=score;choice=t;}
                }
                if(choice==null||!r.chooseTalent(choice))break;
            }
        }
        return r;
    }
}


