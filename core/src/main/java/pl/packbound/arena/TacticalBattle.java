package pl.packbound.arena;

import java.util.*;
import static pl.packbound.arena.Catalog.*;
import static pl.packbound.arena.BattleEngine.*;

/** Version 4 simulation; older saves still replay against the original engine. */
final class TacticalBattle {
    private static final int LIMIT=160,MAX_SHIELD=18;
    private static final class Effect {
        int until,next,sourceSide,sourceSlot;
        Effect(int until,int next,int side,int slot){this.until=until;this.next=next;sourceSide=side;sourceSlot=slot;}
    }
    private static final class Fighter {
        final int side,slot,kind,rank,max,attack,armor,cd,regen,burn,frost;
        final Ability ability;final Faction faction;
        final EnumMap<Status,Effect> effects=new EnumMap<>(Status.class);
        final EnumSet<Status> resistance=EnumSet.noneOf(Status.class);
        boolean bleed,stun,ice,cleanse,venom;
        int hp,shield,next,actions,lastCounter=-3,stunImmuneUntil,lastHurt=-1;
        Fighter(Run r,int side,int slot,int rules){Run.Unit u=r.team[slot];Run.Stats st=r.stats(slot,rules);
            this.side=side;this.slot=slot;kind=u.kind;rank=u.rank();int threat=rules>=6&&side==1?r.threat():0;max=hp=st.hp()+3*threat;attack=st.attack()+threat;armor=st.armor();cd=st.cooldown();
            regen=st.regeneration();burn=st.burn();frost=st.frost();ability=u.def().ability();faction=u.faction();
            shield=st.guard();next=ability==Ability.HASTE?1:cd;
            resistance.add(switch(faction){case FOREST->Status.POISON;case EMBER->Status.BURN;case TIDE->Status.BLEED;case SKY->Status.STUN;case ARCANE->Status.FREEZE;case FORGE->Status.MARK;});
            for(Run.Placed p:r.pack)if(p.owner()==slot)switch(p.kind){
                case 32:bleed=true;break;case 33:stun=true;break;case 34:ice=true;break;
                case 35:resistance.add(Status.POISON);resistance.add(Status.BLEED);break;
                case 36:resistance.add(Status.BURN);resistance.add(Status.FREEZE);break;
                case 37:cleanse=true;break;
                case 38:bleed=true;venom=true;break;
                case 39:stun=true;break;
                case 40:ice=true;resistance.add(Status.BURN);resistance.add(Status.FREEZE);break;
                case 41:cleanse=true;break;
                case 42:resistance.add(Status.BURN);resistance.add(Status.FREEZE);break;
                case 43:cleanse=true;ice=true;break;case 44:bleed=true;break;case 47:cleanse=true;break;
            }
        }
        boolean alive(){return hp>0;}
        boolean has(Status s,int tick){Effect e=effects.get(s);return e!=null&&tick<e.until;}
        String name(){return CREATURES.get(kind).name();}
    }
    private static final class Gear {
        final Fighter owner;final Run.Placed item;final ActiveItem spec;
        final ArrayList<Gear> neighbors=new ArrayList<>();
        int next,uses,lastUsed=-1;
        Gear(Fighter owner,Run.Placed item,ActiveItem spec){this.owner=owner;this.item=item;this.spec=spec;next=spec.firstReady();}
        boolean available(){return owner.alive()&&(spec.charges()==0||uses<spec.charges());}
        String name(){return item.def().name();}
    }
    private final Fighter[][] f;private final int slots;
    private final ArrayList<Gear> gear=new ArrayList<>();private final boolean activeGear;
    private final ArrayList<Frame> frames=new ArrayList<>();
    private int tick;
    private TacticalBattle(Run a,Run b,int rules){
        activeGear=rules>=9;slots=rules>=5?Run.SLOTS:Run.LEGACY_SLOTS;f=new Fighter[2][slots];
        Run[] runs={a,b};for(int side=0;side<2;side++)for(int slot=0;slot<slots;slot++)if(runs[side].team[slot]!=null)f[side][slot]=new Fighter(runs[side],side,slot,rules);
        if(activeGear)for(int side=0;side<2;side++){
            ArrayList<Gear> equipped=new ArrayList<>();
            for(Run.Placed it:runs[side].pack){int owner=it.owner();if(owner<slots&&f[side][owner]!=null)equipped.add(new Gear(f[side][owner],it,runs[side].activeSpec(it,rules)));}
            equipped.sort(Comparator.comparingInt(g->g.item.uid));
            for(Gear g:equipped)for(Gear other:equipped)if(g!=other&&runs[side].adjacent(g.item,other.item))g.neighbors.add(other);
            gear.addAll(equipped);
        }
    }
    static Result fight(Run a,Run b,long seed,int rules){return new TacticalBattle(a,b,rules).simulate(seed);}
    private Fighter first(int side){for(Fighter x:f[side])if(x!=null&&x.alive())return x;return null;}
    private Fighter taunting(int side){for(Fighter x:f[side])if(x!=null&&x.alive()&&x.ability==Ability.TAUNT)return x;return null;}
    private Fighter afflicted(int side){Fighter out=null;int best=0;for(Fighter x:f[side])if(x!=null&&x.alive()){
        int active=0;for(Status s:Status.values())if(x.has(s,tick))active++;
        if(active>best){best=active;out=x;}}return out;}
    private Fighter lowest(int side){Fighter out=null;for(Fighter x:f[side])if(x!=null&&x.alive()&&(out==null||x.hp<out.hp))out=x;return out;}
    private Fighter wounded(int side){Fighter out=null;for(Fighter x:f[side])if(x!=null&&x.alive()&&(out==null||x.max-x.hp>out.max-out.hp))out=x;return out;}
    private int[][] snap(int mode){
        int[][] result=new int[2][slots];
        for(int s=0;s<2;s++)for(int i=0;i<slots;i++){Fighter v=f[s][i];if(v==null){if(mode==3)result[s][i]=-1;continue;}
            if(mode==0)result[s][i]=v.hp;else if(mode==1)result[s][i]=v.shield;else if(mode==3)result[s][i]=v.kind;else if(mode==4)result[s][i]=v.rank;else if(mode==5)result[s][i]=v.max;
            else if(v.alive())for(Status status:Status.values())if(v.has(status,tick))result[s][i]|=status.bit();
        }return result;
    }
    private void emit(Fighter actor,Fighter target,String message,int damage,int blocked,Event event){
        frames.add(new Frame(tick,actor==null?-1:actor.side,actor==null?-1:actor.slot,target==null?-1:target.side,target==null?-1:target.slot,message,damage,snap(0),snap(1),snap(2),blocked,event));
    }
    private void emitGear(Gear g,Fighter target,String message,int damage,int blocked){
        frames.add(new Frame(tick,g.owner.side,g.owner.slot,target.side,target.slot,g.name()+" • "+message,damage,snap(0),snap(1),snap(2),blocked,Event.ITEM,g.item.kind,g.item.uid,g.spec.cooldown()+(g.owner.has(Status.FREEZE,tick)?1:0),g.spec.charges()==0?-1:g.spec.charges()-g.uses-1));
    }
    /** Returns HP actually lost. Type: 0 ordinary, 1 bypass armor, 2 bypass both. */
    private int hurt(Fighter actor,Fighter target,int amount,int type,String message,Event event){
        if(!target.alive()||amount<=0)return 0;
        int armor=Math.max(0,target.armor-(target.has(Status.MARK,tick)?2:0));
        int actual=type==0?Math.max(1,amount-armor):amount;
        int blocked=type==2?0:Math.min(actual,target.shield);target.shield-=blocked;
        int loss=Math.min(target.hp,actual-blocked);
        target.hp-=loss;if(loss>0)target.lastHurt=tick;if(!target.alive())target.effects.clear();
        emit(actor,target,message,loss,blocked,event);return loss;
    }
    private void heal(Fighter actor,Fighter target,int amount,String message){
        if(!target.alive())return;int n=Math.min(amount,target.max-target.hp);if(n<=0)return;target.hp+=n;emit(actor,target,message,-n,0,Event.HEAL);
    }
    private void guard(Fighter actor,Fighter target,int amount){
        if(!target.alive())return;int before=target.shield;target.shield=Math.min(MAX_SHIELD,target.shield+amount);if(before!=target.shield)emit(actor,target,actor.name()+" osłania",0,0,Event.DEFEND);
    }
    private void cleanse(Fighter actor,Fighter target){
        for(Status s:new Status[]{Status.STUN,Status.FREEZE,Status.BLEED,Status.BURN,Status.POISON,Status.MARK})
            if(target.has(s,tick)){target.effects.remove(s);emit(actor,target,"Oczyszczenie: "+s.title,0,0,Event.CLEANSE);return;}
    }
    private void apply(Fighter actor,Fighter target,Status s,int duration){
        if(!target.alive())return;
        if(s==Status.STUN&&tick<target.stunImmuneUntil)return;
        if(target.resistance.contains(s))duration=Math.max(1,(duration+1)/2);
        // Opposites combine once, consume existing effect and do not leave the new one active.
        Status opposite=s==Status.BURN?Status.FREEZE:s==Status.FREEZE?Status.BURN:null;
        if(opposite!=null&&target.has(opposite,tick)){
            target.effects.remove(opposite);hurt(actor,target,4,1,"KOMBO: szok termiczny",Event.COMBO);return;
        }
        opposite=s==Status.POISON?Status.BLEED:s==Status.BLEED?Status.POISON:null;
        if(opposite!=null&&target.has(opposite,tick)){
            target.effects.remove(opposite);hurt(actor,target,3,2,"KOMBO: infekcja",Event.COMBO);return;
        }
        Effect old=target.effects.get(s);
        int interval=s==Status.POISON?1:2;
        if(old==null||!target.has(s,tick)){
            target.effects.put(s,new Effect(tick+duration+1,tick+interval,actor.side,actor.slot));
            if(s==Status.STUN){target.next=Math.max(target.next,tick+duration+1);target.stunImmuneUntil=tick+duration+7;}
            if(s==Status.FREEZE)target.next++;
            emit(actor,target,s.title+(target.resistance.contains(s)?" • odporność":""),0,0,Event.STATUS);
        }else if(tick+duration+1>old.until){
            // refresh duration without resetting damage timer; source only changes on refresh.
            old.until=tick+duration+1;old.sourceSide=actor.side;old.sourceSlot=actor.slot;
            emit(actor,target,s.title+" • odnowienie",0,0,Event.STATUS);
        }
    }
    private void periodic(){
        for(Fighter[] side:f)for(Fighter v:side)if(v!=null&&v.alive()){
            for(Status s:Status.values()){
                Effect e=v.effects.get(s);if(e==null)continue;if(tick>=e.until){v.effects.remove(s);continue;}
                if(tick<e.next)continue;
                if(s==Status.POISON||s==Status.BURN||s==Status.BLEED){
                    e.next=tick+(s==Status.POISON?1:2);
                    hurt(f[e.sourceSide][e.sourceSlot],v,s==Status.POISON?1:2,s==Status.BURN?1:2,s.title,Event.DOT);
                    if(!v.alive())break;
                }
            }
        }
    }
    private void action(Fighter v){
        int other=1-v.side;
        if(!v.alive()||tick<v.next||first(other)==null||v.has(Status.STUN,tick))return;
        v.next=tick+v.cd+(v.has(Status.FREEZE,tick)?1:0);v.actions++;
        if(v.cleanse&&v.actions%3==0)cleanse(v,v);
        if(v.ability==Ability.CLEANSE&&v.actions%3==0){Fighter afflicted=afflicted(v.side);if(afflicted!=null)cleanse(v,afflicted);}
        if(v.regen>0&&v.actions%3==0)heal(v,v,v.regen,"Regeneracja ekwipunku");
        Fighter ally=wounded(v.side);String name=v.name();
        if(v.ability==Ability.HEAL&&v.actions%2==0&&ally!=null&&ally.hp<ally.max){heal(v,ally,5*v.rank,name+" leczy");return;}
        if(v.ability==Ability.SHIELD&&v.actions%2==0&&ally!=null){guard(v,ally,4*v.rank);return;}
        if(v.ability==Ability.SUPPORT&&v.actions%3==0){
            for(Fighter a:f[v.side])if(a!=null&&a.alive()&&!a.has(Status.STUN,tick))a.next=Math.max(tick+1,a.next-1);
            emit(v,v,name+" przyspiesza szyk",0,0,Event.DEFEND);}
        if(v.ability==Ability.RENEW&&v.actions%3==0)for(Fighter a:f[v.side])if(a!=null&&a.alive())heal(v,a,2*v.rank,name+" odnawia");
        if(v.ability==Ability.BARRIER&&v.actions%3==0)for(Fighter a:f[v.side])if(a!=null&&a.alive())guard(v,a,2*v.rank);
        Fighter enemy=taunting(other);if(enemy==null)enemy=v.ability==Ability.SNIPE?lowest(other):first(other);int amount=v.attack;
        boolean burst=v.ability==Ability.BURST&&v.actions%3==0;
        if(burst)amount*=2;
        if(v.ability==Ability.RAGE&&v.hp*2<=v.max)amount+=3*v.rank;
        if(v.ability==Ability.EXECUTE&&enemy.hp*3<=enemy.max)amount+=3*v.rank;
        boolean pierce=v.ability==Ability.PIERCE&&v.actions%2==0;int damage=hurt(v,enemy,amount,pierce?1:0,name+(pierce?" przebija pancerz":" atakuje"),Event.HIT);
        if(v.ability==Ability.DRAIN&&damage>0)heal(v,v,Math.max(1,damage/3),name+" wysysa życie");
        if(v.ability==Ability.SIPHON&&damage>0){Fighter target=wounded(v.side);if(target!=null)heal(v,target,Math.max(1,damage/4),name+" odzyskuje życie drużyny");}
        if(enemy.alive()){
            if(v.ability==Ability.POISON||v.venom&&v.actions%3==0)apply(v,enemy,Status.POISON,3*v.rank);
            if(v.burn>0||burst||v.ability==Ability.SCORCH&&v.actions%2==0)apply(v,enemy,Status.BURN,Math.max(v.burn+1,burst?3:v.ability==Ability.SCORCH?3+v.rank:0));
            if(v.bleed&&v.actions%2==0)apply(v,enemy,Status.BLEED,4);
            if(v.ability==Ability.MARK&&v.actions%2==0)apply(v,enemy,Status.MARK,4+v.rank);
            if((v.ability==Ability.FROST&&v.actions%2==0)||((v.frost>0||v.ice)&&v.actions%3==0))apply(v,enemy,Status.FREEZE,Math.max(2,v.rank+v.frost));
            if((v.stun||v.ability==Ability.STAGGER)&&v.actions%3==0)apply(v,enemy,Status.STUN,2);
        }
        if(v.ability==Ability.CLEAVE&&v.actions%3==0)for(Fighter extra:f[other])if(extra!=null&&extra!=enemy&&extra.alive()){hurt(v,extra,Math.max(1,amount/2),0,name+" rozprysk",Event.HIT);break;}
        if(enemy.alive()&&v.alive()&&!enemy.has(Status.STUN,tick)){
            if(enemy.ability==Ability.COUNTER&&tick-enemy.lastCounter>=3){enemy.lastCounter=tick;hurt(enemy,v,2*enemy.rank,0,"Kontratak",Event.HIT);}
            if(enemy.ability==Ability.THORNS&&v.alive())hurt(enemy,v,2+enemy.rank,0,"Kolce",Event.HIT);
        }
    }
    /** Each equipped item has its own cooldown; one successful activation per living owner per tick. */
    private void activateItems(int side){
        boolean[] used=new boolean[slots];
        ArrayList<Gear> ready=new ArrayList<>();
        for(Gear g:gear)if(g.owner.side==side&&g.available()&&tick>=g.next&&!g.owner.has(Status.STUN,tick))ready.add(g);
        ready.sort(Comparator.comparingInt((Gear g)->g.next).thenComparingInt(g->g.item.uid));
        for(Gear g:ready)if(!used[g.owner.slot]&&g.available()&&tick>=g.next&&first(1-side)!=null&&activate(g)){
            used[g.owner.slot]=true;g.uses++;g.lastUsed=tick;g.next=tick+g.spec.cooldown()+(g.owner.has(Status.FREEZE,tick)?1:0);
        }
    }
    private boolean activate(Gear g){
        Fighter owner=g.owner;int power=g.spec.power();
        if(g.spec.legendaryId()==48){
            if(owner.hp*100L>owner.max*65L||owner.hp>=owner.max)return false;
            int n=Math.min(power,owner.max-owner.hp);owner.hp+=n;emitGear(g,owner,"puls życia",-n,0);return true;
        }
        if(g.spec.legendaryId()==50){
            boolean wounded=false;for(Fighter a:f[owner.side])if(a!=null&&a.alive()&&a.hp*100L<=a.max*65L)wounded=true;
            if(!wounded)return false;
            for(Fighter a:f[owner.side])if(a!=null&&a.alive()&&a.hp<a.max){
                int n=Math.min(power,a.max-a.hp);a.hp+=n;emitGear(g,a,"fala leczenia",-n,0);
            }
            return true;
        }
        if(g.spec.legendaryId()==51){
            int count=0;for(Fighter a:f[owner.side])if(a!=null&&a.alive()&&!a.has(Status.STUN,tick)&&a.next>tick+1){
                a.next=Math.max(tick+1,a.next-power);count++;
            }
            if(count==0)return false;emitGear(g,owner,"przyspiesza ataki: "+count+" sojuszników",0,0);return true;
        }
        if(g.spec.legendaryId()==53){
            ArrayList<Gear> targets=new ArrayList<>();for(Gear a:g.neighbors)if(a.spec.kind()!=Kind.TOOL&&a.available()&&a.next>tick+1)targets.add(a);
            targets.sort(Comparator.comparingInt((Gear a)->a.next).thenComparingInt(a->a.item.uid));
            int count=Math.min(2,targets.size());if(count==0)return false;
            for(int i=0;i<count;i++){Gear target=targets.get(i);int delta=Math.min(power,target.next-tick-1);target.next-=delta;emitGear(g,target.owner,"przyspiesza "+target.name()+" o "+delta+" tyk.",0,0);}
            return true;
        }

        switch(g.spec.kind()){
            case BLADE,ARCANE->{
                Fighter enemy=taunting(1-owner.side);if(enemy==null)enemy=first(1-owner.side);if(enemy==null)return false;
                int armor=Math.max(0,enemy.armor-(enemy.has(Status.MARK,tick)?2:0));
                int actual=g.spec.kind()==Kind.BLADE?Math.max(1,power-armor):power;
                int block=Math.min(actual,enemy.shield);enemy.shield-=block;int loss=Math.min(enemy.hp,actual-block);
                enemy.hp-=loss;if(loss>0)enemy.lastHurt=tick;if(!enemy.alive())enemy.effects.clear();
                emitGear(g,enemy,g.spec.label(),loss,block);
                if(enemy.alive()&&g.spec.legendaryId()==49)apply(owner,enemy,Status.BURN,3);
                if(enemy.alive()&&g.spec.legendaryId()==52)apply(owner,enemy,Status.MARK,3);
                return true;
            }
            case SHIELD->{
                if(owner.lastHurt<1||owner.lastHurt<=g.lastUsed||owner.shield>3)return false;
                int before=owner.shield;owner.shield=Math.min(MAX_SHIELD,owner.shield+power);emitGear(g,owner,"osłona +"+(owner.shield-before),0,0);return true;
            }
            case FOOD->{
                if(owner.hp*5L>owner.max*3L||owner.hp>=owner.max)return false;
                int n=Math.min(power,owner.max-owner.hp);owner.hp+=n;emitGear(g,owner,"posiłek", -n,0);return true;
            }
            case HERB->{
                Fighter target=afflicted(owner.side);
                if(target!=null)for(Status s:new Status[]{Status.STUN,Status.FREEZE,Status.BLEED,Status.BURN,Status.POISON,Status.MARK})if(target.has(s,tick)){
                    target.effects.remove(s);emitGear(g,target,"oczyszcza: "+s.title,0,0);return true;
                }
                target=null;
                for(Fighter a:f[owner.side])if(a!=null&&a.alive()&&a.hp*100L<=a.max*65L&&(target==null||a.max-a.hp>target.max-target.hp))target=a;
                if(target==null)return false;
                int n=Math.min(power,target.max-target.hp);target.hp+=n;emitGear(g,target,"leczenie", -n,0);return true;
            }
            case TOOL->{
                Gear target=null;
                for(Gear a:g.neighbors)if(a.spec.kind()!=Kind.TOOL&&a.available()&&a.next>tick+1&&(target==null||a.next<target.next))target=a;
                if(target==null)return false;
                int n=Math.min(power,target.next-tick-1);target.next-=n;emitGear(g,target.owner,"przyspiesza "+target.name()+" o "+n+" tyk.",0,0);return true;
            }
        }
        return false;
    }
    private Result simulate(long seed){
        // Apply opening shields, then record initial snapshot.
        for(Fighter[] side:f)for(Fighter v:side)if(v!=null&&v.ability==Ability.GUARD)for(Fighter ally:side)if(ally!=null)ally.shield=Math.min(MAX_SHIELD,ally.shield+3*v.rank);
        for(Fighter[] side:f)for(Fighter v:side)if(v!=null&&v.ability==Ability.TAUNT)v.shield=Math.min(MAX_SHIELD,v.shield+3*v.rank);
        emit(null,null,"Rozpoczyna się starcie",0,0,Event.NORMAL);
        for(tick=1;tick<=LIMIT;tick++){
            if(first(0)==null||first(1)==null)break;periodic();
            int priority=(int)((tick+(seed&1))&1);
            for(int order=0;order<2;order++){int side=(priority+order)%2;for(Fighter v:f[side])if(v!=null)action(v);if(activeGear&&first(side)!=null&&first(1-side)!=null)activateItems(side);}
        }
        Fighter a=first(0),b=first(1);int outcome=a==null&&b==null?0:a==null?-1:b==null?1:0;
        if(a!=null&&b!=null){int[] hp={0,0};for(Fighter[] side:f)for(Fighter v:side)if(v!=null)hp[v.side]+=v.hp;outcome=Integer.compare(hp[0],hp[1]);}
        tick=Math.min(LIMIT+1,frames.get(frames.size()-1).tick()+1);emit(null,null,outcome>0?"Zwycięstwo":outcome<0?"Porażka":"Remis",0,0,Event.NORMAL);
        return new Result(outcome,snap(3),snap(4),snap(5),List.copyOf(frames));
    }
}

