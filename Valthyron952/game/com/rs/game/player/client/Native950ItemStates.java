package com.rs.game.player.client;
import com.rs.game.item.Item;
import java.io.*;
import java.util.*;

/** Sparse save section, cross-validated against the ordinary item arrays before a character is restored. */
public final class Native950ItemStates {
 public static final int INVENTORY=0,BANK=1,EQUIPMENT=2;
 public static final int MAX_ROWS=Native950Save.INVENTORY_SIZE+Native950Save.BANK_CAPACITY+Native950Save.EQUIPMENT_SIZE;
 // Version/count header, then container/slot/id/length and bounded state for every occupied slot.
 public static final int MAX_BYTES=3+MAX_ROWS*(9+Native950ItemState.MAX_BYTES);
 public static final Native950ItemStates EMPTY=new Native950ItemStates(Collections.emptyMap());
 private static final class Row {
  final int container,slot,id;final Native950ItemState state;
  Row(int container,int slot,int id,Native950ItemState state){
   int limit=capacity(container);
   if(slot<0||slot>=limit||id<0||id>Native950ItemCatalog.MAX_ITEM_ID||state==null||state.isEmpty())throw new IllegalArgumentException("Invalid item-state row");
   this.container=container;this.slot=slot;this.id=id;this.state=state;
  }
 }
 private final Map<Integer,Row> rows;
 private Native950ItemStates(Map<Integer,Row> rows){if(rows.size()>MAX_ROWS)throw new IllegalArgumentException("Too many item states");this.rows=Collections.unmodifiableMap(new TreeMap<>(rows));}
 public static Native950ItemStates capture(Item[] inventory,Item[] bank,Item[] equipment){
  Map<Integer,Row> rows=new TreeMap<>();Item[][] containers={inventory,bank,equipment};
  for(int c=0;c<containers.length;c++)for(int slot=0;slot<containers[c].length;slot++){
   Item item=containers[c][slot];if(item==null)continue;Native950ItemState state=Native950ItemState.capture(item);
   if(!state.isEmpty())rows.put(c*1000+slot,new Row(c,slot,item.getId(),state));
  }
  return new Native950ItemStates(rows);
 }
 public Native950ItemState at(int container,int slot){Row row=rows.get(container*1000+slot);return row==null?Native950ItemState.EMPTY:row.state;}
 public void validate(int[][] ids,int[][] amounts){
  Set<UUID> instances=new HashSet<>();
  for(Row row:rows.values()){
   if(row.slot>=ids[row.container].length||ids[row.container][row.slot]!=row.id||amounts[row.container][row.slot]!=1||!instances.add(row.state.instanceId()))
    throw new IllegalArgumentException("Item-state identity/slot mismatch");
  }
 }
 public byte[] encode(){
  try{
   ByteArrayOutputStream buffer=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(buffer);out.writeByte(1);out.writeShort(rows.size());
   for(Row row:rows.values()){byte[] bytes=row.state.encode();out.writeByte(row.container);out.writeShort(row.slot);out.writeInt(row.id);out.writeShort(bytes.length);out.write(bytes);}
   out.close();byte[] encoded=buffer.toByteArray();if(encoded.length>MAX_BYTES)throw new IllegalArgumentException("Item state section too large");return encoded;
  }catch(IOException impossible){throw new AssertionError(impossible);}
 }
 public static Native950ItemStates decode(DataInputStream in)throws IOException{
  if(in.readUnsignedByte()!=1)throw new IOException("Unknown item-state section");
  int count=in.readUnsignedShort();if(count>MAX_ROWS)throw new IOException("Too many item states");
  Map<Integer,Row> rows=new TreeMap<>();
  for(int i=0;i<count;i++){
   int c=in.readUnsignedByte(),slot=in.readUnsignedShort(),id=in.readInt(),length=in.readUnsignedShort();
   if(length<1||length>Native950ItemState.MAX_BYTES||length>in.available())throw new IOException("Invalid item-state payload length");
   byte[] bytes=new byte[length];in.readFully(bytes);Row row=new Row(c,slot,id,Native950ItemState.decode(bytes));
   if(rows.put(c*1000+slot,row)!=null)throw new IOException("Duplicate item-state slot");
  }
  if(in.available()!=0)throw new IOException("Trailing item-state data");return new Native950ItemStates(rows);
 }
 public boolean containerEquals(Native950ItemStates other,int container){
  for(int slot=0;slot<capacity(container);slot++)if(!at(container,slot).equals(other.at(container,slot)))return false;return true;
 }
 private static int capacity(int container){return container==INVENTORY?Native950Save.INVENTORY_SIZE:container==BANK?Native950Save.BANK_CAPACITY:container==EQUIPMENT?Native950Save.EQUIPMENT_SIZE:0;}
 @Override public boolean equals(Object value){return value instanceof Native950ItemStates&&Arrays.equals(encode(),((Native950ItemStates)value).encode());}
 @Override public int hashCode(){return Arrays.hashCode(encode());}
}
