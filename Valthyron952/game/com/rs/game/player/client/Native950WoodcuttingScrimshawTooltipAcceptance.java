package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.io.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Native5828/4705 timer projection, with exact captured active-instance ownership. */
public final class Native950WoodcuttingScrimshawTooltipAcceptance {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static Item worn(Native950QuestTestFixture f){return f.player.getEquipment().getItem(17);}
 static void toggle(Native950QuestTestFixture f){f.button(1462,31,2,17,worn(f).getId());f.drain();}
 static void invoke(Object o,String name)throws Exception{java.lang.reflect.Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(o);}
 static void equipmentBinding(Native950QuestTestFixture f)throws Exception{java.lang.reflect.Field content=Native950Interactions.class.getDeclaredField("content");content.setAccessible(true);java.lang.reflect.Field equip=Native950Content.class.getDeclaredField("equipment");equip.setAccessible(true);equip.set(content.get(f.input),new Native950Content.EquipmentUi(1462,31,94,Collections.emptyList()));}
 static int vars(Player p,Item i){int[] v=Native950ItemVariables.of(p,i);return v.length==2?v[1]:-1;}
 static int timer(Native950QuestTestFixture f){f.drain();return f.varps.getOrDefault(3433,0)&0x3fffffff;}
 static int varFrames(Native950QuestTestFixture f){int n=0;for(Native950QuestTestFixture.Frame x:f.frames)if((x.kind==ServerPacket.VARP_LARGE||x.kind==ServerPacket.VARP_SMALL))n++;return n;}
 static int row(Native950QuestTestFixture f,int container,int slot)throws Exception{
  Native950QuestTestFixture.Frame selected=null;for(Native950QuestTestFixture.Frame x:f.frames)if(x.kind==ServerPacket.UPDATE_INV_FULL&&(((x.body[0]&255)<<8)|(x.body[1]&255))==container)selected=x;check(selected!=null,"Full native container "+container);
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(selected.body));in.readUnsignedShort();int flags=in.readUnsignedByte(),count=in.readUnsignedShort(),v=-1;
  for(int s=0;s<count;s++){int id=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int n=(flags&2)==0?0:in.readUnsignedByte();for(int j=0;j<n;j++){int key=in.readUnsignedShort(),value=in.readInt();if(s==slot){check(key==0&&amount==1,"One captured native duration parent");v=value;}}}
  check(in.available()==0,"Exact native container boundary");return v;
 }
 public static void main(String[]args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");check(Native950ItemVariables.of(new Item(26290,1,99)).length==0,"Cacheless duration field remains safe");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS tree-shaking native hover: "+checks+" checks; exact time/active bits, immutable snapshots, native equipment/backpack/bank, live varbit, combine/divide and relog");System.exit(0);
 }
 static void run()throws Exception{
  Native950GatheringItemVariables.verify();for(int tier=0;tier<2;tier++)for(int n:new int[]{1,99,100,5999,6000,18000,23999,24000,36017,144000}){Item i=Native950WoodcuttingScrimshaw.item(tier,n);check(vars(null,i)==n*2,"Exact saved duration "+tier+":"+n);check((vars(null,i)&1)==0,"Detached preview never claims activation");}
  for(int id:new int[]{26289,26290,33894,26291}){for(int n:new int[]{-1,144001,Integer.MAX_VALUE})check(vars(null,new Item(id,1,n))==-1,"Invalid duration refused");check(vars(null,new Item(id,2,100))==-1,"Stacked scrimshaw refused");}check(vars(null,new Item(26290))==-1&&vars(null,new Item(26291))==-1,"Uninitialized worn state not invented");
  Native950QuestTestFixture f=new Native950QuestTestFixture("treehover58",new WorldTile(3217,3258,0));try{
   equipmentBinding(f);f.level(Skills.WOODCUTTING,99);f.give(26289,1);f.run(2);check(row(f,93,0)==36000,"Fresh normal gives exact three-hour native duration");f.itemOption(0,2);f.run(1);check(worn(f)!=null&&vars(f.player,worn(f))==36000,"Native Wear retains inactive timer");
   Native950ArchaeologyUi.varp(f.player,3433,0xc0000000);toggle(f);int n=Native950WoodcuttingScrimshaw.left(worn(f));check(vars(f.player,worn(f))==(n<<1|1),"Actual worn Activate exposes correct active bit");check(timer(f)==n&&((f.varps.get(3433)>>>30)&3)==3,"Live17234 preserves sibling bits");
   Native950Containers c=Native950Skilling.containers(f.player);Native950Containers.Snapshot captured=c.equipmentSnapshot();int packed=captured.itemVariables()[17][1];f.run(3);check(timer(f)==n-3,"Three real ticks update live timer exactly");invoke(f.input,"sendEquipment");f.drain();check(row(f,94,17)==((n-3)<<1|1),"Full worn packet carries exact current timer/active field");check(captured.itemVariables()[17][1]==packed&&captured.detachedCopy().itemVariables()[17][1]==packed,"Original/copy snapshot cannot borrow later tick or flag");
   int left=Native950WoodcuttingScrimshaw.left(worn(f));Native950Containers.Snapshot active=c.equipmentSnapshot();toggle(f);Native950Containers.Snapshot inactive=c.equipmentSnapshot();check(!active.same(inactive)&&active.sameState(inactive,17),"Deactivation alone changes display snapshot, not item custody");check((inactive.itemVariables()[17][1]&1)==0&&timer(f)==0,"Inactive metadata and own live timer clear");f.run(3);check(Native950WoodcuttingScrimshaw.left(worn(f))==left,"Inactive time does not drain");f.frames.clear();Native950WoodcuttingScrimshaw.tick(f.player);Native950WoodcuttingScrimshaw.tick(f.player);f.drain();check(varFrames(f)==0,"Stable inactive helper emits no varp spam");
   toggle(f);Item exact=worn(f);Item equal=Native950ItemState.copy(exact);check((vars(f.player,equal)&1)==0,"Equivalent detached copy cannot steal active identity");f.player.getEquipment().getItems().set(17,equal);f.run(1);check((vars(f.player,equal)&1)==0&&timer(f)==0,"Replacement retires prior active timer without consuming replacement");
   f.button(1462,31,1,17,equal.getId());f.run(1);int inventorySlot=f.slot(equal.getId());check(inventorySlot>=0&&row(f,93,inventorySlot)==left*2,"Native Remove advertises paused item in backpack");check(c.deposit(inventorySlot,equal.getId(),1).moved==1,"Paused scrimshaw deposits");invoke(f.input,"sendBank");f.drain();check(row(f,95,0)==left*2,"Bank row advertises paused duration");check(c.withdraw(0,equal.getId(),1).moved==1,"Paused scrimshaw withdraws");
   f.clearInventory();f.player.getInventory().items.set(0,Native950WoodcuttingScrimshaw.item(0,36017));f.run(2);f.itemOption(0,7);f.run(1);check(f.amount(26289)==2&&f.amount(26290)==1,"Encrypted Divide retains two full durations and odd remainder");invoke(f.input,"sendInventory");f.drain();check(row(f,93,f.slot(26290))==34,"Divide remainder advertises seventeen ticks");
   f.clearInventory();f.player.getInventory().items.set(0,Native950WoodcuttingScrimshaw.item(1,144000));f.run(2);f.itemOption(0,2);f.run(1);toggle(f);f.run(2);n=Native950WoodcuttingScrimshaw.left(worn(f));UUID id=Native950ItemState.capture(worn(f)).instanceId();f=f.relog("treeh58load");equipmentBinding(f);invoke(f.input,"sendEquipment");f.drain();check(row(f,94,17)==n*2&&id.equals(Native950ItemState.capture(worn(f)).instanceId()),"Real relog retains duration and UUID but never old activation");f.run(2);check(Native950WoodcuttingScrimshaw.left(worn(f))==n,"No offline or unactivated drain");toggle(f);worn(f).setCharges(1);f.run(1);invoke(f.input,"sendEquipment");f.drain();check(worn(f)==null&&row(f,94,17)==-1&&timer(f)==0,"Last active tick clears item metadata and own live timer");
   try(Native950QuestTestFixture other=new Native950QuestTestFixture("treeh58other",new WorldTile(3218,3258,0),2)){other.player.getEquipment().getItems().set(17,Native950WoodcuttingScrimshaw.item(0,123));check((vars(other.player,other.player.getEquipment().getItem(17))>>1)==123&&timer(other)==0,"Second viewer has independent paused duration");}
   f.player.getEquipment().getItems().set(17,Native950WoodcuttingScrimshaw.item(0,77));toggle(f);check(timer(f)==77,"Final death fixture active timer");f.player.reset(true);Native950WoodcuttingScrimshaw.publish(f.player);check(timer(f)==0&&(vars(f.player,worn(f))&1)==0,"Death clears active publication while retaining saved duration");
  }finally{f.close();}
 }
}
