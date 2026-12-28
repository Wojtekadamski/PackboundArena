package pl.packbound.arena;

import static pl.packbound.arena.Catalog.*;

/** A creature's equipment specialty: one primary bonus and one adjacent same-owner set. */
public enum Affinity {
    SENTINEL("Strażnik",Kind.SHIELD,Kind.TOOL,2,0,0,0,0,1,0),
    REPRISAL("Kontratak",Kind.SHIELD,Kind.BLADE,0,0,1,0,0,0,1),
    FURY("Furia",Kind.BLADE,Kind.FOOD,0,1,0,0,0,1,0),
    HUNT("Łowca",Kind.BLADE,Kind.TOOL,0,1,0,0,0,0,1),
    ASSAULT("Szturm",Kind.BLADE,Kind.ARCANE,0,1,0,0,0,1,0),
    CARE("Uzdrowiciel",Kind.HERB,Kind.FOOD,0,0,0,0,1,1,0),
    PURIFIER("Oczyszczenie",Kind.HERB,Kind.ARCANE,2,0,0,0,0,0,1),
    HEX("Zaklinacz",Kind.ARCANE,Kind.HERB,0,1,0,0,0,1,0),
    CLOCK("Szybki napęd",Kind.TOOL,Kind.BLADE,2,0,0,0,0,0,1),
    CONTROL("Kontrola",Kind.ARCANE,Kind.TOOL,0,0,0,2,0,0,1),
    WARD("Osłona",Kind.SHIELD,Kind.HERB,0,0,0,2,0,1,0),
    SPELLBLADE("Runiczna klinga",Kind.ARCANE,Kind.BLADE,2,0,0,0,0,1,0);
    public final String title;public final Kind primary,secondary;
    public final int hp,attack,armor,guard,regen,power,cooldown;
    Affinity(String title,Kind primary,Kind secondary,int hp,int attack,int armor,int guard,int regen,int power,int cooldown){
        this.title=title;this.primary=primary;this.secondary=secondary;this.hp=hp;this.attack=attack;this.armor=armor;this.guard=guard;this.regen=regen;this.power=power;this.cooldown=cooldown;
    }
    public static Affinity of(int kind){return of(CREATURES.get(kind).ability());}
    public static Affinity of(Ability a){return switch(a){
        case GUARD,TAUNT->SENTINEL;case THORNS,COUNTER->REPRISAL;case BURST,RAGE->FURY;case SNIPE,EXECUTE->HUNT;
        case PIERCE,CLEAVE->ASSAULT;case HEAL,RENEW->CARE;case CLEANSE,SIPHON->PURIFIER;case POISON,SCORCH->HEX;
        case HASTE,SUPPORT->CLOCK;case FROST,STAGGER->CONTROL;case SHIELD,BARRIER->WARD;case DRAIN,MARK->SPELLBLADE;
    };}
    public static String kindName(Kind k){return switch(k){case BLADE->"Broń";case SHIELD->"Tarcza";case FOOD->"Jedzenie";case HERB->"Zioło";case ARCANE->"Runa";case TOOL->"Narzędzie";};}
    public String bonus(){if(hp>0)return "+"+hp+" HP";if(attack>0)return "+"+attack+" ATK";if(armor>0)return "+"+armor+" pancerza";if(guard>0)return "+"+guard+" osłony";return "+"+regen+" regeneracji";}
    public String setBonus(){return power>0?"+"+power+" mocy aktywacji":"−"+cooldown+" tyk. odnowienia";}
    public String description(){return kindName(primary)+" → "+bonus()+"; "+kindName(primary)+" + "+kindName(secondary)+" obok siebie → "+setBonus()+" głównego przedmiotu.";}
    public record Match(Affinity affinity,int primaryUid,int secondaryUid){
        public boolean active(){return primaryUid>0;}
        public boolean paired(){return secondaryUid>0;}
        public boolean contains(int uid){return uid==primaryUid||uid==secondaryUid;}
    }
    static int priority(Run.Placed p){return p.rank()*10+p.def().tier();}
    static boolean better(Run.Placed p,Run.Placed best){return best==null||priority(p)>priority(best)||priority(p)==priority(best)&&p.uid<best.uid;}
    public Match match(Run r,int slot){
        Run.Placed best=null,bestPair=null,partner=null;
        if(slot<0||slot>=r.activeSlots()||r.team[slot]==null)return new Match(this,-1,-1);
        for(Run.Placed p:r.pack)if(p.owner()==slot&&p.def().kind()==primary){
            if(better(p,best))best=p;
            for(Run.Placed q:r.pack)if(q.owner()==slot&&q.def().kind()==secondary&&r.adjacent(p,q)){
                if(better(p,bestPair)||p==bestPair&&better(q,partner)){bestPair=p;partner=q;}
            }
        }
        return bestPair!=null?new Match(this,bestPair.uid,partner.uid):new Match(this,best==null?-1:best.uid,-1);
    }
    /** AI placement evaluates the same owner/adjacency requirement, without changing old rules. */
    int placementScore(Run r,int slot,Run.Placed probe){
        Kind k=probe.def().kind();if(k!=primary&&k!=secondary)return 0;
        int n=k==primary?3:1;Kind other=k==primary?secondary:primary;
        for(Run.Placed q:r.pack)if(q.owner()==slot&&q.def().kind()==other&&r.adjacent(probe,q))return n+5;
        return n;
    }
}
