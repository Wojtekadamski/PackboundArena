package pl.packbound.arena;

import static pl.packbound.arena.Catalog.*;

/** One distinct relic for each special rival, earned at most once per expedition. */
public enum Legendary {
    FOREST_HEART(Rival.MOSS_CIRCLE,48,"Serce puszczy"),
    PHOENIX_CROWN(Rival.ASH_CREW,49,"Korona feniksa"),
    TIDE_PEARL(Rival.TIDAL_GUARD,50,"Perła przypływu"),
    STORM_FEATHER(Rival.STORM_HUNTERS,51,"Pióro burzy"),
    ASTRAL_PRISM(Rival.MOON_COVEN,52,"Pryzmat astralny"),
    MASTER_CLOCK(Rival.IRON_CARAVAN,53,"Zegar mistrza");
    public static final int ALL_MASK=(1<<6)-1,GOLD_ALTERNATIVE=4;
    public final Rival rival;public final int itemId;public final String title;
    Legendary(Rival rival,int itemId,String title){this.rival=rival;this.itemId=itemId;this.title=title;}
    public int bit(){return 1<<ordinal();}
    public Item item(){return ITEMS.get(itemId);}
    public static Legendary forRival(Rival r){if(r==null)return null;for(Legendary l:values())if(l.rival==r)return l;return null;}
    public static Legendary forItem(int kind){for(Legendary l:values())if(l.itemId==kind)return l;return null;}
}
