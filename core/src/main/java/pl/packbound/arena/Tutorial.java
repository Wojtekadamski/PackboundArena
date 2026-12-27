package pl.packbound.arena;

/** Isolated, deterministic training run. Never serialize it as a player's campaign. */
public final class Tutorial {
    public enum Step { RECRUIT, BUY_RUNE, MOVE_RUNE, CRAFT, MERGE, FREEZE, FIGHT, FINISH }
    public final Run run=new Run(202603);
    public Step step=Step.RECRUIT;public final boolean forgeOnly;
    public Tutorial(){this(false);}
    public Tutorial(boolean forgeOnly){
        this.forgeOnly=forgeOnly;
        run.pick(0);run.gold=20;
        run.offers[0]=new Run.Offer(true,8);
        run.offers[1]=null;
        run.offers[2]=new Run.Offer(false,4);
        run.offers[3]=null;
        if(forgeOnly){run.buy(2);run.move(rune().uid,3,3,0);run.offers[0]=null;step=Step.MOVE_RUNE;}
    }
    public Run.Placed rune(){for(Run.Placed p:run.pack)if(p.kind==4)return p;return null;}
    public String instruction(){return switch(step){
        case RECRUIT->"Kup Hollow Sprout. Dwa różne stworzenia Puszczy zyskują premię HP.";
        case BUY_RUNE->"Kup Runę ostrza. Przedmioty trafiają do plecaka.";
        case MOVE_RUNE->"Przeciągnij runę na złote pole obok ostrza. Składniki muszą stykać się bokiem.";
        case CRAFT->"Wybierz ostrze lub runę, następnie Połącz. Powstanie żarowe ostrze za 1 G.";
        case MERGE->"Kup dwie kopie Mossback: 3 kopie dają rangę 2, 5 kopii rangę 3.";
        case FREEZE->"Zamroź ofertę. Pozostanie w sklepie w kolejnej rundzie.";
        case FIGHT->"Naciśnij WALCZ. Stworzenia walczą automatycznie; możesz zmienić tempo.";
        case FINISH->"Gotowe! Wyposażenie i skład drużyny decydują o wyniku.";
    };}
    public void sync(){
        switch(step){
            case RECRUIT: if(run.units()==2)step=Step.BUY_RUNE;break;
            case BUY_RUNE: if(rune()!=null){run.move(rune().uid,3,3,0);step=Step.MOVE_RUNE;}break;
            case MOVE_RUNE: if(rune()!=null&&rune().x==1&&rune().y==1)step=Step.CRAFT;break;
            case CRAFT: if(run.craftCount==1){if(forgeOnly){step=Step.FINISH;break;}run.offers[0]=new Run.Offer(true,0);run.offers[1]=new Run.Offer(true,0);step=Step.MERGE;}break;
            case MERGE: if(run.team[0].copies>=3){run.offers[1]=new Run.Offer(true,1);step=Step.FREEZE;}break;
            case FREEZE: if(run.offers[1]!=null&&run.offers[1].frozen)step=Step.FIGHT;break;
            case FIGHT: if(run.phase!=Run.Phase.SHOP&&run.phase!=Run.Phase.BATTLE)step=Step.FINISH;break;
            case FINISH:break;
        }
    }
}

