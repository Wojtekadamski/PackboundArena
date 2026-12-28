package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Tutorial.Step.*;

public final class EquipmentTutorialTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    public static void main(String[] args)throws Exception{
        Tutorial t=Tutorial.equipment();Run r=t.run;Run.Placed blade=t.blade(),rune=t.rune();
        check(t.equipmentOnly&&!t.forgeOnly&&t.step==GEAR_MOVE&&r.units()==2,"equipment training start");
        check(blade.cells().length==2&&blade.owner()==0&&rune.owner()==2&&r.team[2]==null,"shape and empty owner");
        int first=r.stats(0).attack(),second=r.stats(1).attack();
        check(t.canDrag(blade)&&!t.canDrag(rune)&&!t.canDrop(blade,3,2)&&t.canDrop(blade,2,0),"guided move");
        check(r.move(blade.uid,2,0,0),"actual move");t.sync();check(t.step==GEAR_ROTATE&&r.stats(0).attack()==first-3&&r.stats(1).attack()==second+3,"transferred attack");
        check(r.rotate(blade.uid),"rotate");t.sync();check(t.step==GEAR_LINK&&blade.cells().length==2&&blade.rot%2==1,"rotation preserves two cells");
        check(t.canDrag(rune)&&t.canDrop(rune,2,1),"link target");
        check(r.move(rune.uid,2,1,0),"move rune");t.sync();check(t.step==GEAR_INFO&&r.synergy(rune)>0&&r.stats(1).attack()==second+6,"adjacency and rune added");
        t.viewEquipmentInfo(0);check(t.step==GEAR_INFO,"requires rune info");
        t.viewEquipmentInfo(4);check(t.step==GEAR_FIGHT,"info step");
        check(r.startBattle(),"actual battle");t.sync();check(t.step==GEAR_FIGHT,"wait combat");
        check(r.battle.frames().stream().anyMatch(f->f.event()==BattleEngine.Event.ITEM&&f.side()==0),"actual equipment activation");
        check(r.resolveBattle(),"resolve");t.sync();check(t.step==GEAR_REPORT,"report lesson");
        check(BattleReport.of(r.battle).gear.stream().anyMatch(a->a.side()==0&&a.activations()>0),"real report");t.viewEquipmentReport();check(t.step==GEAR_FINISH&&t.equipmentStep()==6,"finish");
        System.out.println("PASS "+checks+" interactive equipment tutorial checks");
    }
}
