package pl.packbound.arena;

public enum GameMode {
    STANDARD("Klasyczny","10 zwycięstw w maks. 16 rundach."),
    ENDLESS("Bez końca","Graj dopóki masz życia. Po 16. rundzie rośnie zagrożenie."),
    DAILY("Wyzwanie dnia","Wspólny losowy układ na dany dzień UTC. Normalna trudność."),
    RANKED("Ranking lokalny","Pobij osobisty rekord na trudnym poziomie. Offline.");
    public final String title,description;
    GameMode(String title,String description){this.title=title;this.description=description;}
    public static long dailySeed(long epochDay){
        long z=(epochDay^0x5041434b424f554eL)+0x9e3779b97f4a7c15L;
        z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;z=(z^(z>>>27))*0x94d049bb133111ebL;
        z^=z>>>31;return z==0?1:z;
    }
    public boolean fixedDifficulty(){return this==DAILY||this==RANKED;}
    public Difficulty difficulty(Difficulty chosen){return this==DAILY?Difficulty.NORMAL:this==RANKED?Difficulty.HARD:chosen;}
}
