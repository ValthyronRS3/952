package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.*;

/** Revision-950 index 57. Conditions are data, never permission to award their inputs. */
public final class Native950AchievementDefinitions {
    enum Kind { SKILL, VARP, VARBIT, VARP_BITS, VARBIT_BITS, QUEST, ACHIEVEMENT }
    static final class Condition {
        final Kind kind;
        final int group, target, shift, width;
        final int[] ids;
        final String text;
        Condition(Kind kind,int group,int target,int[] ids,String text,int shift,int width) {
            this.kind=kind;this.group=group;this.target=target;this.ids=ids;this.text=text;
            this.shift=shift;this.width=width;
        }
    }
    public static final class Definition {
        public final int id;
        public String name="", description="", reward="";
        public int category=-1, subcategory=-1, icon=-1, points, hidden;
        public boolean removed;
        int[] requiredCounts={}, completedCounts={};
        int requiredGroups=-1, completedGroups=-1;
        final List<Condition> requirements=new ArrayList<>(), completion=new ArrayList<>();
        Definition(int id){this.id=id;}
        public boolean visible(){return !removed&&!name.isEmpty()&&category>=0;}
    }
    private static Object store;
    private static Map<Integer,Definition> definitions=Collections.emptyMap();
    private Native950AchievementDefinitions(){}
    public static synchronized Map<Integer,Definition> all(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Achievements require the paired 950 cache");
        if(store==Cache.STORE)return definitions;
        Index index=Cache.STORE.getIndexes()[57];Map<Integer,Definition> next=new TreeMap<>();
        for(int archive:index.getTable().getValidArchiveIds())
            for(int file:index.getTable().getArchives()[archive].getValidFileIds()){
                int id=(archive<<7)|file;
                next.put(id,decode(id,index.getFile(archive,file)));
            }
        definitions=Collections.unmodifiableMap(next);store=Cache.STORE;return definitions;
    }
    public static Definition get(int id){return all().get(id);}
    static Definition decode(int id,byte[] bytes){
        Reader r=new Reader(bytes);Definition d=new Definition(id);
        try {
            for(int op;(op=r.u8())!=0;){
                switch(op){
                    case 1:d.name=r.string();break;
                    case 2:for(int n=r.u8();n>0;n--){int variant=r.u8();String text=r.string();if(variant==0)d.description=text;}break;
                    case 3:d.category=r.u16();break;
                    case 4:d.icon=r.bigSmart();break;
                    case 5:d.points=r.u8();break;
                    case 6:case 26:r.u16();break;
                    case 7:d.reward=r.string();break;
                    case 16:d.subcategory=r.u16();break;
                    case 17:d.removed=true;break;
                    case 18:d.hidden=r.u8();break;
                    case 19:case 27:break;
                    case 28:d.requiredCounts=r.counts(false);break;
                    case 29:d.requiredGroups=r.u8();break;
                    case 30:d.completedCounts=r.counts(true);break;
                    case 31:d.completedGroups=r.u8();break;
                    case 32:r.u24();break;
                    case 37:case 38:r.u8();break;
                    case 8:case 12:case 9:case 10:case 13:case 14:case 33:case 35:{
                        boolean skill=op==8||op==12, bit=op==33||op==35;
                        List<Condition> conditions=op==8||op==9||op==33?d.requirements:d.completion;
                        for(int n=r.smart();n>0;n--){
                            int group=r.u8(),target=skill?r.u8():r.bigSmart();String text=r.string();
                            int[] ids=new int[r.smart()];for(int i=0;i<ids.length;i++)ids[i]=bit?r.u24():r.u16();
                            conditions.add(new Condition(skill?Kind.SKILL:bit?Kind.VARBIT:Kind.VARP,group,target,ids,text,0,0));
                        }break;
                    }
                    case 11:case 15:case 20:case 21:{
                        List<Condition> conditions=op==11||op==20?d.requirements:d.completion;
                        for(int n=r.smart();n>0;n--){int packed=r.u24();conditions.add(new Condition(
                                op==11||op==15?Kind.ACHIEVEMENT:Kind.QUEST,packed>>>16,1,new int[]{packed&65535},"",0,0));}
                        break;
                    }
                    case 23:case 25:case 34:case 36:{
                        List<Condition> conditions=op==25||op==34?d.requirements:d.completion;
                        for(int n=r.smart();n>0;n--){
                            int group=r.u8(),variable=op>=34?r.u24():r.u16(),width=r.u8();String text=r.string();int shift=r.u8();
                            if(width<1||width>32||shift>31||width+shift>32)throw new IllegalArgumentException("Invalid checklist bit");
                            conditions.add(new Condition(op>=34?Kind.VARBIT_BITS:Kind.VARP_BITS,group,1,new int[]{variable},text,shift,width));
                        }break;
                    }
                    default:throw new IllegalArgumentException("Unknown opcode "+op);
                }
            }
            if(r.b.hasRemaining())throw new IllegalArgumentException("Trailing bytes");
            return d;
        }catch(RuntimeException malformed){throw new IllegalArgumentException("Invalid achievement "+id+" at byte "+r.b.position(),malformed);}
    }
    private static final class Reader {
        final ByteBuffer b;
        Reader(byte[] bytes){b=ByteBuffer.wrap(bytes);}
        int u8(){return b.get()&255;}
        int u16(){return b.getShort()&65535;}
        int u24(){return u8()<<16|u16();}
        int smart(){return (b.get(b.position())&128)!=0?u16()-32768:u8();}
        int bigSmart(){return (b.get(b.position())&128)!=0?b.getInt()&0x7fffffff:u16();}
        int[] counts(boolean smart){int[] values=new int[u8()];for(int i=0;i<values.length;i++)values[i]=smart?smart():u8();return values;}
        String string(){if(u8()!=0)throw new IllegalArgumentException("Invalid string prefix");int start=b.position();while(u8()!=0){}return new String(b.array(),start,b.position()-start-1,Charset.forName("windows-1252"));}
    }
}
