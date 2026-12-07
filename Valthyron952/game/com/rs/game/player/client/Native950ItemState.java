package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Immutable, bounded per-instance state. No Java serialization, shared maps or unknown attributes. */
public final class Native950ItemState {
    public static final int MAX_BYTES=192;
    public static final Native950ItemState EMPTY=new Native950ItemState(new byte[0]);
    private final byte[] bytes;
    private Native950ItemState(byte[] bytes){this.bytes=bytes.clone();}
    public boolean isEmpty(){return bytes.length==0;}
    public byte[] encode(){return bytes.clone();}
    public static Native950ItemState decode(byte[] bytes){
        if(bytes==null||bytes.length>MAX_BYTES)throw invalid();
        if(bytes.length==0)return EMPTY;
        Native950ItemState state=new Native950ItemState(bytes);
        state.materialize(0,1); // Exact shape/ranges/trailing bytes are checked before accepting.
        return state;
    }
    public static Native950ItemState capture(Item item){
        if(item==null)return EMPTY;
        int charges=item.getCharges();
        Map<Key,Object> attributes=item.getAttributes();
        if(charges==0&&attributes==null)return EMPTY;
        if(item.getAmount()!=1||charges<0||attributes==null)throw invalid();
        for(Key key:attributes.keySet())if(key!=Key.ITEM_UUID&&key!=Key.ITEM_INVENTION_DATA&&key!=Key.ITEM_CHARGES_DATA&&key!=Key.ITEM_QUIVER_DATA&&key!=Key.ITEM_RUNE_POUCH_DATA)throw invalid();
        Object key=attributes.get(Key.ITEM_UUID),invention=attributes.get(Key.ITEM_INVENTION_DATA),degradation=attributes.get(Key.ITEM_CHARGES_DATA),quiver=attributes.get(Key.ITEM_QUIVER_DATA),pouch=attributes.get(Key.ITEM_RUNE_POUCH_DATA);
        if(!(key instanceof UUID)||(invention!=null&&!(invention instanceof InventionData))||(degradation!=null&&!(degradation instanceof ChargesData)))throw invalid();
        if(quiver!=null&&(!(quiver instanceof Native950PernixQuiver.Data)||!Native950PernixQuiver.used(item.getId())))throw invalid();
        if(pouch!=null&&(!(pouch instanceof Native950RunePouches.Data)||!Native950RunePouches.acceptsData(item.getId(),(Native950RunePouches.Data)pouch)||charges!=0||invention!=null||degradation!=null||quiver!=null))throw invalid();
        if(charges==0&&invention==null&&degradation==null&&quiver==null&&pouch==null)return EMPTY;
        try {
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(buffer);
            boolean typed=invention!=null&&typedGizmos((InventionData)invention);
            out.writeByte(pouch!=null?4:typed?3:quiver==null?1:2);UUID uuid=(UUID)key;out.writeLong(uuid.getMostSignificantBits());out.writeLong(uuid.getLeastSignificantBits());
            out.writeInt(charges);out.writeByte((invention==null?0:1)|(degradation==null?0:2)|(quiver==null?0:4)|(pouch==null?0:8));
            if(invention!=null)writeInvention(out,(InventionData)invention,typed);
            if(degradation!=null){
                ChargesData d=(ChargesData)degradation;
                validId(d.getOrignalId());validId(d.getWornId());if(d.getBrokenId()!=-1)validId(d.getBrokenId());
                if(d.getMaxCharges()<1||d.getChargesLeft()<0||d.getChargesLeft()>d.getMaxCharges())throw invalid();
                out.writeInt(d.getOrignalId());out.writeInt(d.getWornId());out.writeInt(d.getBrokenId());out.writeInt(d.getMaxCharges());out.writeInt(d.getChargesLeft());
            }
            if(quiver!=null)((Native950PernixQuiver.Data)quiver).write(out);
            if(pouch!=null)((Native950RunePouches.Data)pouch).write(out);
            out.close();return decode(buffer.toByteArray());
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    private static boolean typedGizmos(InventionData data){
        if(data.getGizmos()==null)throw invalid();
        for(Gizmo g:data.getGizmos())if(g!=null&&g.getNativeGizmoKind()!=0)return true;
        return false;
    }
    private static void writeInvention(DataOutputStream out,InventionData data,boolean typed)throws IOException {
        validId(data.getOriginalItemId());double xp=data.getXp();
        if(!Double.isFinite(xp)||xp<0||xp>InventionData.MAXIMUM_XP)throw invalid();
        Gizmo[] gizmos=data.getGizmos();if(gizmos==null||gizmos.length!=2)throw invalid();
        out.writeInt(data.getOriginalItemId());out.writeDouble(xp);
        for(Gizmo gizmo:gizmos){
            out.writeBoolean(gizmo!=null);if(gizmo==null)continue;
            if(gizmo.getNativeGizmoKind()<0||gizmo.getNativeGizmoKind()>3)throw invalid();
            if(typed)out.writeByte(gizmo.getNativeGizmoKind());
            Perk[] perks=gizmo.getPerks();int[][] materials=gizmo.getMaterialsUsed();
            if(perks==null||perks.length!=2||materials==null||materials.length>9)throw invalid();
            for(Perk perk:perks){
                out.writeBoolean(perk!=null);if(perk==null)continue;
                if(perk.getId()<0||perk.getId()>65534||perk.getRank()<1||perk.getRank()>255)throw invalid();
                out.writeShort(perk.getId());out.writeByte(perk.getRank());out.writeBoolean(perk.hasIncreasedChance());
            }
            out.writeByte(materials.length);
            for(int[] row:materials){
                if(row==null||row.length!=2||!validMaterial(row[0],row[1]))throw invalid();
                out.writeShort(row[0]<0?65535:row[0]);out.writeShort(row[1]<0?65535:row[1]);
            }
        }
    }
    private static InventionData readInvention(DataInputStream in,boolean typed)throws IOException {
        int original=in.readInt();validId(original);double xp=in.readDouble();
        if(!Double.isFinite(xp)||xp<0||xp>InventionData.MAXIMUM_XP)throw invalid();
        InventionData data=new InventionData(xp);data.setOriginalItemId(original);Gizmo[] gizmos=new Gizmo[2];
        for(int slot=0;slot<2;slot++){
            if(!readBoolean(in))continue;
            int kind=typed?in.readUnsignedByte():0;if(kind>3)throw invalid();
            Perk[] perks=new Perk[2];
            for(int i=0;i<2;i++){
                if(!readBoolean(in))continue;
                int id=in.readUnsignedShort(),rank=in.readUnsignedByte();boolean increased=readBoolean(in);
                if(id==65535||rank==0)throw invalid();
                perks[i]=new Perk(id,rank);perks[i].setIncreasedChance(increased);
            }
            int count=in.readUnsignedByte();if(count>9)throw invalid();int[][] materials=new int[count][2];
            for(int i=0;i<count;i++){
                int id=in.readUnsignedShort(),amount=in.readUnsignedShort();if(id==65535)id=-1;if(amount==65535)amount=-1;
                if(!validMaterial(id,amount))throw invalid();materials[i]=new int[]{id,amount};
            }
            // The legacy Gizmo constructor canonicalises a leading empty perk slot. Reject a noncanonical payload.
            if(perks[0]==null&&perks[1]!=null)throw invalid();
            gizmos[slot]=new Gizmo(perks,materials);
            gizmos[slot].setNativeGizmoKind(kind);
        }
        data.setGizmos(gizmos);return data;
    }
    private static boolean validMaterial(int id,int amount){return id==-1&&amount==-1||id>=0&&id<=65534&&amount>=1&&amount<=255;}
    private static void validId(int id){if(id<0||id>Native950ItemCatalog.MAX_ITEM_ID)throw invalid();}
    private static boolean readBoolean(DataInputStream in)throws IOException {int value=in.readUnsignedByte();if(value>1)throw invalid();return value==1;}
    public UUID instanceId(){
        if(isEmpty())return null;
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));in.readUnsignedByte();return new UUID(in.readLong(),in.readLong());}
        catch(IOException impossible){throw new AssertionError(impossible);}
    }
    /** Each result owns fresh Invention/Gizmo/Perk/material objects and a fresh attribute map. */
    public Item materialize(int id,int amount){
        if(isEmpty())return new Item(id,amount);
        if(amount!=1)throw invalid();
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
            int version=in.readUnsignedByte();if(version!=1&&version!=2&&version!=3&&version!=4)throw invalid();
            UUID uuid=new UUID(in.readLong(),in.readLong());int charges=in.readInt(),flags=in.readUnsignedByte();
            if(charges<0||flags>(version==4?8:version==1?3:7)||(charges==0&&flags==0)||(version==2&&(flags&4)==0)||(version==3&&(flags&1)==0)||(version==4&&(flags!=8||charges!=0)))throw invalid();
            ConcurrentHashMap<Key,Object> attributes=new ConcurrentHashMap<>();attributes.put(Key.ITEM_UUID,uuid);
            if((flags&1)!=0){InventionData data=readInvention(in,version==3);if(version==3&&!typedGizmos(data))throw invalid();attributes.put(Key.ITEM_INVENTION_DATA,data);}
            if((flags&2)!=0){
                int original=in.readInt(),worn=in.readInt(),broken=in.readInt(),maximum=in.readInt(),left=in.readInt();
                validId(original);validId(worn);if(broken!=-1)validId(broken);
                if(maximum<1||left<0||left>maximum)throw invalid();
                attributes.put(Key.ITEM_CHARGES_DATA,new ChargesData(original,worn,broken,maximum,left));
            }
            if((flags&4)!=0){if(id!=0&&!Native950PernixQuiver.used(id))throw invalid();attributes.put(Key.ITEM_QUIVER_DATA,Native950PernixQuiver.Data.read(in));}
            if((flags&8)!=0){Native950RunePouches.Data data=Native950RunePouches.Data.read(in);if(id!=0&&!Native950RunePouches.acceptsData(id,data))throw invalid();attributes.put(Key.ITEM_RUNE_POUCH_DATA,data);}
            if(in.available()!=0)throw invalid();
            return new Item(id,1,false,charges).setAttributes(attributes);
        }catch(IOException invalid){throw new IllegalArgumentException("Truncated native item state",invalid);}
    }
    public static boolean supported(Item item){
        if(item==null)return false;
        try{capture(item);return true;}catch(IllegalArgumentException|ClassCastException invalid){return false;}
    }
    public static Item copy(Item item){return item==null?null:capture(item).materialize(item.getId(),item.getAmount());}
    public static boolean same(Item a,Item b){
        return a==null?b==null:b!=null&&a.getId()==b.getId()&&a.getAmount()==b.getAmount()&&capture(a).equals(capture(b));
    }
    @Override public boolean equals(Object value){return value instanceof Native950ItemState&&Arrays.equals(bytes,((Native950ItemState)value).bytes);}
    @Override public int hashCode(){return Arrays.hashCode(bytes);}
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Unsupported native item state");}
}
