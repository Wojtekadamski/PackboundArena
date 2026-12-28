package pl.packbound.arena;

import static pl.packbound.arena.Catalog.*;

/** Independent equipment timers for combat rules 9+. Timers count simulation ticks, not UI frames. */
public record ActiveItem(Kind kind,int power,int cooldown,int charges,int legendaryId) {
    public ActiveItem(Kind kind,int power,int cooldown,int charges){this(kind,power,cooldown,charges,-1);}
    // charges == 0 denotes an unlimited repeatable effect.
    public static ActiveItem of(int itemId,int copies){
        Item item=ITEMS.get(itemId);int tier=item.tier(),rank=Run.itemRank(copies),crafted=craftOnly(itemId)?1:0;
        if(legendary(itemId))return switch(itemId){
            case 48->new ActiveItem(item.kind(),5,8,2,itemId);
            case 49->new ActiveItem(item.kind(),5,7,0,itemId);
            case 50->new ActiveItem(item.kind(),3,8,2,itemId);
            case 51->new ActiveItem(item.kind(),2,9,0,itemId);
            case 52->new ActiveItem(item.kind(),4,8,0,itemId);
            case 53->new ActiveItem(item.kind(),3,8,0,itemId);
            default->throw new IllegalArgumentException("Relic");
        };
        return switch(item.kind()){
            case BLADE->new ActiveItem(item.kind(),tier+rank+crafted,7,0);
            case SHIELD->new ActiveItem(item.kind(),2+tier+rank+crafted,8,2);
            case FOOD->new ActiveItem(item.kind(),1+tier+rank+crafted,5,1);
            case HERB->new ActiveItem(item.kind(),1+tier+rank+crafted,7,crafted==1?2:1);
            case ARCANE->new ActiveItem(item.kind(),tier+rank+crafted,8,0);
            case TOOL->new ActiveItem(item.kind(),rank>=3?3:2,8,0);
        };
    }
    public int firstReady(){return Math.max(2,cooldown/2);}
    public String label(){if(legendaryId>=0)return switch(legendaryId){
        case 48->"Puls życia";case 49->"Żar feniksa";case 50->"Fala leczenia";case 51->"Zew burzy";case 52->"Pocisk astralny";case 53->"Kaskada mechaniczna";default->"Relikt";
    };return switch(kind){
        case BLADE->"Dodatkowy cios";case SHIELD->"Reaktywna osłona";case FOOD->"Posiłek";case HERB->"Eliksir";case ARCANE->"Pocisk runiczny";case TOOL->"Napęd sąsiada";
    };}
    public String description(){
        String action=legendaryId>=0?switch(legendaryId){
            case 48->"Przy ≤65% HP właściciela leczy go do "+power+" HP; dodatkowo +2 regeneracji pasywnej.";
            case 49->"Cios za "+power+" (pancerz działa), następnie podpalenie na 3 tyk.";
            case 50->"Gdy sojusznik ma ≤65% HP, leczy wszystkich żywych rannych do "+power+" HP.";
            case 51->"Przyspiesza następny atak każdego żywego, nieogłuszonego sojusznika o maks. "+power+" tyk.";
            case 52->"Zadaje "+power+" obrażeń z pominięciem pancerza i osłabia cel na 3 tyk.";
            case 53->"Przyspiesza do dwóch sąsiednich aktywnych przedmiotów (bez narzędzi) o maks. "+power+" tyk.";
            default->"Relikt.";
        }:switch(kind){
            case BLADE->"Uderza wroga za "+power+" (pancerz działa).";
            case SHIELD->"Po utracie HP i przy niskiej osłonie: +"+power+" osłony właściciela.";
            case FOOD->"Gdy właściciel ma ≤60% HP: leczy do "+power+" HP.";
            case HERB->"Oczyszcza sojusznika albo leczy do "+power+" HP, gdy ma ≤65% HP.";
            case ARCANE->"Zadaje "+power+" obrażeń z pominięciem pancerza (nie osłony).";
            case TOOL->"Skraca odnowienie sąsiadującego przedmiotu (nie narzędzia) o maks. "+power+" tyk.";
        };
        return action+" Start: "+firstReady()+" tyk. • odnowienie: "+cooldown+" tyk. • "+(charges==0?"wielokrotnie":charges+" użyć na walkę")+".";
    }
}
