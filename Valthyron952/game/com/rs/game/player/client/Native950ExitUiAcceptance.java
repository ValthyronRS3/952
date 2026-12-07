package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Native menu/action/guard checks plus a real session's final checkpoint in a fresh temp profile. */
public final class Native950ExitUiAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static Native950Actions.InterfaceAction click(int iface,int comp,int slot,int item,int option){
        int hash=iface<<16|comp;
        return (Native950Actions.InterfaceAction)Native950Actions.decode(option==1?18:122,
                new byte[]{(byte)(item>>16),(byte)(item>>8),(byte)item,(byte)(hash>>16),
                (byte)(hash>>24),(byte)hash,(byte)(hash>>8),(byte)(slot>>8),(byte)slot});
    }
    private static Native950Actions.InterfaceAction click(int comp){return click(1433,comp,-1,-1,1);}
    private static Native950Actions.InterfaceAction entry(){return click(1477,100,1,-1,1);}
    private static boolean packet(EmbeddedChannel ch,Native950Packets.Packet expected){
        ch.flush();Object o;boolean found=false;
        while((o=ch.readOutbound())!=null){
            if(o instanceof Native950Packets.Packet){Native950Packets.Packet p=(Native950Packets.Packet)o;
                found|=p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload());}
            ReferenceCountUtil.release(o);
        }
        return found;
    }
    private static int packetIndex(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){
        for(int i=0;i<packets.size();i++){
            Native950Packets.Packet p=packets.get(i);
            if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return i;
        }
        return -1;
    }
    private static void checkOpeningRecipe(EmbeddedChannel ch){
        ch.flush();Object o;List<Native950Packets.Packet> packets=new ArrayList<>();
        while((o=ch.readOutbound())!=null){
            if(o instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)o);
            ReferenceCountUtil.release(o);
        }
        Native950Packets.Packet[] ordered={Native950Packets.openSub(1477,807,1433,true),
            Native950Packets.runClientScript(8177),Native950Packets.hideInterface(1477,806,false),
            Native950Packets.hideInterface(1477,807,false),Native950Packets.hideInterface(1433,0,false),
            Native950Packets.runClientScript(13831,1)};
        int previous=-1;
        for(int i=0;i<ordered.length;i++){
            int index=packetIndex(packets,ordered[i]);
            check(index>previous,"Missing or reordered Exit root/layout step "+i);previous=index;
        }
        check(packetIndex(packets,Native950Packets.hideInterface(1477,809,true))<0
            &&packetIndex(packets,Native950Packets.hideInterface(1477,810,true))<0,
            "Exit hid unowned sibling input layers");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950ExitUiAcceptance <paired950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world=Native950World.getInstance();
        world.execute(()->{unit();worldListFetch();return null;}).get(90,TimeUnit.SECONDS);
        persistence(world);
        System.out.println("PASS exit menu: "+checks+" cache, native action, lifecycle, logout restriction and durable session checks.");
    }
    private static void unit(){
        Native950ExitUi.verify();
        EmbeddedChannel ch=new EmbeddedChannel();
        Player p=Player.createNative950("exit-ui-probe",new WorldTile(3217,3258,0),ch);
        p.setActive(true);p.setIndex(1);
        int[] calls={0};boolean[] lobby={false};
        Native950ExitUi ui=new Native950ExitUi(p,ch,Native950ExitUi::verify,toLobby->{calls[0]++;lobby[0]=toLobby;});
        try{
            check(!Native950ExitUi.isOpenRequest(click(1465,99,1,-1,1)),"Minimap content incorrectly owns exit actor");
            check(!Native950ExitUi.isOpenRequest(click(1477,100,0,-1,1)),"Invalid exit actor accepted");
            check(!Native950ExitUi.isOpenRequest(click(1477,100,1,995,1)),"Item-bearing exit click accepted");
            check(!Native950ExitUi.isOpenRequest(click(1477,100,1,-1,2)),"Other operation accepted");
            p.getInterfaceManager().registerNativeOpen(1433,1477,752);
            ui.bootstrap();check(packet(ch,Native950Packets.closeSub(1477,752)),"Old options mount was not removed at bootstrap");
            check(!p.getInterfaceManager().containsInterface(1433),"Old options ownership survived bootstrap");
            p.getInterfaceManager().registerNativeOpen(1433,1477,808);ui.bootstrap();
            check(p.getInterfaceManager().getInterfaceParentId(1433)==(1477<<16|808),"Bootstrap removed another options owner");
            p.getInterfaceManager().unregisterNativeOpen(1433);
            check(ui.handle(entry())&&ui.isOpen(),"Exit entry did not open options");
            checkOpeningRecipe(ch);
            check(p.getInterfaceManager().containsInterface(1433),"Opened options were not owned");

            // The client sends CloseModalAction on its own. That must not dismiss the menu, and the
            // server shows the window again instead of sending a close.
            check(!ui.closeModal(),"The client's own CloseModalAction closed the exit menu");
            check(ui.isOpen(),"The exit menu did not stay open after the client's close echo");
            check(packet(ch,Native950Packets.runClientScript(8177)),"The client's close echo did not show the menu again");
            check(!packet(ch,Native950Packets.closeSub(1477,807)),"Client close sent a real close");
            ui.handle(click(79));
            check(!ui.isOpen(),"The window Close button did not close the exit menu");
            ui.handle(entry());
            checkOpeningRecipe(ch);

            ui.handle(click(86));check(calls[0]==0,"Unarmed confirmation logged out");
            ui.handle(click(72));check(packet(ch,Native950Packets.hideInterface(1433,62,false)),"Logout does not show native confirmation");
            ui.handle(click(89));ui.handle(click(86));check(calls[0]==0&&p.isActive(),"Cancel did not retire confirmation");
            ui.handle(click(1433,69,2,-1,1));ui.handle(click(1433,69,-1,995,1));
            check(calls[0]==0,"Forged slot or item logout accepted");
            ui.handle(click(72));p.lock(3);ui.handle(click(86));check(calls[0]==0&&ui.isOpen(),"Lock bypassed logout");
            p.unlock();p.setAttackedByDelay(Utils.currentTimeMillis());
            ui.handle(click(86));check(calls[0]==0,"Recent incoming combat bypassed logout");
            p.setAttackedByDelay(0);p.setAttackingDelay(Utils.currentTimeMillis());
            ui.handle(click(86));check(calls[0]==0,"Recent outgoing combat bypassed logout");
            p.setAttackingDelay(0);p.setNextWorldTile(new WorldTile(3218,3258,0));
            ui.handle(click(86));check(calls[0]==0,"Pending teleport bypassed logout");
            p.setNextWorldTile(null);
            p.addWalkSteps(3218,3258,4,false);
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canLogout(){return false;}});
            ui.handle(click(86));check(calls[0]==0&&p.hasWalkSteps()&&p.isActive(),"Controller veto consumed route or logged out");
            p.getControlerManager().forceStop();
            check(!ui.handle(click(15)),"Exit helper swallowed another menu owner's entry");
            for(int local:new int[]{22,43}){ui.handle(click(local));check(!ui.isOpen()&&p.isActive()&&calls[0]==0,"Local menu explanation failed or disconnected: "+local);ui.handle(entry());}
            // Hop Worlds and Exit to Lobby leave for the lobby/login flow (toLobby=true).
            ui.handle(click(66));
            check(calls[0]==1&&lobby[0]&&!p.isActive()&&ui.isSigningOut(),"Hop Worlds did not exit to lobby");
            p.setActive(true);calls[0]=0;lobby[0]=false;
            // Fresh UI after a completed sign-out (signingOut stays true on the old instance).
            ui=new Native950ExitUi(p,ch,Native950ExitUi::verify,toLobby->{calls[0]++;lobby[0]=toLobby;});
            ui.handle(entry());ui.handle(click(69));
            check(calls[0]==1&&lobby[0]&&!p.isActive()&&ui.isSigningOut(),"Exit to Lobby did not leave the world");
            p.setActive(true);calls[0]=0;lobby[0]=false;
            ui=new Native950ExitUi(p,ch,Native950ExitUi::verify,toLobby->{calls[0]++;lobby[0]=toLobby;});
            ui.handle(entry());
            checkOpeningRecipe(ch);
            ui.handle(click(1477,9,-1,-1,1));
            check(!ui.isOpen()&&!p.getInterfaceManager().containsInterface(1433),"Escape did not close owned options");
            check(packet(ch,Native950Packets.closeSub(1477,807)),"Close used wrong mount");
            check(!ui.handle(click(86))&&calls[0]==0,"Stale closed-menu click logged out");
            ui.close();check(!packet(ch,Native950Packets.runClientScript(8179)),"Stale close disturbed another modal");
            ui.handle(entry());packet(ch,Native950Packets.runClientScript(8177));
            p.getInterfaceManager().registerNativeOpen(1433,1477,808);ui.close();
            check(!ui.isOpen()&&p.getInterfaceManager().getInterfaceParentId(1433)==(1477<<16|808)
                &&!packet(ch,Native950Packets.runClientScript(8179)),"Replaced options ownership was closed by a stale owner");
            p.getInterfaceManager().unregisterNativeOpen(1433);
            ui.handle(entry());ui.handle(click(72));ui.handle(click(86));
            check(calls[0]==1&&!lobby[0]&&!p.isActive()&&ui.isSigningOut()&&!ui.isOpen(),"Confirmed logout not exactly once and inactive");
            check(!p.hasWalkSteps(),"Accepted logout retained walking");
            ui.handle(entry());ui.handle(click(86));ui.handle(click(86));check(calls[0]==1,"Duplicate logout request repeated transport");
        }finally{p.getControlerManager().forceStop();ui.close();ch.finishAndReleaseAll();}
        EmbeddedChannel failed=new EmbeddedChannel();
        Player q=Player.createNative950("exit-pin-probe",new WorldTile(3217,3258,0),failed);q.setActive(true);
        Native950ExitUi invalid=new Native950ExitUi(q,failed,()->{throw new IllegalStateException("pin mismatch");},toLobby->{throw new AssertionError("transport reached");});
        try{
            boolean refused=false;try{invalid.handle(entry());}catch(IllegalStateException expected){refused=true;}
            check(refused&&!invalid.isOpen()&&q.isActive()&&failed.readOutbound()==null,"Failed cache verification mutated exit state or wrote packets");
        }finally{failed.finishAndReleaseAll();}
    }
    /**
     * The quick-options exit screen's embedded world switcher, driven end to end through
     * {@link Native950Interactions} rather than {@code Native950ExitUi} directly.
     *
     * <p>The live symptom this answers - "opens, then disappears at once" - was
     * {@code WorldListFetchAction} (client opcode 108) having no handler and
     * {@code sendWorldList} being a no-op: the exit screen requests this to populate itself,
     * got nothing back, and (read from a live server log, not asserted here - that is the
     * client's own decision, outside this engine) closed itself and sent {@code CloseModalAction}
     * a moment later, which the server's unconditional {@code closeModal()} then also acted on.
     * This proves the reply now reaches the wire; whether the real client stops sending that
     * {@code CloseModalAction} once it does needs a live signed-in check.
     *
     * <p>The decoder below is independent of {@code Native950Packets.worldList}'s own field
     * order - it is transcribed from {@code WorldList.kt} / {@code WorldListFetchReply.kt}, the
     * OpenNXT implementation already proven against the real 950 client during login - so this
     * does not just check the encoder against itself.
     */
    private static void worldListFetch(){
        // A real transport, not a bare EmbeddedChannel: Native950PacketDispatcher.real() only
        // counts a write as sent (rather than a dropped "transport not attached") once the
        // pipeline holds one, exactly as the shop and prayer wiring checks need it too.
        Native950Isaac cipher=new Native950Isaac(new int[]{59,55,50,52});
        Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(new int[]{9,5,0,2}),
                new Native950Isaac(new int[]{59,55,50,52}),Thread.currentThread());
        EmbeddedChannel ch=new EmbeddedChannel(transport);
        Player p=Player.createNative950("exit-worldlist-probe",new WorldTile(3217,3258,0),ch);
        p.setActive(true);p.setRunning(true);Native950World.installVarpSink(p);
        World.addNative950Player(p,1);World.updateEntityRegion(p);
        p.loadMapRegions();p.setClientHasLoadedMapRegion();
        drainFrames(ch,cipher,null); // discard registration/scene traffic
        try{
            Native950Interactions input=new Native950Interactions(p,ch,content());
            input.bootstrap();
            drainFrames(ch,cipher,null);
            int expectedOnline=World.getPlayersOnline();
            // Client opcode 108 (WORLDLIST_FETCH_OPCODE): a plain 4-byte BE checksum body.
            Native950Actions.Action decoded=Native950Actions.decode(108,new byte[]{0,0,0,7});
            check(decoded instanceof Native950Actions.WorldListFetchAction,"Opcode 108 did not decode as WorldListFetchAction");
            input.handle(decoded);
            Native950PacketDispatcher.Counters counters=((Native950PacketDispatcher)p.getPackets()).counters();
            check(counters.dropped("sendWorldList")==0,"sendWorldList dropped the reply; it must stop being a no-op");
            check(counters.sent("sendWorldList")>=1,"sendWorldList sent nothing");
            List<byte[]> replies=new ArrayList<>();
            drainFrames(ch,cipher,replies);
            check(replies.size()==1,"Expected exactly one WORLDLIST_FETCH_REPLY frame, got "+replies.size());
            WorldListBody body=WorldListBody.decode(replies.get(0));
            check(body.lastChunk,"World list reply claimed more chunks were coming");
            check(body.update,"World list reply's own marker says nothing changed");
            check(body.fullUpdate,"World list reply did not carry a full body");
            check(body.locationNames.length==1&&"Local".equals(body.locationNames[0]),
                    "Shared location is not named \"Local\": "+Arrays.toString(body.locationNames));
            check(body.entryIds.length==2&&body.entryIds[0]==1&&body.entryIds[1]==2,
                    "Expected world ids 1 and 2: "+Arrays.toString(body.entryIds));
            check(body.entryFlags[0]==(0x2|0x8)&&body.entryFlags[1]==(0x2|0x8),
                    "World flags changed from members(0x2)|highLevel(0x8)");
            check("All content".equals(body.entryActivity[0]),"World 1 activity text changed: "+body.entryActivity[0]);
            check("Leagues II: Equilibrium".equals(body.entryActivity[1]),"World 2 activity text changed: "+body.entryActivity[1]);
            String world1Host=System.getProperty("opennxt.world1.host","87.237.52.10");
            String world2Host=System.getProperty("opennxt.world2.host","31.214.141.202");
            check(world1Host.equals(body.entryHost[0]),"World 1 host changed: "+body.entryHost[0]);
            check(world2Host.equals(body.entryHost[1]),"World 2 host changed: "+body.entryHost[1]);
            check(body.playerCountIds.length==2&&body.playerCountIds[0]==1&&body.playerCountIds[1]==2,
                    "Player-count block must name both world ids");
            check(body.playerCounts[0]==expectedOnline||body.playerCounts[1]==expectedOnline,
                    "Reported online count does not include this JVM's population");
        }finally{World.removeNative950Player(p);ch.finishAndReleaseAll();}
    }

    /**
     * Drains a real transport's encrypted outbound frames, exactly as the shop and prayer wiring
     * checks decode theirs. When {@code collectWorldListReplies} is non-null, every
     * {@code WORLDLIST_FETCH_REPLY} body (post length-prefix, still cipher-free - only the opcode
     * bytes carry the ISAAC offset) is appended to it; every other frame is discarded.
     */
    private static void drainFrames(EmbeddedChannel ch,Native950Isaac cipher,List<byte[]> collectWorldListReplies){
        ch.flush();ch.runPendingTasks();Object message;
        while((message=ch.readOutbound())!=null){
            try{
                if(!(message instanceof ByteBuf))continue;
                ByteBuf bytes=(ByteBuf)message;
                while(bytes.isReadable()){
                    int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}
                    check(kind!=null,"Unknown encrypted opcode "+opcode);
                    int size=kind.size();
                    if(size==-1)size=bytes.readUnsignedByte();else if(size==-2)size=bytes.readUnsignedShort();
                    byte[] body=new byte[size];bytes.readBytes(body);
                    if(collectWorldListReplies!=null&&kind==ServerPacket.WORLDLIST_FETCH_REPLY)collectWorldListReplies.add(body);
                }
            }finally{ReferenceCountUtil.release(message);}
        }
    }

    /** Decodes exactly the reply {@link #worldListFetch()} sends: one chunk, always a full update. */
    private static final class WorldListBody{
        boolean lastChunk,update,fullUpdate;
        String[] locationNames;int[] locationFlags;
        int[] entryIds;int[] entryLocationIndex;int[] entryFlags;String[] entryActivity;String[] entryHost;
        int checksum;
        int[] playerCountIds;int[] playerCounts;
        static WorldListBody decode(byte[] data){
            WorldListBody b=new WorldListBody();int[] pos={0};
            b.lastChunk=u8(data,pos)==1;
            b.update=u8(data,pos)==2;
            if(!b.update)return b; // matches WorldList.kt's decode(): a non-2 marker means "no update", nothing else to read
            b.fullUpdate=u8(data,pos)==1;
            int entryCount=0;
            if(b.fullUpdate){
                int locationCount=smart(data,pos);
                b.locationFlags=new int[locationCount];b.locationNames=new String[locationCount];
                for(int i=0;i<locationCount;i++){b.locationFlags[i]=smart(data,pos);b.locationNames[i]=circumfixed(data,pos);}
                smart(data,pos); // lowestEntry; always 0 for this server's positive world ids
                smart(data,pos); // highestEntry; unused by this decoder
                entryCount=smart(data,pos);
                b.entryIds=new int[entryCount];b.entryLocationIndex=new int[entryCount];
                b.entryFlags=new int[entryCount];b.entryActivity=new String[entryCount];b.entryHost=new String[entryCount];
                for(int i=0;i<entryCount;i++){
                    b.entryIds[i]=smart(data,pos);
                    b.entryLocationIndex[i]=u8(data,pos);
                    b.entryFlags[i]=i32(data,pos);
                    int overrideFlag=smart(data,pos);
                    if(overrideFlag!=0)circumfixed(data,pos); // location override; this server never sends one
                    b.entryActivity[i]=circumfixed(data,pos);
                    b.entryHost[i]=circumfixed(data,pos);
                }
                b.checksum=i32(data,pos);
            }
            b.playerCountIds=new int[entryCount];b.playerCounts=new int[entryCount];
            for(int i=0;i<entryCount;i++){b.playerCountIds[i]=smart(data,pos);b.playerCounts[i]=u16(data,pos);}
            return b;
        }
        static int u8(byte[] d,int[] pos){return d[pos[0]++]&255;}
        static int u16(byte[] d,int[] pos){return (u8(d,pos)<<8)|u8(d,pos);}
        static int i32(byte[] d,int[] pos){return (u8(d,pos)<<24)|(u8(d,pos)<<16)|(u8(d,pos)<<8)|u8(d,pos);}
        static int smart(byte[] d,int[] pos){
            int first=d[pos[0]]&255;
            return first<128?u8(d,pos):u16(d,pos)-32768;
        }
        static String circumfixed(byte[] d,int[] pos){
            check(u8(d,pos)==0,"Circumfixed string missing its leading NUL");
            int start=pos[0];while(d[pos[0]]!=0)pos[0]++;
            String value=new String(d,start,pos[0]-start,java.nio.charset.Charset.forName("windows-1252"));
            pos[0]++; // trailing NUL
            return value;
        }
    }

    private static Native950Content content(){
        return new Native950Content(new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops(),
            new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList()));
    }
    private static void pump(EmbeddedChannel ch){
        ch.runPendingTasks();Object o;while((o=ch.readOutbound())!=null)ReferenceCountUtil.release(o);ch.checkException();
    }
    private static <T>T await(EmbeddedChannel ch,CompletableFuture<T> future)throws Exception{
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(90);
        while(!future.isDone()&&System.nanoTime()<until){pump(ch);Thread.sleep(10);}
        return future.get(2,TimeUnit.SECONDS);
    }
    private static void persistence(Native950World world)throws Exception{
        Path directory=Files.createTempDirectory("native950-exit-profile-");
        Native950SaveStore store=new Native950SaveStore(directory.resolve("profiles"));
        EmbeddedChannel ch=new EmbeddedChannel();
        try{
            Native950Session session=await(ch,world.attach(ch,"Exit Save",()->0,()->0,new byte[]{0},
                new Native950World.SceneConfig(3217,3258,0,1,7,0,0,0),Collections.emptyList(),content(),store));
            check(ch.isActive()&&!session.isClosed(),"Disposable session not admitted");
            await(ch,world.execute(()->{
                Player p=session.player();
                p.getInventory().items.set(0,new Item(995,777));
                p.getInventory().items.set(9,new Item(199,1));
                Native950ExitUi ui=new Native950ExitUi(p,ch);
                ui.handle(entry());ui.handle(click(72));ui.handle(click(86));
                check(!p.isActive()&&ui.isSigningOut(),"Real native logout did not fence subsequent input");
                return null;
            }));
            long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
            while(world.reservedSlots()!=0&&System.nanoTime()<until){pump(ch);Thread.sleep(10);}
            check(!ch.isActive()&&session.isClosed()&&world.reservedSlots()==0&&World.getPlayers().isEmpty(),"Logout leaked real session/player reservation");
            Native950Save saved=new Native950SaveStore(directory.resolve("profiles")).load("Exit Save");
            check(saved!=null&&saved.inventoryIds()[0]==995&&saved.inventoryAmounts()[0]==777
                &&saved.inventoryIds()[9]==199&&saved.inventoryAmounts()[9]==1,"Final session checkpoint lost last-tick backpack change");
            check(saved.x()==3217&&saved.y()==3258&&saved.plane()==0,"Final logout checkpoint lost position");
            System.out.println("PASS isolated final-checkpoint profile: "+directory);
        }finally{ch.close();pump(ch);ch.finishAndReleaseAll();}
    }
}
