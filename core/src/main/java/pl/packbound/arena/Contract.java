package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

/** Optional, deterministic side objectives; only prepared active equipment counts. */
public enum Contract {
    ALLIANCE("Braterstwo", "Dwa różne stworzenia jednej frakcji.", 1, 4, 2),
    COALITION("Koalicja", "Stworzenia co najmniej trzech różnych frakcji.", 1, 4, 3),
    ARMORY("Zbrojownia", "Każdy z co najmniej trzech towarzyszy ma aktywny przedmiot.", 1, 4, 3),
    SYNERGY("Sieć synergii", "Co najmniej dwa aktywne przedmioty z premią sąsiedztwa.", 1, 4, 2),
    FORGE("Mistrz kuźni", "Co najmniej jeden aktywny wytworzony przedmiot.", 1, 4, 1),
    VETERAN("Weterani", "Co najmniej jedno stworzenie rangi II lub III.", 1, 4, 1),
    UPGRADE("Ulepszony arsenał", "Dwa aktywne przedmioty rangi II lub III.", 2, 6, 2),
    BASTION("Żelazna straż", "Przedni towarzysz ma przynajmniej 4 pancerza lub 6 osłony.", 2, 6, 1),
    DUET("Ryzykowny duet", "Dokładnie dwóch towarzyszy, każdy ma aktywny przedmiot.", 2, 6, 2);
    public final String title,description;
    public final int stake,reward,target;
    Contract(String title,String description,int stake,int reward,int target){
        this.title=title;this.description=description;this.stake=stake;this.reward=reward;this.target=target;
    }
    public static boolean available(int round){return round>=3&&round%3==0;}
    /** One offer per archetype. Does not consume the shop or battle RNG. */
    public static List<Contract> offers(Run r){
        if(!available(r.round))return List.of();
        long seed=r.mode==GameMode.DAILY?GameMode.dailySeed(r.day):r.runId;
        Random random=new Random(seed^0x434f4e5452414354L^(long)r.round*0x9e3779b97f4a7c15L);
        Contract[] team={ALLIANCE,COALITION,VETERAN},gear={ARMORY,SYNERGY,FORGE},risk={UPGRADE,BASTION,DUET};
        return List.of(team[random.nextInt(team.length)],gear[random.nextInt(gear.length)],risk[random.nextInt(risk.length)]);
    }
    private static boolean active(Run r,Run.Placed p){return r.team[p.owner()]!=null;}
    private static int equipped(Run r){
        boolean[] owners=new boolean[Run.SLOTS];
        for(Run.Placed p:r.pack)if(active(r,p))owners[p.owner()]=true;
        int n=0;for(boolean b:owners)if(b)n++;return n;
    }
    public int progress(Run r){
        return switch(this){
            case ALLIANCE->{int n=0;for(Faction f:Faction.values())n=Math.max(n,r.factionCount(f));yield n;}
            case COALITION->{int n=0;for(Faction f:Faction.values())if(r.factionCount(f)>0)n++;yield n;}
            case ARMORY->equipped(r)==r.units()?equipped(r):0;
            case SYNERGY->{int n=0;for(Run.Placed p:r.pack)if(active(r,p)&&r.synergy(p)>0)n++;yield n;}
            case FORGE->{int n=0;for(Run.Placed p:r.pack)if(active(r,p)&&craftOnly(p.kind))n++;yield n;}
            case VETERAN->{int n=0;for(Run.Unit u:r.team)if(u!=null&&u.rank()>=2)n++;yield n;}
            case UPGRADE->{int n=0;for(Run.Placed p:r.pack)if(active(r,p)&&p.rank()>=2)n++;yield n;}
            case BASTION->{Run.Stats s=r.stats(0);yield s.armor()>=4||s.guard()>=6?1:0;}
            case DUET->r.units()==2?equipped(r):0;
        };
    }
    public boolean ready(Run r){return progress(r)>=target;}
}
