package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual ISAAC object/button/count inputs, independent885 decoding and callback ownership regressions. */
public final class Native950MaterialTransferAcceptance {
 static int checks,inputs;
 static void require(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950MaterialTransfer.verify();
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);System.out.println("PASS native material transfer660: "+checks+" checks; "+inputs+" encrypted inputs; "+f.output.size()+" independently framed outputs; all45 materials and quantities1/5/10/All/X; temporary durable save");}return null;}).get(180,TimeUnit.SECONDS);
  require(com.rs.cores.CoresManager.getNative950Scheduler().failed()==0,"Native scheduler remains healthy");
 }
 static void send(Native950ProductionThirdPassAcceptance.Fixture f,ByteBuf bytes){f.send(bytes);inputs++;f.run(1);}
 static void click(Native950ProductionThirdPassAcceptance.Fixture f,int component,int slot,int id,int option){
  int[] opcodes={18,122,89,100,81,126,49,66,31,59};int hash=660<<16|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(f,b);
 }
 static void count(Native950ProductionThirdPassAcceptance.Fixture f,long n){send(f,Unpooled.buffer(9).writeByte((120+f.clientCipher.getAsInt())&255).writeLong(n));}
 static void signal(Native950ProductionThirdPassAcceptance.Fixture f,int opcode){send(f,Unpooled.buffer(1).writeByte((opcode+f.clientCipher.getAsInt())&255));}
 static void open(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject station){f.object(station,1);inputs++;f.run(4);require(Native950MaterialTransfer.isOpen(f.player),"Actual Store object option opens660");}
 static void reset(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception {policy(f.player,null);f.clear();Native950Archaeology.restoreMaterials(f.player,new int[64]);}
 static int stock(Player p,int id){return Native950Archaeology.materials(p)[Native950Archaeology.materialSlot(id)];}
 static void stock(Player p,int id,int n){int[] values=Native950Archaeology.materials(p);values[Native950Archaeology.materialSlot(id)]=n;Native950Archaeology.restoreMaterials(p,values);}
 static int client(int slot){return RS3ClientScriptMap.getMap(14058).getIntValue(slot+2);}
 static void wire(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception {
  byte[] last=null;for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured)if(p.kind==ServerPacket.UPDATE_INV_FULL&&p.body.length>=5&&((p.body[0]&255)<<8|(p.body[1]&255))==885)last=p.body;
  require(last!=null,"Storage885 published through encrypted transport");DataInputStream in=new DataInputStream(new ByteArrayInputStream(last));require(in.readUnsignedShort()==885&&in.readUnsignedByte()==0&&in.readUnsignedShort()==45,"Exact ordinary45-slot storage header");
  for(int slot=0;slot<45;slot++){int id=(in.readUnsignedByte()<<16|in.readUnsignedShort())-1,amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int expected=stock(f.player,client(slot));require(id==(expected==0?-1:client(slot))&&amount==expected,"885 native slot "+slot+" preserves enum-to-saved-slot identity");}require(in.available()==0,"No trailing885 payload");
 }
 static void events(Native950ProductionThirdPassAcceptance.Fixture f){Set<Integer> found=new HashSet<>();
  for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured)if(p.kind==ServerPacket.IF_SETEVENTS&&p.body.length==12){byte[] b=p.body;int hash=(b[8]&255)|(b[9]&255)<<8|(b[10]&255)<<16|(b[11]&255)<<24;if(hash>>>16!=660)continue;int component=hash&65535,mask=(b[1]&255)|(b[0]&255)<<8|(b[3]&255)<<16|(b[2]&255)<<24,to=(b[4]&255)<<8|b[5]&255,from=(b[6]&255)<<8|((b[7]&255)-128)&255;
   if(component==19||component==26){require(mask==1086&&from==0&&to==(component==19?27:44),"Actual event mask covers exact native inventory/storage slots");found.add(component);}}
  require(found.size()==2,"Both660 slot grids armed");
 }
 static void check(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception {
  reset(f);f.level(Skills.ARCHAEOLOGY,120);WorldObject storage=f.station(116438);open(f,storage);events(f);signal(f,5);require(Native950MaterialTransfer.isOpen(f.player),"Opening CloseModal echo keeps new660 owner");
  int[] quantities={1,5,10,24,7};
  for(int slot=0;slot<45;slot++){
   int id=client(slot);Native950Archaeology.restoreMaterials(f.player,new int[64]);stock(f.player,id,24);f.run(1);wire(f);
   require(Native950MaterialTransfer.clientSlot(id)==slot,"Complete45-material inverse mapping");
   for(int option=1;option<=5;option++){
    click(f,26,slot,id,option);if(option==5)count(f,quantities[option-1]);
    require(f.amount(id)==quantities[option-1]&&stock(f.player,id)==24-quantities[option-1],"Exact native withdrawal quantity "+option+" for "+id);
    click(f,19,f.slot(id),id,option);if(option==5)count(f,quantities[option-1]);
    require(f.amount(id)==0&&stock(f.player,id)==24,"Exact native deposit quantity "+option+" for "+id);
   }
  }
  int id=client(0),other=client(1);reset(f);f.give(id,20);f.give(other,8);open(f,storage);click(f,30,-1,-1,1);require(f.player.getInventory().getFreeSlots()==28&&stock(f.player,id)==20&&stock(f.player,other)==8,"Deposit-All publishes both material balances together");click(f,28,-1,-1,1);require(f.amount(id)==20&&f.amount(other)==8&&stock(f.player,id)==0&&stock(f.player,other)==0,"Withdraw-All fills exact available backpack capacity");
  reset(f);stock(f.player,id,20);f.give(1511,28);open(f,storage);click(f,26,0,id,4);require(f.amount(id)==0&&stock(f.player,id)==20,"Full backpack leaves material balance unchanged");f.player.getInventory().items.set(0,null);f.player.getInventory().items.set(1,null);click(f,26,0,id,4);require(f.amount(id)==2&&stock(f.player,id)==18,"Partial capacity withdraws exactly two unstackable materials");
  reset(f);f.give(id,5);stock(f.player,id,Integer.MAX_VALUE-2);open(f,storage);click(f,30,-1,-1,1);require(f.amount(id)==3&&stock(f.player,id)==Integer.MAX_VALUE,"Deposit respects integer balance cap without destroying remainder");wire(f);
  reset(f);f.give(id,5);stock(f.player,id,10);open(f,storage);click(f,19,f.slot(id),other,1);click(f,26,1,id,1);click(f,26,45,id,1);click(f,26,0,id,6);click(f,30,0,-1,1);require(f.amount(id)==5&&stock(f.player,id)==10,"Counterfeit item, slot, option and button shape refuse");
  click(f,19,f.slot(id),id,5);signal(f,11);count(f,3);require(f.amount(id)==5&&stock(f.player,id)==10&&Native950MaterialTransfer.isOpen(f.player),"Pause cancels scoped amount claim and stale Count cannot transfer");click(f,19,f.slot(id),id,1);require(f.amount(id)==4&&stock(f.player,id)==11,"Normal660 input resumes immediately after Pause");
  click(f,26,0,id,5);stock(f.player,id,12);count(f,3);require(f.amount(id)==4&&stock(f.player,id)==12,"Saved-stock mutation invalidates pending withdrawal");
  click(f,19,f.slot(id),id,5);int source=f.slot(id);f.player.getInventory().items.set(source,new Item(id,1));count(f,2);require(f.amount(id)==4&&stock(f.player,id)==12,"Same-ID source replacement invalidates pending deposit");
  click(f,26,0,id,5);count(f,Long.MAX_VALUE);require(f.amount(id)==4&&stock(f.player,id)==12,"Wide overflowing count is never truncated into a transfer");
  click(f,26,0,id,5);count(f,0);require(f.amount(id)==4&&stock(f.player,id)==12,"Zero quantity cannot transfer");
  click(f,26,0,id,5);f.run(101);count(f,2);require(f.amount(id)==4&&stock(f.player,id)==12,"Expired amount claim cannot transfer");
  click(f,26,0,id,5);signal(f,5);count(f,2);require(f.amount(id)==4&&stock(f.player,id)==12,"CloseModal cancels quantity while preserving storage owner");
  click(f,14,-1,-1,1);click(f,26,0,id,1);count(f,2);require(f.amount(id)==4&&stock(f.player,id)==12&&!Native950MaterialTransfer.isOpen(f.player),"Closed660 rejects stale item/count actions");
  open(f,storage);f.player.getInterfaceManager().registerNativeOpen(859,1477,736);f.captured.clear();f.run(1);require(!Native950MaterialTransfer.isOpen(f.player)&&f.player.getInterfaceManager().getInterfaceParentId(859)==(1477<<16|736),"Replacement modal retires old owner without closing replacement");for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket packet:f.captured)require(packet.kind!=ServerPacket.IF_CLOSESUB,"Stale660 must not close replacement host");f.player.getInterfaceManager().unregisterNativeOpen(859);
  reset(f);f.give(49444,1);f.give(49445,1);f.give(id,1);int note=Native950CacheItems.definition(id).certId;f.give(note,2);open(f,storage);click(f,19,f.slot(49444),49444,4);click(f,19,f.slot(49445),49445,4);click(f,30,-1,-1,1);require(f.amount(49444)==1&&f.amount(49445)==1&&f.amount(note)==2&&stock(f.player,49444)==0&&stock(f.player,49445)==0&&stock(f.player,id)==1,"660 direct and Deposit-All refuse tutorial materials and notes");click(f,14,-1,-1,1);require(Native950Archaeology.storeMaterials(f.player,storage),"Existing workbench deposit route remains available");require(stock(f.player,49444)==1&&stock(f.player,49445)==1&&f.amount(49444)==0&&f.amount(49445)==0,"Legacy tutorial slots retain exact deposit support");require(Native950Archaeology.withdrawMaterials(f.player,storage,49444,1)&&Native950Archaeology.withdrawMaterials(f.player,storage,49445,1),"Legacy route can retrieve both tutorial balances");
  callbacks(f,storage,id);restoration(f,storage);
  reset(f);f.give(id,3);stock(f.player,other,456);open(f,storage);click(f,30,-1,-1,1);durable(f);click(f,14,-1,-1,1);
 }
 static void callbacks(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject station,int id)throws Exception {
  for(boolean deposit:new boolean[]{true,false})for(String mode:new String[]{"VETO","REPLACE","REENTER"}){
   reset(f);if(deposit)f.give(id,5);stock(f.player,id,10);Policy p=new Policy(f,station,id,mode,deposit);policy(f.player,p);open(f,station);click(f,deposit?19:26,deposit?f.slot(id):0,id,1);
   boolean success=mode.equals("REENTER");require(p.called,"Controller callback exercised "+mode+" deposit="+deposit);require(stock(f.player,id)==(success?(deposit?11:9):10)&&f.amount(id)==(deposit?(success?4:5):(success?1:0)),"Veto/replacement/reentry keeps both stores atomic "+mode+" deposit="+deposit);if(success)require(!p.nested,"Nested callback transfer refused while outer transfer may complete");
  }
  reset(f);f.give(id,2);stock(f.player,id,10);Policy swap=new Policy(f,station,id,"SWAP",true);policy(f.player,swap);open(f,station);click(f,19,f.slot(id),id,1);require(swap.called&&stock(f.player,id)==10&&f.amount(id)==2,"Callback same-ID source replacement cannot debit stored material claim");
  reset(f);f.give(id,2);stock(f.player,id,10);Policy changed=new Policy(f,station,id,"STOCK",true);policy(f.player,changed);open(f,station);click(f,19,f.slot(id),id,1);require(changed.called&&stock(f.player,id)==11&&f.amount(id)==2,"Callback stock write is retained without stale inventory consumption");
  reset(f);f.give(id,2);stock(f.player,id,10);Policy view=new Policy(f,station,id,"VIEW",true);policy(f.player,view);open(f,station);click(f,19,f.slot(id),id,5);count(f,2);require(view.called&&Native950MaterialTransfer.isOpen(f.player)&&f.amount(id)==2&&stock(f.player,id)==10,"Callback View replacement invalidates old handler and cannot leave live old quantity claim");click(f,19,f.slot(id),id,1);require(f.amount(id)==1&&stock(f.player,id)==11,"Replacement View independently accepts a fresh action");
 }
 static void restoration(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject station)throws Exception {
  Native950Production.Recipe recipe=null;for(Native950Production.Recipe candidate:Native950Archaeology.recipes()){boolean material=false;for(Item in:candidate.consumed())if(Native950Archaeology.materialSlot(in.getId())>=2)material=true;if(material){recipe=candidate;break;}}require(recipe!=null,"Actual cache restoration recipe found");
  for(boolean stop:new boolean[]{false,true}){
   reset(f);f.level(Skills.ARCHAEOLOGY,120);for(Item in:recipe.consumed())if(Native950Archaeology.materialSlot(in.getId())<0)f.give(in.getId(),in.getAmount());else stock(f.player,in.getId(),in.getAmount());
   int[] before=Native950Archaeology.materials(f.player);double xp=f.xp(Skills.ARCHAEOLOGY);Policy controller=null;if(stop){controller=new Policy(f,station,-1,"STOP",true);policy(f.player,controller);}
   require(Native950Archaeology.startRestore(f.player,station,recipe,1),"Actual restoration action starts with saved materials");f.run(6);
   if(stop){require(controller.called&&f.amount(recipe.produced()[0].getId())==0&&Arrays.equals(before,Native950Archaeology.materials(f.player))&&f.xp(Skills.ARCHAEOLOGY)==xp,"Callback forceStop cancels restoration with no material debit/reward/XP");for(Item in:recipe.consumed())if(Native950Archaeology.materialSlot(in.getId())<0)require(f.amount(in.getId())==in.getAmount(),"Cancelled restoration retains damaged artefact");}
   else require(f.amount(recipe.produced()[0].getId())==recipe.produced()[0].getAmount()&&!Arrays.equals(before,Native950Archaeology.materials(f.player))&&f.xp(Skills.ARCHAEOLOGY)>xp,"Restoration control consumes saved materials and grants actual product/XP");
  }
 }
 static void durable(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception {
  Native950Save base=Native950Skilling.containers(f.player).saveSnapshot(f.player.getUsername(),f.player.getX(),f.player.getY(),f.player.getPlane());Native950Save saved=Native950PlayerBinder.capture(f.player,base,0L);Path path=Files.createTempDirectory("950-material-transfer-");Native950SaveStore store=new Native950SaveStore(path);store.save(saved);Native950Save loaded=store.load(f.player.getUsername());require(Arrays.equals(Native950Archaeology.materials(f.player),loaded.skillProgress().archaeology())&&Arrays.equals(saved.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(saved.inventoryAmounts(),loaded.inventoryAmounts()),"Actual profile reload preserves paired backpack and material balances");System.out.println("Disposable material profile: "+path);
 }
 static void policy(Player p,Controller c)throws Exception {java.lang.reflect.Field f=p.getControlerManager().getClass().getDeclaredField("controler");f.setAccessible(true);f.set(p.getControlerManager(),c);f=p.getControlerManager().getClass().getDeclaredField("inited");f.setAccessible(true);f.setBoolean(p.getControlerManager(),c!=null);if(c!=null)c.setPlayer(p);}
 static final class Policy extends Controller {
  final Native950ProductionThirdPassAcceptance.Fixture fixture;final WorldObject station;final int id;final String mode;final boolean deposit;boolean called,nested;
  Policy(Native950ProductionThirdPassAcceptance.Fixture f,WorldObject o,int id,String mode,boolean deposit){fixture=f;station=o;this.id=id;this.mode=mode;this.deposit=deposit;}
  public void start(){}
  @Override public boolean processButtonClick(int face,int component,int slot,int item,int packet){if(face==660&&mode.equals("VIEW")&&!called){called=true;Native950MaterialTransfer.close(player);Native950MaterialTransfer.open(player,station);}return true;}
  @Override public boolean canDeleteInventoryItem(int item,int amount){return !deposit||act();}
  @Override public boolean canAddInventoryItem(int item,int amount){return deposit||act();}
  boolean act(){if(called||mode.equals("VIEW"))return true;called=true;
   if(mode.equals("VETO"))return false;
   if(mode.equals("REPLACE")){try{policy(player,new Controller(){public void start(){}});}catch(Exception e){throw new AssertionError(e);}}
   if(mode.equals("REENTER"))nested=Native950MaterialTransfer.transfer(player,station,!deposit,id,deposit?-1:0,1);
   if(mode.equals("SWAP")){int slot=fixture.slot(id);player.getInventory().items.set(slot,new Item(id,1));}
   if(mode.equals("STOCK"))stock(player,id,stock(player,id)+1);
   if(mode.equals("STOP"))player.getActionManager().forceStop();
   return true;
  }
 }
}
