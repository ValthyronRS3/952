package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Native5828's dose field through real full/sparse backpack and bank updates and actual burns. */
public final class Native950GatheringItemVariablesAcceptance {
 static int checks;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  check(Native950ItemVariables.of(new Item(42519,1,20)).length==0,"Cacheless publisher remains safe");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS Pitch can native item tooltip: "+checks+" checks; all1999 doses, exact full/sparse metadata, bank, burn, Empty, invalid state and save/relogin");System.exit(0);
 }
 static void run()throws Exception{
  Native950GatheringItemVariables.verify();
  for(int n=1;n<2000;n++)check(Arrays.equals(Native950ItemVariables.of(new Item(42519,1,n)),new int[]{0,n}),"Exact eleven-bit dose "+n);
  for(int n:new int[]{Integer.MIN_VALUE,-1,0,2000,2047,Integer.MAX_VALUE})check(Native950ItemVariables.of(new Item(42519,1,n)).length==0,"Invalid used dose not advertised "+n);
  for(int id:new int[]{42517,42520,995,42518})check(Native950ItemVariables.of(new Item(id,1,30)).length==0,"Unrelated/full/empty forms excluded "+id);
  check(Native950ItemVariables.of(new Item(42519,2,20)).length==0,"Stacked used can refused");
  Item bad=new Item(42519,1,20);bad.generateUUID();bad.getAttributes().put(Key.ITEM_DYE_DATA,"foreign");check(Native950ItemVariables.of(bad).length==0,"Unknown per-item state refused");
  Native950QuestTestFixture f=new Native950QuestTestFixture("pitch57",new WorldTile(3217,3258,0));
  try{
   f.level(Skills.FIREMAKING,99);Item first=new Item(42519,1,1999);first.generateUUID();Item second=new Item(42519,1,42);second.generateUUID();f.player.getInventory().items.set(0,first);f.player.getInventory().items.set(1,second);f.run(2);
   check(row(f,93,0)==1999&&row(f,93,1)==42,"Two separate cans publish independent exact doses");
   Native950Containers c=Native950Skilling.containers(f.player);Native950Containers.Snapshot snap=c.inventorySnapshot();first.setCharges(1998);check(snap.itemVariables()[0][1]==1999,"Captured inventory has immutable dose snapshot");
   f.frames.clear();f.player.getInventory().refresh(0);f.drain();check(sparse(f,93,0)==1998,"Sparse Inventory.refresh includes current dose field");
   f.frames.clear();check(c.deposit(0,42519,1).moved==1,"Used can deposits without losing state");invoke(f.input,"sendBank");invoke(f.input,"sendInventory");f.drain();Map<Integer,Integer> bank=rows(f,95);check(bank.size()==1&&bank.values().iterator().next()==1998,"Bank tooltip has saved used-can charges");int slot=bank.keySet().iterator().next();check(!rows(f,93).containsKey(0),"Empty carried slot clears old metadata");
   check(c.withdraw(slot,42519,1).moved==1,"Bank can withdraws");f.run(2);invoke(f.input,"sendInventory");f.drain();check(row(f,93,0)==1998&&row(f,93,1)==42,"Withdrawal retains distinct per-can state");
   f.input.walking();f.clearInventory();f.player.getInventory().items.set(0,new Item(42517));f.give(1511,2);f.run(2);WorldObject fire=new WorldObject(70755,10,0,3217,3259,0);com.rs.game.World.spawnObject(fire);
   try{f.frames.clear();check(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>=0,"Actual bonfire consumes first full can dose");f.run(1);invoke(f.input,"sendInventory");f.drain();check(row(f,93,0)==1999,"Full-to-used transition immediately publishes1999");
    f.player.getInventory().getItem(0).setCharges(1);f.run(1);f.frames.clear();check(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>=0,"Last charged bonfire succeeds");f.run(1);invoke(f.input,"sendInventory");f.drain();check(f.player.getInventory().getItem(0).getId()==42520&&!rows(f,93).containsKey(0),"Last dose creates empty form and clears old hover field");
   }finally{com.rs.game.World.removeObject(fire);}
   f.input.walking();f.clearInventory();f.player.getInventory().items.set(0,new Item(42519,1,37));f.run(2);f.itemOption(0,3);f.choose(2);check(f.player.getInventory().getItem(0).getCharges()==37,"Cancelled Empty retains dose");f.itemOption(0,3);f.choose(1);f.run(1);invoke(f.input,"sendInventory");f.drain();check(f.player.getInventory().getItem(0).getId()==42520&&!rows(f,93).containsKey(0),"Encrypted confirmed Empty clears dose field");
   f.player.getInventory().items.set(0,new Item(42519,1,431));f.player.getInventory().getItem(0).generateUUID();UUID uuid=Native950ItemState.capture(f.player.getInventory().getItem(0)).instanceId();f.run(2);f=f.relog("pitch57-load");invoke(f.input,"sendInventory");f.drain();check(row(f,93,0)==431&&uuid.equals(Native950ItemState.capture(f.player.getInventory().getItem(0)).instanceId()),"Real character relog rebuilds exact dose and UUID");
  }finally{f.close();}
 }
 static void invoke(Object o,String name)throws Exception{java.lang.reflect.Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(o);}
 static int row(Native950QuestTestFixture f,int container,int slot)throws Exception{Integer v=rows(f,container).get(slot);return v==null?-1:v;}
 static Map<Integer,Integer> rows(Native950QuestTestFixture f,int container)throws Exception{
  Native950QuestTestFixture.Frame selected=null;for(Native950QuestTestFixture.Frame p:f.frames)if(p.kind==ServerPacket.UPDATE_INV_FULL&&(((p.body[0]&255)<<8)|(p.body[1]&255))==container)selected=p;check(selected!=null,"Decoded full container "+container);
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(selected.body));in.readUnsignedShort();int flags=in.readUnsignedByte(),count=in.readUnsignedShort();Map<Integer,Integer> result=new HashMap<>();
  for(int s=0;s<count;s++){int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int n=(flags&2)==0?0:in.readUnsignedByte();for(int j=0;j<n;j++){int k=in.readUnsignedShort(),v=in.readInt();check(k==0&&id==42520&&amount==1,"Only valid Pitch dose variable in fixture packet");result.put(s,v);}}
  check(in.available()==0,"Exact full packet boundary");return result;
 }
 static int sparse(Native950QuestTestFixture f,int container,int target)throws Exception{
  Native950QuestTestFixture.Frame selected=null;for(Native950QuestTestFixture.Frame p:f.frames)if(p.kind==ServerPacket.UPDATE_INV_PARTIAL&&(((p.body[0]&255)<<8)|(p.body[1]&255))==container)selected=p;check(selected!=null,"Decoded sparse container packet");
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(selected.body));in.readUnsignedShort();int flags=in.readUnsignedByte();int result=-1;
  while(in.available()>0){int s=in.readUnsignedByte();if(s>=128)s=((s<<8)|in.readUnsignedByte())-32768;int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();int amount=0;if(id>0){amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();}int n=(flags&2)==0?0:in.readUnsignedByte();for(int j=0;j<n;j++){int k=in.readUnsignedShort(),v=in.readInt();if(s==target){check(k==0&&id==42520&&amount==1,"Sparse exact Pitch dose field");result=v;}}}
  return result;
 }
}
