package pl.packbound.arena;

import java.util.*;

public final class Catalog {
    private Catalog(){}
    public enum Ability { GUARD, BURST, HEAL, POISON, SNIPE, HASTE, THORNS, RAGE, SUPPORT, SHIELD, DRAIN, FROST }
    public enum Kind { BLADE, SHIELD, FOOD, HERB, ARCANE, TOOL }
    public record Creature(String name,String role,int hp,int attack,int armor,int cooldown,int cost,Ability ability,int color,String description){}
    public record Item(String name,Kind kind,int[][] shape,int hp,int attack,int armor,int speed,int cost,int tier,String description){}
    public static final List<Creature> CREATURES=Collections.unmodifiableList(Arrays.asList(
      new Creature("Mossback","Tank",17,4,2,5,3,Ability.GUARD,0xff85bf70,"Osłona całej drużyny na początku."),
      new Creature("Cinder Fox","Atak",12,7,0,4,3,Ability.BURST,0xffe98a4a,"Co trzecie trafienie: podwójny cios."),
      new Creature("Rune Owl","Wsparcie",11,4,0,4,3,Ability.HEAL,0xffae9df1,"Co druga akcja leczy najciężej rannego."),
      new Creature("Quill Hare","Łowca",12,5,0,3,3,Ability.SNIPE,0xffc7b294,"Wybiera wroga z najmniejszym HP."),
      new Creature("Brass Beetle","Obrona",16,4,3,5,4,Ability.THORNS,0xffe0b15d,"Odbija 2 obrażenia przy trafieniu."),
      new Creature("Embermoth","Mag",10,5,0,4,3,Ability.POISON,0xfff3a978,"Zatruwa cel na 3 tyknięcia."),
      new Creature("Tide Otter","Wsparcie",13,4,1,4,4,Ability.SUPPORT,0xff7ac9da,"Co trzecia akcja przyspiesza sojuszników."),
      new Creature("Cloud Ram","Szarża",15,5,1,3,4,Ability.HASTE,0xffc9dbe7,"Pierwszy atak przychodzi szybciej."),
      new Creature("Hollow Sprout","Ochrona",15,3,1,4,4,Ability.SHIELD,0xff81c4a0,"Co druga akcja daje osłonę rannemu."),
      new Creature("Glacier Lynx","Kontrola",13,6,0,4,4,Ability.FROST,0xff91d6f4,"Co drugie trafienie opóźnia cel."),
      new Creature("Stone Roc","Berserker",19,5,1,5,5,Ability.RAGE,0xffd6a88c,"Poniżej połowy HP: +3 ataku."),
      new Creature("Lantern Wisp","Mag",10,6,0,4,5,Ability.DRAIN,0xffeecb73,"Odzyskuje część zadawanych obrażeń.")
    ));
    static int[][] s(int... xy){int[][] a=new int[xy.length/2][2];for(int i=0;i<a.length;i++){a[i][0]=xy[2*i];a[i][1]=xy[2*i+1];}return a;}
    public static final List<Item> ITEMS=Collections.unmodifiableList(Arrays.asList(
      new Item("Tępe ostrze",Kind.BLADE,s(0,0,0,1),0,3,0,0,2,1,"+3 ataku."),
      new Item("Drewniana tarcza",Kind.SHIELD,s(0,0,1,0),3,0,1,0,3,1,"+3 HP i +1 pancerza."),
      new Item("Jabłko",Kind.FOOD,s(0,0),4,0,0,0,2,1,"+4 HP."),
      new Item("Ziele świtu",Kind.HERB,s(0,0),2,0,0,0,2,1,"+2 HP; obok jedzenia +2 HP."),
      new Item("Runa ostrza",Kind.ARCANE,s(0,0),0,1,0,0,2,1,"+1 ataku; obok broni +2 ataku."),
      new Item("Zębatka",Kind.TOOL,s(0,0),0,0,0,1,3,1,"−1 czasu ataku."),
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
      new Item("Korzeń odnowy",Kind.HERB,s(0,0,0,1,1,1),8,0,1,0,5,3,"+8 HP, +1 pancerza; synergia z jedzeniem.")
    ));
}
