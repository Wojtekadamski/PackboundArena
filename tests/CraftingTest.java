package pl.packbound.arena;

import java.util.*;
import java.nio.file.*;
import static pl.packbound.arena.Catalog.*;

public final class CraftingTest {
    static int checks;
    static void check(boolean b,String what){checks++;if(!b)throw new AssertionError(what);}
    static Run start(long seed){Run r=new Run(seed);check(r.pick(0),"starter");return r;}
    static Run.Placed add(Run r,int kind,int x,int y,int rot){check(r.canPlace(kind,x,y,rot,-1),"fixture placement "+kind);Run.Placed p=new Run.Placed(r.nextUid++,kind,x,y,rot);r.pack.add(p);return p;}
    static Run legacy(String name)throws Exception{return RunSave.decode(Base64.getMimeDecoder().decode(Files.readString(Path.of("tests/fixtures/"+name+".b64"))));}
    static void invariant(Run r){Set<Integer> cells=new HashSet<>();for(Run.Placed p:r.pack)for(int[] a:p.cells()){int x=p.x+a[0],y=p.y+a[1];check(x>=0&&x<Run.COLS&&y>=0&&y<r.rows,"within bounds");check(cells.add(y*Run.COLS+x),"no overlap");}}
    public static void main(String[] args)throws Exception{
        check(ITEMS.size()==54&&RECIPES.size()==20,"catalog");Set<Integer> result=new HashSet<>();for(Recipe rec:RECIPES){check(result.add(rec.result())&&craftOnly(rec.result()),"unique recipe");check(recipe(rec.second(),rec.first())==rec,"order independent");}
        Run old=legacy("v1-shop");check(old.rows==5&&old.phase==Run.Phase.SHOP&&old.battleRules==1&&old.pack.size()==4,"v1 shop");
        Run pre=legacy("v1-battle");check(pre.phase==Run.Phase.BATTLE&&pre.battleRules==1&&pre.battle.outcome()==-1&&pre.battle.frames().size()==15,"legacy replay unchanged");
        Run post=legacy("v1-result");check(post.phase==Run.Phase.RESULT&&post.lastOutcome==-1&&post.battle.outcome()==-1,"legacy result unchanged");
        check(RunSave.decode(RunSave.encode(pre)).battle.frames().size()==15,"v2 re-encode old replay");
        Run r=start(7);check(!r.expand(),"round one locked");r.round=2;
        int oldGold=r.gold;check(r.expand()&&r.rows==6&&r.gold==oldGold-6,"expand six cells");check(!r.expand(),"second expansion locked");
        r.gold=20;r.round=5;check(r.expand()&&r.rows==7&&r.gold==11,"second expansion");check(!r.expand(),"max rows");
        Run.Placed rune=add(r,4,0,2,0),blade=r.pack.get(0);check(r.craftOptions(blade.uid).size()==1,"adjacent recipe shown");
        int gold=r.gold;int next=r.nextUid;check(r.craft(blade.uid,rune.uid),"forge sword");
        check(r.pack.size()==1&&r.byId(next)!=null&&r.byId(next).kind==18&&r.gold==gold-1&&r.craftCount==1,"atomic transaction");
        check(r.stats(0).burn()==2,"crafted combat effect");
        check(!r.craft(blade.uid,rune.uid),"no double craft");
        Run.Placed phoenix=add(r,12,2,1,0);Run.Placed fire=r.byId(next);
        if(!r.adjacent(fire,phoenix)){check(r.move(phoenix.uid,2,1,0),"move material");}
        check(r.craft(fire.uid,phoenix.uid),"chain recipe");check(r.pack.size()==1&&r.pack.get(0).kind==26,"advanced item");
        check(r.stats(0).burn()==3&&r.stats(0).regeneration()==2,"advanced effects");
        check(r.move(r.pack.get(0).uid,0,4,r.pack.get(0).rot)||r.move(r.pack.get(0).uid,0,4,0),"expanded rows usable");
        invariant(r);Run reload=RunSave.decode(RunSave.encode(r));check(reload.rows==7&&reload.craftCount==2&&reload.pack.get(0).kind==26,"expansion and crafting persisted");
        Run blocked=start(8);Run.Placed distant=add(blocked,4,5,4,0);int count=blocked.pack.size();check(!blocked.craft(blocked.pack.get(0).uid,distant.uid)&&blocked.pack.size()==count,"nonadjacent rejected");
        check(blocked.move(distant.uid,1,1,0),"adjacent");blocked.gold=0;check(!blocked.craft(blocked.pack.get(0).uid,distant.uid)&&blocked.pack.size()==count,"funds rejected");
        Run full=start(99);Run.Placed fullRune=add(full,4,0,2,0);
        for(int x=0;x<Run.COLS;x++)for(int y=0;y<full.rows;y++)if(full.itemAt(x,y)==null)add(full,2,x,y,0);
        int fullGold=full.gold,fullCount=full.pack.size();check(!full.craft(full.pack.get(0).uid,fullRune.uid)&&full.pack.size()==fullCount&&full.gold==fullGold,"no fit atomic");
        Run syn=start(1);Run.Placed tool=add(syn,5,1,0,0);check(syn.synergy(tool)==1&&syn.stats(0).cooldown()==3,"tool next to blade");
        Run.Placed shield=add(syn,1,1,1,0);check(syn.synergy(shield)==1&&syn.stats(0).armor()==4,"shield next to tool");
        Run.Placed food=add(syn,2,1,2,0);check(syn.synergy(food)==1&&syn.stats(0,11).hp()==26,"food next to shield");
        invariant(syn);
        Run play=start(999);play.gold=20;Run.Placed fireRune=add(play,4,0,2,0);check(play.craft(play.pack.get(0).uid,fireRune.uid),"craft before battle");check(play.startBattle(),"start");
        check(play.battle.frames().stream().anyMatch(f->f.message().equals("Podpalenie"))||play.battle.outcome()!=0,"combat resolved");check(play.resolveBattle(),"resolve");
        check(play.battleRules==Run.CURRENT_RULES,"new rules");Run migrated=RunSave.decode(RunSave.encode(play));check(migrated.battle.outcome()==play.battle.outcome(),"new replay deterministic");
        System.out.println("PASS "+checks+" crafting, expansion, synergy and legacy checks");
    }
}




