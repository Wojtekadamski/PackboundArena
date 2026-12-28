package pl.packbound.arena;

import java.util.*;
import java.util.zip.CRC32;
import java.io.*;
import static pl.packbound.arena.Catalog.*;

public final class ContractTest {
    static int checks;
    static void check(boolean b,String label){checks++;if(!b)throw new AssertionError(label);}
    static Run team(int round,long seed){Run r=new Run(seed);r.pick(0);r.round=round;r.gold=10;return r;}
    static Run reload(Run r)throws Exception{
        byte[] s=RunSave.encode(r);Run copy=RunSave.decode(s);check(Arrays.equals(s,RunSave.encode(copy)),"stable save");return copy;
    }
    static void put(Run r,int kind,int x,int y,int copies){
        check(r.canPlace(kind,x,y,0,-1),"fixture placement");r.pack.add(new Run.Placed(r.nextUid++,kind,x,y,0,copies));
    }
    static Run find(Contract c){for(int i=1;i<200;i++){Run r=team(3,i);if(r.contracts().contains(c))return r;}throw new AssertionError("Contract unavailable");}
    static void outcome(Run r,int out){
        check(r.startBattle(),"start combat");BattleEngine.Result b=r.battle;
        r.battle=new BattleEngine.Result(out,b.kinds(),b.ranks(),b.maxHp(),b.frames());
        check(r.resolveBattle(),"resolve combat");
    }
    static byte[] v9(Run r)throws Exception{
        byte[] v10=RunSave.encode(r);byte[] raw=Arrays.copyOf(v10,v10.length-17);raw[7]=9;
        CRC32 crc=new CRC32();crc.update(raw);ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(raw);
        new DataOutputStream(out).writeLong(crc.getValue());return out.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        Set<Contract> all=new HashSet<>();
        for(int round=1;round<=60;round++){
            Run r=team(round,100+round);long rng=r.rng;
            List<Contract> choices=r.contracts();
            check(choices.size()==(round%3==0?3:0),"interval "+round);
            check(new HashSet<>(choices).size()==choices.size()&&choices.equals(r.contracts())&&r.rng==rng,"immutable deterministic");
            all.addAll(choices);
        }
        check(all.size()==9,"all nine contracts");
        Run dailyA=team(6,123),dailyB=team(6,987);
        dailyA.mode=dailyB.mode=GameMode.DAILY;dailyA.day=dailyB.day=21001;
        check(dailyA.contracts().equals(dailyB.contracts()),"daily offers independent of save id");
        Run r=find(Contract.ALLIANCE);
        check(!Contract.ALLIANCE.ready(r),"solo not ready");r.team[1]=new Run.Unit(0);
        check(!Contract.ALLIANCE.ready(r),"duplicate not distinct");r.team[1]=new Run.Unit(8);
        check(Contract.ALLIANCE.ready(r),"two distinct forest");
        r.team[2]=new Run.Unit(1);check(!Contract.COALITION.ready(r),"two factions");
        r.team[1]=new Run.Unit(2);check(Contract.COALITION.ready(r),"three factions");
        check(!Contract.ARMORY.ready(r),"needs equipped");
        put(r,0,2,0,1);put(r,0,4,0,1);check(Contract.ARMORY.ready(r),"three equipped");
        r.team[2]=null;check(!Contract.ARMORY.ready(r)&&Contract.DUET.ready(r),"equipped duet only");
        r.team[0].copies=3;check(Contract.VETERAN.ready(r),"unit rank");
        r.pack.get(0).copies=2;r.pack.get(1).copies=2;check(Contract.UPGRADE.ready(r),"two upgraded equipped");
        r.team[1]=null;check(!Contract.UPGRADE.ready(r),"inactive owner excluded");
        r.team[1]=new Run.Unit(8);check(r.stashItem(r.pack.get(1).uid,0)&&!Contract.UPGRADE.ready(r),"stash excluded");
        Run gear=team(3,323);gear.pack.clear();put(gear,18,0,0,1);check(Contract.FORGE.ready(gear),"crafted item");
        gear.pack.clear();put(gear,4,0,0,1);put(gear,4,0,1,1);put(gear,0,1,0,1);
        check(Contract.SYNERGY.ready(gear),"two rune synergies");
        gear.pack.clear();put(gear,22,0,0,1);check(Contract.BASTION.ready(gear),"shield or armour");
        // Escrow, cancel, swap, no backdoor battle with an unmet requirement.
        r=find(Contract.ALLIANCE);int gold=r.gold;List<Contract> choices=r.contracts();
        check(r.chooseContract(Contract.ALLIANCE)&&r.gold==gold-1,"stake");
        check(!r.startBattle()&&r.phase==Run.Phase.SHOP,"unmet not started");
        check(r.chooseContract(Contract.ALLIANCE)&&r.gold==gold-1,"same selection no extra stake");
        Contract other=choices.get(2);check(r.chooseContract(other)&&r.gold==gold-other.stake,"atomic replacement");
        r=reload(r);check(r.cancelContract()&&r.gold==gold&&r.contract==null,"refund after resume");
        check(!r.cancelContract()&&r.gold==gold,"no duplicate refund");
        r.gold=0;check(!r.chooseContract(other),"stake insufficient");
        r=find(Contract.ALLIANCE);r.team[1]=new Run.Unit(8);check(r.chooseContract(Contract.ALLIANCE),"choose ready");
        r=reload(r);check(r.startBattle(),"start ready");
        Run copy=reload(r);check(copy.contract==Contract.ALLIANCE&&copy.battleSeed==r.battleSeed&&!copy.cancelContract(),"locked combat");
        // Controlled outcome isolates reward from fight randomness.
        BattleEngine.Result b=r.battle;r.battle=new BattleEngine.Result(1,b.kinds(),b.ranks(),b.maxHp(),b.frames());check(r.resolveBattle(),"win");
        r=reload(r);check(r.contractReward()==4&&!r.chooseContract(other),"win reward once");
        int cash=r.gold;int rival=r.rival()!=null?2:0;check(r.nextRound()&&r.contract==null&&r.gold==Math.min(20,cash+8+1+4+rival),"payout next round");
        check(!r.nextRound(),"cannot pay twice");
        for(int result:new int[]{-1,0}){
            r=find(Contract.ALLIANCE);r.team[1]=new Run.Unit(8);check(r.chooseContract(Contract.ALLIANCE),"choose for loss/draw");outcome(r,result);
            check(r.contractReward()==0&&r.nextRound()&&r.contract==null,"no payout for loss/draw");
        }
        // Scout is optional and truthful even after a reroll or reload.
        for(Difficulty d:Difficulty.values())for(int round:new int[]{1,4,8,12,30}){
            Run s=team(round,901+round);s.mode=round>16?GameMode.ENDLESS:GameMode.STANDARD;s.difficulty=d;
            int money=s.gold;check(s.buyScout()&&s.gold==money-(d.ordinal()>=2?2:1),"scout price");
            long locked=s.scoutSeed;Run enemy=s.scoutOpponent();byte[] fingerprint=RunSave.encode(enemy);
            check(!s.buyScout()&&s.reroll()&&s.scoutSeed==locked,"no charge twice, locked after reroll");
            s=reload(s);check(Arrays.equals(fingerprint,RunSave.encode(s.scoutOpponent())),"same after reload");
            check(s.startBattle()&&s.battleSeed==locked,"uses scouted seed");
            for(int i=0;i<Run.SLOTS;i++)check(s.battle.kinds()[1][i]==(enemy.team[i]==null?-1:enemy.team[i].kind),"known opponent");
            Run resumed=reload(s);check(Arrays.deepEquals(s.battle.kinds(),resumed.battle.kinds())&&s.battle.outcome()==resumed.battle.outcome(),"scouted replay");
            check(s.resolveBattle(),"resolve");if(s.phase==Run.Phase.RESULT)check(s.nextRound()&&s.scoutSeed==0,"reset scout");
        }
        Run old=team(4,2026);old.startBattle();old.battleRules=8;old.battle=BattleEngine.fight(old,old.battleSeed);Run migrated=RunSave.decode(v9(old));check(migrated.contract==null&&migrated.scoutSeed==0&&migrated.battleRules==8&&migrated.battle.outcome()==old.battle.outcome()&&Arrays.deepEquals(migrated.battle.kinds(),old.battle.kinds()),"v9 replay preserved");
        System.out.println("PASS "+checks+" caravan contract, scouting and migration checks");
    }
}
