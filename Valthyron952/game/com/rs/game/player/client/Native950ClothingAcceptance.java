package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import com.rs.network.io.InputStream;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** All293 current clothing rows and430 palette rows through encrypted production input. */
public final class Native950ClothingAcceptance {
    private static int checks,clicks,roundTrips,styles,colours;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Clothing.verify();decoder();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Clothing: "+checks+" checks;"+clicks+" encrypted inputs;"+styles+" styles;"+colours+" palette rows;"+roundTrips+" appearance save round trips; preview163");
    }
    private static void decoder() {
        IComponentDefinitions d=IComponentDefinitions.getInterface(729)[8];check(!d.decodeIncomplete&&d.type==10&&d.nativeTextButtonPrefix.length==38,"real current Confirm type10 decoded");
        check("Confirm".equals(d.text)&&Arrays.equals(d.ops,new String[]{"Confirm"}),"type10 exposes actual button text and action");
        byte[] raw=Cache.STORE.getIndexes()[3].getFile(729,8);
        for(int cut:new int[]{19,56,58,raw.length-1}) {IComponentDefinitions bad=new IComponentDefinitions();bad.decode(new InputStream(Arrays.copyOf(raw,cut),true));check(bad.decodeIncomplete,"truncated type10 fails explicitly");}
        byte[] changed=raw.clone();changed[0]=8;IComponentDefinitions bad=new IComponentDefinitions();bad.decode(new InputStream(changed,true));check(bad.decodeIncomplete,"unproved type10 version fails explicitly");
        int n=0;for(int face=0;face<com.rs.utils.Utils.getInterfaceDefinitionsSize();face++)for(IComponentDefinitions row:IComponentDefinitions.getInterface(face))if(row!=null&&row.type==10){check(!row.decodeIncomplete&&row.nativeTextButtonPrefix.length==38,"all current type10 boundaries");n++;}check(n==467,"all467 type10 instances");
    }
    private static void run()throws Exception {
        NPC npc=null;try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            Player p=f.player;for(int i=0;i<p.getEquipment().getItems().getSize();i++){p.getEquipment().getItems().set(i,null);p.getEquipment().getCosmeticItems().set(i,null);}
            npc=NPC.createNative950(548,p.transform(1,0,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            check(Native950Clothing.handles(npc,4)&&!Native950Clothing.handles(npc,3),"current Thessalia option4");
            Method claims=Native950Interactions.class.getDeclaredMethod("npcSkill",NPC.class,int.class);claims.setAccessible(true);check(Boolean.TRUE.equals(claims.invoke(f.input,npc,4)),"central approach claims clothing");
            Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field vf=Native950Interactions.class.getDeclaredField("npcView");vf.setAccessible(true);vf.set(f.input,view);
            view.synchronize(p,f.channel,15,true);f.drain();
            ByteBuf npcClick=Unpooled.buffer(4);npcClick.writeByte((107+f.clientCipher.getAsInt())&255);npcClick.writeByte(0);npcClick.writeByte(npc.getIndex()>>>8);npcClick.writeByte(npc.getIndex()+128);f.send(npcClick);clicks++;f.run(3);
            check(Native950Clothing.isOpen(p),"actual encrypted NPC option4 completes central approach and opens editor");Native950Clothing.close(p);f.drain();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950Clothing.class.getResourceAsStream("/native950/clothing-950.tsv"),StandardCharsets.UTF_8))) {
                String line;while((line=r.readLine())!=null)if(line.startsWith("style\t")) {
                    String[] a=line.split("\t");boolean male=a[1].equals("0");int tab=Integer.parseInt(a[2]),row=Integer.parseInt(a[3]),kit=Integer.parseInt(a[4]);reset(p,male);Native950Save.Appearance original=look(p);
                    open(f,npc);button(f,11+tab,-1,-1,1);button(f,16,2*row+(row&1),-1,1);check(original.equals(look(p)),"preview never mutates saved appearance");
                    button(f,8,-1,-1,1);check(!Native950Clothing.isOpen(p)&&p.getAppearence().getBodyStyleCopy()[2+tab]==kit,"actual row confirms exact cache kit "+line);
                    check(p.getAppearence().isMale()==male&&p.getAppearence().getBodyStyleCopy()[0]==original.bodyKits()[0]&&p.getAppearence().getBodyStyleCopy()[6]==original.bodyKits()[6],"clothing retains hair/gender/boots");roundTrip(p);styles++;
                }
            }
            reset(p,true);open(f,npc);button(f,16,0,-1,1);button(f,12,-1,-1,1);check(p.getVarsManager().getBitValue(481)==0,"coupled top cannot open independent sleeves");button(f,8,-1,-1,1);
            check(Arrays.equals(Arrays.copyOfRange(p.getAppearence().getBodyStyleCopy(),2,5),new int[]{866,-1,802}),"current Builder top attaches native set sleeves/wrists");
            open(f,npc);button(f,16,32,-1,1);button(f,8,-1,-1,1);check(Arrays.equals(Arrays.copyOfRange(p.getAppearence().getBodyStyleCopy(),2,5),new int[]{18,26,34}),"leaving outfit restores script1514 defaults");
            reset(p,false);open(f,npc);button(f,16,0,-1,1);button(f,8,-1,-1,1);check(Arrays.equals(Arrays.copyOfRange(p.getAppearence().getBodyStyleCopy(),2,5),new int[]{898,-1,882}),"female Builder typed set");
            open(f,npc);button(f,16,50,-1,1);button(f,8,-1,-1,1);check(Arrays.equals(Arrays.copyOfRange(p.getAppearence().getBodyStyleCopy(),2,5),new int[]{57,61,68}),"female independent sleeves reset61");
            try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950Clothing.class.getResourceAsStream("/native950/clothing-950.tsv"),StandardCharsets.UTF_8))) {
                String line;while((line=r.readLine())!=null)if(line.startsWith("colour\t")) {
                    String[] a=line.split("\t");int tab=Integer.parseInt(a[1]),row=Integer.parseInt(a[2]),value=Integer.parseInt(a[3]);Native950Save.Appearance original=look(p);open(f,npc);
                    button(f,11+tab,-1,-1,1);button(f,19,2*row+1,-1,1);check(original.equals(look(p)),"colour preview stays detached");button(f,8,-1,-1,1);
                    check(p.getAppearence().getColoursCopy()[tab==3?2:1]==value,"palette row is current enum value "+line);colours++;
                }
            }
            Native950Save.Appearance stable=look(p);open(f,npc);button(f,16,0,-1,1);button(f,10,-1,-1,1);check(stable.equals(look(p))&&!Native950Clothing.isOpen(p),"Close discards choices");
            button(f,8,-1,-1,1);check(stable.equals(look(p)),"stale Confirm cannot commit");
            open(f,npc);button(f,16,999,-1,1);button(f,16,0,995,1);button(f,16,0,-1,2);button(f,8,0,-1,1);button(f,19,0,-1,1);check(stable.equals(look(p)),"malformed controls cannot persist changes");
            ByteBuf echo=Unpooled.buffer(1);echo.writeByte((5+f.clientCipher.getAsInt())&255);f.send(echo);f.drain();clicks++;check(Native950Clothing.isOpen(p),"opening modal echo preserves editor");
            button(f,16,0,-1,1);f.input.walking();f.drain();check(!Native950Clothing.isOpen(p)&&stable.equals(look(p)),"walking discards preview");
            open(f,npc);button(f,16,0,-1,1);ageEditor(p);ByteBuf agedClose=Unpooled.buffer(1);agedClose.writeByte((5+f.clientCipher.getAsInt())&255);f.send(agedClose);f.drain();clicks++;check(!Native950Clothing.isOpen(p)&&stable.equals(look(p)),"aged encrypted modal close discards preview");
            open(f,npc);button(f,16,0,-1,1);p.lock();button(f,8,-1,-1,1);p.unlock();check(stable.equals(look(p)),"lock after open prevents commit");
            open(f,npc);button(f,16,0,-1,1);p.getEquipment().getItems().set(3,new Item(1277,1));button(f,8,-1,-1,1);check(stable.equals(look(p)),"equipment added after open prevents commit");p.getEquipment().getItems().set(3,null);Native950Clothing.close(p);
            open(f,npc);button(f,16,0,-1,1);WorldTile old=new WorldTile(npc);npc.setLocation(p.transform(9,0,0));button(f,8,-1,-1,1);npc.setLocation(old);check(stable.equals(look(p)),"distant NPC prevents commit");
            open(f,npc);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){player.lock();return true;}});
            button(f,16,0,-1,1);p.unlock();p.getControlerManager().removeControlerWithoutCheck();check(stable.equals(look(p))&&!Native950Clothing.isOpen(p),"reentrant controller lock invalidates selection");
            open(f,npc);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){Native950Clothing.close(player);return true;}});
            button(f,16,0,-1,1);p.getControlerManager().removeControlerWithoutCheck();check(stable.equals(look(p))&&!Native950Clothing.isOpen(p),"reentrant close cannot mutate retired state");
            open(f,npc);int[] changed=p.getAppearence().getColoursCopy();changed[1]=(changed[1]+1)&255;p.getAppearence().restoreLook(stable.male,changed,stable.bodyKits());Native950Save.Appearance external=look(p);button(f,8,-1,-1,1);check(external.equals(look(p))&&!Native950Clothing.isOpen(p),"external appearance edit cannot be overwritten");
            open(f,npc);button(f,16,0,-1,1);f.input.close();f.drain();check(!Native950Clothing.isOpen(p)&&external.equals(look(p)),"session retirement discards preview");
            open(f,npc);p.getInterfaceManager().registerNativeOpen(1092,1477,736);f.drain();f.output.clear();Native950Clothing.close(p);f.drain();check(p.getInterfaceManager().containsInterface(1092)&&!f.output.contains(ServerPacket.IF_CLOSESUB)&&!f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW),"old editor cannot close or repaint replacement");
        }finally{if(npc!=null&&npc.getIndex()>=0)World.removeNPC(npc);}
    }
    private static Native950Save.Appearance look(Player p){return new Native950Save.Appearance(p.getAppearence().isMale(),p.getAppearence().getColoursCopy(),p.getAppearence().getBodyStyleCopy());}
    private static void reset(Player p,boolean male){Native950Clothing.close(p);int[] kits=male?new int[]{3,14,18,26,34,38,42}:new int[]{48,-1,57,65,68,77,80};p.getAppearence().restoreLook(male,new int[]{3,16,16,0,0,0,0,0,0,0},kits);p.getAppearence().generateAppearenceData();}
    private static void open(Native950ProductionUiAcceptance.Fixture f,NPC npc){check(Native950Clothing.interact(f.player,npc,4,f.input::walking),"nearby Thessalia opens");f.drain();check(Native950Clothing.isOpen(f.player),"editor mounted");}
    private static void ageEditor(Player p)throws Exception {
        java.lang.reflect.Field key=Native950Clothing.class.getDeclaredField("STATE");key.setAccessible(true);Object state=p.getTemporaryAttributtes().get(key.get(null));
        java.lang.reflect.Field opened=state.getClass().getDeclaredField("opened");opened.setAccessible(true);opened.setLong(state,com.rs.utils.Utils.currentTimeMillis()-2000);
    }
    private static void roundTrip(Player p)throws Exception {
        int[] ids=new int[28];Arrays.fill(ids,-1);Native950Save base=new Native950Save(p.getUsername(),p.getX(),p.getY(),p.getPlane(),ids,new int[28],new int[0],new int[0]);
        Native950Save saved=Native950PlayerBinder.capture(p,base,1234L);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());check(saved.appearance().equals(restored.appearance()),"actual save codec preserves selected kits and colours");roundTrips++;
    }
    private static void button(Native950ProductionUiAcceptance.Fixture f,int c,int slot,int item,int option){int hash=(729<<16)|c;ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);f.drain();clicks++;}
}
