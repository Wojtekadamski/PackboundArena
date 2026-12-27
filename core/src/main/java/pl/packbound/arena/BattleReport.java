package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.BattleEngine.*;

/** All values come from emitted combat frames; no estimations of actual HP damage. */
public final class BattleReport {
    public record Totals(int damage,int received,int healing,int blocked,int effects,int combos){}
    public final Totals[][] units;
    public final Totals[] sides;
    public final List<Frame> log;
    public final int ticks;
    private BattleReport(Totals[][] units,Totals[] sides,List<Frame> log,int ticks){this.units=units;this.sides=sides;this.log=log;this.ticks=ticks;}
    static Totals from(int[] t){return new Totals(t[0],t[1],t[2],t[3],t[4],t[5]);}
    public static BattleReport of(Result result){
        int[][][] stats=new int[2][Run.SLOTS][6];int[][] total=new int[2][6];
        List<Frame> frames=result.frames();ArrayList<Frame> log=new ArrayList<>();
        for(Frame f:frames){
            if(f.side()>=0&&f.targetSide()>=0&&f.side()!=f.targetSide()){
                if(f.damage()>0){total[f.side()][0]+=f.damage();total[f.targetSide()][1]+=f.damage();
                    if(f.actor()>=0)stats[f.side()][f.actor()][0]+=f.damage();
                    if(f.target()>=0)stats[f.targetSide()][f.target()][1]+=f.damage();}
                if(f.blocked()>0){total[f.targetSide()][3]+=f.blocked();if(f.target()>=0)stats[f.targetSide()][f.target()][3]+=f.blocked();}
            }
            if(f.side()>=0&&f.damage()<0){total[f.side()][2]-=f.damage();if(f.actor()>=0)stats[f.side()][f.actor()][2]-=f.damage();}
            if(f.side()>=0&&(f.event()==Event.STATUS||f.event()==Event.COMBO)){
                int k=f.event()==Event.STATUS?4:5;total[f.side()][k]++;if(f.actor()>=0)stats[f.side()][f.actor()][k]++;
            }
            log.add(f);
        }
        Totals[][] units=new Totals[2][Run.SLOTS];for(int s=0;s<2;s++)for(int i=0;i<Run.SLOTS;i++)units[s][i]=from(stats[s][i]);
        return new BattleReport(units,new Totals[]{from(total[0]),from(total[1])},List.copyOf(log),frames.get(frames.size()-1).tick());
    }
}
