package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.*;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Two real native players; encrypted menu/offer/confirmation actions and disposable durable saves. */
public final class Native950TradeAcceptance {
    private static int checks,inputs,frames;
    private static void require(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950TradeAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Trade.verify();policyGuards();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native trade: "+checks+" checks;"+inputs+" encrypted inputs;"+frames+" independently framed outputs; paired temporary saves");
    }
    private static void run()throws Exception{
        Path directory=Files.createTempDirectory("950-native-trade-");
        Native950Frames encoder=Native950World.getInstance().frames();
        try(Fixture a=new Fixture("trade-a",1,directory,encoder);Fixture b=new Fixture("trade-b",2,directory,encoder)){
            a.give(0,995,100);a.give(1,1512,20);b.give(0,1511,1);b.give(1,315,1);
            a.request(2);b.request(1);require(!a.trade().isOpen()&&!b.trade().isOpen(),"unpublished player request refused");
            List<Player> players=Arrays.asList(a.player,b.player);
            for(Fixture f:new Fixture[]{a,b})for(Native950Packets.Packet p:encoder.admit(f.player,new Native950World.SceneConfig(f.player.getX(),f.player.getY(),0,f.player.getIndex(),5,0,0,0),players))f.channel.write(p);
            frame(encoder,a,b);require(encoder.canInteract(a.player,b.player)&&encoder.canInteract(b.player,a.player),"actual native frames publish both exact player identities");
            ordinaryFamilies(a,b);
            a.clear();b.clear();a.give(0,995,100);a.give(1,1512,20);b.give(0,1511,1);b.give(1,315,1);
            open(a,b);require(a.playerOption&&b.playerOption,"actual opcode99 slot4 advertised");
            require(a.script150&&a.script695&&b.script150&&b.script695,"current 7int/9string and6int/9string script signatures");
            a.click(336,0,0,995,3);b.click(336,0,0,1511,1);
            require(a.amount(995)==100&&b.amount(1511)==1,"offers do not remove items from either owner");
            a.click(335,48,-1,-1,1);b.click(335,48,-1,-1,1);require(!a.confirm(),"queued accepts after changed terms are refused");
            tick(a,b,3);a.click(335,48,-1,-1,1);a.click(335,14,0,995,1);b.click(335,48,-1,-1,1);require(!a.confirm(),"remove resets both acceptance states");
            a.click(336,0,1,1512,5);a.quantity(7);require(a.offered(1)==7,"encrypted Offer-X uses actual wide count response");
            a.click(336,0,0,995,5);b.click(335,14,0,1511,1);a.quantity(99);require(a.offered(0)==9,"partner mutation cancels pending quantity claim");
            a.click(336,0,0,995,5);a.pause();a.quantity(50);require(a.offered(0)==9&&a.trade().isOpen(),"actual Pause input cancels only the pending amount");
            b.click(336,0,0,1511,1);tick(a,b,3);first(a,b);require(a.confirm()&&b.confirm(),"both first accepts mount334");
            a.click(335,48,-1,-1,1);a.click(336,0,1,1512,4);require(a.offered(1)==7,"old stage and inventory packets cannot change frozen terms");
            a.click(334,44,-1,-1,1);b.click(334,44,-1,-1,1);require(a.trade().isOpen(),"immediate confirmation replays do not complete");
            tick(a,b,3);a.click(334,44,-1,-1,1);require(a.amount(995)==100,"one final accept cannot transfer");b.click(334,44,-1,-1,1);
            require(!a.trade().isOpen()&&!b.trade().isOpen(),"bilateral completion closes both owners");
            // COINS64: traded coins arrive in the receiver's money pouch (wiki Money pouch / Trading), not the backpack.
            long pouchB=b.player.getMoneyPouchValue();
            require(a.amount(995)==91&&a.amount(1512)==13&&a.amount(1511)==1&&b.amount(995)==0&&pouchB==9&&b.amount(1512)==7&&b.amount(1511)==0,"exact durable coin/note/log exchange");
            require(amount(a.store.load("trade-a"),995)==91&&b.store.load("trade-b").skillProgress().moneyPouch()==9&&amount(b.store.load("trade-b"),995)==0&&amount(b.store.load("trade-b"),1512)==7,"both actual save files contain transferred quantities");
            a.click(334,44,-1,-1,1);b.click(334,44,-1,-1,1);require(a.amount(995)==91&&b.player.getMoneyPouchValue()==9,"replayed final confirmations cannot repeat exchange");
            // Capacity refusal checks both projected inventories before either changes.
            a.clear();b.clear();a.give(0,1511,1);for(int i=0;i<28;i++)b.give(i,315,1);open(a,b);a.click(336,0,0,1511,1);tick(a,b,3);first(a,b);
            require(!a.confirm()&&a.amount(1511)==1&&b.amount(315)==28,"full receiving inventory refuses without partial transfer");
            a.input.walking();require(!b.trade().isOpen()&&a.amount(1511)==1,"walking cancels both nonescrow offers");
            // Same-ID replacement cannot inherit a previously accepted identity claim.
            a.clear();b.clear();a.give(0,995,50);open(a,b);a.click(336,0,0,995,4);tick(a,b,3);first(a,b);tick(a,b,3);a.click(334,44,-1,-1,1);
            a.player.getInventory().items.set(0,new Item(995,50));b.click(334,44,-1,-1,1);
            require(!a.trade().isOpen()&&a.amount(995)==50&&b.amount(995)==0,"same-ID item replacement cancels both final claims");
            // Unsupported or new nested item metadata cannot slip through a stale offer.
            a.clear();b.clear();a.give(0,1511,1);open(a,b);a.click(336,0,0,1511,1);
            com.rs.game.player.actions.invention.InventionData changed=new com.rs.game.player.actions.invention.InventionData(3.0);changed.setOriginalItemId(1511);a.player.getInventory().getItem(0).setInventionData(changed);
            b.click(335,48,-1,-1,1);require(!a.trade().isOpen()&&b.amount(1511)==0,"nested metadata mutation cancels the offer without transfer");a.player.getInventory().items.set(0,null);
            a.clear();b.clear();a.give(0,995,50);a.give(1,23097,1);open(a,b);
            a.click(336,0,1,23097,4);a.click(336,0,0,315,4);a.click(335,17,0,995,1);a.click(335,48,0,-1,1);require(a.offered(0)==0&&a.offered(1)==0,"untradeable, forged and wrong-widget inputs cannot add or accept");
            a.click(336,0,0,995,1);a.click(335,50,-1,-1,1);require(!b.trade().isOpen()&&a.amount(995)==50,"Decline keeps every item with original owner");
            // Controller callbacks must not create a time-of-check/commit gap.
            // COINS64: a log, not coins - received coins go to the pouch and never reach canAddInventoryItem.
            a.clear();b.clear();a.give(0,1511,1);LockingPolicy locking=new LockingPolicy();policy(b.player,locking);open(a,b);a.click(336,0,0,1511,4);tick(a,b,3);first(a,b);tick(a,b,3);a.click(334,44,-1,-1,1);
            b.click(334,44,-1,-1,1);require(locking.called&&a.amount(1511)==1&&b.amount(1511)==0&&!a.trade().isOpen(),"controller callback lock is rechecked before durable commit");policy(b.player,null);b.player.unlock();
            // CloseModal settling echo cannot tear down the replacement offer screen.
            open(a,b);a.closeEcho();require(a.trade().isOpen()&&b.trade().isOpen(),"opening close echo preserves trade");
            a.player.lock();tick(a,b,1);require(!a.trade().isOpen()&&!b.trade().isOpen(),"new lock cancels both owners");a.player.unlock();
            open(a,b);b.channel.close();a.input.beginTick();require(!a.trade().isOpen()&&a.amount(1511)==1,"disconnected partner cancels without escrow loss");
            encoder.release(b.player);require(!encoder.canInteract(a.player,b.player),"released actual actor is not interactable");
            World.removeNative950Player(b.player);
            try(Fixture c=new Fixture("trade-c",2,directory,encoder)){
                c.request(1);a.request(2);require(!a.trade().isOpen()&&!c.trade().isOpen(),"recycled slot cannot inherit the retired player menu identity");
                List<Player> replacement=Arrays.asList(a.player,c.player);
                for(Native950Packets.Packet packet:encoder.admit(c.player,new Native950World.SceneConfig(c.player.getX(),c.player.getY(),0,2,5,0,0,0),replacement))c.channel.write(packet);
                frame(encoder,a,c);require(!encoder.canInteract(a.player,c.player),"replacement's removal frame does not yet authorize its new identity");
                frame(encoder,a,c);require(encoder.canInteract(a.player,c.player),"replacement becomes eligible after its real addition frame");
                open(a,c);a.click(336,0,0,995,5);a.quantity(Long.MAX_VALUE);require(a.offered(0)==0,"overflowing wide quantity cannot become a negative or truncated offer");
                a.input.walking();a.player.setLocation(a.player.transform(1,0,0));frame(encoder,a,c);open(a,c);a.player.setLocation(a.player.transform(-1,0,0));tick(a,c,1);require(!a.trade().isOpen(),"position change invalidates a stationary trade even when still adjacent");
                a.clear();c.clear();a.give(0,556,1);c.give(0,556,Integer.MAX_VALUE);open(a,c);a.click(336,0,0,556,1);tick(a,c,3);first(a,c);require(!a.confirm()&&a.amount(556)==1&&c.amount(556)==Integer.MAX_VALUE,"stack overflow refuses both sides atomically");a.input.walking();
                // COINS64: a full backpack coin stack is no obstacle for coins - they arrive in the pouch (wiki Trading).
                a.clear();c.clear();a.give(0,995,1);c.give(0,995,Integer.MAX_VALUE);long pouchC=c.player.getMoneyPouchValue();open(a,c);a.click(336,0,0,995,1);tick(a,c,3);first(a,c);tick(a,c,3);a.click(334,44,-1,-1,1);c.click(334,44,-1,-1,1);
                require(!a.trade().isOpen()&&a.amount(995)==0&&c.amount(995)==Integer.MAX_VALUE&&c.player.getMoneyPouchValue()==pouchC+1,"a coin traded to a full coin stack lands in the pouch");
                a.clear();c.clear();c.give(0,1511,1);c.give(1,23097,1);c.give(2,1512,200);open(a,c);c.click(335,27,-1,-1,1);
                require(c.offered(0)==1&&c.offered(1)==0&&c.offered(2)==200,"Offer-All includes only supported ordinary items and exact notes");
                java.util.concurrent.ConcurrentHashMap<Key,Object> corrupt=new java.util.concurrent.ConcurrentHashMap<>();corrupt.put(Key.ITEM_INVENTION_DATA,"unsupported");c.player.getInventory().getItem(0).setAttributes(corrupt);
                a.click(335,48,-1,-1,1);require(!a.trade().isOpen()&&!c.channel.isActive()&&a.amount(1511)==0,"unsupported metadata retires the invalid connection without transferring or throwing");
            }
        }
        System.out.println("Disposable trade profiles: "+directory);
    }
    private static void policyGuards() {
        require(!Native950Trade.eligible(null)&&!Native950Trade.eligible(new Item(-1,1))&&!Native950Trade.eligible(new Item(12179,1)),"null, missing and unnamed definitions refuse");
        require(!Native950Trade.eligible(new Item(1349,0))&&!Native950Trade.eligible(new Item(995,-1))&&!Native950Trade.eligible(new Item(1349,2)),"zero placeholders, negative counts and stacked nonstackable tools refuse");
        require(Native950Trade.eligible(new Item(556,Integer.MAX_VALUE)),"ordinary stack quantity retains full positive integer range");
        for(int id:new int[]{52312,30372,10033,29492,20937,13444,23097,12158,36393})require(!Native950Trade.eligible(new Item(id,1)),"special marker/template/untradeable policy refuses "+id);
        Item charged=new Item(1349,1);charged.setCharges(1);
        require(Native950ItemState.supported(charged)&&!Native950Trade.eligible(charged),"supported charged instance is still excluded from ordinary trade");
        Item augmented=new Item(4151,1);com.rs.game.player.actions.invention.InventionData state=new com.rs.game.player.actions.invention.InventionData(5.0);state.setOriginalItemId(4151);augmented.setInventionData(state);
        require(Native950ItemState.supported(augmented)&&!Native950Trade.eligible(augmented),"supported invention instance is excluded even on a tradable base");
        Item malformed=new Item(385,1);java.util.concurrent.ConcurrentHashMap<Key,Object> attributes=new java.util.concurrent.ConcurrentHashMap<>();attributes.put(Key.ITEM_INVENTION_DATA,"bad");malformed.setAttributes(attributes);
        require(!Native950Trade.eligible(malformed),"malformed instance state refuses without throwing");
        com.rs.cache.loaders.ItemDefinitions base=Native950CacheItems.definition(1349);boolean flag=base.unnoted;int certificate=base.certId;
        try {
            base.unnoted=false;require(!Native950Trade.eligible(new Item(1349,1))&&!Native950Trade.eligible(new Item(1350,1)),"admission manifest cannot bypass lost positive flag on base or its note");
            base.unnoted=flag;base.certId=386;require(!Native950Trade.eligible(new Item(1350,1)),"certificate cannot bypass changed reciprocal link");
        }finally{base.unnoted=flag;base.certId=certificate;}
        require(Native950Trade.eligible(new Item(1349,1))&&Native950Trade.eligible(new Item(1350,1)),"restored exact base and note retain eligibility");
    }
    private static void ordinaryFamilies(Fixture a,Fixture b)throws Exception {
        a.clear();b.clear();
        // Actual950 identities include the remapped Rune platebody and its non-adjacent note.
        int[] ids={1349,1350,556,385,386,2434,2435,4151,45543,1128,1779,1777,1733,12183,249,5291,1751,2363};
        int[] quantities={1,3,200,1,9,1,5,1,1,2,1,1,1,500,1,20,1,1};
        for(int i=0;i<ids.length;i++)a.give(i,ids[i],quantities[i]);
        int[] denied={23097,12158,29492,29494,13444,20937,36393,1127};
        for(int i=0;i<denied.length;i++)a.give(ids.length+i,denied[i],1);
        b.give(0,995,37);open(a,b);
        a.click(336,0,0,1349,1);require(a.offered(0)==1,"ordinary current Iron hatchet must be offerable beyond the legacy29 identities");
        a.click(335,27,-1,-1,1);b.click(336,0,0,995,4);
        for(int i=0;i<ids.length;i++)require(a.offered(i)==quantities[i],"Offer-All includes exact ordinary current item "+ids[i]);
        for(int i=0;i<denied.length;i++){a.click(336,0,ids.length+i,denied[i],4);require(a.offered(ids.length+i)==0,"direct and Offer-All refuse quest/charm/bond/lent/bound/augmented/obsolete/null item "+denied[i]);}
        tick(a,b,3);first(a,b);require(a.confirm()&&b.confirm(),"ordinary family offers reach actual confirmation UI");
        tick(a,b,3);a.click(334,44,-1,-1,1);b.click(334,44,-1,-1,1);
        require(!a.trade().isOpen()&&!b.trade().isOpen()&&a.amount(995)==0&&a.player.getMoneyPouchValue()==37&&b.amount(995)==0,"ordinary families complete bilateral atomic transfer (coins into the pouch, COINS64)");
        Native950Save left=a.store.load("trade-a"),right=b.store.load("trade-b");
        for(int i=0;i<ids.length;i++)require(a.amount(ids[i])==0&&b.amount(ids[i])==quantities[i]&&amount(left,ids[i])==0&&amount(right,ids[i])==quantities[i],"ordinary family live and both durable save quantities "+ids[i]);
        for(int id:denied)require(a.amount(id)==1&&b.amount(id)==0&&amount(left,id)==1&&amount(right,id)==0,"refused identity remains with original owner on disk "+id);
        a.click(334,44,-1,-1,1);b.click(334,44,-1,-1,1);
        require(a.player.getMoneyPouchValue()==37&&b.amount(1349)==1,"ordinary family confirmation replay cannot duplicate transfer");
        a.clear();b.clear();a.give(0,4151,1);open(a,b);a.click(336,0,0,4151,1);
        com.rs.game.player.actions.invention.InventionData changed=new com.rs.game.player.actions.invention.InventionData(7.0);changed.setOriginalItemId(4151);a.player.getInventory().getItem(0).setInventionData(changed);
        b.click(335,48,-1,-1,1);require(!a.trade().isOpen()&&a.amount(4151)==1&&b.amount(4151)==0,"new ordinary equipment cannot transfer after nested instance state changes");

    }
    private static void frame(Native950Frames encoder,Fixture a,Fixture b){List<Player> players=Arrays.asList(a.player,b.player);encoder.beginFrames(players);
        for(Fixture f:new Fixture[]{a,b}){encoder.encode(new Native950Frames.Frame(f.player,f.channel,players,Collections.emptyList(),null,false,5,f.player.getX(),f.player.getY(),0));f.drain();f.player.resetMasks();}}
    private static void tick(Fixture a,Fixture b,int n){for(int i=0;i<n;i++){a.input.beginTick();b.input.beginTick();a.drain();b.drain();}}
    private static void open(Fixture a,Fixture b){a.request(b.player.getIndex());b.request(a.player.getIndex());a.drain();b.drain();require(a.trade().isOpen()&&b.trade().isOpen(),"mutual actual slot4 requests open both trade screens");}
    private static void first(Fixture a,Fixture b){a.click(335,48,-1,-1,1);b.click(335,48,-1,-1,1);}
    private static int amount(Native950Save save,int id){int n=0;for(int i=0;i<28;i++)if(save.inventoryIds()[i]==id)n+=save.inventoryAmounts()[i];return n;}
    private static Object field(Object owner,String name){try{java.lang.reflect.Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}catch(Exception e){throw new AssertionError(e);}}
    private static void policy(Player p,Controller c)throws Exception {java.lang.reflect.Field f=p.getControlerManager().getClass().getDeclaredField("controler");f.setAccessible(true);f.set(p.getControlerManager(),c);f=p.getControlerManager().getClass().getDeclaredField("inited");f.setAccessible(true);f.setBoolean(p.getControlerManager(),c!=null);if(c!=null)c.setPlayer(p);}
    private static final class LockingPolicy extends Controller {boolean called;public void start(){}@Override public boolean canAddInventoryItem(int id,int amount){called=true;player.lock();return true;}}
    private static final class Fixture implements AutoCloseable,Native950TradePersistence.Endpoint {
        final Native950Isaac clientCipher=new Native950Isaac(new int[]{9,5,0,2}),cipher=new Native950Isaac(new int[]{59,55,50,52});
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(new int[]{9,5,0,2}),new Native950Isaac(new int[]{59,55,50,52}),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player player;final Native950Interactions input;final Native950SaveStore store;
        boolean frozen,failed,playerOption,script150,script695;
        Fixture(String name,int index,Path directory,Native950Frames encoder)throws Exception{
            store=new Native950SaveStore(directory);player=Player.createNative950(name,new WorldTile(3217+index,3258,0),channel);player.setActive(true);player.setRunning(true);
            Native950World.installVarpSink(player);World.addNative950Player(player,index);World.updateEntityRegion(player);player.loadMapRegions();player.setClientHasLoadedMapRegion();player.processMovement();player.resetMasks();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);input.attachTrade(encoder);
            Native950TradePersistence.bind(player,this);input.bootstrap();drain();for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,null);
        }
        Native950Trade trade(){return (Native950Trade)field(input,"trade");}
        boolean confirm(){return player.getInterfaceManager().getInterfaceParentId(334)==(1477<<16|736);}
        int offered(int slot){Object deal=field(trade(),"deal");if(deal==null)return 0;return ((int[])field(deal,field(deal,"a")==trade()?"qa":"qb"))[slot];}
        void clear(){input.walking();player.resetWalkSteps();player.resetMasks();for(int i=0;i<28;i++)player.getInventory().items.set(i,null);}
        void give(int slot,int id,int amount){player.getInventory().items.set(slot,new Item(id,amount));}
        int amount(int id){return player.getInventory().items.getNumberOf(id);}
        void request(int index){ByteBuf p=Unpooled.buffer(4);p.writeByte((39+clientCipher.getAsInt())&255);p.writeShortLE(index);p.writeByte(128);send(p);}
        void click(int face,int component,int slot,int item,int option){int[] opcodes={18,122,89,100,81,126,49,66,31,59};int hash=face<<16|component;ByteBuf p=Unpooled.buffer(10);p.writeByte((opcodes[option-1]+clientCipher.getAsInt())&255);p.writeMedium(item);p.writeByte(hash>>>16);p.writeByte(hash>>>24);p.writeByte(hash);p.writeByte(hash>>>8);p.writeShort(slot);send(p);}
        void quantity(long count){ByteBuf p=Unpooled.buffer(9);p.writeByte((120+clientCipher.getAsInt())&255);p.writeLong(count);send(p);}
        void pause(){ByteBuf p=Unpooled.buffer(1);p.writeByte((11+clientCipher.getAsInt())&255);send(p);}
        void closeEcho(){ByteBuf p=Unpooled.buffer(1);p.writeByte((5+clientCipher.getAsInt())&255);send(p);}
        void send(ByteBuf bytes){channel.writeInbound(bytes);channel.runPendingTasks();require(transport.drainActions(input::handle)==1,"encrypted trade action reaches actual router");inputs++;drain();}
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{
            require(message instanceof ByteBuf,"all outgoing transport messages are bytes");ByteBuf bytes=(ByteBuf)message;
            while(bytes.isReadable()){int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;if(opcode>=128)opcode=(opcode-128)<<8|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                Native950Protocol.ServerPacket kind=null;for(Native950Protocol.ServerPacket p:Native950Protocol.ServerPacket.values())if(p.opcode()==opcode){kind=p;break;}require(kind!=null,"known outgoing opcode "+opcode);
                int size=kind.size();if(size==-1)size=bytes.readUnsignedByte();else if(size==-2)size=bytes.readUnsignedShort();require(size>=0&&size<=bytes.readableBytes(),"valid independent frame length");
                byte[] body=new byte[size];bytes.readBytes(body);frames++;
                if(opcode==99){require(Arrays.equals(body,new byte[]{(byte)128,'T','r','a','d','e',' ','w','i','t','h',0,(byte)252,(byte)255,127}),"literal real slot4 player-option payload");playerOption=true;}
                if(kind==Native950Protocol.ServerPacket.RUNCLIENTSCRIPT){ByteBuf p=Unpooled.wrappedBuffer(body);try{int end=0;while(body[end]!=0)end++;String signature=new String(body,0,end,StandardCharsets.US_ASCII);int id=p.getInt(size-4);
                    if(id==150){require(signature.equals("iiiiiisssssssssi"),"current script150 argument signature");script150=true;}if(id==695){require(signature.equals("iiiiiisssssssss"),"current script695 argument signature");script695=true;}
                }finally{p.release();}}
            }
        }finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"transport remains valid");}
        public Player player(){return player;}public Native950SaveStore store(){return store;}public boolean ready(){return !failed&&!frozen&&player.isActive()&&channel.isActive();}
        public Native950Save capture(){Native950Save base=Native950Skilling.containers(player).saveSnapshot(player.getUsername(),player.getX(),player.getY(),player.getPlane());return Native950PlayerBinder.capture(player,base,0L);}
        public void freeze(){frozen=true;}public void committed(Native950Save save){frozen=false;}public void failed(Throwable e){failed=true;player.setActive(false);channel.close();}
        public void close(){input.close();Native950TradePersistence.unbind(player,this);Native950World.getInstance().frames().release(player);World.removeNative950Player(player);channel.finishAndReleaseAll();}
    }
}
