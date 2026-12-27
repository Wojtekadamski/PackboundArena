package pl.packbound.arena;

public enum Difficulty {
    EASY("Łatwy","Więcej złota; słabszy budżet AI.",12,1,-3,10,-1),
    NORMAL("Normalny","Zbalansowana arena.",10,0,0,8,0),
    HARD("Trudny","Mniejszy start; szybszy rozwój AI.",9,0,3,7,1),
    NIGHTMARE("Koszmar","Mniej złota i silniejsi przeciwnicy.",8,-1,5,6,2);
    public final String title,description;public final int startGold,income,budget,slotRound,rankOffset;
    Difficulty(String title,String description,int startGold,int income,int budget,int slotRound,int rankOffset){
        this.title=title;this.description=description;this.startGold=startGold;this.income=income;this.budget=budget;this.slotRound=slotRound;this.rankOffset=rankOffset;
    }
}
