package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class BattleEngine {
    private BattleEngine(){}
    public record Frame(int tick,int side,int actor,int targetSide,int target,String message,int damage,int[][] hp,int[][] shields,int[][] effects,int blocked,Event event,int itemKind,int itemUid,int itemCooldown,int itemChargesLeft){
        public Frame(int tick,int side,int actor,int targetSide,int target,String message,int damage,int[][] hp,int[][] shields,int[][] effects,int blocked,Event event){
            this(tick,side,actor,targetSide,target,message,damage,hp,shields,effects,blocked,event,-1,-1,0,-1);
        }
        public Frame(int tick,int side,int actor,int targetSide,int target,String message,int damage,int[][] hp,int[][] shields){
            this(tick,side,actor,targetSide,target,message,damage,hp,shields,new int[2][Run.LEGACY_SLOTS],0,Event.NORMAL);
        }
    }
    public enum Event { NORMAL, HIT, HEAL, STATUS, DOT, COMBO, CLEANSE, DEFEND, ITEM }
    public enum Status {
        POISON("TRU","Trucizna","1 HP na tyknięcie, omija pancerz i osłonę",0xff8ad975),
        BURN("OG","Podpalenie","2 obrażenia co 2 tyknięcia; osłona chroni",0xffff9d53),
        BLEED("KR","Krwawienie","2 HP co 2 tyknięcia, omija osłonę",0xffec6c79),
        STUN("ST","Ogłuszenie","Opóźnia akcję; po nim czasowa odporność",0xfff9d56d),
        FREEZE("MR","Zamrożenie","Opóźnia atak i wydłuża odnowienie",0xff9adcf4),
        MARK("OS","Osłabienie","Pancerz niższy o 2 na czas efektu",0xffc7a6ed);
        public final String shortName,title,description;public final int color;
        Status(String shortName,String title,String description,int color){this.shortName=shortName;this.title=title;this.description=description;this.color=color;}
        public int bit(){return 1<<ordinal();}
    }
    public record Result(int outcome,int[][] kinds,int[][] ranks,int[][] maxHp,List<Frame> frames){}
    private static final class Fighter {
        final int kind,rank,maxHp,attack,armor,cooldown,regen,burn,frost;final Ability ability;
        int hp,shield,next,actions,poison,mark,lastCounter=-3;
        Fighter(Run.Unit u,Run.Stats s){kind=u.kind;rank=u.rank();maxHp=hp=s.hp();attack=s.attack();armor=s.armor();cooldown=s.cooldown();shield=s.guard();regen=s.regeneration();burn=s.burn();frost=s.frost();ability=u.def().ability();next=ability==Ability.HASTE?1:cooldown;}
        boolean alive(){return hp>0;}
    }
    private static int first(Fighter[] a){for(int i=0;i<a.length;i++)if(a[i]!=null&&a[i].alive())return i;return -1;}
    private static int lowest(Fighter[] a){int r=-1;for(int i=0;i<a.length;i++)if(a[i]!=null&&a[i].alive()&&(r<0||a[i].hp<a[r].hp))r=i;return r;}
    private static int wounded(Fighter[] a){int r=-1;for(int i=0;i<a.length;i++)if(a[i]!=null&&a[i].alive()&&(r<0||a[i].maxHp-a[i].hp>a[r].maxHp-a[r].hp))r=i;return r;}
    private static int hurt(Fighter f,int amount){
        int actual=Math.max(1,amount-Math.max(0,f.armor-f.mark));int guard=Math.min(actual,f.shield);f.shield-=guard;actual-=guard;int before=f.hp;f.hp=Math.max(0,f.hp-actual);return before-f.hp;
    }
    private static int[][] current(Fighter[][] f,boolean shield){int[][] a=new int[2][Run.LEGACY_SLOTS];for(int i=0;i<2;i++)for(int j=0;j<Run.LEGACY_SLOTS;j++)if(f[i][j]!=null)a[i][j]=shield?f[i][j].shield:f[i][j].hp;return a;}
    private static void frame(ArrayList<Frame> f,int tick,int side,int actor,int ts,int target,String msg,int dmg,Fighter[][] units){f.add(new Frame(tick,side,actor,ts,target,msg,dmg,current(units,false),current(units,true)));}
    public static Run opponent(int round,long seed){return opponent(round,seed,Run.CURRENT_RULES);}
    static Run opponent(int round,long seed,int rules){
        if(rules>=4)return TacticalAI.opponent(round,seed,rules);
        Run r=new Run(seed^0x6a09e667f3bcc909L);r.phase=Run.Phase.SHOP;r.round=round;r.gold=0;r.battleRules=rules;if(rules>=2)r.rows=round>=9?7:round>=5?6:5;
        int count=round<3?1+round/2:Math.min(3,2+(round>=5?1:0));
        for(int i=0;i<count;i++){List<Integer> pool=creaturePool(round,rules);r.team[i]=new Run.Unit(pool.get(r.random(pool.size())));r.team[i].copies=Math.min(5,1+Math.max(0,(round-3)/3)*2);}
        int n=Math.min(10,round+1);
        for(int j=0;j<n;j++){int tier=Math.min(3,1+(round-1)/5);ArrayList<Integer> valid=new ArrayList<>();for(int k=0;k<(rules==1?LEGACY_ITEM_COUNT:V3_ITEM_COUNT);k++)if(ITEMS.get(k).tier()<=tier&&!craftOnly(k))valid.add(k);
            int kind=valid.get(r.random(valid.size()));int owner=r.random(count);int[] pos=null;
            for(int rot=0;rot<4&&pos==null;rot++)for(int x=owner*2;x<owner*2+2&&pos==null;x++)for(int y=0;y<r.rows;y++)if(r.canPlace(kind,x,y,rot,-1)){pos=new int[]{x,y,rot};break;}
            if(pos!=null)r.pack.add(new Run.Placed(r.nextUid++,kind,pos[0],pos[1],pos[2]));
        }return r;
    }
    public static Result fight(Run player,long seed){
        return fight(player,player.battleRules>=6?TacticalAI.opponent(player.round,seed,player.battleRules,player.difficulty,player.mode,player.battleRules>=8?player.rival():null):opponent(player.round,seed,player.battleRules),seed,player.battleRules);
    }
    public static Result fight(Run player,Run opponent,long seed){return fight(player,opponent,seed,player.battleRules);}
    static Result fight(Run player,Run opponent,long seed,int rules){
        if(rules>=4)return TacticalBattle.fight(player,opponent,seed,rules);
        Fighter[][] f=new Fighter[2][Run.LEGACY_SLOTS];int[][] kinds=new int[2][Run.LEGACY_SLOTS],ranks=new int[2][Run.LEGACY_SLOTS],max=new int[2][Run.LEGACY_SLOTS];
        Run[] sides={player,opponent};for(int side=0;side<2;side++)for(int i=0;i<Run.LEGACY_SLOTS;i++){Run.Unit u=sides[side].team[i];kinds[side][i]=-1;if(u!=null){Fighter v=new Fighter(u,sides[side].stats(i,rules));f[side][i]=v;kinds[side][i]=v.kind;ranks[side][i]=v.rank;max[side][i]=v.maxHp;}}
        for(int side=0;side<2;side++)for(Fighter v:f[side])if(v!=null&&v.ability==Ability.GUARD)for(Fighter ally:f[side])if(ally!=null)ally.shield+=3*v.rank;
        ArrayList<Frame> frames=new ArrayList<>();frame(frames,0,-1,-1,-1,-1,"Rozpoczyna się starcie",0,f);
        for(int tick=1;tick<=160;tick++){
            if(first(f[0])<0||first(f[1])<0)break;
            for(int side=0;side<2;side++)for(int i=0;i<Run.LEGACY_SLOTS;i++){Fighter v=f[side][i];if(v!=null&&v.alive()&&v.poison>0){v.poison--;v.hp=Math.max(0,v.hp-1);frame(frames,tick,1-side,-1,side,i,"Trucizna",1,f);}}
            // Alternate priority each tick, no source of random nondeterminism.
            int start=(int)((tick+(seed&1))&1);
            for(int order=0;order<2;order++){
                int side=(start+order)%2,other=1-side;
                for(int i=0;i<Run.LEGACY_SLOTS;i++){
                    Fighter v=f[side][i];if(v==null||!v.alive()||tick<v.next||first(f[other])<0)continue;v.next=tick+v.cooldown;v.actions++;
                    if(v.regen>0&&v.actions%3==0&&v.hp<v.maxHp){int before=v.hp;v.hp=Math.min(v.maxHp,v.hp+v.regen);frame(frames,tick,side,i,side,i,"Regeneracja ekwipunku",-(v.hp-before),f);}
                    int ally=wounded(f[side]);String name=CREATURES.get(v.kind).name();
                    if(v.ability==Ability.HEAL&&v.actions%2==0&&ally>=0&&f[side][ally].hp<f[side][ally].maxHp){Fighter a=f[side][ally];int before=a.hp;a.hp=Math.min(a.maxHp,a.hp+5*v.rank);frame(frames,tick,side,i,side,ally,name+" leczy",-(a.hp-before),f);continue;}
                    if(v.ability==Ability.SHIELD&&v.actions%2==0&&ally>=0){f[side][ally].shield=Math.min(18,f[side][ally].shield+4*v.rank);frame(frames,tick,side,i,side,ally,name+" osłania",0,f);continue;}
                    if(v.ability==Ability.SUPPORT&&v.actions%3==0){for(Fighter a:f[side])if(a!=null&&a.alive())a.next=Math.max(tick+1,a.next-1);frame(frames,tick,side,i,side,i,name+" przyspiesza szyk",0,f);}
                    if(v.ability==Ability.RENEW&&v.actions%3==0)for(int j=0;j<Run.LEGACY_SLOTS;j++){
                        Fighter a=f[side][j];if(a!=null&&a.alive()&&a.hp<a.maxHp){int before=a.hp;a.hp=Math.min(a.maxHp,a.hp+2*v.rank);frame(frames,tick,side,i,side,j,name+" odnawia",-(a.hp-before),f);}}
                    if(v.ability==Ability.BARRIER&&v.actions%3==0){for(Fighter a:f[side])if(a!=null&&a.alive())a.shield=Math.min(18,a.shield+2*v.rank);frame(frames,tick,side,i,side,i,name+" wzmacnia osłonę",0,f);}
                    int target=v.ability==Ability.SNIPE?lowest(f[other]):first(f[other]);Fighter enemy=f[other][target];int amount=v.attack;
                    if(v.ability==Ability.BURST&&v.actions%3==0)amount*=2;
                    if(v.ability==Ability.RAGE&&v.hp*2<=v.maxHp)amount+=3*v.rank;
                    if(v.ability==Ability.EXECUTE&&enemy.hp*3<=enemy.maxHp)amount+=3*v.rank;
                    int damage=hurt(enemy,amount);
                    if(enemy.alive()&&v.ability==Ability.MARK&&v.actions%2==0)enemy.mark=Math.min(3,enemy.mark+1);
                    if(enemy.alive()&&v.ability==Ability.POISON)enemy.poison=Math.max(enemy.poison,3*v.rank);
                    if(enemy.alive()&&v.burn>0)enemy.poison=Math.max(enemy.poison,v.burn);
                    if(enemy.alive()&&v.ability==Ability.FROST&&v.actions%2==0)enemy.next+=v.rank;
                    if(enemy.alive()&&v.frost>0&&v.actions%3==0)enemy.next+=v.frost;
                    if(v.ability==Ability.DRAIN)v.hp=Math.min(v.maxHp,v.hp+Math.max(1,damage/3));
                    frame(frames,tick,side,i,other,target,name+" atakuje",damage,f);
                    if(v.ability==Ability.CLEAVE&&v.actions%3==0){for(int j=0;j<Run.LEGACY_SLOTS;j++){Fighter extra=f[other][j];if(j!=target&&extra!=null&&extra.alive()){int splash=hurt(extra,Math.max(1,amount/2));frame(frames,tick,side,i,other,j,name+" rozprysk",splash,f);break;}}}
                    if(enemy.ability==Ability.COUNTER&&enemy.alive()&&v.alive()&&tick-enemy.lastCounter>=3){enemy.lastCounter=tick;int counter=hurt(v,2*enemy.rank);frame(frames,tick,other,target,side,i,"Kontratak",counter,f);}
                    if(enemy.ability==Ability.THORNS&&enemy.alive()&&v.alive()){int th=hurt(v,2+enemy.rank);frame(frames,tick,other,target,side,i,"Kolce",th,f);}
                }
            }
        }
        int a=first(f[0]),b=first(f[1]);int outcome=a<0&&b<0?0:a<0?-1:b<0?1:0;
        if(a>=0&&b>=0){int hp0=0,hp1=0;for(Fighter v:f[0])if(v!=null)hp0+=v.hp;for(Fighter v:f[1])if(v!=null)hp1+=v.hp;outcome=Integer.compare(hp0,hp1);}
        frame(frames,frames.get(frames.size()-1).tick()+1,-1,-1,-1,-1,outcome>0?"Zwycięstwo":outcome<0?"Porażka":"Remis",0,f);
        return new Result(outcome,kinds,ranks,max,Collections.unmodifiableList(frames));
    }
}





