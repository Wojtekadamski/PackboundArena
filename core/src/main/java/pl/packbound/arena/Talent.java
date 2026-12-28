package pl.packbound.arena;

import java.util.*;

/** Run-only choices. A point is earned at rounds 2,5,8,11,14, also in Endless. */
public enum Talent {
    SHARPNESS(Path.OFFENSE,"Ostre klingi","Każdy towarzysz z bronią: +1 ATK."),
    FLANKER(Path.OFFENSE,"Druga linia","Towarzysze poza przodem: +1 ATK."),
    RUNES(Path.OFFENSE,"Moc run","Aktywne pociski runiczne: +1 obrażenia."),
    FORTRESS(Path.DEFENSE,"Żelazny front","Towarzysz na pierwszej pozycji: +2 HP i +1 pancerza."),
    VITALITY(Path.DEFENSE,"Hart ducha","Wszyscy towarzysze: +2 maks. HP."),
    FORTIFY(Path.DEFENSE,"Mur tarcz","Posiadacz tarczy: +2 początkowej osłony; aktywna tarcza +1 osłony."),
    MEDIC(Path.SUPPORT,"Polowy medyk","Aktywne jedzenie i zioła leczą do 2 HP więcej."),
    RENEWAL(Path.SUPPORT,"Odnowa","Posiadacz jedzenia lub zioła: +1 regeneracji co 3 akcje."),
    ELIXIR(Path.SUPPORT,"Zielarska szkoła","Każdy posiadacz zioła: +3 maks. HP."),
    ENGINEER(Path.EQUIPMENT,"Mechanik","Aktywne narzędzia: −1 odnowienia, +1 skracanej mocy."),
    ARTISAN(Path.EQUIPMENT,"Mistrz rzemiosła","Aktywne wytworzone przedmioty (poza narzędziami): +1 mocy."),
    LINK(Path.EQUIPMENT,"Łańcuch ekwipunku","Aktywny przedmiot z aktywnym sąsiadem: −1 odnowienia.");
    public enum Path {
        OFFENSE("Ofensywa",0xffd98259),DEFENSE("Obrona",0xff88a9d8),SUPPORT("Wsparcie",0xff81c4a0),EQUIPMENT("Ekwipunek",0xffe2b45e);
        public final String title;public final int color;
        Path(String title,int color){this.title=title;this.color=color;}
    }
    public static final int CAP=5;
    public final Path path;public final String title,description;
    Talent(Path path,String title,String description){this.path=path;this.title=title;this.description=description;}
    public static int earned(int round){return round<2?0:Math.min(CAP,1+(round-2)/3);}
    public static int nextRound(int round){for(int i=0;i<CAP;i++){int milestone=2+3*i;if(milestone>round)return milestone;}return -1;}
    /** Three separate disciplines whenever possible, with no duplicates across the expedition. */
    public static List<Talent> choices(long seed,List<Talent> owned){
        if(owned.size()>=CAP)return List.of();
        Random random=new Random(seed^0x54414c454e54534cL^(long)(owned.size()+1)*0x9e3779b97f4a7c15L);
        ArrayList<Path> paths=new ArrayList<>(Arrays.asList(Path.values()));Collections.shuffle(paths,random);
        ArrayList<Talent> result=new ArrayList<>();
        for(Path path:paths){ArrayList<Talent> values=new ArrayList<>();
            for(Talent t:Talent.values())if(t.path==path&&!owned.contains(t))values.add(t);
            if(!values.isEmpty())result.add(values.get(random.nextInt(values.size())));if(result.size()==3)break;}
        return List.copyOf(result);
    }
}
