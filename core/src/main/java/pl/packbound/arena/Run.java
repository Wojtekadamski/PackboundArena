package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;

public final class Run {
    public static final int CURRENT_RULES=12;
    public static final int COLS=6,MAX_COLS=8,ROWS=5,MAX_ROWS=7,LEGACY_SLOTS=3,SLOTS=4,OFFERS=4,STASH_SLOTS=4,MAX_ROUNDS=16,WIN_TARGET=10;
    public enum Phase { PICK, SHOP, BATTLE, RESULT, WON, LOST }
    public static final class Unit {
        public final int kind;public int copies=1;
        public Unit(int kind){this.kind=kind;}
        public Creature def(){return CREATURES.get(kind);}
        public int rank(){return 1+(copies-1)/2;}
        public String evolution(){return rank()==3?"Mistrz":rank()==2?"Rozwinięty":"Podstawowy";}
        public Faction faction(){return Catalog.faction(kind);}
    }
    public static final class Placed {
        public final int uid,kind;public int x,y,rot,copies=1;
        Placed(int uid,int kind,int x,int y,int rot){this(uid,kind,x,y,rot,1);}
        Placed(int uid,int kind,int x,int y,int rot,int copies){this.uid=uid;this.kind=kind;this.x=x;this.y=y;this.rot=rot;this.copies=copies;}
        public int rank(){return itemRank(copies);}
        public Item def(){return ITEMS.get(kind);}
        public int owner(){return Math.min(SLOTS-1,x/2);}
        public int[][] cells(){return shape(kind,rot);}
    }
    public enum ShopFocus {
        BALANCED("Mieszane",2), CREATURES("Stworzenia",3), ITEMS("Ekwipunek",1);
        public final String title;public final int creatures;
        ShopFocus(String title,int creatures){this.title=title;this.creatures=creatures;}
    }
    public record Stored(int uid,int kind,int rot,int copies){
        public Stored(int uid,int kind,int rot){this(uid,kind,rot,1);}
        public Item def(){return ITEMS.get(kind);}public int[][] cells(){return shape(kind,rot);}public int rank(){return itemRank(copies);}
    }
    public static int itemRank(int copies){return copies>=4?3:copies>=2?2:1;}
    public static int upgradedStat(int base,int copies){
        if(base<=0||copies<2)return base;int pct=copies>=4?220:copies==3?160:100;return base+(base*pct+99)/100;
    }
    public static int upgradedSpeed(int base,int copies){return base<=0?base:base+itemRank(copies)-1;}
    public static final class Offer {
        public final boolean creature;public final int kind;public boolean frozen;
        Offer(boolean creature,int kind){this.creature=creature;this.kind=kind;}
        public int price(){return creature?CREATURES.get(kind).cost():ITEMS.get(kind).cost();}
        public String title(){return creature?CREATURES.get(kind).name():ITEMS.get(kind).name();}
    }
    public record Stats(int hp,int attack,int armor,int cooldown,int synergy,int guard,int regeneration,int burn,int frost){}
    public record CraftOption(int firstUid,int secondUid,Recipe recipe,int x,int y,int rot){}
    public final Unit[] team=new Unit[SLOTS];
    public final ArrayList<Placed> pack=new ArrayList<>();
    public final Offer[] offers=new Offer[OFFERS];
    public final Stored[] stash=new Stored[STASH_SLOTS];public ShopFocus shopFocus=ShopFocus.BALANCED;
    public Contract contract;public long scoutSeed;
    private final ArrayList<Talent> talents=new ArrayList<>();
    int earnedRelics,pendingRelics;
    public Phase phase=Phase.PICK;public int round=1,gold=10,hearts=5,wins,losses,draws,nextUid=1;public long rng,battleSeed;
    public ChallengeModifier modifier=ChallengeModifier.NONE;public GameMode mode=GameMode.STANDARD;public Difficulty difficulty=Difficulty.NORMAL;public long day,runId;public int peakRank=1;public boolean profileRecorded,alternateStarters;
    public PlayerClass playerClass=PlayerClass.ADVENTURER;public Formation formation=Formation.BALANCED;public int cols=COLS;
    public int lastOutcome,rows=ROWS,battleRules=CURRENT_RULES,craftCount;public BattleEngine.Result battle;
    public Run(long seed){rng=seed==0?0x4f4f3e19acde1245L:seed;runId=rng;}
    public boolean configure(GameMode mode,Difficulty difficulty,long day,long id,boolean alternate){
        if(phase!=Phase.PICK||mode==null||difficulty==null||id==0||mode==GameMode.DAILY&&(day<0||day>3000000))return false;
        this.mode=mode;this.difficulty=mode.difficulty(difficulty);this.day=mode==GameMode.DAILY?day:0;runId=id;
        alternateStarters=alternate&&(mode==GameMode.STANDARD||mode==GameMode.ENDLESS);modifier=mode==GameMode.DAILY?ChallengeModifier.forDay(day):ChallengeModifier.NONE;gold=this.difficulty.startGold+modifier.startBonus;
        if(mode==GameMode.DAILY)rng=GameMode.dailySeed(day);return true;
    }
    public Rival rival(){return battleRules>=8||phase==Phase.SHOP?Rival.forRound(round,mode==GameMode.DAILY?day:runId):null;}
    public List<Legendary> pendingLoot(){
        ArrayList<Legendary> out=new ArrayList<>();for(Legendary l:Legendary.values())if((pendingRelics&l.bit())!=0)out.add(l);return List.copyOf(out);
    }
    public boolean earnedLoot(Legendary l){return l!=null&&(earnedRelics&l.bit())!=0;}
    public Legendary currentLoot(){
        Legendary l=Legendary.forRival(rival());return l!=null&&(pendingRelics&l.bit())!=0?l:null;
    }
    public boolean canClaimLoot(Legendary l){
        return phase==Phase.SHOP&&l!=null&&(pendingRelics&l.bit())!=0&&(firstFit(l.itemId)!=null||freeStash()>=0);
    }
    public boolean claimLoot(Legendary l){
        if(!canClaimLoot(l))return false;
        int[] pos=firstFit(l.itemId);if(pos!=null)pack.add(new Placed(nextUid++,l.itemId,pos[0],pos[1],pos[2]));
        else stash[freeStash()]=new Stored(nextUid++,l.itemId,0);
        pendingRelics&=~l.bit();return true;
    }
    public int lootGold(){return Math.max(0,Math.min(Legendary.GOLD_ALTERNATIVE,20-gold));}
    public boolean sellLoot(Legendary l){
        if(phase!=Phase.SHOP||l==null||(pendingRelics&l.bit())==0||lootGold()==0)return false;
        gold+=lootGold();pendingRelics&=~l.bit();return true;
    }
    public List<Talent> talents(){return List.copyOf(talents);}
    public boolean hasTalent(Talent t){return talents.contains(t);}
    public int talentPoints(){return Math.max(0,Talent.earned(round)-talents.size());}
    long talentSeed(){return mode==GameMode.DAILY?GameMode.dailySeed(day):runId;}
    public List<Talent> talentChoices(){return talentPoints()>0?Talent.choices(talentSeed(),talents):List.of();}
    public boolean chooseTalent(Talent t){
        if(phase!=Phase.SHOP||t==null||!talentChoices().contains(t))return false;
        talents.add(t);return true;
    }
    boolean hasGear(int slot,Kind kind){
        for(Placed p:pack)if(p.owner()==slot&&p.def().kind()==kind)return true;return false;
    }
    public Affinity.Match affinity(int slot){return slot<0||slot>=activeSlots()||team[slot]==null?null:Affinity.of(team[slot].kind).match(this,slot);}
    public ActiveItem activeSpec(Placed p){return activeSpec(p,CURRENT_RULES);}
    ActiveItem activeSpec(Placed p,int rules){
        ActiveItem base=ActiveItem.of(p.kind,p.copies);if(rules<10)return base;
        int power=base.power(),cooldown=base.cooldown();Kind kind=base.kind();
        if(hasTalent(Talent.RUNES)&&kind==Kind.ARCANE)power++;
        if(hasTalent(Talent.FORTIFY)&&kind==Kind.SHIELD)power++;
        if(hasTalent(Talent.MEDIC)&&(kind==Kind.FOOD||kind==Kind.HERB))power+=2;
        if(hasTalent(Talent.ENGINEER)&&kind==Kind.TOOL){power++;cooldown--;}
        if(hasTalent(Talent.ARTISAN)&&kind!=Kind.TOOL&&craftOnly(p.kind))power++;
        if(hasTalent(Talent.LINK)&&team[p.owner()]!=null)for(Placed other:pack)if(other.uid!=p.uid&&team[other.owner()]!=null&&adjacent(p,other)){cooldown--;break;}
        if(rules>=12){Affinity.Match match=affinity(p.owner());if(match!=null&&match.paired()&&match.primaryUid()==p.uid){power+=match.affinity().power;cooldown-=match.affinity().cooldown;}}
        return new ActiveItem(kind,power,Math.max(4,cooldown),base.charges(),base.legendaryId());
    }
    public List<Contract> contracts(){return Contract.offers(this);}
    public boolean canChooseContract(Contract choice){
        return phase==Phase.SHOP&&choice!=null&&contracts().contains(choice)&&gold+(contract==null?0:contract.stake)>=choice.stake;
    }
    /** The stake is escrowed until the fight; before it starts a change or cancellation refunds it. */
    public boolean chooseContract(Contract choice){
        if(!canChooseContract(choice))return false;
        if(contract!=null)gold+=contract.stake;contract=choice;gold-=choice.stake;return true;
    }
    public boolean cancelContract(){
        if(phase!=Phase.SHOP||contract==null)return false;
        gold+=contract.stake;contract=null;return true;
    }
    public boolean canStartBattle(){return phase==Phase.SHOP&&units()>0&&(contract==null||contract.ready(this));}
    public int contractReward(){return contract!=null&&phase==Phase.RESULT&&lastOutcome>0&&contract.ready(this)?contract.reward:0;}
    public int scoutCost(){return difficulty.ordinal()>=Difficulty.HARD.ordinal()?2:1;}
    public boolean canScout(){return phase==Phase.SHOP&&scoutSeed==0&&gold>=scoutCost();}
    /** Lock this round's opponent before further shop RNG calls, to keep intelligence truthful. */
    public boolean buyScout(){
        if(!canScout())return false;
        gold-=scoutCost();scoutSeed=nextSeed();return true;
    }
    public Run scoutOpponent(){
        if(phase!=Phase.SHOP||scoutSeed==0)return null;
        return TacticalAI.opponent(round,scoutSeed,CURRENT_RULES,difficulty,mode,rival());
    }
    public int offerPrice(Offer o){return o.price()+modifier.price;}
    public int rerollCost(){return 1+modifier.reroll;}
    public boolean terminal(){return phase==Phase.WON||phase==Phase.LOST;}
    public long score(){return (long)wins*100+20L*draws+10L*hearts+round;}
    public int threat(){return mode==GameMode.ENDLESS?Math.min(200,Math.max(0,(round-16)/2)):0;}
    public boolean allowedStarter(int kind){return kind>=0&&kind<=2||alternateStarters&&kind>=12&&kind<=14;}
    int random(int bound){long x=rng;x^=x<<13;x^=x>>>7;x^=x<<17;rng=x;int r=(int)(x%bound);return r<0?r+bound:r;}
    long nextSeed(){random(Integer.MAX_VALUE);return rng;}
    public static int[][] shape(int kind,int rotation){
        int[][] base=ITEMS.get(kind).shape();int[][] out=new int[base.length][2];int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE;
        for(int i=0;i<base.length;i++){int x=base[i][0],y=base[i][1];for(int n=0;n<Math.floorMod(rotation,4);n++){int old=x;x=-y;y=old;}
            out[i][0]=x;out[i][1]=y;minX=Math.min(minX,x);minY=Math.min(minY,y);}
        for(int[] cell:out){cell[0]-=minX;cell[1]-=minY;}return out;
    }
    public int activeSlots(){return cols/2;}
    public boolean chooseClass(PlayerClass type){if(phase!=Phase.PICK||type==null)return false;playerClass=type;return true;}
    public boolean chooseFormation(Formation type){if(phase!=Phase.SHOP||type==null)return false;formation=type;return true;}
    public boolean specialTile(int x,int y){return playerClass!=PlayerClass.ADVENTURER&&x>=0&&x<cols&&x%2==0&&y==2;}
    public boolean specialBonus(Placed it){return specialTile(it.x,it.y)&&playerClass.matches(it.def());}
    public int craftFee(Recipe recipe){return Math.max(modifier==ChallengeModifier.CRAFT_FAIR?0:1,recipe.fee()-(playerClass==PlayerClass.SMITH?1:0)-(modifier==ChallengeModifier.CRAFT_FAIR?1:0));}
    public boolean canExpandTeam(){return phase==Phase.SHOP&&cols==COLS&&round>=6&&gold>=8;}
    public boolean expandTeam(){if(!canExpandTeam())return false;gold-=8;cols=MAX_COLS;return true;}
    public boolean pick(int kind){if(phase!=Phase.PICK||!allowedStarter(kind))return false;team[0]=new Unit(kind);pack.add(new Placed(nextUid++,0,0,0,0));phase=Phase.SHOP;fillOffers(false);return true;}
    public Placed itemAt(int x,int y){for(Placed p:pack)for(int[] c:p.cells())if(p.x+c[0]==x&&p.y+c[1]==y)return p;return null;}
    public Placed byId(int uid){for(Placed p:pack)if(p.uid==uid)return p;return null;}
    public boolean canPlace(int kind,int x,int y,int rot,int ignore){
        if(kind<0||kind>=ITEMS.size())return false;
        for(int[] c:shape(kind,rot)){int a=x+c[0],b=y+c[1];if(a<0||a>=cols||b<0||b>=rows)return false;Placed occupant=itemAt(a,b);if(occupant!=null&&occupant.uid!=ignore)return false;}return true;
    }
    int[] firstFit(int kind){
        for(int rot=0;rot<4;rot++)for(int x=0;x<cols;x++)for(int y=0;y<rows;y++)if(canPlace(kind,x,y,rot,-1))return new int[]{x,y,rot};return null;
    }
    public boolean move(int uid,int x,int y,int rot){if(phase!=Phase.SHOP)return false;Placed p=byId(uid);if(p==null||!canPlace(p.kind,x,y,rot,p.uid))return false;p.x=x;p.y=y;p.rot=Math.floorMod(rot,4);return true;}
    public boolean rotate(int uid){Placed p=byId(uid);if(p==null)return false;for(int[] d:new int[][]{{0,0},{-1,0},{0,-1},{1,0},{0,1}})if(move(uid,p.x+d[0],p.y+d[1],p.rot+1))return true;return false;}
    public boolean adjacent(Placed a,Placed b){
        if(a.uid==b.uid)return false;for(int[] c:a.cells())for(int[] d:b.cells())if(Math.abs(a.x+c[0]-b.x-d[0])+Math.abs(a.y+c[1]-b.y-d[1])==1)return true;return false;
    }
    public int synergy(Placed a){return synergy(a,2);}
    int synergy(Placed a,int rules){
        Kind kind=a.def().kind();int count=0;
        for(Placed b:pack)if(adjacent(a,b)){
            Kind other=b.def().kind();
            if(kind==Kind.ARCANE&&other==Kind.BLADE||kind==Kind.HERB&&other==Kind.FOOD
                ||rules>=2&&(kind==Kind.TOOL&&other==Kind.BLADE||kind==Kind.SHIELD&&other==Kind.TOOL||kind==Kind.FOOD&&other==Kind.SHIELD))count++;
        }
        return Math.min(kind==Kind.ARCANE||kind==Kind.HERB?3:1,count);
    }
    public int factionCount(Faction f){
        Set<Integer> distinct=new HashSet<>();for(Unit u:team)if(u!=null&&u.faction()==f)distinct.add(u.kind);return distinct.size();
    }
    public int factionLevel(int slot){Unit u=team[slot];return u==null?0:Math.max(0,factionCount(u.faction())-1);}
    public Stats stats(int slot){return stats(slot,CURRENT_RULES);}
    Stats stats(int slot,int rules){
        Unit u=team[slot];if(u==null)return new Stats(0,0,0,0,0,0,0,0,0);
        Creature d=u.def();int rank=u.rank(),hp=d.hp()+(rank-1)*6,atk=d.attack()+(rank-1)*2,armor=d.armor(),cd=d.cooldown(),syn=0,guard=0,regen=0,burn=0,frost=0;
        for(Placed p:pack)if(p.owner()==slot){Item i=p.def();int copies=rules>=7?p.copies:1;hp+=upgradedStat(i.hp(),copies);atk+=upgradedStat(i.attack(),copies);armor+=upgradedStat(i.armor(),copies);cd-=upgradedSpeed(i.speed(),copies);int n=synergy(p,rules);syn+=n;
            if(i.kind()==Kind.ARCANE)atk+=n*2;if(i.kind()==Kind.HERB)hp+=n*2;
            if(rules>=2){if(i.kind()==Kind.TOOL)cd-=n;if(i.kind()==Kind.SHIELD)armor+=n;if(i.kind()==Kind.FOOD)hp+=2*n;
                switch(p.kind){case 18:burn+=2;break;case 19:guard+=4;break;case 20:regen+=2;break;case 22:guard+=6;break;case 23:regen+=4;break;case 24:frost++;break;case 26:burn+=3;regen+=2;break;case 27:guard+=5;regen+=3;break;}
                if(rules>=5)switch(p.kind){case 40:guard+=3;break;case 41:regen+=4;break;case 42:guard+=5;burn+=2;break;case 43:frost++;break;}
                if(rules>=8)switch(p.kind){case 46:guard+=3;break;case 47:regen+=2;break;}
                if(rules>=11&&p.kind==48)regen+=2;
                if(rules>=5){
                    if(playerClass==PlayerClass.ALCHEMIST&&i.kind()==Kind.HERB)hp++;
                    if(playerClass==PlayerClass.DRUID&&i.kind()==Kind.FOOD)hp++;
                    if(playerClass==PlayerClass.MAGE&&i.kind()==Kind.ARCANE)atk++;
                    if(specialBonus(p))switch(playerClass){case SMITH->atk+=2;case ALCHEMIST->regen+=2;case DRUID->{hp+=3;regen++;}case MAGE->atk+=3;default->{}}
                }
            }
        }
        if(rules>=3){
            if(rank==3){armor++;cd--;}
            int level=factionLevel(slot);
            switch(u.faction()){case FOREST->hp+=3*level;case EMBER->atk+=2*level;case TIDE->guard+=2*level;
                case SKY->cd-=level;case ARCANE->regen+=2*level;case FORGE->armor+=level;}
        }
        if(rules>=5)switch(formation){
            case VANGUARD->{if(slot==0){hp+=2;armor++;atk=Math.max(1,atk-1);}}
            case FLANK->{if(slot>0){atk+=2;hp=Math.max(1,hp-2);}}
            case WARD->{guard+=3;cd++;}
            default->{}
        }
        if(rules>=10&&!talents.isEmpty()){
            if(hasTalent(Talent.SHARPNESS)&&hasGear(slot,Kind.BLADE))atk++;
            if(hasTalent(Talent.FLANKER)&&slot>0)atk++;
            if(hasTalent(Talent.FORTRESS)&&slot==0){hp+=2;armor++;}
            if(hasTalent(Talent.VITALITY))hp+=2;
            if(hasTalent(Talent.FORTIFY)&&hasGear(slot,Kind.SHIELD))guard+=2;
            if(hasTalent(Talent.RENEWAL)&&(hasGear(slot,Kind.HERB)||hasGear(slot,Kind.FOOD)))regen++;
            if(hasTalent(Talent.ELIXIR)&&hasGear(slot,Kind.HERB))hp+=3;
        }
        if(rules>=12){Affinity.Match match=affinity(slot);if(match!=null&&match.active()){Affinity a=match.affinity();hp+=a.hp;atk+=a.attack;armor+=a.armor;guard+=a.guard;regen+=a.regen;}}
        if(rules>=8&&modifier==ChallengeModifier.FACTION_SPOTLIGHT&&u.faction()==modifier.faction(day))hp+=3;
        return new Stats(hp,atk,Math.min(12,armor),Math.max(2,cd),syn,Math.min(18,guard),Math.min(6,regen),Math.min(4,burn),Math.min(2,frost));
    }
    public record GearAdvice(int slot,int x,int y,int rot,int score,boolean primary,boolean secondary,boolean paired,Stats gain,ActiveItem active){
        public boolean fits(){return x>=0;}
    }
    private static Stats difference(Stats after,Stats before){
        return new Stats(after.hp()-before.hp(),after.attack()-before.attack(),after.armor()-before.armor(),after.cooldown()-before.cooldown(),
            after.synergy()-before.synergy(),after.guard()-before.guard(),after.regeneration()-before.regeneration(),after.burn()-before.burn(),after.frost()-before.frost());
    }
    /** Read-only preview: isolate the candidate board; never spend gold, touch RNG or mutate live gear. */
    public List<GearAdvice> adviseGear(int kind,int copies,int ignoreUid){
        if(phase!=Phase.SHOP||kind<0||kind>=ITEMS.size()||copies<1||copies>4)return List.of();
        Run model=new Run(rng);model.phase=Phase.SHOP;model.playerClass=playerClass;model.formation=formation;model.modifier=modifier;model.day=day;model.mode=mode;model.rows=rows;model.cols=cols;model.round=round;
        System.arraycopy(team,0,model.team,0,SLOTS);model.talents.addAll(talents);
        for(Placed p:pack)if(p.uid!=ignoreUid)model.pack.add(p);
        int uid=ignoreUid>0?ignoreUid:nextUid;ArrayList<GearAdvice> list=new ArrayList<>();
        for(int slot=0;slot<activeSlots();slot++)if(team[slot]!=null){
            Affinity a=Affinity.of(team[slot].kind);boolean primary=ITEMS.get(kind).kind()==a.primary,secondary=ITEMS.get(kind).kind()==a.secondary;
            Stats before=model.stats(slot);GearAdvice best=null;
            for(int rot=0;rot<4;rot++)for(int x=slot*2;x<slot*2+2;x++)for(int y=0;y<rows;y++){
                if(!model.canPlace(kind,x,y,rot,-1))continue;
                Placed probe=new Placed(uid,kind,x,y,rot,copies);model.pack.add(probe);
                Stats gain=difference(model.stats(slot),before);Affinity.Match match=model.affinity(slot);
                boolean pair=match!=null&&match.paired()&&match.contains(uid);
                ActiveItem active=model.activeSpec(probe);
                int score=gain.hp()+3*gain.attack()+4*gain.armor()-4*gain.cooldown()+gain.guard()+3*gain.regeneration()+gain.burn()+gain.frost()+2*gain.synergy()+(primary?12:secondary?5:0)+(pair?35:0);
                if(best==null||score>best.score())best=new GearAdvice(slot,x,y,rot,score,primary,secondary,pair,gain,active);
                model.pack.remove(model.pack.size()-1);
            }
            list.add(best==null?new GearAdvice(slot,-1,-1,0,Integer.MIN_VALUE,primary,secondary,false,new Stats(0,0,0,0,0,0,0,0,0),null):best);
        }
        list.sort(Comparator.comparingInt(GearAdvice::score).reversed().thenComparingInt(GearAdvice::slot));return List.copyOf(list);
    }
    public int expansionCost(){return rows==ROWS?6:9;}
    public int expansionRound(){return rows==ROWS?2:5;}
    public boolean canExpand(){return phase==Phase.SHOP&&modifier!=ChallengeModifier.TIGHT_PACK&&rows<MAX_ROWS&&round>=expansionRound()&&gold>=expansionCost();}
    public boolean expand(){if(!canExpand())return false;gold-=expansionCost();rows++;return true;}
    private boolean craftFits(int kind,int x,int y,int rot,int a,int b){
        for(int[] cell:shape(kind,rot)){int tx=x+cell[0],ty=y+cell[1];if(tx<0||tx>=cols||ty<0||ty>=rows)return false;
            Placed p=itemAt(tx,ty);if(p!=null&&p.uid!=a&&p.uid!=b)return false;}
        return true;
    }
    private CraftOption getCraft(Placed a,Placed b){
        if(a==null||b==null||a.uid==b.uid||!adjacent(a,b))return null;Recipe r=recipe(a.kind,b.kind);if(r==null)return null;
        for(Placed p:new Placed[]{a,b})for(int rot=0;rot<4;rot++)if(craftFits(r.result(),p.x,p.y,rot,a.uid,b.uid))return new CraftOption(a.uid,b.uid,r,p.x,p.y,rot);
        // Prefer original owner; every other free area is considered afterwards.
        for(int pass=0;pass<2;pass++)for(int x=0;x<cols;x++)if(pass==1||x/2==a.owner())for(int y=0;y<rows;y++)for(int rot=0;rot<4;rot++)
            if(craftFits(r.result(),x,y,rot,a.uid,b.uid))return new CraftOption(a.uid,b.uid,r,x,y,rot);
        return null;
    }
    public List<CraftOption> craftOptions(int uid){
        ArrayList<CraftOption> result=new ArrayList<>();Placed a=byId(uid);if(a==null||phase!=Phase.SHOP)return result;
        for(Placed b:pack){CraftOption c=getCraft(a,b);if(c!=null)result.add(c);}return result;
    }
    public enum CraftState { READY, GOLD, SEPARATED, NO_ROOM, STASH, MISSING }
    public record CraftHint(Recipe recipe,CraftState state,int firstUid,int secondUid,int fee,CraftOption option){}
    public boolean hasPackKind(int kind){for(Placed p:pack)if(p.kind==kind)return true;return false;}
    public boolean hasStoredKind(int kind){for(Stored s:stash)if(s!=null&&s.kind()==kind)return true;return false;}
    public CraftHint inspectRecipe(Recipe recipe){return inspectRecipe(recipe,-1);}
    public CraftHint inspectRecipe(Recipe recipe,int preferredUid){
        int aId=-1,bId=-1,nearA=-1,nearB=-1;
        for(Placed a:pack)if(a.kind==recipe.first()){
            if(aId<0||a.uid==preferredUid)aId=a.uid;
            for(Placed b:pack)if(b.kind==recipe.second()&&a.uid!=b.uid&&(preferredUid<0||a.uid==preferredUid||b.uid==preferredUid)){
                aId=a.uid;bId=b.uid;
                if(adjacent(a,b)){
                    nearA=a.uid;nearB=b.uid;CraftOption option=getCraft(a,b);
                    if(option!=null)return new CraftHint(recipe,gold>=craftFee(recipe)?CraftState.READY:CraftState.GOLD,a.uid,b.uid,craftFee(recipe),option);
                }
            }
        }
        if(nearA>=0)return new CraftHint(recipe,CraftState.NO_ROOM,nearA,nearB,craftFee(recipe),null);
        if(aId>=0&&bId>=0)return new CraftHint(recipe,CraftState.SEPARATED,aId,bId,craftFee(recipe),null);
        for(Placed b:pack)if(b.kind==recipe.second()&&(bId<0||b.uid==preferredUid))bId=b.uid;
        boolean haveA=aId>=0||hasStoredKind(recipe.first()),haveB=bId>=0||hasStoredKind(recipe.second());
        return new CraftHint(recipe,haveA&&haveB?CraftState.STASH:CraftState.MISSING,aId,bId,craftFee(recipe),null);
    }
    public CraftHint suggestRecipe(int uid){
        Placed it=byId(uid);if(it==null)return null;CraftHint best=null;
        for(Recipe r:RECIPES)if(r.first()==it.kind||r.second()==it.kind){CraftHint h=inspectRecipe(r,uid);if(best==null||h.state().ordinal()<best.state().ordinal())best=h;}
        return best;
    }
    public int readyRecipeCount(){int n=0;for(Recipe r:RECIPES)if(inspectRecipe(r).state()==CraftState.READY)n++;return n;}
    public boolean craft(int firstUid,int secondUid){
        if(phase!=Phase.SHOP)return false;Placed a=byId(firstUid),b=byId(secondUid);CraftOption c=getCraft(a,b);
        if(c==null||gold<craftFee(c.recipe()))return false;
        // Atomic transaction: placement and gold checked before changing inventory.
        gold-=craftFee(c.recipe());pack.remove(a);pack.remove(b);pack.add(new Placed(nextUid++,c.recipe().result(),c.x(),c.y(),c.rot(),Math.max(a.copies,b.copies)));craftCount++;return true;
    }
    void fillOffers(boolean preserve){
        int tier=Math.min(3,1+(round-1)/4);
        for(int i=0;i<OFFERS;i++){if(preserve&&offers[i]!=null&&offers[i].frozen)continue;
            if(i<shopFocus.creatures){List<Integer> pool=creaturePool(round,8);offers[i]=new Offer(true,pool.get(random(pool.size())));}
            else{ArrayList<Integer> ids=new ArrayList<>();for(int k=0;k<ITEMS.size();k++)if(!craftOnly(k)&&!legendary(k)&&ITEMS.get(k).tier()<=tier)ids.add(k);offers[i]=new Offer(false,ids.get(random(ids.size())));}
        }
    }
    public boolean reroll(){if(phase!=Phase.SHOP||gold<rerollCost())return false;gold-=rerollCost();fillOffers(true);return true;}
    public boolean freeze(int i){if(phase!=Phase.SHOP||i<0||i>=OFFERS||offers[i]==null)return false;offers[i].frozen=!offers[i].frozen;return true;}
    public boolean chooseShopFocus(ShopFocus f){if(phase!=Phase.SHOP||f==null)return false;shopFocus=f;return true;}
    public int stashCount(){int n=0;for(Stored s:stash)if(s!=null)n++;return n;}
    public int freeStash(){for(int i=0;i<STASH_SLOTS;i++)if(stash[i]==null)return i;return -1;}
    public Stored stored(int slot){return slot>=0&&slot<STASH_SLOTS?stash[slot]:null;}
    public int storedSlotForUid(int uid){for(int i=0;i<STASH_SLOTS;i++)if(stash[i]!=null&&stash[i].uid()==uid)return i;return -1;}
    public int itemCopies(int uid){Placed p=byId(uid);if(p!=null)return p.copies;int slot=storedSlotForUid(uid);return slot>=0?stash[slot].copies():0;}
    public int itemKind(int uid){Placed p=byId(uid);if(p!=null)return p.kind;int slot=storedSlotForUid(uid);return slot>=0?stash[slot].kind():-1;}
    private void setCopies(int uid,int copies){Placed p=byId(uid);if(p!=null){p.copies=copies;return;}int slot=storedSlotForUid(uid);if(slot>=0){Stored s=stash[slot];stash[slot]=new Stored(s.uid(),s.kind(),s.rot(),copies);}}
    private void removeItem(int uid){Placed p=byId(uid);if(p!=null){pack.remove(p);return;}int slot=storedSlotForUid(uid);if(slot>=0)stash[slot]=null;}
    public boolean canMergeItems(int source,int target){
        int a=itemCopies(source),b=itemCopies(target);return phase==Phase.SHOP&&source!=target&&a>0&&b>0&&!legendary(itemKind(target))&&itemKind(source)==itemKind(target)&&a+b<=4;
    }
    public boolean mergeItems(int source,int target){
        if(!canMergeItems(source,target))return false;int copies=itemCopies(source)+itemCopies(target);setCopies(target,copies);removeItem(source);return true;
    }
    public int mergePartner(int uid){for(Placed p:pack)if(canMergeItems(p.uid,uid))return p.uid;for(Stored s:stash)if(s!=null&&canMergeItems(s.uid(),uid))return s.uid();return -1;}
    public int upgradeTarget(int kind){
        int uid=-1,best=0;for(Placed p:pack)if(p.kind==kind&&p.copies<4&&p.copies>best){uid=p.uid;best=p.copies;}
        if(uid>=0)return uid;
        for(Stored s:stash)if(s!=null&&s.kind()==kind&&s.copies()<4&&s.copies()>best){uid=s.uid();best=s.copies();}
        return uid;
    }
    public boolean canUpgradeOffer(int i,int uid){Offer o=purchasable(i);return o!=null&&!o.creature&&!legendary(o.kind)&&itemKind(uid)==o.kind&&itemCopies(uid)>0&&itemCopies(uid)<4;}
    public boolean upgradeOffer(int i,int uid){
        if(!canUpgradeOffer(i,uid))return false;Offer o=offers[i];setCopies(uid,itemCopies(uid)+1);paid(i,o);return true;
    }
    private Offer purchasable(int index){if(phase!=Phase.SHOP||index<0||index>=OFFERS)return null;Offer o=offers[index];return o!=null&&(o.creature||!legendary(o.kind))&&gold>=offerPrice(o)?o:null;}
    private void paid(int index,Offer o){gold-=offerPrice(o);offers[index]=null;}
    public boolean canBuyItemAt(int i,int x,int y,int rot){Offer o=purchasable(i);Placed target=itemAt(x,y);
        return o!=null&&!o.creature&&(target!=null&&canUpgradeOffer(i,target.uid)||canPlace(o.kind,x,y,rot,-1));}
    public boolean buyItemAt(int i,int x,int y,int rot){
        if(!canBuyItemAt(i,x,y,rot))return false;Placed target=itemAt(x,y);if(target!=null)return upgradeOffer(i,target.uid);Offer o=offers[i];
        pack.add(new Placed(nextUid++,o.kind,x,y,Math.floorMod(rot,4)));paid(i,o);return true;
    }
    public boolean canBuyCreatureAt(int i,int slot){Offer o=purchasable(i);if(o==null||!o.creature||slot<0||slot>=activeSlots())return false;
        Unit u=team[slot];return u==null||u.kind==o.kind&&u.copies<5;}
    public boolean buyCreatureAt(int i,int slot){
        if(!canBuyCreatureAt(i,slot))return false;Offer o=offers[i];Unit u=team[slot];
        if(u==null)team[slot]=new Unit(o.kind);else{u.copies++;peakRank=Math.max(peakRank,u.rank());}
        paid(i,o);return true;
    }
    public boolean buyToStash(int i,int slot,int rot){
        Offer o=purchasable(i);if(o==null||o.creature||slot<0||slot>=STASH_SLOTS)return false;if(stash[slot]!=null)return upgradeOffer(i,stash[slot].uid());
        stash[slot]=new Stored(nextUid++,o.kind,Math.floorMod(rot,4));paid(i,o);return true;
    }
    public boolean stashItem(int uid,int slot){
        if(phase!=Phase.SHOP||slot<0||slot>=STASH_SLOTS||stash[slot]!=null)return false;Placed it=byId(uid);if(it==null)return false;
        stash[slot]=new Stored(it.uid,it.kind,it.rot,it.copies);pack.remove(it);return true;
    }
    public boolean placeStored(int slot,int x,int y,int rot){
        Stored s=stored(slot);if(phase!=Phase.SHOP||s==null||!canPlace(s.kind,x,y,rot,-1))return false;
        pack.add(new Placed(s.uid,s.kind,x,y,Math.floorMod(rot,4),s.copies));stash[slot]=null;return true;
    }
    public boolean placeStoredAuto(int slot){
        Stored s=stored(slot);if(phase!=Phase.SHOP||s==null)return false;
        for(int offset=0;offset<4;offset++)for(int x=0;x<cols;x++)for(int y=0;y<rows;y++)if(placeStored(slot,x,y,s.rot+offset))return true;
        return false;
    }
    public boolean rotateStored(int slot){
        Stored s=stored(slot);if(phase!=Phase.SHOP||s==null)return false;
        stash[slot]=new Stored(s.uid,s.kind,(s.rot+1)%4,s.copies);return true;
    }
    public boolean swapStored(int a,int b){
        if(phase!=Phase.SHOP||a<0||a>=STASH_SLOTS||b<0||b>=STASH_SLOTS||stash[a]==null)return false;Stored s=stash[a];stash[a]=stash[b];stash[b]=s;return true;
    }
    public boolean sellStored(int slot){
        Stored s=stored(slot);if(phase!=Phase.SHOP||s==null)return false;gold+=Math.max(1,s.def().cost()*s.copies()/2);stash[slot]=null;return true;
    }
    public boolean buy(int i){
        Offer o=purchasable(i);if(o==null)return false;
        if(o.creature){int merge=-1,empty=-1;for(int j=0;j<activeSlots();j++){if(team[j]==null&&empty<0)empty=j;else if(team[j]!=null&&team[j].kind==o.kind&&team[j].copies<5)merge=j;}
            return buyCreatureAt(i,merge>=0?merge:empty);}
        int target=upgradeTarget(o.kind);if(target>=0)return upgradeOffer(i,target);int[] pos=firstFit(o.kind);return pos!=null?buyItemAt(i,pos[0],pos[1],pos[2]):buyToStash(i,freeStash(),0);
    }
    public boolean swap(int a,int b){if(phase!=Phase.SHOP||a<0||a>=activeSlots()||b<0||b>=activeSlots())return false;Unit tmp=team[a];team[a]=team[b];team[b]=tmp;return true;}
    public int units(){int n=0;for(Unit u:team)if(u!=null)n++;return n;}
    public boolean sellUnit(int slot){if(phase!=Phase.SHOP||slot<0||slot>=activeSlots()||team[slot]==null||units()<=1)return false;gold+=Math.max(1,team[slot].def().cost()*team[slot].copies/2);team[slot]=null;return true;}
    public boolean sellItem(int uid){if(phase!=Phase.SHOP)return false;Placed p=byId(uid);if(p==null)return false;gold+=Math.max(1,p.def().cost()*p.copies/2);pack.remove(p);return true;}
    public boolean startBattle(){
        if(!canStartBattle())return false;battleSeed=scoutSeed!=0?scoutSeed:nextSeed();battleRules=CURRENT_RULES;battle=BattleEngine.fight(this,battleSeed);phase=Phase.BATTLE;return true;
    }
    public boolean resolveBattle(){
        if(phase!=Phase.BATTLE||battleSeed==0)return false;if(battle==null)battle=BattleEngine.fight(this,battleSeed);
        lastOutcome=battle.outcome();if(lastOutcome>0)wins++;else if(lastOutcome<0){losses++;hearts=Math.max(0,hearts-1);}else draws++;
        if(mode!=GameMode.ENDLESS&&wins>=WIN_TARGET)phase=Phase.WON;else if(hearts==0||mode!=GameMode.ENDLESS&&round>=MAX_ROUNDS||round>=Integer.MAX_VALUE-1)phase=Phase.LOST;else phase=Phase.RESULT;
        if(battleRules>=11&&phase==Phase.RESULT&&lastOutcome>0){
            Legendary l=Legendary.forRival(rival());if(l!=null&&!earnedLoot(l)){earnedRelics|=l.bit();pendingRelics|=l.bit();}
        }
        return true;
    }
    public boolean nextRound(){if(phase!=Phase.RESULT)return false;int rivalReward=rival()!=null&&lastOutcome>0?2:0,contractReward=contractReward();contract=null;scoutSeed=0;round++;gold=Math.min(20,gold+contractReward+8+difficulty.income+modifier.income+rivalReward+(lastOutcome>0?1:0)+((round-2)%3==0&&playerClass==PlayerClass.ADVENTURER?2:0));fillOffers(true);phase=Phase.SHOP;battle=null;battleSeed=0;battleRules=CURRENT_RULES;return true;}
}






