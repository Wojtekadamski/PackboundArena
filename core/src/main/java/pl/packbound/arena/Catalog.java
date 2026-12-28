package pl.packbound.arena;

import java.util.*;

public final class Catalog {
    private Catalog(){}
    public enum Ability { GUARD, BURST, HEAL, POISON, SNIPE, HASTE, THORNS, RAGE, SUPPORT, SHIELD, DRAIN, FROST, CLEAVE, BARRIER, EXECUTE, RENEW, MARK, COUNTER, CLEANSE, SCORCH, TAUNT, SIPHON, STAGGER, PIERCE }
    public enum Faction {
        FOREST("Puszcza","+3 HP"), EMBER("Żar","+2 ATK"), TIDE("Fala","+2 osłony"),
        SKY("Wiatr","−1 czasu ataku"), ARCANE("Runy","+2 regeneracji"), FORGE("Kuźnia","+1 pancerza");
        public final String title,bonus;
        Faction(String title,String bonus){this.title=title;this.bonus=bonus;}
    }
    public static final int LEGACY_CREATURE_COUNT=12,V7_CREATURE_COUNT=30;
    private static final Faction[] OLD_FACTIONS={Faction.FOREST,Faction.EMBER,Faction.ARCANE,Faction.SKY,Faction.FORGE,Faction.EMBER,Faction.TIDE,Faction.SKY,Faction.FOREST,Faction.TIDE,Faction.FORGE,Faction.ARCANE};
    public static Faction faction(int id){return id<12?OLD_FACTIONS[id]:Faction.values()[(id-12)%6];}
    public static int unlockRound(int id){return id<6?1:id<10?3:id<12?6:id<18?1:id<24?3:id<30?6:id<36?3:6;}
    public static List<Integer> creaturePool(int round,int rules){
        ArrayList<Integer> ids=new ArrayList<>();
        if(rules<3){int max=round<3?6:round<6?10:LEGACY_CREATURE_COUNT;for(int i=0;i<max;i++)ids.add(i);}
        else for(int i=0;i<(rules<8?V7_CREATURE_COUNT:CREATURES.size());i++)if(unlockRound(i)<=round)ids.add(i);
        return ids;
    }
    public enum PlayerClass {
        ADVENTURER("Wędrowiec","Uniwersalny styl. 2 dodatkowe złota w rundach 2, 5, 8, 11 i 14.",0xffc7ba9b),
        SMITH("Kowal","Tańsze rzemiosło; broń i narzędzia na polu kuźni: +2 ATK.",0xffdba653),
        ALCHEMIST("Alchemik","Zioło na polu eliksiru: +2 regeneracji; zioła +1 HP.",0xffae9df1),
        DRUID("Druid","Jedzenie na polu natury: +3 HP i regeneracja; każde jedzenie +1 HP.",0xff81c4a0),
        MAGE("Mag","Runa na polu mocy: +3 ATK; runy +1 ATK.",0xff8fcbe7);
        public final String title,description;public final int color;
        PlayerClass(String title,String description,int color){this.title=title;this.description=description;this.color=color;}
        public boolean matches(Item item){return switch(this){case SMITH->item.kind()==Kind.BLADE||item.kind()==Kind.TOOL;case ALCHEMIST->item.kind()==Kind.HERB;case DRUID->item.kind()==Kind.FOOD;case MAGE->item.kind()==Kind.ARCANE;default->false;};}
    }
    public enum Formation {
        BALANCED("Równowaga","Bez premii i kar."),
        VANGUARD("Bastion","Przód +2 HP, +1 pancerza, −1 ATK."),
        FLANK("Flanka","Tył +2 ATK, −2 HP."),
        WARD("Osłona","Wszyscy +3 osłony, +1 czasu ataku.");
        public final String title,description;
        Formation(String title,String description){this.title=title;this.description=description;}
    }
    public enum Kind { BLADE, SHIELD, FOOD, HERB, ARCANE, TOOL }
    public record Creature(String name,String role,int hp,int attack,int armor,int cooldown,int cost,Ability ability,int color,String description){}
    public record Item(String name,Kind kind,int[][] shape,int hp,int attack,int armor,int speed,int cost,int tier,String description){}
    public record Recipe(int first,int second,int result,int fee,String name){}
    public static final int LEGACY_ITEM_COUNT=18, V3_ITEM_COUNT=32, V4_ITEM_COUNT=38,V8_ITEM_COUNT=44,V12_ITEM_COUNT=48;
    public static final List<Recipe> RECIPES=Collections.unmodifiableList(Arrays.asList(
        new Recipe(0,4,18,1,"Żarowe ostrze"),
        new Recipe(1,3,19,1,"Tarcza korzeni"),
        new Recipe(2,3,20,1,"Ambrozja"),
        new Recipe(0,5,21,2,"Mechaniczna klinga"),
        new Recipe(7,10,22,2,"Runiczny bastion"),
        new Recipe(8,9,23,2,"Eliksir wigoru"),
        new Recipe(6,10,24,3,"Topór burzy"),
        new Recipe(10,11,25,2,"Chronometr runiczny"),
        new Recipe(18,12,26,3,"Ostrze feniksa"),
        new Recipe(19,17,27,3,"Żywy bastion"),
        new Recipe(32,4,38,2,"Kieł żmii"),
        new Recipe(33,11,39,3,"Młot burzowy"),
        new Recipe(34,36,40,2,"Mroźna osłona"),
        new Recipe(35,20,41,3,"Ambrozja lecznicza"),
        new Recipe(36,19,42,3,"Tarcza salamandry"),
        new Recipe(37,10,43,3,"Dzwon lodu"),
        new Recipe(0,32,44,2,"Kieł rzeźnika"),
        new Recipe(5,28,45,2,"Grot mechanika"),
        new Recipe(5,31,46,2,"Amulet mechanika"),
        new Recipe(8,35,47,2,"Bułka odnowy")
    ));
    public static Recipe recipe(int a,int b){for(Recipe r:RECIPES)if(r.first()==a&&r.second()==b||r.first()==b&&r.second()==a)return r;return null;}
    public static boolean legendary(int id){return id>=V12_ITEM_COUNT&&id<V12_ITEM_COUNT+6;}
    public static boolean craftOnly(int id){return id>=18&&id<=27||id>=38&&id<=47;}
    public static final List<Creature> CREATURES=Collections.unmodifiableList(Arrays.asList(
      new Creature("Mossback","Tank",17,4,2,5,3,Ability.GUARD,0xff85bf70,"Osłona całej drużyny na początku."),
      new Creature("Cinder Fox","Atak",12,7,0,4,3,Ability.BURST,0xffe98a4a,"Co trzecie trafienie: podwójny cios i podpalenie."),
      new Creature("Rune Owl","Wsparcie",11,4,0,4,3,Ability.HEAL,0xffae9df1,"Co druga akcja leczy najciężej rannego."),
      new Creature("Quill Hare","Łowca",12,5,0,3,3,Ability.SNIPE,0xffc7b294,"Wybiera wroga z najmniejszym HP."),
      new Creature("Brass Beetle","Obrona",16,4,3,5,4,Ability.THORNS,0xffe0b15d,"Odbija 2 obrażenia przy trafieniu."),
      new Creature("Embermoth","Mag",10,5,0,4,3,Ability.POISON,0xfff3a978,"Zatruwa cel; trucizna omija pancerz i osłonę."),
      new Creature("Tide Otter","Wsparcie",13,4,1,4,4,Ability.SUPPORT,0xff7ac9da,"Co trzecia akcja przyspiesza sojuszników."),
      new Creature("Cloud Ram","Szarża",15,5,1,3,4,Ability.HASTE,0xffc9dbe7,"Pierwszy atak przychodzi szybciej."),
      new Creature("Hollow Sprout","Ochrona",15,3,1,4,4,Ability.SHIELD,0xff81c4a0,"Co druga akcja daje osłonę rannemu."),
      new Creature("Glacier Lynx","Kontrola",13,6,0,4,4,Ability.FROST,0xff91d6f4,"Co drugie trafienie zamraża i spowalnia cel."),
      new Creature("Stone Roc","Berserker",19,5,1,5,5,Ability.RAGE,0xffd6a88c,"Poniżej połowy HP: +3 ataku."),
      new Creature("Lantern Wisp","Mag",10,6,0,4,5,Ability.DRAIN,0xffeecb73,"Odzyskuje część zadawanych obrażeń."),
      new Creature("Acorn Hedgehog","Obrona",15,4,2,5,3,Ability.COUNTER,0xff8fbd60,"Po otrzymaniu ciosu kontratakuje raz na 3 tyknięcia."),
      new Creature("Ash Salamander","Atak",12,5,0,4,3,Ability.CLEAVE,0xffe98649,"Co trzeci atak uderza też kolejnego wroga."),
      new Creature("Brook Frog","Wsparcie",13,4,0,4,3,Ability.RENEW,0xff69c8d6,"Co trzecia akcja leczy wszystkich sojuszników."),
      new Creature("Gale Ferret","Łowca",11,5,0,3,3,Ability.MARK,0xffd5e0dc,"Co drugie trafienie nakłada czasowe osłabienie pancerza."),
      new Creature("Spore Crab","Mag",14,4,1,5,3,Ability.POISON,0xffab8adc,"Zatruwa cel na 3 tyknięcia na rangę."),
      new Creature("Cog Mouse","Wsparcie",12,4,1,4,3,Ability.BARRIER,0xffbda66b,"Co trzecia akcja daje całej drużynie osłonę."),
      new Creature("Briar Boar","Tank",17,5,2,5,4,Ability.GUARD,0xff77ab60,"Osłona całej drużyny na początku."),
      new Creature("Phoenix Chick","Atak",12,6,0,4,4,Ability.DRAIN,0xffea9852,"Odzyskuje część zadawanych obrażeń."),
      new Creature("Coral Seahorse","Wsparcie",14,4,1,4,4,Ability.RENEW,0xff6fcfca,"Co trzecia akcja leczy wszystkich sojuszników."),
      new Creature("Storm Falcon","Łowca",12,6,0,3,4,Ability.EXECUTE,0xffc7dce0,"Dobija osłabionych: dodatkowy atak przy niskim HP celu."),
      new Creature("Crystal Bat","Mag",12,5,0,4,4,Ability.MARK,0xffa38bd1,"Co drugie trafienie nakłada czasowe osłabienie pancerza."),
      new Creature("Copper Tortoise","Obrona",19,4,3,5,4,Ability.COUNTER,0xffbd9a69,"Po otrzymaniu ciosu kontratakuje raz na 3 tyknięcia."),
      new Creature("Verdant Stag","Wsparcie",18,5,1,4,5,Ability.RENEW,0xff73be71,"Co trzecia akcja leczy wszystkich sojuszników."),
      new Creature("Lava Wyrmling","Atak",15,7,0,4,5,Ability.CLEAVE,0xffec8050,"Co trzeci atak uderza też kolejnego wroga."),
      new Creature("Frost Narwhal","Kontrola",17,6,1,4,5,Ability.FROST,0xff8bd2ef,"Co drugie trafienie zamraża i spowalnia cel."),
      new Creature("Thunder Lion","Łowca",16,7,1,4,5,Ability.EXECUTE,0xffe5bc6b,"Dobija osłabionych: dodatkowy atak przy niskim HP celu."),
      new Creature("Moon Jelly","Mag",13,6,0,4,5,Ability.BARRIER,0xffb4a1ed,"Co trzecia akcja daje całej drużynie osłonę."),
      new Creature("Gear Golem","Tank",21,5,3,5,5,Ability.COUNTER,0xffb6b7b2,"Po otrzymaniu ciosu kontratakuje raz na 3 tyknięcia."),
      new Creature("Fern Badger","Wsparcie",15,4,1,4,4,Ability.CLEANSE,0xff83b862,"Co 3 akcje usuwa jeden negatywny efekt z sojusznika."),
      new Creature("Ember Scorpion","Atak",12,6,0,4,4,Ability.SCORCH,0xffe78653,"Co 2 ataki podpala cel."),
      new Creature("Tide Turtle","Tank",18,4,2,5,4,Ability.TAUNT,0xff69c8d6,"Przyciąga ataki; na początku otrzymuje 3 osłony na rangę."),
      new Creature("Silver Crane","Wsparcie",12,5,0,4,4,Ability.SIPHON,0xffd5e0dc,"Po trafieniu leczy najbardziej rannego sojusznika."),
      new Creature("Rune Chameleon","Kontrola",12,5,1,4,4,Ability.STAGGER,0xffbda2e7,"Co 3 ataki ogłusza cel."),
      new Creature("Cog Armadillo","Atak",15,5,2,5,4,Ability.PIERCE,0xffc7a46d,"Co 2 ataki ignoruje pancerz (osłona nadal działa)."),
      new Creature("Bark Bear","Tank",21,5,2,5,5,Ability.TAUNT,0xff82bd61,"Przyciąga ataki; na początku otrzymuje 3 osłony na rangę."),
      new Creature("Lava Wolf","Atak",15,7,0,4,5,Ability.SCORCH,0xffec8050,"Co 2 ataki podpala cel."),
      new Creature("Frost Manta","Kontrola",15,6,0,4,5,Ability.STAGGER,0xff91d6f4,"Co 3 ataki ogłusza cel."),
      new Creature("Gale Griffin","Łowca",15,6,1,3,5,Ability.PIERCE,0xffe5bc6b,"Co 2 ataki ignoruje pancerz (osłona nadal działa)."),
      new Creature("Star Raccoon","Wsparcie",14,5,0,4,5,Ability.CLEANSE,0xffb39de0,"Co 3 akcje usuwa jeden negatywny efekt z sojusznika."),
      new Creature("Iron Rhino","Obrona",20,5,2,5,5,Ability.SIPHON,0xffb4c6cf,"Po trafieniu leczy najbardziej rannego sojusznika.")
    ));
    static int[][] s(int... xy){int[][] a=new int[xy.length/2][2];for(int i=0;i<a.length;i++){a[i][0]=xy[2*i];a[i][1]=xy[2*i+1];}return a;}
    public static final List<Item> ITEMS=Collections.unmodifiableList(Arrays.asList(
      new Item("Tępe ostrze",Kind.BLADE,s(0,0,0,1),0,3,0,0,2,1,"+3 ataku."),
      new Item("Drewniana tarcza",Kind.SHIELD,s(0,0,1,0),3,0,1,0,3,1,"+3 HP i +1 pancerza."),
      new Item("Jabłko",Kind.FOOD,s(0,0),4,0,0,0,2,1,"+4 HP."),
      new Item("Ziele świtu",Kind.HERB,s(0,0),2,0,0,0,2,1,"+2 HP; obok jedzenia +2 HP."),
      new Item("Runa ostrza",Kind.ARCANE,s(0,0),0,1,0,0,2,1,"+1 ataku; obok broni +2 ataku."),
      new Item("Zębatka",Kind.TOOL,s(0,0),0,0,0,1,3,1,"−1 czasu ataku; obok broni −1 dodatkowo."),
      new Item("Miecz karawany",Kind.BLADE,s(0,0,0,1,0,2),0,6,0,0,4,2,"+6 ataku."),
      new Item("Płytowa zbroja",Kind.SHIELD,s(0,0,1,0,0,1,1,1),7,0,3,0,5,2,"+7 HP i +3 pancerza."),
      new Item("Chleb z miodem",Kind.FOOD,s(0,0,1,0),7,0,0,0,3,2,"+7 HP."),
      new Item("Mikstura",Kind.HERB,s(0,0,0,1),5,0,0,0,3,2,"+5 HP; obok jedzenia +2 HP."),
      new Item("Kryształ burzy",Kind.ARCANE,s(0,0,1,0,0,1),0,4,0,1,5,2,"+4 ataku, −1 czasu; synergia z bronią."),
      new Item("Sprężyna",Kind.TOOL,s(0,0,1,0),0,0,1,1,4,2,"−1 czasu, +1 pancerza."),
      new Item("Płomień feniksa",Kind.ARCANE,s(0,0,1,0,1,1),4,5,0,0,6,3,"+4 HP i +5 ataku; synergia z bronią."),
      new Item("Bastion",Kind.SHIELD,s(0,0,1,0,2,0,1,1),10,0,4,0,7,3,"+10 HP i +4 pancerza."),
      new Item("Topór reliktu",Kind.BLADE,s(0,0,1,0,0,1,0,2),0,10,0,0,7,3,"+10 ataku."),
      new Item("Jagody gwiazd",Kind.FOOD,s(0,0,1,0,1,1),10,2,0,0,5,3,"+10 HP i +2 ataku."),
      new Item("Szarża zegara",Kind.TOOL,s(0,0,0,1,1,1),0,2,0,2,6,3,"−2 czasu, +2 ataku."),
      new Item("Korzeń odnowy",Kind.HERB,s(0,0,0,1,1,1),8,0,1,0,5,3,"+8 HP, +1 pancerza; synergia z jedzeniem."),
      new Item("Żarowe ostrze",Kind.BLADE,s(0,0,0,1,1,1),0,6,0,0,5,2,"+6 ATK; trafienia podpalają."),
      new Item("Tarcza korzeni",Kind.SHIELD,s(0,0,1,0,0,1),5,0,2,0,5,2,"+5 HP, +2 pancerza; początkowa osłona 4."),
      new Item("Ambrozja",Kind.FOOD,s(0,0,1,0),7,1,0,0,5,2,"+7 HP, +1 ATK; co 3 akcje +2 HP."),
      new Item("Mechaniczna klinga",Kind.BLADE,s(0,0,1,0,1,1),0,5,0,1,6,2,"+5 ATK, −1 czasu ataku."),
      new Item("Runiczny bastion",Kind.SHIELD,s(0,0,1,0,0,1,1,1,1,2),9,2,4,0,10,3,"+9 HP, +2 ATK, +4 pancerza; osłona 6."),
      new Item("Eliksir wigoru",Kind.HERB,s(0,0,0,1,1,1),8,2,0,0,8,3,"+8 HP, +2 ATK; co 3 akcje +4 HP."),
      new Item("Topór burzy",Kind.BLADE,s(0,0,1,0,1,1,1,2),1,9,0,1,10,3,"+9 ATK, −1 czasu; co 3 ataki zamraża."),
      new Item("Chronometr runiczny",Kind.TOOL,s(0,0,1,0,0,1),0,3,2,2,9,3,"+3 ATK, +2 pancerza, −2 czasu."),
      new Item("Ostrze feniksa",Kind.BLADE,s(0,0,1,0,1,1,1,2),5,11,0,0,12,3,"+5 HP, +11 ATK; podpalenie i regeneracja 2."),
      new Item("Żywy bastion",Kind.SHIELD,s(0,0,1,0,0,1,1,1),13,0,3,0,11,3,"+13 HP, +3 pancerza; osłona 5 i regeneracja 3."),
      new Item("Żelazny grot",Kind.BLADE,s(0,0,1,0),0,4,0,0,3,1,"+4 ATK; kompaktowa broń."),
      new Item("Słodka gruszka",Kind.FOOD,s(0,0),3,1,0,0,2,1,"+3 HP i +1 ATK."),
      new Item("Miedziana płytka",Kind.TOOL,s(0,0),0,0,2,0,3,2,"+2 pancerza; sąsiad z bronią przyspiesza."),
      new Item("Kamienny amulet",Kind.SHIELD,s(0,0),2,0,1,0,3,2,"+2 HP, +1 pancerza; sąsiad z narzędziem wzmacnia."),
      new Item("Ząbkowany sztylet",Kind.BLADE,s(0,0,0,1),0,3,0,0,3,1,"Co 2 ataki: krwawienie; omija pancerz i osłonę."),
      new Item("Młot grzmotu",Kind.BLADE,s(0,0,1,0,0,1),0,5,0,0,5,2,"Co 3 ataki: ogłuszenie; odporność czasowa zapobiega blokadzie."),
      new Item("Znak szronu",Kind.ARCANE,s(0,0),0,1,0,0,3,2,"Co 3 ataki: zamrożenie; połączenie z ogniem daje szok termiczny."),
      new Item("Odtrutka",Kind.HERB,s(0,0),3,0,0,0,3,1,"Krótsze zatrucie i krwawienie; synergia z pożywieniem."),
      new Item("Płaszcz termiczny",Kind.SHIELD,s(0,0,1,0),3,0,1,0,4,2,"Skraca podpalenie i zamrożenie."),
      new Item("Dzwon oczyszczenia",Kind.TOOL,s(0,0,0,1),1,0,0,1,5,3,"Co 3 akcje usuwa jeden aktywny negatywny efekt."),
      new Item("Kieł żmii",Kind.BLADE,s(0,0,0,1,1,1),0,5,0,0,7,2,"Krwawienie co 2 ataki i trucizna co 3."),
      new Item("Młot burzowy",Kind.BLADE,s(0,0,1,0,0,1,0,2),1,7,0,1,11,3,"Ogłuszenie co 3 ataki, +7 ATK, −1 czasu."),
      new Item("Mroźna osłona",Kind.SHIELD,s(0,0,1,0,0,1),5,0,2,0,9,3,"Odporność na ogień i mróz; mrozi co 3 ataki."),
      new Item("Ambrozja lecznicza",Kind.HERB,s(0,0,1,0,1,1),10,0,1,0,9,3,"Regeneracja 4; usuwa jeden efekt co 3 akcje."),
      new Item("Tarcza salamandry",Kind.SHIELD,s(0,0,1,0,0,1,1,1),8,0,3,0,10,3,"Odporność termiczna, osłona 5; podpala."),
      new Item("Dzwon lodu",Kind.TOOL,s(0,0,1,0,0,1),1,3,0,1,12,3,"Oczyszcza, zamraża co 3 akcje."),
      new Item("Kieł rzeźnika",Kind.BLADE,s(0,0,0,1,1,1),0,6,0,0,7,2,"+6 ATK; co 2 ataki krwawienie."),
      new Item("Grot mechanika",Kind.BLADE,s(0,0,1,0,1,1),0,5,0,1,8,2,"+5 ATK i −1 odstępu ataku."),
      new Item("Amulet mechanika",Kind.SHIELD,s(0,0,1,0),2,0,2,1,8,2,"+2 HP, +2 pancerza, −1 odstępu; początkowa osłona 3."),
      new Item("Bułka odnowy",Kind.FOOD,s(0,0,1,0,0,1),7,1,0,0,9,3,"+7 HP i +1 ATK; regeneracja 2 i oczyszczanie co 3 akcje."),
      new Item("Serce puszczy",Kind.HERB,s(0,0,1,0,0,1),6,0,1,0,4,3,"+6 HP, +1 pancerza i +2 regeneracji. Legendarny łup Kręgu Puszczy."),
      new Item("Korona feniksa",Kind.BLADE,s(0,0,0,1,0,2,1,2),1,7,0,0,4,3,"+1 HP, +7 ATK. Legendarny łup Kompanii Żaru."),
      new Item("Perła przypływu",Kind.FOOD,s(0,0,1,0,0,1,1,1),6,0,1,0,4,3,"+6 HP, +1 pancerza. Legendarny łup Gwardii Fali."),
      new Item("Pióro burzy",Kind.TOOL,s(0,0,0,1,1,1),1,2,0,1,4,3,"+1 HP, +2 ATK, −1 odstępu ataku. Legendarny łup Łowców Burzy."),
      new Item("Pryzmat astralny",Kind.ARCANE,s(0,0,1,0,1,1),2,5,0,0,4,3,"+2 HP, +5 ATK. Legendarny łup Kręgu Run."),
      new Item("Zegar mistrza",Kind.TOOL,s(0,0,1,0,0,1,1,1),0,1,2,1,4,3,"+1 ATK, +2 pancerza, −1 odstępu ataku. Legendarny łup Żelaznej Karawany.")
    ));
}




