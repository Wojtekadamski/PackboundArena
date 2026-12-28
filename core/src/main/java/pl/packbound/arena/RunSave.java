package pl.packbound.arena;

import java.io.*;
import java.util.*;
import java.util.zip.CRC32;
import static pl.packbound.arena.Catalog.*;

public final class RunSave {
    public static final int MAX_BYTES=64*1024;
    private static final int MAGIC=0x50424131;
    private RunSave(){}
    public static byte[] encode(Run g)throws IOException{
        ByteArrayOutputStream data=new ByteArrayOutputStream();try(DataOutputStream out=new DataOutputStream(data)){
            out.writeInt(MAGIC);out.writeInt(14);out.writeByte(g.phase.ordinal());out.writeLong(g.rng);out.writeLong(g.battleSeed);
            for(int n:new int[]{g.round,g.gold,g.hearts,g.wins,g.losses,g.draws,g.nextUid,g.lastOutcome})out.writeInt(n);
            for(Run.Unit u:g.team){out.writeBoolean(u!=null);if(u!=null){out.writeByte(u.kind);out.writeByte(u.copies);}}
            out.writeByte(g.rows);out.writeByte(g.battleRules);out.writeInt(g.craftCount);out.writeByte(g.cols);out.writeByte(g.playerClass.ordinal());out.writeByte(g.formation.ordinal());out.writeByte(g.mode.ordinal());out.writeByte(g.difficulty.ordinal());out.writeLong(g.day);out.writeLong(g.runId);out.writeByte(g.peakRank);out.writeBoolean(g.profileRecorded);out.writeBoolean(g.alternateStarters);
            out.writeByte(g.pack.size());for(Run.Placed p:g.pack){out.writeInt(p.uid);out.writeByte(p.kind);out.writeByte(p.x);out.writeByte(p.y);out.writeByte(p.rot);out.writeByte(p.copies);}
            for(Run.Offer o:g.offers){out.writeBoolean(o!=null);if(o!=null){out.writeBoolean(o.creature);out.writeByte(o.kind);out.writeBoolean(o.frozen);}}
            out.writeByte(g.shopFocus.ordinal());for(Run.Stored it:g.stash){out.writeBoolean(it!=null);if(it!=null){out.writeInt(it.uid());out.writeByte(it.kind());out.writeByte(it.rot());out.writeByte(it.copies());}}
            out.writeByte(g.modifier.ordinal());out.writeByte(g.contract==null?0:g.contract.ordinal()+1);out.writeLong(g.scoutSeed);out.writeByte(g.talents().size());for(Talent t:g.talents())out.writeByte(t.ordinal());out.writeByte(g.earnedRelics);out.writeByte(g.pendingRelics);
        }
        byte[] raw=data.toByteArray();CRC32 crc=new CRC32();crc.update(raw);data.reset();data.write(raw);new DataOutputStream(data).writeLong(crc.getValue());return data.toByteArray();
    }
    static int range(int n,int lo,int hi)throws IOException{if(n<lo||n>hi)throw new IOException("Range");return n;}
    public static Run decode(byte[] saved)throws IOException{
        if(saved==null||saved.length<48||saved.length>MAX_BYTES)throw new IOException("Size");int len=saved.length-8;CRC32 crc=new CRC32();crc.update(saved,0,len);
        if(new DataInputStream(new ByteArrayInputStream(saved,len,8)).readLong()!=crc.getValue())throw new IOException("CRC");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(saved,0,len))){
            if(in.readInt()!=MAGIC)throw new IOException("Magic");int version=in.readInt();if(version<1||version>14)throw new IOException("Version");
            Run.Phase phase=Run.Phase.values()[range(in.readUnsignedByte(),0,Run.Phase.values().length-1)];long seed=in.readLong();if(seed==0)throw new IOException("RNG");
            Run g=new Run(seed);g.phase=phase;g.battleSeed=in.readLong();
            g.round=range(in.readInt(),1,version>=6?Integer.MAX_VALUE-1:Run.MAX_ROUNDS);g.gold=range(in.readInt(),0,version==1?100:1000);g.hearts=range(in.readInt(),0,5);g.wins=range(in.readInt(),0,version>=6?Integer.MAX_VALUE-1:Run.WIN_TARGET);g.losses=range(in.readInt(),0,5);g.draws=range(in.readInt(),0,version>=6?Integer.MAX_VALUE-1:Run.MAX_ROUNDS);g.nextUid=range(in.readInt(),1,Integer.MAX_VALUE);g.lastOutcome=range(in.readInt(),-1,1);
            for(int i=0;i<(version<5?Run.LEGACY_SLOTS:Run.SLOTS);i++)if(in.readBoolean()){Run.Unit u=new Run.Unit(range(in.readUnsignedByte(),0,(version<3?LEGACY_CREATURE_COUNT:version<9?V7_CREATURE_COUNT:CREATURES.size())-1));u.copies=range(in.readUnsignedByte(),1,5);g.team[i]=u;}
            if(version>=2){g.rows=range(in.readUnsignedByte(),Run.ROWS,Run.MAX_ROWS);g.battleRules=range(in.readUnsignedByte(),1,version>=14?12:version>=13?11:version>=12?10:version>=11?9:version>=9?8:version>=8?7:Math.min(version,6));g.craftCount=range(in.readInt(),0,version>=6?Integer.MAX_VALUE-1:10000);}else g.battleRules=1;
            if(version>=5){g.cols=range(in.readUnsignedByte(),Run.COLS,Run.MAX_COLS);if(g.cols%2!=0||g.cols==Run.COLS&&g.team[3]!=null)throw new IOException("Formation slots");
                g.playerClass=PlayerClass.values()[range(in.readUnsignedByte(),0,PlayerClass.values().length-1)];
                g.formation=Formation.values()[range(in.readUnsignedByte(),0,Formation.values().length-1)];}
            if(version>=6){g.mode=GameMode.values()[range(in.readUnsignedByte(),0,GameMode.values().length-1)];
                g.difficulty=Difficulty.values()[range(in.readUnsignedByte(),0,Difficulty.values().length-1)];
                g.day=in.readLong();g.runId=in.readLong();g.peakRank=range(in.readUnsignedByte(),1,3);
                g.profileRecorded=in.readBoolean();g.alternateStarters=in.readBoolean();
                if(g.runId==0||g.day<0||g.day>3000000||g.mode!=GameMode.DAILY&&g.day!=0||g.mode.fixedDifficulty()&&g.mode.difficulty(g.difficulty)!=g.difficulty
                    ||g.mode!=GameMode.ENDLESS&&(g.round>Run.MAX_ROUNDS||g.wins>Run.WIN_TARGET||g.draws>Run.MAX_ROUNDS)
                    ||g.mode.fixedDifficulty()&&g.alternateStarters||g.profileRecorded&&!g.terminal())throw new IOException("Mode data");
            }else for(Run.Unit u:g.team)if(u!=null)g.peakRank=Math.max(g.peakRank,u.rank());
            int itemCount=version==1?Catalog.LEGACY_ITEM_COUNT:version<4?V3_ITEM_COUNT:version==4?V4_ITEM_COUNT:version<9?V8_ITEM_COUNT:version<13?V12_ITEM_COUNT:ITEMS.size();
            int count=range(in.readUnsignedByte(),0,g.cols*g.rows);Set<Integer> ids=new HashSet<>();
            for(int i=0;i<count;i++){int uid=range(in.readInt(),1,g.nextUid-1),kind=range(in.readUnsignedByte(),0,itemCount-1),x=range(in.readUnsignedByte(),0,g.cols-1),y=range(in.readUnsignedByte(),0,g.rows-1),rot=range(in.readUnsignedByte(),0,3);
                if(!ids.add(uid)||!g.canPlace(kind,x,y,rot,-1))throw new IOException("Overlap");g.pack.add(new Run.Placed(uid,kind,x,y,rot,version>=8?range(in.readUnsignedByte(),1,4):1));}
            for(int i=0;i<Run.OFFERS;i++)if(in.readBoolean()){boolean c=in.readBoolean();int kind=range(in.readUnsignedByte(),0,(c?(version<3?LEGACY_CREATURE_COUNT:version<9?V7_CREATURE_COUNT:CREATURES.size()):itemCount)-1);if(!c&&legendary(kind))throw new IOException("Relic shop");Run.Offer o=new Run.Offer(c,kind);o.frozen=in.readBoolean();g.offers[i]=o;}
            if(version>=7){g.shopFocus=Run.ShopFocus.values()[range(in.readUnsignedByte(),0,Run.ShopFocus.values().length-1)];
                for(int i=0;i<Run.STASH_SLOTS;i++)if(in.readBoolean()){int uid=range(in.readInt(),1,g.nextUid-1),kind=range(in.readUnsignedByte(),0,itemCount-1),rot=range(in.readUnsignedByte(),0,3);
                    if(!ids.add(uid))throw new IOException("Duplicate stash uid");g.stash[i]=new Run.Stored(uid,kind,rot,version>=8?range(in.readUnsignedByte(),1,4):1);}}
            if(version>=9){g.modifier=ChallengeModifier.values()[range(in.readUnsignedByte(),0,ChallengeModifier.values().length-1)];if(g.mode!=GameMode.DAILY&&g.modifier!=ChallengeModifier.NONE)throw new IOException("Modifier mode");}
            if(version>=10){int c=range(in.readUnsignedByte(),0,Contract.values().length);if(c!=0){
                g.contract=Contract.values()[c-1];if(phase==Run.Phase.PICK||!g.contracts().contains(g.contract)
                     )throw new IOException("Contract state");}
                g.scoutSeed=in.readLong();if(g.scoutSeed!=0&&(phase==Run.Phase.PICK||phase!=Run.Phase.SHOP&&g.scoutSeed!=g.battleSeed))throw new IOException("Scout state");}
            if(version>=12){
                int talents=range(in.readUnsignedByte(),0,Talent.earned(g.round));if(phase==Run.Phase.PICK&&talents!=0)throw new IOException("Talent phase");
                Run.Phase restored=g.phase;g.phase=Run.Phase.SHOP;
                for(int j=0;j<talents;j++){Talent t=Talent.values()[range(in.readUnsignedByte(),0,Talent.values().length-1)];if(!g.chooseTalent(t))throw new IOException("Talent choices");}
                g.phase=restored;
            }
            if(version>=13){
                g.earnedRelics=range(in.readUnsignedByte(),0,Legendary.ALL_MASK);g.pendingRelics=range(in.readUnsignedByte(),0,Legendary.ALL_MASK);
                if((g.pendingRelics&~g.earnedRelics)!=0||phase==Run.Phase.PICK&&g.earnedRelics!=0)throw new IOException("Relic state");
                int held=0;for(Run.Placed p:g.pack)if(legendary(p.kind)){
                    Legendary l=Legendary.forItem(p.kind);if(p.copies!=1||(held&l.bit())!=0)throw new IOException("Duplicate relic");held|=l.bit();}
                for(Run.Stored p:g.stash)if(p!=null&&legendary(p.kind())){
                    Legendary l=Legendary.forItem(p.kind());if(p.copies()!=1||(held&l.bit())!=0)throw new IOException("Duplicate relic");held|=l.bit();}
                if((held&~g.earnedRelics)!=0||(held&g.pendingRelics)!=0||phase!=Run.Phase.SHOP&&held!=0&&g.battleRules<11)throw new IOException("Unowned relic");
            }
            if(g.contract!=null&&phase!=Run.Phase.SHOP&&!g.contract.ready(g))throw new IOException("Contract requirement");
            if(in.available()!=0||phase!=Run.Phase.PICK&&g.units()==0||phase==Run.Phase.PICK&&(g.units()!=0||!g.pack.isEmpty()||g.stashCount()!=0))throw new IOException("State");
            if(phase==Run.Phase.BATTLE||phase==Run.Phase.RESULT||phase==Run.Phase.WON||phase==Run.Phase.LOST){if(g.battleSeed==0)throw new IOException("Battle seed");g.battle=BattleEngine.fight(g,g.battleSeed);}
            return g;
        }catch(IllegalArgumentException|IndexOutOfBoundsException e){throw new IOException("Invalid state",e);}
    }
}






