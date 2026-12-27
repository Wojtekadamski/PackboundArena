package pl.packbound.arena;

import java.util.*;

/** Device-local progression. Never counts simulated AI or tutorial battles. */
public final class Profile {
    public enum Achievement {
        FIRST("Pierwsza wyprawa","Ukończ 1 rozgrywkę.",1),
        VICTOR("Zwycięzca areny","Wygraj rozgrywkę klasyczną, dzienną lub rankingową.",1),
        TEN("Łowca zwycięstw","Wygraj 10 starć. Nagroda: 3 alternatywni starterzy.",10),
        FORGER("Rzemieślnik","Połącz 5 receptur w ukończonych rozgrywkach.",5),
        EVOLUTION("Mistrz ewolucji","Osiągnij rangę 3.",1),
        SQUAD("Pełna kompania","Rozbuduj drużynę do 4 slotów i ukończ wyprawę.",1),
        DAILY("Codzienny podróżnik","Ukończ wyzwanie dnia.",1),
        SURVIVOR("Bez granic","Osiągnij 20 rund w trybie bez końca.",20),
        VETERAN("Weteran","Wygraj na trudnym poziomie lub Koszmarze.",1),
        MASTER("Mistrz koszmaru","Wygraj rozgrywkę na Koszmarze.",1);
        public final String title,description;public final int target;
        Achievement(String title,String description,int target){this.title=title;this.description=description;this.target=target;}
    }
    public record Entry(long id,GameMode mode,Difficulty difficulty,PlayerClassLabel playerClass,long day,int rounds,int wins,long score,boolean won){}
    /** Persist a stable integer rather than a localized class name. */
    public enum PlayerClassLabel { ADVENTURER, SMITH, ALCHEMIST, DRUID, MAGE }
    long completed,victories,totalWins,crafted;int maxRank,maxSlots,bestEndless,hardWins,nightmareWins;long dailyCompleted;
    long dailyDay=-1,dailyBest;
    final LinkedHashSet<Long> seen=new LinkedHashSet<>();
    final ArrayList<Entry> entries=new ArrayList<>();
    public long completed(){return completed;}
    public long victories(){return victories;}
    public long totalWins(){return totalWins;}
    public long crafted(){return crafted;}
    public int bestEndless(){return bestEndless;}
    public long dailyBest(long day){return dailyDay==day?dailyBest:0;}
    public boolean seen(long id){return seen.contains(id);}
    public long progress(Achievement a){
        return switch(a){case FIRST->completed;case VICTOR->victories;case TEN->totalWins;case FORGER->crafted;case EVOLUTION->maxRank==3?1:0;case SQUAD->maxSlots==4?1:0;case DAILY->dailyCompleted;case SURVIVOR->bestEndless;case VETERAN->hardWins;case MASTER->nightmareWins;};
    }
    public boolean unlocked(Achievement a){return progress(a)>=a.target;}
    public boolean alternateStarters(){return unlocked(Achievement.TEN);}
    public int achievementCount(){int n=0;for(Achievement a:Achievement.values())if(unlocked(a))n++;return n;}
    public boolean record(Run g){
        if(!g.terminal()||g.profileRecorded||seen.contains(g.runId))return false;
        // The active save flag plus a bounded receipt log makes retries idempotent.
        seen.add(g.runId);while(seen.size()>512){Iterator<Long> it=seen.iterator();it.next();it.remove();}
        completed++;boolean won=g.phase==Run.Phase.WON;
        if(won){victories++;if(g.difficulty==Difficulty.HARD||g.difficulty==Difficulty.NIGHTMARE)hardWins++;if(g.difficulty==Difficulty.NIGHTMARE)nightmareWins++;}
        totalWins+=g.wins;crafted+=g.craftCount;maxRank=Math.max(maxRank,g.peakRank);for(Run.Unit u:g.team)if(u!=null)maxRank=Math.max(maxRank,u.rank());
        maxSlots=Math.max(maxSlots,g.activeSlots());if(g.mode==GameMode.ENDLESS)bestEndless=Math.max(bestEndless,g.round);
        if(g.mode==GameMode.DAILY){
            dailyCompleted++;
            if(g.day>dailyDay){dailyDay=g.day;dailyBest=g.score();}
            else if(g.day==dailyDay)dailyBest=Math.max(dailyBest,g.score());
        }
        Entry e=new Entry(g.runId,g.mode,g.difficulty,PlayerClassLabel.values()[g.playerClass.ordinal()],g.day,g.round,g.wins,g.score(),won);
        if(g.mode==GameMode.DAILY){
            Entry old=null;for(Entry x:entries)if(x.mode==GameMode.DAILY&&x.day==g.day){old=x;break;}
            if(old!=null&&old.score>=e.score)return true;
            if(old!=null)entries.remove(old);
        }
        entries.add(e);entries.sort(Comparator.comparingLong(Entry::score).reversed().thenComparingLong(Entry::id));
        int n=0;Iterator<Entry> it=entries.iterator();while(it.hasNext()){Entry x=it.next();if(x.mode==g.mode&&x.difficulty==g.difficulty&&++n>3)it.remove();}
        return true;
    }
    public List<Entry> leaderboard(GameMode mode,Difficulty difficulty){
        ArrayList<Entry> list=new ArrayList<>();for(Entry e:entries)if(e.mode==mode&&e.difficulty==difficulty)list.add(e);return Collections.unmodifiableList(list);
    }
}
