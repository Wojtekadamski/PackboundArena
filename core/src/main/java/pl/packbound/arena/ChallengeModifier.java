package pl.packbound.arena;

public enum ChallengeModifier {
    NONE("Bez modyfikatora","Zwykłe zasady.",0,0,0,0),
    TIGHT_PACK("Kompaktowy plecak","Nie można dodawać rzędów. Czwarty slot nadal dostępny.",0,0,0,0),
    INFLATION("Drogi targ","Każdy zakup i odświeżenie kosztują o 1 G więcej.",0,0,1,1),
    CRAFT_FAIR("Święto kuźni","Każda receptura kosztuje o 1 G mniej (minimum 0).",0,0,0,0),
    FACTION_SPOTLIGHT("Sztandar frakcji","Stworzenia wyróżnionej frakcji otrzymują +3 HP.",0,0,0,0),
    RICH_MARKET("Złoty targ","+2 G na początku i +1 G co rundę.",2,1,0,0);
    public final String title,description;public final int startBonus,income,price,reroll; 
    ChallengeModifier(String title,String description,int startBonus,int income,int price,int reroll){this.title=title;this.description=description;this.startBonus=startBonus;this.income=income;this.price=price;this.reroll=reroll;}
    public static ChallengeModifier forDay(long day){return values()[1+Math.floorMod(day,values().length-1)];}
    public Catalog.Faction faction(long day){return Catalog.Faction.values()[Math.floorMod(day,Catalog.Faction.values().length)];}
    public String label(long day){return this==FACTION_SPOTLIGHT?title+" • "+faction(day).title:title;}
}
