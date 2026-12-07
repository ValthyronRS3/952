package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.BodyDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Standard Makeover Mage controls through encrypted input; appearance/save bytes stay in memory. */
public final class Native950MakeoverAcceptance {
    private static int checks,bodies;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950MakeoverAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Makeover.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Makeover Mage: "+checks+" checks;24 committed gender/skin combinations;"+bodies+" parsed950 bodies; in-memory save round trips");
    }
    private static void run()throws Exception {
        NPC mage=null;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            Player p=f.player;for(int i=0;i<19;i++)p.getEquipment().getItems().set(i,null);
            mage=NPC.createNative950(2676,p.transform(1,0,0),1);World.addNative950Npc(mage);World.updateEntityRegion(mage);
            check(Native950Makeover.handles(mage,3)&&!Native950Makeover.handles(mage,1),"authored Makeover option3");
            Method claims=Native950Interactions.class.getDeclaredMethod("npcSkill",NPC.class,int.class);claims.setAccessible(true);
            check(Boolean.TRUE.equals(claims.invoke(f.input,mage,3)),"shared router claims actual Mage option");
            int[] skinByComponent={9,8,7,0,1,2,3,4,5,6,10,11};
            for(boolean male:new boolean[]{false,true})for(int index=0;index<12;index++) {
                Native950Save before=capture(p);
                open(f,mage);click(f,male?13:8,-1,-1,1);click(f,20+index,-1,-1,1);
                check(before.appearance().equals(capture(p).appearance()),"preview cannot mutate persistent appearance");
                check(p.getVarsManager().getBitValue(485)==(male?0:1)&&p.getVarsManager().getBitValue(486)==skinByComponent[index],"authored preview bits");
                click(f,45,-1,-1,1);check(!Native950Makeover.isOpen(p),"Confirm closes owned editor");
                check(p.getAppearence().isMale()==male&&p.getAppearence().getSkinColor()==skinByComponent[index],"confirmed choice applies");
                body(p,male,skinByComponent[index]);
                Native950Save saved=capture(p);byte[] encoded=Native950SaveStore.encode(saved);
                Method decoder=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decoder.setAccessible(true);
                Native950Save reloaded=(Native950Save)decoder.invoke(null,encoded,saved.username());
                check(saved.appearance().equals(reloaded.appearance()),"gender, skin and kits survive real save codec");
            }
            Native950Save stable=capture(p);open(f,mage);click(f,8,-1,-1,1);click(f,20,-1,-1,1);click(f,73,-1,-1,1);
            check(!Native950Makeover.isOpen(p)&&stable.appearance().equals(capture(p).appearance()),"Close discards preview");
            click(f,45,-1,-1,1);check(stable.appearance().equals(capture(p).appearance()),"stale Confirm cannot commit");
            open(f,mage);click(f,8,0,-1,1);click(f,8,-1,995,1);click(f,8,-1,-1,2);click(f,35,-1,-1,1);
            check(stable.appearance().equals(capture(p).appearance())&&p.getVarsManager().getBitValue(485)==0,"forged or promotional controls cannot alter choice");
            ByteBuf echo=Unpooled.buffer(1);echo.writeByte((5+f.clientCipher.getAsInt())&255);f.send(echo);
            check(Native950Makeover.isOpen(p),"opening CloseModal echo preserves editor");
            click(f,8,-1,-1,1);f.input.walking();check(!Native950Makeover.isOpen(p)&&stable.appearance().equals(capture(p).appearance()),"walking discards preview");
            open(f,mage);click(f,8,-1,-1,1);p.lock();click(f,45,-1,-1,1);p.unlock();
            check(stable.appearance().equals(capture(p).appearance()),"lock added after open prevents commit");
            open(f,mage);click(f,8,-1,-1,1);p.getEquipment().getItems().set(3,new Item(1277,1));click(f,45,-1,-1,1);
            // r6 systemsui: Transcript:Makeover Mage has no equipment condition, so a worn weapon no longer blocks Confirm.
            check(!Native950Makeover.isOpen(p)&&!p.getAppearence().isMale(),"worn equipment does not block Confirm");p.getEquipment().getItems().set(3,null);p.getAppearence().restoreLook(stable.appearance().male,stable.appearance().colours(),stable.appearance().bodyKits());p.getAppearence().generateAppearenceData();
            p.getEquipment().getItems().set(3,new Item(1277,1));check(Native950Makeover.interact(p,mage,3,()->{})&&Native950Makeover.isOpen(p),"worn equipment does not block opening");Native950Makeover.close(p);p.getEquipment().getItems().set(3,null);
            open(f,mage);click(f,8,-1,-1,1);WorldTile origin=new WorldTile(mage);mage.setLocation(p.transform(9,0,0));click(f,45,-1,-1,1);mage.setLocation(origin);
            check(stable.appearance().equals(capture(p).appearance())&&!Native950Makeover.isOpen(p),"departed Mage prevents commit");
            p.setAttackedByDelay(Utils.currentTimeMillis());check(!Native950Makeover.interact(p,mage,3,()->{}),"combat prevents open");p.setAttackedByDelay(0);
            open(f,mage);p.getInterfaceManager().registerNativeOpen(1092,1477,736);f.drain();f.output.clear();Native950Makeover.close(p);f.drain();
            check(p.getInterfaceManager().containsInterface(1092)&&!f.output.contains(ServerPacket.IF_CLOSESUB),"stale editor cannot close newer shared panel");
        } finally {if(mage!=null&&mage.getIndex()>=0)World.removeNPC(mage);}
    }
    private static void open(Native950ProductionUiAcceptance.Fixture f,NPC mage) {
        check(Native950Makeover.interact(f.player,mage,3,f.input::walking),"nearby Mage opens editor");f.drain();check(Native950Makeover.isOpen(f.player),"editor ownership");
    }
    private static Native950Save capture(Player p) {
        int[] empty=new int[28];Arrays.fill(empty,-1);
        Native950Save base=new Native950Save(p.getUsername(),p.getX(),p.getY(),p.getPlane(),empty,new int[28],new int[0],new int[0]);
        return Native950PlayerBinder.capture(p,base,1234L);
    }
    private static void body(Player p,boolean male,int skin) {
        long withheld=p.getAppearence().getNative950WithheldBodies();p.getAppearence().generateAppearenceData();
        check(p.getAppearence().getNative950WithheldBodies()==withheld,"valid appearance is not withheld");
        ByteBuf b=Unpooled.wrappedBuffer(p.getAppearence().getAppeareanceData());try {
            check(b.readUnsignedByte()==(male?0:1)&&b.readUnsignedByte()==0,"real950 gender/visibility bytes");
            int[] slots=new int[19];for(int slot=0;slot<19;slot++)if(BodyDefinitions.disabledSlots[slot]!=1) {
                int value=0,shift=0,next;do{next=b.readUnsignedByte();value|=(next&127)<<shift;shift+=7;check(shift<=28,"bounded native kit varint");}while((next&128)!=0);slots[slot]=value;
            }
            int[] expected=male?new int[]{3,14,18,26,34,38,42}:new int[]{48,-1,57,65,68,77,80};int[] wear={8,11,4,6,9,7,10};
            for(int part=0;part<7;part++)check(slots[wear[part]]==(expected[part]<0?0:expected[part]+2),"correct current gender kit/body slot");
            check(b.readUnsignedShort()==0,"no unproved model overrides");int[] colours=new int[10];for(int i=0;i<10;i++)colours[i]=b.readUnsignedByte();check(colours[4]==skin,"actual skin colour byte");bodies++;
        }finally{b.release();}
    }
    private static void click(Native950ProductionUiAcceptance.Fixture f,int component,int slot,int item,int option) {
        int hash=(900<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);b.writeMedium(item);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);f.drain();
    }
}
