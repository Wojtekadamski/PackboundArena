package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class Run {
    public static final int COLS=6,ROWS=5,SLOTS=3,OFFERS=4,MAX_ROUNDS=16,WIN_TARGET=10;
    public enum Phase { PICK, SHOP, BATTLE, RESULT, WON, LOST }
    public static final class Unit {
        public final int kind;public int copies=1;
        public Unit(int kind){this.kind=kind;}
        public Creature def(){return CREATURES.get(kind);}
        public int rank(){return 1+(copies-1)/2;}
    }
    public static final class Placed {
        public final int uid,kind;public int x,y,rot;
        Placed(int uid,int kind,int x,int y,int rot){this.uid=uid;this.kind=kind;this.x=x;this.y=y;this.rot=rot;}
        public Item def(){return ITEMS.get(kind);}
        public int owner(){return Math.min(SLOTS-1,x/2);}
        public int[][] cells(){return shape(kind,rot);}
    }
    public static final class Offer {
        public final boolean creature;public final int kind;public boolean frozen;
        Offer(boolean creature,int kind){this.creature=creature;this.kind=kind;}
        public int price(){return creature?CREATURES.get(kind).cost():ITEMS.get(kind).cost();}
        public String title(){return creature?CREATURES.get(kind).name():ITEMS.get(kind).name();}
    }
    public record Stats(int hp,int attack,int armor,int cooldown,int synergy){}
    public final Unit[] team=new Unit[SLOTS];
    public final ArrayList<Placed> pack=new ArrayList<>();
    public final Offer[] offers=new Offer[OFFERS];
    public Phase phase=Phase.PICK;public int round=1,gold=10,hearts=5,wins,losses,draws,nextUid=1;public long rng,battleSeed;
    public int lastOutcome;public BattleEngine.Result battle;
    public Run(long seed){rng=seed==0?0x4f4f3e19acde1245L:seed;}
    int random(int bound){long x=rng;x^=x<<13;x^=x>>>7;x^=x<<17;rng=x;int r=(int)(x%bound);return r<0?r+bound:r;}
    long nextSeed(){random(Integer.MAX_VALUE);return rng;}
    public static int[][] shape(int kind,int rotation){
        int[][] base=ITEMS.get(kind).shape();int[][] out=new int[base.length][2];int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE;
        for(int i=0;i<base.length;i++){int x=base[i][0],y=base[i][1];for(int n=0;n<Math.floorMod(rotation,4);n++){int old=x;x=-y;y=old;}
            out[i][0]=x;out[i][1]=y;minX=Math.min(minX,x);minY=Math.min(minY,y);}
        for(int[] cell:out){cell[0]-=minX;cell[1]-=minY;}return out;
    }
    public boolean pick(int kind){if(phase!=Phase.PICK||kind<0||kind>2)return false;team[0]=new Unit(kind);pack.add(new Placed(nextUid++,0,0,0,0));phase=Phase.SHOP;fillOffers(false);return true;}
    public Placed itemAt(int x,int y){for(Placed p:pack)for(int[] c:p.cells())if(p.x+c[0]==x&&p.y+c[1]==y)return p;return null;}
    public Placed byId(int uid){for(Placed p:pack)if(p.uid==uid)return p;return null;}
    public boolean canPlace(int kind,int x,int y,int rot,int ignore){
        if(kind<0||kind>=ITEMS.size())return false;
        for(int[] c:shape(kind,rot)){int a=x+c[0],b=y+c[1];if(a<0||a>=COLS||b<0||b>=ROWS)return false;Placed occupant=itemAt(a,b);if(occupant!=null&&occupant.uid!=ignore)return false;}return true;
    }
    int[] firstFit(int kind){
        for(int rot=0;rot<4;rot++)for(int x=0;x<COLS;x++)for(int y=0;y<ROWS;y++)if(canPlace(kind,x,y,rot,-1))return new int[]{x,y,rot};return null;
    }
    public boolean move(int uid,int x,int y,int rot){if(phase!=Phase.SHOP)return false;Placed p=byId(uid);if(p==null||!canPlace(p.kind,x,y,rot,p.uid))return false;p.x=x;p.y=y;p.rot=Math.floorMod(rot,4);return true;}
    public boolean rotate(int uid){Placed p=byId(uid);if(p==null)return false;for(int[] d:new int[][]{{0,0},{-1,0},{0,-1},{1,0},{0,1}})if(move(uid,p.x+d[0],p.y+d[1],p.rot+1))return true;return false;}
    public boolean adjacent(Placed a,Placed b){
        if(a.uid==b.uid)return false;for(int[] c:a.cells())for(int[] d:b.cells())if(Math.abs(a.x+c[0]-b.x-d[0])+Math.abs(a.y+c[1]-b.y-d[1])==1)return true;return false;
    }
    public int synergy(Placed a){Kind kind=a.def().kind();int count=0;if(kind!=Kind.ARCANE&&kind!=Kind.HERB)return 0;
        for(Placed b:pack)if(adjacent(a,b)&&(kind==Kind.ARCANE&&b.def().kind()==Kind.BLADE||kind==Kind.HERB&&b.def().kind()==Kind.FOOD))count++;return Math.min(3,count);}
    public Stats stats(int slot){
        Unit u=team[slot];if(u==null)return new Stats(0,0,0,0,0);Creature d=u.def();int rank=u.rank(),hp=d.hp()+(rank-1)*6,atk=d.attack()+(rank-1)*2,armor=d.armor(),cd=d.cooldown(),syn=0;
        for(Placed p:pack)if(p.owner()==slot){Item i=p.def();hp+=i.hp();atk+=i.attack();armor+=i.armor();cd-=i.speed();int n=synergy(p);syn+=n;if(i.kind()==Kind.ARCANE)atk+=n*2;if(i.kind()==Kind.HERB)hp+=n*2;}
        return new Stats(hp,atk,Math.min(12,armor),Math.max(2,cd),syn);
    }
    void fillOffers(boolean preserve){
        int tier=Math.min(3,1+(round-1)/4);
        for(int i=0;i<OFFERS;i++){if(preserve&&offers[i]!=null&&offers[i].frozen)continue;
            if(i<2){int max=round<3?6:round<6?10:CREATURES.size();offers[i]=new Offer(true,random(max));}
            else{ArrayList<Integer> ids=new ArrayList<>();for(int k=0;k<ITEMS.size();k++)if(ITEMS.get(k).tier()<=tier)ids.add(k);offers[i]=new Offer(false,ids.get(random(ids.size())));}
        }
    }
    public boolean reroll(){if(phase!=Phase.SHOP||gold<1)return false;gold--;fillOffers(true);return true;}
    public boolean freeze(int i){if(phase!=Phase.SHOP||i<0||i>=OFFERS||offers[i]==null)return false;offers[i].frozen=!offers[i].frozen;return true;}
    public boolean buy(int i){
        if(phase!=Phase.SHOP||i<0||i>=OFFERS||offers[i]==null)return false;Offer o=offers[i];if(gold<o.price())return false;
        if(o.creature){int merge=-1,empty=-1;for(int j=0;j<SLOTS;j++){if(team[j]==null&&empty<0)empty=j;else if(team[j]!=null&&team[j].kind==o.kind&&team[j].copies<5)merge=j;}
            if(merge>=0)team[merge].copies++;else if(empty>=0)team[empty]=new Unit(o.kind);else return false;
        }else{int[] pos=firstFit(o.kind);if(pos==null)return false;pack.add(new Placed(nextUid++,o.kind,pos[0],pos[1],pos[2]));}
        gold-=o.price();offers[i]=null;return true;
    }
    public boolean swap(int a,int b){if(phase!=Phase.SHOP||a<0||a>=SLOTS||b<0||b>=SLOTS)return false;Unit tmp=team[a];team[a]=team[b];team[b]=tmp;return true;}
    public int units(){int n=0;for(Unit u:team)if(u!=null)n++;return n;}
    public boolean sellUnit(int slot){if(phase!=Phase.SHOP||slot<0||slot>=SLOTS||team[slot]==null||units()<=1)return false;gold+=Math.max(1,team[slot].def().cost()*team[slot].copies/2);team[slot]=null;return true;}
    public boolean sellItem(int uid){if(phase!=Phase.SHOP)return false;Placed p=byId(uid);if(p==null)return false;gold+=Math.max(1,p.def().cost()/2);pack.remove(p);return true;}
    public boolean startBattle(){
        if(phase!=Phase.SHOP||units()==0)return false;battleSeed=nextSeed();battle=BattleEngine.fight(this,battleSeed);phase=Phase.BATTLE;return true;
    }
    public boolean resolveBattle(){
        if(phase!=Phase.BATTLE||battleSeed==0)return false;if(battle==null)battle=BattleEngine.fight(this,battleSeed);
        lastOutcome=battle.outcome();if(lastOutcome>0)wins++;else if(lastOutcome<0){losses++;hearts=Math.max(0,hearts-1);}else draws++;
        if(wins>=WIN_TARGET)phase=Phase.WON;else if(hearts==0||round>=MAX_ROUNDS)phase=Phase.LOST;else phase=Phase.RESULT;return true;
    }
    public boolean nextRound(){if(phase!=Phase.RESULT)return false;round++;gold=Math.min(20,gold+8+(lastOutcome>0?1:0));fillOffers(true);phase=Phase.SHOP;battle=null;battleSeed=0;return true;}
}
