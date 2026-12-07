package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real761 controls, paired count variables, actual transfer callbacks and encrypted quantity/drag packets. */
public final class Native950LeprechaunUiAcceptance {
    static int checks;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native Farming Store761: "+checks+" checks;14 slots, exact variants/counts, Store/Remove1/5/15/X/All/Noted-X, native drags, worn secateurs, atomic guards and character saves");System.exit(0);}
    static boolean events(Native950QuestTestFixture f,int component,int mask){for(Native950QuestTestFixture.Frame x:f.frames){byte[] b=x.body;if(x.kind!=com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_SETEVENTS||b.length!=12)continue;int value=(b[2]&255)<<24|(b[3]&255)<<16|(b[0]&255)<<8|b[1]&255;int hash=(b[11]&255)<<24|(b[10]&255)<<16|(b[9]&255)<<8|b[8]&255;if(hash==(761<<16|component)&&value==mask)return true;}return false;}
    static int stored(Native950QuestTestFixture f,int row){return Native950Leprechaun.stored(f.player,row);}
    static void click(Native950QuestTestFixture f,int c,int option,int id){f.run(1);f.button(761,c,option,-1,id);f.run(1);}
    static void count(Native950QuestTestFixture f,long n){ByteBuf b=Unpooled.buffer(9);b.writeByte((120+f.clientCipher.getAsInt())&255);b.writeLong(n);f.send(b);f.run(2);}
    static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.npcClick(n,1);f.run(5);check(Native950LeprechaunUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,761),"Encrypted Exchange missing761 "+f.messages());}
    static void reset(Native950QuestTestFixture f){Native950LeprechaunUi.close(f.player);f.player.getControlerManager().forceStop();f.player.unlock();f.player.setNextWorldTile(null);f.clearInventory();f.player.getEquipment().getItems().set(3,null);Native950FeatureState.put(f.player,5,null);f.run(2);}
    static void drag(Native950QuestTestFixture f,int source,int sourceId,int dest){int sh=761<<16|source,dh=761<<16|dest;ByteBuf b=Unpooled.buffer(19);b.writeByte((12+f.clientCipher.getAsInt())&255);b.writeShortLE(-1);b.writeByte(sh>>>8);b.writeByte(sh);b.writeByte(sh>>>24);b.writeByte(sh>>>16);b.writeMediumLE(sourceId);b.writeShortLE(-1);b.writeByte(dh>>>16);b.writeByte(dh>>>24);b.writeByte(dh);b.writeByte(dh>>>8);b.writeMedium(-1);f.send(b);f.run(2);}
    static void run()throws Exception{
        Native950LeprechaunUi.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("lep-ui-a",new WorldTile(3217,3258,0));
        try{NPC n=NPC.createNative950Diagnostic(3021,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(n,null,0);open(f,n);check(f.opened(1477,736,761)&&!f.player.getNative950Dialogues().isOpen(1188),"Exchange remains chat menu");for(int c:new int[]{10,25,41,56})check(events(f,c,0x200000),"Native drag target not armed "+c);for(int r=0;r<14;r++)for(int c:new int[]{Native950LeprechaunUi.LEFT[r],Native950LeprechaunUi.RIGHT[r]})check(events(f,c,com.rs.cache.loaders.IComponentDefinitions.getInterface(761)[c].activeProperties.settings|(4<<18)),"Native option/ancestor-depth drag mask "+c);
            for(int row=0;row<14;row++){reset(f);int id=row==0?5338:Native950Leprechaun.ITEMS[row];f.give(id,1);f.run(2);open(f,n);click(f,Native950LeprechaunUi.RIGHT[row],1,id);check(f.amount(id)==0&&stored(f,row)==1,"Store slot "+row);check(Native950HunterMarkShopAcceptance.script(f,5391,761<<16|Native950LeprechaunUi.LEFT[row],761<<16|Native950LeprechaunUi.LEFT_BG[row],row==0?6797:Native950Leprechaun.ITEMS[row],0),"Native storage refresh script "+row);click(f,Native950LeprechaunUi.LEFT[row],1,id);check(f.amount(id)==1&&stored(f,row)==0,"Remove slot "+row);}
            reset(f);f.player.getVarsManager().setVar(29,1<<31);f.give(1926,300);f.run(2);open(f,n);click(f,59,5,1925);check(stored(f,1)==255&&f.amount(1926)==45,"Store-All noted buckets cap255");check(f.player.getVarsManager().getBitValue(182)==31&&f.player.getVarsManager().getBitValue(5061)==7,"Bucket count split low/high");check((f.player.getVarsManager().getValue(29)&(1<<31))!=0,"Storage publication overwrote unrelated varp bit");
            click(f,28,2,1925);check(stored(f,1)==250&&f.amount(1925)==5,"Remove5");click(f,28,3,1925);check(stored(f,1)==235&&f.amount(1925)==20,"Remove15");click(f,59,2,1925);check(stored(f,1)==240,"Store5");click(f,59,3,1925);check(stored(f,1)==255,"Store15");
            f.clearInventory();f.run(2);click(f,28,6,1925);check(Native950LeprechaunUi.view(f.player).pending==1&&f.opened(1477,750,1418)&&f.opened(1418,2,1469),"Native Noted-X quantity prompt");count(f,123);check(f.amount(1926)==123&&stored(f,1)==132,"Noted123 withdrawal");count(f,123);check(f.amount(1926)==123&&stored(f,1)==132,"Replayed quantity moved supplies");
            click(f,59,4,1925);count(f,17);check(f.amount(1926)==106&&stored(f,1)==149,"Store-X exact notes");click(f,28,4,1925);count(f,7);check(f.amount(1925)==7&&stored(f,1)==142,"Unnoted Remove-X");
            for(long invalid:new long[]{0,-1,Long.MAX_VALUE}){click(f,28,4,1925);count(f,invalid);check(stored(f,1)==142,"Invalid quantity changed storage "+invalid);}
            click(f,28,4,1925);ByteBuf cancel=Unpooled.buffer(1);cancel.writeByte((11+f.clientCipher.getAsInt())&255);f.send(cancel);count(f,3);check(stored(f,1)==142&&Native950InventionScreens.isOpen(f.player,761),"Escape spent supplies or closed parent");
            click(f,28,4,1925);f.player.getInventory().items.set(f.slot(1926),new Item(1926,106));count(f,3);check(stored(f,1)==142,"Equivalent inventory replacement kept stale quantity");f.run(2);
            click(f,28,4,1925);f.run(301);count(f,3);check(stored(f,1)==142,"Expired input consumed supplies");
            reset(f);f.give(5341,1);f.run(2);open(f,n);drag(f,44,5341,10);check(stored(f,9)==1&&f.amount(5341)==0,"Native tool drag to storage");drag(f,13,5341,41);check(stored(f,9)==0&&f.amount(5341)==1,"Native tool drag to inventory");drag(f,44,5341,25);check(stored(f,9)==0&&f.amount(5341)==1,"Mismatched supplies drop target accepted tool");
            variants(f,n);guards(f,n);
            reset(f);f.give(6035,1500);f.run(2);open(f,n);click(f,63,5,6034);check(stored(f,3)==1500&&f.player.getVarsManager().getBitValue(36900)==1500,"2000-range supercompost native count");Native950FeatureState.put(f.player,60002,new byte[]{3,5});f=f.relog("lep-ui-save");check(stored(f,3)==1500&&Arrays.equals(new byte[]{3,5},Native950FeatureState.stored(f.player).get(60002)),"Character save lost storage/unknown data");
            byte[] good=Native950FeatureState.stored(f.player).get(5);Native950FeatureState.put(f.player,5,new byte[]{9,5});check(Native950Leprechaun.read(f.player)==null&&Arrays.equals(new byte[]{9,5},Native950FeatureState.capture(f.player).get(5)),"Unknown storage reset");Native950FeatureState.put(f.player,5,good);
        }finally{f.close();}
    }
    static void variants(Native950QuestTestFixture f,NPC n){
        for(int id:Native950LeprechaunUi.CANS){reset(f);f.give(id,1);f.run(2);open(f,n);click(f,54,1,id);check(Native950Leprechaun.read(f.player).can==id,"Can variant lost "+id);click(f,23,1,id);check(f.amount(id)==1,"Can variant changed on withdrawal "+id);}
        reset(f);f.player.getEquipment().getItems().set(3,new Item(7409));f.player.getEquipment().refresh(3);f.run(2);open(f,n);click(f,52,1,7409);check(f.player.getEquipment().getItem(3)==null&&Native950Leprechaun.read(f.player).item(13)==7409&&stored(f,13)==1,"Native equipped secateurs not stored");click(f,21,1,7409);check(f.amount(7409)==1&&stored(f,13)==0,"Stored equipped secateurs not returned");
        reset(f);f.player.getEquipment().getItems().set(3,new Item(7409));f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canRemoveEquip(int slot,int id){return false;}});open(f,n);click(f,52,1,7409);check(f.player.getEquipment().getItem(3)!=null&&stored(f,13)==0,"Equipment veto lost secateurs");
    }
    static void guards(Native950QuestTestFixture f,NPC n){
        reset(f);f.give(6032,5);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});open(f,n);click(f,61,5,6032);check(f.amount(6032)==5&&stored(f,2)==0,"Inventory delete veto lost compost");
        reset(f);f.give(6032,5);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){player.getControlerManager().forceStop();return true;}});open(f,n);click(f,61,5,6032);check(f.amount(6032)==5&&stored(f,2)==0,"Controller replacement committed stale transfer");
        reset(f);f.give(6032,5);f.run(2);open(f,n);click(f,61,5,6032);f.give(1925,28);f.run(2);click(f,30,1,6032);check(stored(f,2)==5&&f.amount(6032)==0,"Full inventory lost stored compost");
        f.clearInventory();f.run(2);Native950LeprechaunUi.close(f.player);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});open(f,n);click(f,30,1,6032);check(stored(f,2)==5&&f.amount(6032)==0,"Output veto lost stored compost");
        f.player.getControlerManager().forceStop();Native950LeprechaunUi.close(f.player);open(f,n);f.button(761,30,1,0,6032);f.run(2);click(f,30,1,6034);check(stored(f,2)==5,"Forged slot/item accepted");click(f,75,1,-1);check(Native950LeprechaunUi.view(f.player)==null&&!Native950InventionScreens.isOpen(f.player,761),"Native Close button failed");click(f,30,1,6032);check(stored(f,2)==5,"Closed panel transferred supplies");
    }
}
