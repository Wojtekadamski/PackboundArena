package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class CraftGuideTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run start(){Run r=new Run(345);r.pick(0);r.gold=20;return r;}
    static Run.Placed add(Run r,int kind,int x,int y,int rot){check(r.canPlace(kind,x,y,rot,-1),"fixture place");Run.Placed p=new Run.Placed(r.nextUid++,kind,x,y,rot);r.pack.add(p);return p;}
    public static void main(String[] args)throws Exception{
        Recipe recipe=RECIPES.get(0);Run r=start();int blade=r.pack.get(0).uid;
        check(r.inspectRecipe(recipe).state()==Run.CraftState.MISSING&&r.readyRecipeCount()==0,"missing");
        Run.Placed rune=add(r,4,3,3,0);
        check(r.inspectRecipe(recipe).state()==Run.CraftState.SEPARATED,"separated");
        check(r.suggestRecipe(blade).secondUid()==rune.uid,"suggest actual partner");
        check(r.move(rune.uid,1,1,0),"adjacent");
        Run.CraftHint ready=r.inspectRecipe(recipe);check(ready.state()==Run.CraftState.READY&&ready.option()!=null&&r.readyRecipeCount()==1,"ready");
        Run.Placed distant=add(r,4,5,4,0);check(r.inspectRecipe(recipe,distant.uid).state()==Run.CraftState.SEPARATED,"specific distant copy not globally ready");
        check(r.inspectRecipe(recipe,rune.uid).state()==Run.CraftState.READY,"specific adjacent copy");
        r.gold=0;check(r.inspectRecipe(recipe).state()==Run.CraftState.GOLD,"insufficient gold");
        r.gold=20;check(r.stashItem(rune.uid,0)&&r.stashItem(distant.uid,1),"stored ingredients");
        check(r.inspectRecipe(recipe).state()==Run.CraftState.STASH,"in stash");
        check(r.placeStored(0,0,2,0),"put back");check(r.inspectRecipe(recipe).state()==Run.CraftState.READY,"returned ready");
        for(int x=0;x<r.cols;x++)for(int y=0;y<r.rows;y++)if(r.itemAt(x,y)==null)add(r,2,x,y,0);
        check(r.inspectRecipe(recipe).state()==Run.CraftState.NO_ROOM,"needs room");
        byte[] before=RunSave.encode(r);for(Recipe q:RECIPES){r.inspectRecipe(q);r.suggestRecipe(blade);}check(Arrays.equals(before,RunSave.encode(r)),"inspection read-only");
        Run m=start();m.pack.clear();Run.Placed ambrozja=add(m,20,0,0,0),antidote=add(m,35,0,1,0);
        Recipe healing=Catalog.recipe(20,35);check(healing!=null&&m.inspectRecipe(healing).state()==Run.CraftState.READY,"screenshot recipe");
        check(m.craft(ambrozja.uid,antidote.uid)&&m.pack.get(0).kind==41&&m.stats(0).regeneration()==4,"healing ambrosia effects");
        Tutorial tutor=new Tutorial(true);check(tutor.forgeOnly&&tutor.step==Tutorial.Step.MOVE_RUNE,"forge training starts");
        Run t=tutor.run;check(t.inspectRecipe(recipe).state()==Run.CraftState.SEPARATED,"training separated");
        check(t.move(tutor.rune().uid,1,1,0),"training move");tutor.sync();check(tutor.step==Tutorial.Step.CRAFT,"training step craft");
        check(t.craft(t.pack.get(0).uid,tutor.rune().uid),"training craft");tutor.sync();check(tutor.step==Tutorial.Step.FINISH&&t.pack.get(0).kind==18&&t.stats(0).burn()==2,"training reward");
        System.out.println("PASS "+checks+" crafting guidance, statuses and training checks");
    }
}
