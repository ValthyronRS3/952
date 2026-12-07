package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;
import java.util.Map;
import java.util.TreeMap;

/** Bounded module state in the existing atomic character feature envelope (tag 40). */
final class Native950BossState {
    static final int TAG=40,VERSION=1,FIELD_BOUND=Native950BossModuleTable.FIELD_BOUND,SLOTS=16;
    private Native950BossState() { }
    static final class Prepared {
        final Native950FeatureState base,next; final String key; final int slot; final byte[] value;
        Prepared(Native950FeatureState base,Native950FeatureState next,String key,int slot,byte[] value){this.base=base;this.next=next;this.key=key;this.slot=slot;this.value=value;}
    }
    static byte[] get(Player p,String key,int slot) {
        int id=id(key,slot);
        if(p==null || id<0)return null;
        byte[] raw=Native950FeatureState.stored(p).get(TAG);
        if(raw==null || raw.length==0 || (raw[0]&255)!=VERSION)return null;
        try {byte[] row=decode(raw).get((id<<4)|slot);return row==null?null:row.clone();}
        catch(IOException invalid){return null;}
    }
    static Prepared prepare(Player p,String key,int slot,byte[] value) {
        int id=id(key,slot);
        if(p==null || id<0)throw new IllegalArgumentException("A saved boss module and player are required");
        byte[] copy=value==null||value.length==0?null:value.clone();
        Native950FeatureState base=Native950FeatureState.stored(p);
        return new Prepared(base,apply(base,key,slot,copy),key,slot,copy);
    }
    static boolean commit(Player p,Prepared value) {
        if(p==null||value==null)return false;
        try {Native950FeatureState current=Native950FeatureState.stored(p);(current==value.base?value.next:apply(current,value.key,value.slot,value.value)).commit(p);return true;}
        catch(IllegalArgumentException full){return false;}
    }
    static boolean set(Player p,String key,int slot,byte[] value) {
        try{return commit(p,prepare(p,key,slot,value));}
        catch(IllegalArgumentException invalid){if(p!=null)p.sendMessage("Your boss progress could not be saved: "+invalid.getMessage());return false;}
    }
    static Native950FeatureState apply(Native950FeatureState state,String key,int slot,byte[] value) {
        int id=id(key,slot);
        if(id<0)throw new IllegalArgumentException("Unknown or test boss module");
        byte[] raw=state.get(TAG);
        TreeMap<Integer,byte[]> rows;
        try{rows=raw==null?new TreeMap<Integer,byte[]>():decode(raw);}
        catch(IOException invalid){throw new IllegalArgumentException("Boss progress is preserved from an unreadable version",invalid);}
        if(value==null)rows.remove((id<<4)|slot);else rows.put((id<<4)|slot,value.clone());
        int used=0;
        for(Map.Entry<Integer,byte[]> row:rows.entrySet())if((row.getKey()>>>4)==id)used+=row.getValue().length;
        if(used>Native950BossRegistry.budget(key))throw new IllegalArgumentException("Boss module storage limit exceeded");
        byte[] encoded=rows.isEmpty()?null:encode(rows);
        if(encoded!=null&&encoded.length>FIELD_BOUND)throw new IllegalArgumentException("Boss progress storage is full");
        return state.with(TAG,encoded);
    }
    private static int id(String key,int slot) {
        if(slot<0||slot>=SLOTS)throw new IllegalArgumentException("Boss state slot must be 0..15");
        int id=Native950BossRegistry.moduleId(key);
        return id<1||id==Native950BossModuleTable.TEST_MODULE_ID?-1:id;
    }
    static int getInt(Player p,String key,int slot,int index) {
        if(index<0||index>=FIELD_BOUND/4)throw new IllegalArgumentException("Invalid boss state integer index");
        byte[] data=get(p,key,slot);int offset=index*4;
        return data==null||offset+4>data.length?0:((data[offset]&255)<<24)|((data[offset+1]&255)<<16)|((data[offset+2]&255)<<8)|(data[offset+3]&255);
    }
    static boolean setInt(Player p,String key,int slot,int index,int value) {
        if(index<0||index>=FIELD_BOUND/4)throw new IllegalArgumentException("Invalid boss state integer index");
        byte[] prior=get(p,key,slot);int offset=index*4;
        byte[] data=new byte[Math.max(offset+4,prior==null?0:prior.length)];
        if(prior!=null)System.arraycopy(prior,0,data,0,prior.length);
        data[offset]=(byte)(value>>>24);data[offset+1]=(byte)(value>>>16);data[offset+2]=(byte)(value>>>8);data[offset+3]=(byte)value;
        return set(p,key,slot,data);
    }
    static boolean validSaved(byte[] raw) {
        if(raw!=null&&raw.length>0&&(raw[0]&255)!=VERSION)return raw.length<=FIELD_BOUND;
        try{decode(raw);return true;}catch(IOException bad){return false;}
    }
    private static TreeMap<Integer,byte[]> decode(byte[] raw) throws IOException {
        if(raw==null||raw.length>FIELD_BOUND)throw new IOException("Invalid boss state length");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
        if(in.readUnsignedByte()!=VERSION)throw new IOException("Unknown boss state version");
        int count=in.readUnsignedShort(),previous=-1;
        if(count>Native950BossModuleTable.ROWS.length*SLOTS)throw new IOException("Too many boss state rows");
        TreeMap<Integer,byte[]> rows=new TreeMap<Integer,byte[]>();
        for(int i=0;i<count;i++){
            int module=in.readUnsignedShort(),slot=in.readUnsignedByte(),length=in.readUnsignedShort(),key=(module<<4)|slot;
            if(module==0||module==65535||slot>=SLOTS||key<=previous||length<1||length>FIELD_BOUND||length>in.available())throw new IOException("Invalid boss state row");
            byte[] value=new byte[length];in.readFully(value);rows.put(key,value);previous=key;
        }
        if(in.available()!=0)throw new IOException("Trailing boss state bytes");
        return rows;
    }
    private static byte[] encode(Map<Integer,byte[]> rows) {
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(VERSION);out.writeShort(rows.size());
            for(Map.Entry<Integer,byte[]> row:rows.entrySet()){out.writeShort(row.getKey()>>>4);out.writeByte(row.getKey()&15);out.writeShort(row.getValue().length);out.write(row.getValue());}return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
}