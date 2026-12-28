package pl.packbound.arena;

/** Isolated, deterministic training run. Never serialize it as a player's campaign. */
public final class Tutorial {
    public enum Step { RECRUIT, BUY_RUNE, MOVE_RUNE, CRAFT, MERGE, FREEZE, FIGHT, FINISH, GEAR_MOVE, GEAR_ROTATE, GEAR_LINK, GEAR_INFO, GEAR_FIGHT, GEAR_REPORT, GEAR_FINISH }
    public final Run run=new Run(202603);
    public Step step=Step.RECRUIT;public final boolean forgeOnly,equipmentOnly;
    public Tutorial(){this(false);}
    public Tutorial(boolean forgeOnly){this(forgeOnly,false);}
    public Tutorial(boolean forgeOnly,boolean equipmentOnly){
        this.forgeOnly=forgeOnly;this.equipmentOnly=equipmentOnly;
        run.pick(0);run.gold=20;
        run.offers[0]=new Run.Offer(true,8);
        run.offers[1]=null;
        run.offers[2]=new Run.Offer(false,4);
        run.offers[3]=null;
        if(equipmentOnly){
            run.round=3;run.team[1]=new Run.Unit(8);for(int i=0;i<Run.OFFERS;i++)run.offers[i]=null;
            run.pack.add(new Run.Placed(run.nextUid++,4,4,0,0));step=Step.GEAR_MOVE;
        }else if(forgeOnly){run.buy(2);run.move(rune().uid,3,3,0);run.offers[0]=null;step=Step.MOVE_RUNE;}
    }
    public static Tutorial equipment(){return new Tutorial(false,true);}
    public Run.Placed blade(){for(Run.Placed p:run.pack)if(p.kind==0)return p;return null;}
    public int equipmentStep(){return Math.min(6,step.ordinal()-Step.GEAR_MOVE.ordinal()+1);}
    public boolean canDrag(Run.Placed p){return equipmentOnly?(step==Step.GEAR_MOVE&&p.kind==0||step==Step.GEAR_LINK&&p.kind==4):step==Step.MOVE_RUNE&&p.kind==4;}
    public boolean canDrop(Run.Placed p,int x,int y){return equipmentOnly?(step==Step.GEAR_MOVE&&p.kind==0&&x==2&&y==0||step==Step.GEAR_LINK&&p.kind==4&&x==2&&y==1):step==Step.MOVE_RUNE&&p.kind==4&&x==1&&y==1;}
    public void viewEquipmentInfo(int kind){if(equipmentOnly&&step==Step.GEAR_INFO&&kind==4)step=Step.GEAR_FIGHT;}
    public void viewEquipmentReport(){if(equipmentOnly&&step==Step.GEAR_REPORT)step=Step.GEAR_FINISH;}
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
        case GEAR_MOVE->"Broń zajmuje 2 pola. Każde 2 kolumny to inny właściciel: przenieś ostrze do strefy 2.";
        case GEAR_ROTATE->"Ostrze wzmacnia teraz drugiego towarzysza. Naciśnij Obróć, aby dopasować kształt do wolnych pól.";
        case GEAR_LINK->"Runa leży w pustej strefie 3, więc nie działa. Przenieś ją obok ostrza w strefie 2.";
        case GEAR_INFO->"Sąsiadująca runa daje premię ataku. Stuknij runę i Info, aby poznać jej aktywację.";
        case GEAR_FIGHT->"Przedmioty aktywują się same w walce; nie trzeba ich klikać. Naciśnij WALCZ.";
        case GEAR_REPORT->"Otwórz raport ekwipunku, aby zobaczyć faktyczne aktywacje, obrażenia i leczenie.";
        case GEAR_FINISH->"Gotowe! Przedmioty w plecaku działają automatycznie. Magazyn i puste strefy nie działają.";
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
            case GEAR_MOVE:if(blade()!=null&&blade().x==2&&blade().y==0)step=Step.GEAR_ROTATE;break;
            case GEAR_ROTATE:if(blade()!=null&&blade().rot%2==1)step=Step.GEAR_LINK;break;
            case GEAR_LINK:if(rune()!=null&&rune().x==2&&rune().y==1&&run.synergy(rune())>0)step=Step.GEAR_INFO;break;
            case GEAR_INFO:break;
            case GEAR_FIGHT:if(run.phase!=Run.Phase.SHOP&&run.phase!=Run.Phase.BATTLE)step=Step.GEAR_REPORT;break;
            case GEAR_REPORT:case GEAR_FINISH:break;
        }
    }
}

