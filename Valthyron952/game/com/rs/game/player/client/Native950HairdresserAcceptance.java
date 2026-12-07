package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Paired-cache, real encrypted input; all ordinary hair/beard/palette choices. */
public final class Native950HairdresserAcceptance {
    private static int checks,clicks,roundTrips,styles,colours;
    private static final Map<Integer,Integer> uiVarcs=new HashMap<>();
    private static final Map<Integer,Boolean> uiHidden=new HashMap<>();
    private static final Map<Long,Integer> uiEvents=new HashMap<>();
    private static final List<Integer> categoryScripts=new ArrayList<>();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Hairdresser.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Hairdresser: "+checks+" checks; "+clicks+" encrypted inputs; "+styles+" styles; "+colours+" colours; "+roundTrips+" appearance save round trips; preview163");
    }
    private static void run()throws Exception {
        NPC npc=null;try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            Player p=f.player;for(int i=0;i<p.getEquipment().getItems().getSize();i++){p.getEquipment().getItems().set(i,null);p.getEquipment().getCosmeticItems().set(i,null);}
            npc=NPC.createNative950(598,p.transform(1,0,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            check(Native950Hairdresser.handles(npc,3)&&!Native950Hairdresser.handles(npc,2),"actual Hair-cut one-based option3");
            Method claims=Native950Interactions.class.getDeclaredMethod("npcSkill",NPC.class,int.class);claims.setAccessible(true);check(Boolean.TRUE.equals(claims.invoke(f.input,npc,3)),"central approach claims haircut");
            Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field vf=Native950Interactions.class.getDeclaredField("npcView");vf.setAccessible(true);vf.set(f.input,view);view.synchronize(p,f.channel,15,true);drain(f);
            ByteBuf npcClick=Unpooled.buffer(4);npcClick.writeByte((27+f.clientCipher.getAsInt())&255);npcClick.writeByte(0);npcClick.writeByte(npc.getIndex()>>>8);npcClick.writeByte(npc.getIndex()+128);f.send(npcClick);clicks++;f.run(3);
            check(Native950Hairdresser.isOpen(p),"encrypted NPC option3 opens Appearance after approach");Native950Hairdresser.close(p);drain(f);check(p.getVarsManager().getBitValue(673)==0,"retiring hair restores shared customisation mode");
            // With query "long", Long beard is child423; after Clear,423 becomes Medium's label.
            reset(p,true);open(f,npc);Native950Save.Appearance outlineOriginal=look(p);uiVarcs.clear();uiHidden.clear();f.output.clear();
            uiVarcs.put(1964,(1311<<16)|175);uiVarcs.put(1965,423);uiVarcs.put(1966,(1311<<16)|175);
            button(f,175,423,-1,1);
            check(Integer.valueOf(-1).equals(uiVarcs.get(1965)),"accepted style invalidates the child anchor before client-only list rebuild");
            check(Integer.valueOf((1311<<16)|175).equals(uiVarcs.get(1964))&&!uiHidden.containsKey((1311<<16)|196),"current selection component and correctly drawn outline remain untouched");
            check(Integer.valueOf(11).equals(uiVarcs.get(1009))&&outlineOriginal.equals(look(p)),"filtered Long beard preview uses kit11 and stays detached");
            categoryScripts.clear();f.output.clear();button(f,148,0,-1,1);button(f,150,0,-1,1);
            check(!f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW)&&!f.output.contains(ServerPacket.IF_OPENSUB),"list rebuild does not replace pending model or remount");
            button(f,478,-1,-1,1);check(p.getAppearence().getBodyStyleCopy()[1]==11,"previewed Long beard still commits after selection-anchor invalidation");
            reset(p,true);Native950Save.Appearance categoryOriginal=look(p);open(f,npc);button(f,173,7,-1,1);button(f,504,2,-1,1);int categoryColour=uiVarcs.get(1015);
            for(int[] category:new int[][]{{148,1,0},{149,2,-1},{150,3,0},{151,4,-1},{169,22,0},{169,22,-1}}) {
                check(Integer.valueOf(2).equals(uiEvents.get(eventKey(category[0],category[2]))),"native category Select event armed");
                categoryScripts.clear();f.output.clear();button(f,category[0],category[2],-1,1);
                check(categoryScripts.equals(Collections.singletonList(category[1])),"category click invokes exact authored switch wrapper");
                check(Native950Hairdresser.isOpen(p)&&categoryOriginal.equals(look(p)),"category switch keeps editor and saved appearance");
                check(!f.output.contains(ServerPacket.IF_OPENSUB)&&!f.output.contains(ServerPacket.IF_CLOSESUB)&&!f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW),"category switch does not remount or replace pending preview");
            }
            categoryScripts.clear();button(f,148,1,-1,1);button(f,148,2,-1,1);button(f,148,0,995,1);button(f,148,0,-1,2);button(f,147,0,-1,1);
            check(categoryScripts.isEmpty(),"non-action children and malformed category events denied");
            button(f,478,-1,-1,1);check(p.getAppearence().getBodyStyleCopy()[0]==2&&p.getAppearence().getColoursCopy()[0]==categoryColour,"pending style and colour survive every category switch until Apply");
            reset(p,false);open(f,npc);categoryScripts.clear();button(f,150,0,-1,1);button(f,151,-1,-1,1);
            check(categoryScripts.isEmpty()&&Native950Hairdresser.isOpen(p),"female editor rejects unavailable beard categories");
            button(f,148,0,-1,1);check(categoryScripts.equals(Collections.singletonList(1)),"female hairstyle category remains available");Native950Hairdresser.close(p);drain(f);
            // Literal rows from the native category builder: Long ordinal2 is slot7,
            // Short ordinal5 is slot16. Padding creates3 children but each real row creates2.
            reset(p,true);int[] mohawk=p.getAppearence().getBodyStyleCopy();mohawk[0]=91;
            p.getAppearence().restoreLook(true,p.getAppearence().getColoursCopy(),mohawk);p.getAppearence().generateAppearenceData();
            for(int[] row:new int[][]{{173,7,2},{195,16,5}}) {
                Native950Save.Appearance before=look(p);open(f,npc);uiVarcs.clear();uiHidden.clear();f.output.clear();
                button(f,row[0],row[1],-1,1);
                check(Integer.valueOf(row[2]).equals(uiVarcs.get(1008)),"native style row previews its exact kit");
                check(f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW)&&Boolean.FALSE.equals(uiHidden.get((1311<<16)|472)),"native style row repaints preview and shows pending controls");
                check(before.equals(look(p)),"native style row stays detached until Apply");
                button(f,478,-1,-1,1);check(p.getAppearence().getBodyStyleCopy()[0]==row[2],"native style row commits exact kit");
            }
            try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950Hairdresser.class.getResourceAsStream("/native950/hairdresser-950.tsv"),StandardCharsets.UTF_8))) {
                String line;while((line=r.readLine())!=null)if(line.startsWith("style\t")) {
                    String[] a=line.split("\t");boolean male=a[1].equals("0");int category=Integer.parseInt(a[2]),ordinal=Integer.parseInt(a[3]),kit=Integer.parseInt(a[4]);reset(p,male);Native950Save.Appearance original=look(p);
                    open(f,npc);int parent=styles%2==0?195:category==1?173:category==2?174:175;
                    for(int offset=0;offset<3;offset++)check(Integer.valueOf(2).equals(uiEvents.get(eventKey(parent,ordinal*3+offset))),"all cache-derived style slot offsets armed");
                    button(f,parent,ordinal*3+styles%3,-1,1);
                    check(Integer.valueOf(-1).equals(uiVarcs.get(1965)),"every accepted ordinary style releases its nonportable child anchor");
                    check(original.equals(look(p)),"preview does not change saved appearance");check(f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW),"preview163 traverses encrypted transport");
                    button(f,478,-1,-1,1);check(!Native950Hairdresser.isOpen(p)&&p.getAppearence().getBodyStyleCopy()[category==3?1:0]==kit,"Apply commits exact current kit "+line);
                    check(p.getAppearence().isMale()==male&&Arrays.equals(Arrays.copyOfRange(p.getAppearence().getBodyStyleCopy(),2,7),Arrays.copyOfRange(original.bodyKits(),2,7)),"hair retains gender and clothing");roundTrip(p);styles++;
                }
            }
            reset(p,true);
            try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950Hairdresser.class.getResourceAsStream("/native950/hairdresser-950.tsv"),StandardCharsets.UTF_8))) {
                String line;while((line=r.readLine())!=null)if(line.startsWith("colour\t")) {
                    String[] a=line.split("\t");int row=Integer.parseInt(a[1]),value=Integer.parseInt(a[2]);Native950Save.Appearance original=look(p);open(f,npc);
                    button(f,504,2*row,-1,1);check(original.equals(look(p)),"palette preview is detached");button(f,478,-1,-1,1);
                    check(p.getAppearence().getColoursCopy()[0]==value&&Arrays.equals(Arrays.copyOfRange(p.getAppearence().getColoursCopy(),1,10),Arrays.copyOfRange(original.colours(),1,10)),"exact palette value and other colours preserved");colours++;
                }
            }
            Native950Save.Appearance stable=look(p);open(f,npc);check(Boolean.TRUE.equals(uiHidden.get((1311<<16)|472)),"unchanged editor hides Apply and Revert");
            button(f,195,0,-1,1);check(Boolean.FALSE.equals(uiHidden.get((1311<<16)|472)),"pending style shows Apply and Revert");
            uiVarcs.clear();uiHidden.clear();button(f,487,-1,-1,1);check(Native950Hairdresser.isOpen(p)&&stable.equals(look(p)),"Revert keeps transaction and saved appearance");
            for(int id:new int[]{1964,1965,1966})check(Integer.valueOf(-1).equals(uiVarcs.get(id)),"Revert clears native selection varc "+id);
            check(Boolean.TRUE.equals(uiHidden.get((1311<<16)|196)),"Revert hides native yellow selection outline");
            check(Boolean.TRUE.equals(uiHidden.get((1311<<16)|472)),"Revert hides clean Apply and Revert controls");
            button(f,478,-1,-1,1);check(stable.equals(look(p)),"Apply after Revert preserves original");
            open(f,npc);button(f,504,0,-1,1);check(Boolean.FALSE.equals(uiHidden.get((1311<<16)|472)),"changed colour enables pending controls");
            button(f,504,48,-1,1);check(Boolean.TRUE.equals(uiHidden.get((1311<<16)|472)),"returning to original colour clears dirty controls");Native950Hairdresser.close(p);drain(f);
            open(f,npc);button(f,195,0,-1,1);f.nativeButton(1477,718,1,-1);drain(f);clicks++;check(!Native950Hairdresser.isOpen(p)&&stable.equals(look(p)),"actual management close cancels pending look");
            button(f,478,-1,-1,1);check(stable.equals(look(p)),"stale Apply cannot commit");
            open(f,npc);button(f,195,0,-1,1);f.nativeButton(1477,715,7,-1);drain(f);clicks++;check(!Native950Hairdresser.isOpen(p)&&stable.equals(look(p)),"page switch cancels preview");
            open(f,npc);uiVarcs.clear();for(int ordinal:new int[]{44,57,94,97,99,101,103,113,117,149,152})button(f,195,ordinal*3,-1,1);check(!uiVarcs.containsKey(1965),"rejected paid styles cannot alter owned selection state");button(f,478,-1,-1,1);check(stable.equals(look(p)),"paid, seasonal, expired and legacy store choices cannot commit");
            open(f,npc);button(f,173,-2,-1,1);button(f,175,7,-1,1);button(f,173,0,995,1);button(f,173,0,-1,2);button(f,478,0,-1,1);button(f,504,1,-1,1);button(f,504,50,-1,1);button(f,478,-1,-1,1);check(stable.equals(look(p)),"forged operation, item, slot and palette endpoints denied");
            open(f,npc);ByteBuf echo=Unpooled.buffer(1);echo.writeByte((5+f.clientCipher.getAsInt())&255);f.send(echo);drain(f);clicks++;check(Native950Hairdresser.isOpen(p),"opening modal echo preserves hair editor");
            button(f,195,0,-1,1);f.input.walking();drain(f);check(!Native950Hairdresser.isOpen(p)&&stable.equals(look(p)),"walking cancels preview");
            open(f,npc);button(f,195,0,-1,1);ageEditor(p);ByteBuf close=Unpooled.buffer(1);close.writeByte((5+f.clientCipher.getAsInt())&255);f.send(close);drain(f);clicks++;check(!Native950Hairdresser.isOpen(p)&&stable.equals(look(p)),"aged encrypted modal close cancels");
            open(f,npc);button(f,195,0,-1,1);p.lock();button(f,478,-1,-1,1);p.unlock();check(stable.equals(look(p)),"lock prevents commit");
            open(f,npc);button(f,195,0,-1,1);p.getEquipment().getItems().set(3,new Item(1277,1));button(f,478,-1,-1,1);check(!stable.equals(look(p))&&!Native950Hairdresser.isOpen(p),"worn equipment does not block Apply (r6 systemsui, Transcript:Hairdresser)");p.getEquipment().getItems().set(3,null);Native950Hairdresser.close(p);p.getAppearence().restoreLook(stable.male,stable.colours(),stable.bodyKits());p.getAppearence().generateAppearenceData();
            open(f,npc);button(f,195,0,-1,1);WorldTile old=new WorldTile(npc);npc.setLocation(p.transform(9,0,0));button(f,478,-1,-1,1);npc.setLocation(old);check(stable.equals(look(p)),"distant NPC prevents commit");
            open(f,npc);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){Native950Hairdresser.close(player);return true;}});button(f,195,0,-1,1);p.getControlerManager().removeControlerWithoutCheck();check(stable.equals(look(p))&&!Native950Hairdresser.isOpen(p),"reentrant controller close invalidates action");
            open(f,npc);int[] changed=p.getAppearence().getColoursCopy();changed[1]=(changed[1]+1)&255;p.getAppearence().restoreLook(stable.male,changed,stable.bodyKits());Native950Save.Appearance external=look(p);button(f,478,-1,-1,1);check(external.equals(look(p))&&!Native950Hairdresser.isOpen(p),"external appearance changes cannot be overwritten");
            open(f,npc);button(f,195,0,-1,1);f.input.close();drain(f);check(!Native950Hairdresser.isOpen(p)&&external.equals(look(p)),"session retirement cancels");
            open(f,npc);p.getInterfaceManager().registerNativeOpen(1092,1448,3);drain(f);f.output.clear();Native950Hairdresser.close(p);drain(f);check(p.getInterfaceManager().containsInterface(1092)&&!f.output.contains(ServerPacket.IF_CLOSESUB)&&!f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW),"retired owner cannot close or repaint replacement");
            check(styles==95&&colours==25&&roundTrips==95,"complete supported catalogue");
        }finally{if(npc!=null&&npc.getIndex()>=0)World.removeNPC(npc);}
    }
    private static Native950Save.Appearance look(Player p){return new Native950Save.Appearance(p.getAppearence().isMale(),p.getAppearence().getColoursCopy(),p.getAppearence().getBodyStyleCopy());}
    private static void reset(Player p,boolean male){Native950Hairdresser.close(p);int[] kits=male?new int[]{3,14,18,26,34,38,42}:new int[]{48,-1,57,65,68,77,80};p.getAppearence().restoreLook(male,new int[]{3,16,16,0,0,0,0,0,0,0},kits);p.getAppearence().generateAppearenceData();}
    private static void open(Native950ProductionUiAcceptance.Fixture f,NPC npc)throws Exception {
        java.lang.reflect.Field sf=Native950Interactions.class.getDeclaredField("skillGuide");sf.setAccessible(true);Native950Navigation nav=((Native950SkillGuide)sf.get(f.input)).navigation();
        check(Native950Hairdresser.interact(f.player,npc,3,nav,f.input::walking),"nearby Hairdresser opens");drain(f);check(Native950Hairdresser.isOpen(f.player),"Appearance page mounted");
    }
    private static void ageEditor(Player p)throws Exception {java.lang.reflect.Field key=Native950Hairdresser.class.getDeclaredField("STATE");key.setAccessible(true);Object state=p.getTemporaryAttributtes().get(key.get(null));java.lang.reflect.Field opened=state.getClass().getDeclaredField("opened");opened.setAccessible(true);opened.setLong(state,com.rs.utils.Utils.currentTimeMillis()-2000);}
    private static void roundTrip(Player p)throws Exception {
        int[] ids=new int[28];Arrays.fill(ids,-1);Native950Save base=new Native950Save(p.getUsername(),p.getX(),p.getY(),p.getPlane(),ids,new int[28],new int[0],new int[0]);Native950Save saved=Native950PlayerBinder.capture(p,base,1234L);
        Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());check(saved.appearance().equals(restored.appearance()),"save codec retains hair/beard/colour");roundTrips++;
    }
    /** Decode actual encrypted outbound UI updates, independently of the packet writers. */
    private static void drain(Native950ProductionUiAcceptance.Fixture f) {
        f.channel.flush();f.channel.runPendingTasks();Object message;
        while((message=f.channel.readOutbound())!=null)try {
            if(!(message instanceof ByteBuf))throw new AssertionError("Non-byte encrypted output");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()) {
                int opcode=(b.readUnsignedByte()-f.cipher.getAsInt())&255;
                if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-f.cipher.getAsInt())&255);
                ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}
                if(kind==null)throw new AssertionError("Unknown encrypted opcode "+opcode);int length=kind.size();
                if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();
                if(length<0||length>b.readableBytes())throw new AssertionError("Invalid encrypted frame "+kind);
                int at=b.readerIndex();
                if(kind==ServerPacket.CLIENT_SETVARC_SMALL){if(length!=3)throw new AssertionError("varc-small width");uiVarcs.put(b.getUnsignedShortLE(at),(int)(byte)(128-b.getUnsignedByte(at+2)));}
                else if(kind==ServerPacket.IF_SETHIDE){if(length!=5)throw new AssertionError("IF_SETHIDE width");int hash=b.getUnsignedByte(at+2)<<24|b.getUnsignedByte(at+3)<<16|b.getUnsignedByte(at)<<8|b.getUnsignedByte(at+1);uiHidden.put(hash,b.getUnsignedByte(at+4)==1);}
                else if(kind==ServerPacket.IF_SETEVENTS) {
                    if(length!=12)throw new AssertionError("IF_SETEVENTS width");
                    int mask=b.getUnsignedByte(at+2)<<24|b.getUnsignedByte(at+3)<<16|b.getUnsignedByte(at)<<8|b.getUnsignedByte(at+1);
                    int last=b.getUnsignedShort(at+4),first=b.getUnsignedByte(at+6)<<8|((b.getUnsignedByte(at+7)-128)&255),hash=b.getIntLE(at+8);
                    if(first==65535)first=-1;if(last==65535)last=-1;
                    if((hash>>>16)==1311)for(int slot=first;slot<=last;slot++)uiEvents.put(((long)hash<<32)|(slot&0xffffffffL),mask);
                }
                else if(kind==ServerPacket.RUNCLIENTSCRIPT&&length>=4&&b.getInt(at+length-4)==7492) {
                    if(length!=10||b.getUnsignedByte(at)!='i'||b.getUnsignedByte(at+1)!=0)throw new AssertionError("category wrapper signature");
                    categoryScripts.add(b.getInt(at+2));
                }
                b.skipBytes(length);f.output.add(kind);
            }
        }finally{io.netty.util.ReferenceCountUtil.release(message);}
    }
    private static long eventKey(int component,int slot){return ((long)((1311<<16)|component)<<32)|(slot&0xffffffffL);}
    private static void button(Native950ProductionUiAcceptance.Fixture f,int c,int slot,int item,int option){int hash=(1311<<16)|c;ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);drain(f);clicks++;}
}
