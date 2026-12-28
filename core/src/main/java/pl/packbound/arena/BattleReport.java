package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.BattleEngine.*;

/** All values come from emitted combat frames; no estimations of actual HP damage. */
public final class BattleReport {
    public record Totals(int damage,int received,int healing,int blocked,int effects,int combos){}
    public record GearTotals(int side,int kind,int activations,int damage,int healing,int shield,int blocked){}
    public final List<GearTotals> gear;
    public final int[][] itemUses;
    public final Totals[][] units;
    public final Totals[] sides;
    public final List<Frame> log;
    public final int ticks;
    private BattleReport(Totals[][] units,Totals[] sides,List<Frame> log,int ticks,List<GearTotals> gear,int[][] itemUses){this.units=units;this.sides=sides;this.log=log;this.ticks=ticks;this.gear=gear;this.itemUses=itemUses;}
    static Totals from(int[] t){return new Totals(t[0],t[1],t[2],t[3],t[4],t[5]);}
    public static BattleReport of(Result result){
        int[][][] stats=new int[2][Run.SLOTS][6];int[][] total=new int[2][6];
        List<Frame> frames=result.frames();ArrayList<Frame> log=new ArrayList<>();int[][][] gearStats=new int[2][Catalog.ITEMS.size()][5];int[][] itemUses=new int[2][Run.SLOTS];Frame prior=null;Set<String> counted=new HashSet<>();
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
            if(f.event()==Event.ITEM&&f.itemKind()>=0&&f.itemKind()<Catalog.ITEMS.size()&&f.side()>=0){
                int[] g=gearStats[f.side()][f.itemKind()];boolean first=counted.add(f.side()+":"+f.itemUid()+":"+f.tick());if(first){g[0]++;if(f.actor()>=0)itemUses[f.side()][f.actor()]++;}g[1]+=Math.max(0,f.damage());g[2]+=Math.max(0,-f.damage());g[4]+=f.blocked();
                if(prior!=null&&f.targetSide()>=0&&f.target()>=0&&f.side()==f.targetSide())g[3]+=Math.max(0,f.shields()[f.targetSide()][f.target()]-prior.shields()[f.targetSide()][f.target()]);
            }
            log.add(f);prior=f;
        }
        Totals[][] units=new Totals[2][Run.SLOTS];for(int s=0;s<2;s++)for(int i=0;i<Run.SLOTS;i++)units[s][i]=from(stats[s][i]);
        ArrayList<GearTotals> gear=new ArrayList<>();
        for(int side=0;side<2;side++)for(int k=0;k<Catalog.ITEMS.size();k++){int[] a=gearStats[side][k];if(a[0]>0)gear.add(new GearTotals(side,k,a[0],a[1],a[2],a[3],a[4]));}
        return new BattleReport(units,new Totals[]{from(total[0]),from(total[1])},List.copyOf(log),frames.get(frames.size()-1).tick(),List.copyOf(gear),itemUses);
    }
}
