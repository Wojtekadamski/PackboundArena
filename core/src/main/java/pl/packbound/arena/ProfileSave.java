package pl.packbound.arena;

import java.io.*;
import java.util.zip.CRC32;

public final class ProfileSave {
    public static final int MAX_BYTES=64*1024;
    private static final int MAGIC=0x50425031;
    private ProfileSave(){}
    public static byte[] encode(Profile p)throws IOException{
        ByteArrayOutputStream data=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(data);
        out.writeInt(MAGIC);out.writeInt(1);
        for(long n:new long[]{p.completed,p.victories,p.totalWins,p.crafted,p.dailyCompleted,p.dailyDay,p.dailyBest})out.writeLong(n);
        for(int n:new int[]{p.maxRank,p.maxSlots,p.bestEndless,p.hardWins,p.nightmareWins})out.writeInt(n);
        out.writeShort(p.seen.size());for(long id:p.seen)out.writeLong(id);
        out.writeByte(p.entries.size());for(Profile.Entry e:p.entries){out.writeLong(e.id());out.writeByte(e.mode().ordinal());out.writeByte(e.difficulty().ordinal());out.writeByte(e.playerClass().ordinal());
            out.writeLong(e.day());out.writeInt(e.rounds());out.writeInt(e.wins());out.writeLong(e.score());out.writeBoolean(e.won());}
        out.flush();byte[] raw=data.toByteArray();CRC32 crc=new CRC32();crc.update(raw);out.writeLong(crc.getValue());out.flush();return data.toByteArray();
    }
    private static long nonnegative(long n)throws IOException{if(n<0)throw new IOException("negative");return n;}
    public static Profile decode(byte[] saved)throws IOException{
        if(saved==null||saved.length<90||saved.length>MAX_BYTES)throw new IOException("Size");
        int len=saved.length-8;CRC32 crc=new CRC32();crc.update(saved,0,len);
        if(new DataInputStream(new ByteArrayInputStream(saved,len,8)).readLong()!=crc.getValue())throw new IOException("CRC");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(saved,0,len))){
            if(in.readInt()!=MAGIC||in.readInt()!=1)throw new IOException("Version");
            Profile p=new Profile();p.completed=nonnegative(in.readLong());p.victories=nonnegative(in.readLong());p.totalWins=nonnegative(in.readLong());
            p.crafted=nonnegative(in.readLong());p.dailyCompleted=nonnegative(in.readLong());p.dailyDay=in.readLong();p.dailyBest=nonnegative(in.readLong());
            if(p.dailyDay< -1||p.dailyDay>3000000||p.victories>p.completed||p.dailyCompleted>p.completed)throw new IOException("Stats");
            p.maxRank=RunSave.range(in.readInt(),0,3);p.maxSlots=RunSave.range(in.readInt(),0,4);p.bestEndless=RunSave.range(in.readInt(),0,Integer.MAX_VALUE-1);p.hardWins=RunSave.range(in.readInt(),0,Integer.MAX_VALUE);p.nightmareWins=RunSave.range(in.readInt(),0,p.hardWins);
            int seen=RunSave.range(in.readUnsignedShort(),0,512);for(int i=0;i<seen;i++){long id=in.readLong();if(id==0||!p.seen.add(id))throw new IOException("Receipt");}
            int n=RunSave.range(in.readUnsignedByte(),0,48);for(int i=0;i<n;i++){
                long id=in.readLong();GameMode m=GameMode.values()[RunSave.range(in.readUnsignedByte(),0,GameMode.values().length-1)];
                Difficulty d=Difficulty.values()[RunSave.range(in.readUnsignedByte(),0,Difficulty.values().length-1)];
                Profile.PlayerClassLabel k=Profile.PlayerClassLabel.values()[RunSave.range(in.readUnsignedByte(),0,Profile.PlayerClassLabel.values().length-1)];
                long day=in.readLong();int rounds=RunSave.range(in.readInt(),1,Integer.MAX_VALUE-1),wins=RunSave.range(in.readInt(),0,rounds);long score=nonnegative(in.readLong());boolean won=in.readBoolean();
                if(id==0||day<0||day>3000000||m!=GameMode.DAILY&&day!=0||m.fixedDifficulty()&&m.difficulty(d)!=d)throw new IOException("Entry");
                p.entries.add(new Profile.Entry(id,m,d,k,day,rounds,wins,score,won));
            }
            if(in.available()!=0)throw new IOException("Trailing bytes");
            return p;
        }catch(IllegalArgumentException|IndexOutOfBoundsException e){throw new IOException("Invalid profile",e);}
    }
}
