package pl.packbound.arena;
import static pl.packbound.arena.Catalog.*;

public enum Rival {
    MOSS_CIRCLE("Krąg Puszczy",Faction.FOREST,Kind.FOOD,Formation.WARD,"Wytrzymały szyk, regeneracja i leczenie."),
    ASH_CREW("Kompania Żaru",Faction.EMBER,Kind.BLADE,Formation.FLANK,"Szybkie obrażenia i kombinacje podpalenia."),
    TIDAL_GUARD("Gwardia Fali",Faction.TIDE,Kind.SHIELD,Formation.VANGUARD,"Tarcze, tanki i efekty kontroli."),
    STORM_HUNTERS("Łowcy Burzy",Faction.SKY,Kind.TOOL,Formation.FLANK,"Szybkie ataki i nacisk na tył drużyny."),
    MOON_COVEN("Krąg Run",Faction.ARCANE,Kind.ARCANE,Formation.WARD,"Runy, osłabienia i odporności."),
    IRON_CARAVAN("Żelazna Karawana",Faction.FORGE,Kind.TOOL,Formation.VANGUARD,"Pancerz, kontrataki i mechaniczne synergie.");
    public final String title,description;public final Faction faction;public final Kind gear;public final Formation formation;
    Rival(String title,Faction faction,Kind gear,Formation formation,String description){this.title=title;this.faction=faction;this.gear=gear;this.formation=formation;this.description=description;}
    public static Rival forRound(int round,long key){
        if(round<4||round%4!=0)return null;return values()[Math.floorMod(Math.floorMod(key,values().length)+round/4-1,values().length)];
    }
}
