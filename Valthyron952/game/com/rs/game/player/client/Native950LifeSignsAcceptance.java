package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.*;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual cache/session/combat, encrypted item inputs and independently decoded output; disposable saves only. */
public final class Native950LifeSignsAcceptance {
    private static int checks,inputs,frames;
    private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950LifeSignsAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950LifeSigns.verify();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native life signs: "+checks+" checks; "+inputs+" encrypted inputs; "+frames+" independently decoded frames; actual cache/session/melee death and disposable full-save relogin");
        System.out.println("LIMIT: no client rendering; only the native combat death boundary; no resurrection animation, timed binding, buff timer, Death variants or unlock modifiers.");
    }
    private static void run()throws Exception {
        Path directory=Files.createTempDirectory("950-life-acceptance-");long deadline;
        try(Fixture f=new Fixture("life-rescue",directory)) {
            Player p=f.player;
            p.getInventory().items.set(0,new Item(29290,1));p.getInventory().items.set(1,new Item(29292,1));p.getInventory().items.set(2,new Item(29292,1));
            p.getInventory().items.set(3,new Item(995,12345));p.getBank().bankTabs=new Item[][]{{new Item(1511,42)}};p.setMoneyPouchValue(98765);
            Native950FeatureState.put(p,30,new byte[]{1,3,5});Native950FeatureState.put(p,12,new byte[]{1,1,0,0});
            f.session.tickInput();f.drain();f.click(1473,5,0,29290,3);require(f.message("signs and portents of life are ready"),"actual backpack Check cooldown routes");
            f.click(1473,5,0,29290,2);require(p.getEquipment().getItems().get(17)!=null&&p.getEquipment().getItems().get(17).getId()==29290,"actual Wear input equips current sign in pocket slot");
            require(p.getInventory().getItem(0)==null,"Wear transferred the exact backpack slot");
            p.getEquipment().getItems().set(3,new Item(1307,1));p.getEquipment().getItems().set(0,new Item(1155,1));
            p.getSkills().setXp(Skills.DEFENCE,Skills.getXPForLevel(Skills.DEFENCE,99));p.getSkills().setLevelWithoutRefresh(Skills.DEFENCE,99);
            p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS,13);Native950MeleeGear.refreshLifeBonus(p);
            require(p.getMaxHitpoints()>130,"actual current tank helmet contributes maximum life points");
            f.click(1449,1,1,-1,1);require(Native950Abilities.stunImmune(p)&&Native950Abilities.remaining(p)>0,"actual Anticipation cast before rescue");
            int abilityCooldown=Native950Abilities.remaining(p);Native950Abilities.setAdrenaline(p,650);
            prayer(p);int prayerPoints=p.getPrayer().getPrayerpoints();
            Native950DeathLedger.acknowledge(p);p.setCreationDate(com.rs.utils.Utils.currentTimeMillis()-200L*3600000);
            byte[] escrow=Native950FeatureState.stored(p).get(2);int maximum=p.getMaxHitpoints();long before=com.rs.utils.Utils.currentTimeMillis();
            int rescueTicks=lethal(f);
            require(p.getHitpoints()==Math.max(1,maximum/4),"rescue restores quarter of current boosted and equipment maximum");
            require(p.getEquipment().getItems().get(17)==null,"one equipped sign consumed");
            require(p.getInventory().getItem(1).getId()==29292&&p.getInventory().getItem(2).getId()==29292,"both backpack portents preserved by sign priority");
            require(p.getPrayer().hasPrayersOn()&&p.getPrayer().getPrayerpoints()==prayerPoints,"rescue preserves active prayer and points");
            require(p.getSkills().getLevel(Skills.HITPOINTS)==13,"rescue preserves Constitution boost");
            require(Native950Abilities.adrenaline(p)==0&&!Native950Abilities.stunImmune(p)&&Native950Abilities.remaining(p)==abilityCooldown-rescueTicks&&Native950Abilities.remaining(p)>0,"rescue removes energy and effect while preserving the naturally elapsed recharge");
            require(Arrays.equals(escrow,Native950FeatureState.stored(p).get(2))&&Native950DeathLedger.rows(p).isEmpty(),"rescue never enters death escrow");
            require(!p.isLocked()&&p.getNextWorldTile()==null,"rescue never schedules normal death return");
            deadline=Native950LifeSigns.decode(Native950FeatureState.stored(p).get(16));
            require(deadline>=before+3600000&&deadline<=com.rs.utils.Utils.currentTimeMillis()+3600000,"one-hour absolute deadline");
            require(!Native950LifeSigns.revive(p)&&p.getInventory().getItem(1)!=null,"same event cannot consume twice");
            long refused=Native950EntityMasks.refusals();f.frame();require(Native950EntityMasks.refusals()==refused,"damage and restored health bar use admitted current player masks");
            f.click(1473,5,1,29292,3);require(f.message("will be ready in"),"encrypted cooldown check reports live shared timer");
            require(p.getInventory().getItem(3).getAmount()==12345&&p.getMoneyPouchValue()==98765,"rescue leaves economy untouched");
        }
        Native950Save saved=new Native950SaveStore(directory).load("life-rescue");
        require(saved!=null&&Native950LifeSigns.decode(saved.skillProgress().features().get(16))==deadline,"session close persisted life cooldown in full save");
        require(saved.inventoryAmounts()[3]==12345&&saved.bankAmounts()[0]==42&&saved.equipmentIds()[17]==-1,"single consumed item and unrelated containers persisted together");
        require(Arrays.equals(saved.skillProgress().features().get(30),new byte[]{1,3,5})&&Arrays.equals(saved.skillProgress().features().get(12),new byte[]{1,1,0,0}),"unknown and optional tutorial features survive save");
        try(Fixture f=new Fixture("life-rescue",directory)) {
            Player p=f.player;require(p.getMoneyPouchValue()==98765,"money pouch survives resurrection relogin");
            require(Native950LifeSigns.decode(Native950FeatureState.stored(p).get(16))==deadline,"relogin does not reset cooldown");
            Item first=p.getInventory().getItem(1),second=p.getInventory().getItem(2);p.setHitpoints(0);
            require(!Native950LifeSigns.revive(p,deadline-1)&&p.getInventory().getItem(1)==first,"one millisecond before expiry refuses without item mutation");
            require(Native950LifeSigns.revive(p,deadline)&&p.getInventory().getItem(1)==null&&p.getInventory().getItem(2)==second,"exact expiry consumes only first backpack portent");
            require(p.getHitpoints()==Math.max(1,p.getMaxHitpoints()/4),"portent uses current maximum");
            require(Native950LifeSigns.decode(Native950FeatureState.stored(p).get(16))==deadline+3600000,"portent renews same persisted family cooldown");
            // Restore a real future timestamp: the second real lethal hit must take ordinary death.
            Native950FeatureState.put(p,16,Native950LifeSigns.encode(com.rs.utils.Utils.currentTimeMillis()+3600000));p.getPrayer().closeAllPrayers();
            lethal(f);require(p.isDead()&&p.isLocked(),"next actual lethal combat hit during cooldown follows normal death");
        }
        try(Fixture f=new Fixture("life-fails",directory)) {
            Player p=f.player;Item item=new Item(29292,1);p.getInventory().items.set(0,item);p.setHitpoints(0);
            Native950FeatureState original=Native950FeatureState.stored(p);
            Native950FeatureState.put(p,16,new byte[]{99});require(!Native950LifeSigns.revive(p,1000)&&p.getInventory().getItem(0)==item,"corrupt cooldown fails closed");
            original.restore(p);bounded(0).restore(p);
            require(!Native950LifeSigns.revive(p,1000)&&p.getInventory().getItem(0)==item&&p.getHitpoints()==0,"full feature record cannot consume item before durable cooldown insertion");original.restore(p);
            for(int live=1;live<=3;live++) {
                Native950FeatureState near=bounded(16);near.restore(p);
                // The old stored-only preflight accepts this cooldown but omits live preference bytes.
                near.with(16,Native950LifeSigns.encode(3601000));
                p.getBank().restoreNativePlaceholders((live&1)!=0);
                Native950QuestIngredients.restore(p,(live&2)!=0?new int[]{1,7}:new int[]{0,0});
                require(!Native950LifeSigns.revive(p,1000),"near-capacity state includes live bank/mill preferences before consumption");
                require(p.getInventory().getItem(0)==item&&p.getHitpoints()==0&&Native950FeatureState.stored(p)==near,"refused full capture preserves item, HP and stored snapshot");
                require(p.getBank().isLeavePlaceHolders()==((live&1)!=0)&&Native950QuestIngredients.snapshot(p)[1]==((live&2)!=0?7:0),"refused full capture preserves live preferences");
            }
            original.restore(p);
            p.setCanPvp(true);require(!Native950LifeSigns.revive(p,1000),"PvP refuses");p.setCanPvp(false);
            p.setNextWorldTile(new WorldTile(3217,3258,0));require(!Native950LifeSigns.revive(p,1000),"pending teleport refuses");p.setNextWorldTile(null);
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}});
            require(!Native950LifeSigns.revive(p,1000),"unverified controller refuses");p.getControlerManager().forceStop();
            p.setLocation(Native950Dungeoneering.entry(0));
            require(!Native950LifeSigns.revive(p,1000),"reserved dungeon death refuses");p.setLocation(new WorldTile(3218,3258,0));
            Native950DeathLedger.binding(p,false);require(!Native950LifeSigns.revive(p,1000),"nondurable session refuses");Native950DeathLedger.binding(p,true);
            Native950Skilling.detach(p);require(!Native950LifeSigns.revive(p,1000),"retired container owner refuses");
            require(p.getInventory().getItem(0)==item&&Native950FeatureState.stored(p).get(16)==null,"all lifecycle refusals preserve item and absent cooldown");
            p.setHitpoints(100);
        }
        try(Fixture f=new Fixture("life-bound",directory)) {
            Player p=f.player;p.getInventory().items.set(0,new Item(29292,1));p.setHitpoints(0);
            bounded(30).restore(p);
            p.getBank().restoreNativePlaceholders(true);Native950QuestIngredients.restore(p,new int[]{1,7});
            require(Native950LifeSigns.revive(p,1000),"complete captured state exactly at capacity can rescue");
            require(p.getInventory().getItem(0)==null&&p.getBank().isLeavePlaceHolders()&&Native950QuestIngredients.snapshot(p)[1]==7,"successful commit consumes one item and preserves live preferences");
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();Native950FeatureState.capture(p).encode(new java.io.DataOutputStream(bytes));
            require(bytes.size()==Native950FeatureState.MAX_BYTES,"post-rescue checkpoint capture fits exact total feature cap");
        }
        Native950Save bounded=new Native950SaveStore(directory).load("life-bound");
        require(bounded.inventoryIds()[0]==-1&&Native950LifeSigns.decode(bounded.skillProgress().features().get(16))==3601000,"near-capacity rescue saves item consumption and cooldown together");
        require(Arrays.equals(bounded.skillProgress().features().get(1),new byte[]{1,7})&&Arrays.equals(bounded.skillProgress().features().get(3),new byte[]{1}),"full save contains captured live mill and bank preference fields");
    }
    /** Fill the current envelope using unknown forward-compatible fields; no historical cap assumptions. */
    private static Native950FeatureState bounded(int spare) {
        Native950FeatureState state=Native950FeatureState.EMPTY;
        int remaining=Native950FeatureState.MAX_BYTES-8-spare,tag=1000;
        while(remaining>0){
            if(remaining<6)throw new AssertionError("Cannot pad feature envelope");
            int length=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6);
            state=state.with(tag++,new byte[length]);remaining-=length+6;
        }
        return state;
    }
    private static int lethal(Fixture f) {
        Player p=f.player;NPC npc=null;Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
            // combat2: roll the creature's maximum rather than a flat 1. Goblin 12353's max hit is
            // now the cache's own 40 life points (4 engine HP) rolled exactly, instead of an
            // authored 16 put through the classic old-HP chain that multiplied by ten, so a flat 1
            // is halved to nothing by the protection prayer this fixture has on and no lethal mask
            // is ever queued. The hit is still capped to the player's one remaining HP below.
            public boolean accurate(long a,long b){return true;}public int damage(int maximum){return Math.max(maximum,0);}public double unit(){return 1;}
        });
        try {
            p.setLocation(new WorldTile(3217,3258,0));p.setNextWorldTile(null);p.resetMasks();World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
            npc=NPC.createNative950(12353,new WorldTile(3218,3258,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            combat.attach(p);combat.register(npc);require(combat.supports(npc),"current goblin profile supports real native combat");
            p.setHitpoints(1);require(combat.attack(p,npc)==null,"real combat attack admitted");
            // Anticipation now shares the three-tick activation gate. Advance the same ability
            // and combat phases as the world; do not bypass the gate or manufacture a death.
            int elapsed=0;boolean found=false;
            while(elapsed<8&&!found){
                p.resetMasks();npc.resetMasks();Native950Abilities.tick(p);
                combat.beforeMovement();combat.afterMovement();elapsed++;
                for(com.rs.game.Hit h:p.getNextHits())if(h.getSource()==npc&&h.getDamage()>0){
                    require(h.getDamage()==1,"real NPC damage exhausted the player's one pre-hit HP");found=true;
                }
            }
            f.drain();require(found,"actual positive lethal NPC damage mask queued within bounded real ticks");return elapsed;
        }finally {combat.detach(p);combat.clear();if(npc!=null)World.removeNative950Npc(npc);}
    }
    private static void prayer(Player p)throws Exception {
        java.lang.reflect.Field on=p.getPrayer().getClass().getDeclaredField("onPrayers");on.setAccessible(true);boolean[][] flags={new boolean[22],new boolean[38]};flags[0][0]=true;on.set(p.getPrayer(),flags);
        java.lang.reflect.Field count=p.getPrayer().getClass().getDeclaredField("onPrayersCount");count.setAccessible(true);count.setInt(p.getPrayer(),1);p.getPrayer().setPrayerpoints(990);p.getPrayer().refreshStaticPrayerBuffs();
    }
    private static final class Fixture implements AutoCloseable {
        final int[] seed={41,29,17,3};final Native950Isaac clientCipher=new Native950Isaac(seed),outCipher=new Native950Isaac(seed);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(seed),new Native950Isaac(seed),Thread.currentThread(),256,128);
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player player;final Native950Session session;final Native950EntityFrames encoder=new Native950EntityFrames();
        final List<byte[]> output=new ArrayList<>();boolean closed;
        Fixture(String name,Path directory)throws Exception {
            Native950SaveStore store=new Native950SaveStore(directory);Native950Save saved=store.load(name);
            player=Player.createNative950(name,new WorldTile(3217,3258,0),channel);World.addNative950Player(player,1);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            Native950World.SceneConfig scene=new Native950World.SceneConfig(player.getX(),player.getY(),0,1,5,0,0,0);
            session=new Native950Session(player,channel,transport,scene,new Native950Content(catalog,bank),store,saved,null);session.initialAppearance(null);
            for(Native950Packets.Packet packet:encoder.admit(player,scene,Collections.singletonList(player)))channel.write(packet);
            List<Native950Packets.Packet> bootstrap=Arrays.asList(Native950Packets.openTop(1477),Native950Packets.openSub(1477,104,1473,true),Native950Packets.openSub(1477,115,1462,true));
            Native950World.mirrorBootstrapInterfaces(player,bootstrap);for(Native950Packets.Packet packet:bootstrap)channel.write(packet);session.ready(encoder);drain();
        }
        void click(int face,int component,int slot,int item,int option){output.clear();int hash=face<<16|component;ByteBuf body=Unpooled.buffer(10);body.writeByte((new int[]{-1,18,122,89}[option]+clientCipher.getAsInt())&255);body.writeMedium(item);body.writeByte(hash>>>16);body.writeByte(hash>>>24);body.writeByte(hash);body.writeByte(hash>>>8);body.writeShort(slot);channel.writeInbound(body);channel.runPendingTasks();long before=session.snapshot().actionsDrained;session.tickInput();inputs++;require(session.snapshot().actionsDrained==before+1,"one actual session input decoded");drain();}
        boolean message(String part){for(byte[] bytes:output)if(new String(bytes,StandardCharsets.ISO_8859_1).contains(part))return true;return false;}
        void frame(){encoder.beginFrames(Collections.singletonList(player));session.tickFrame(encoder,Collections.emptyList(),Collections.singletonList(player));session.tickEnd();drain();}
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try {
            require(message instanceof ByteBuf,"encrypted output bytes");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()){int opcode=(b.readUnsignedByte()-outCipher.getAsInt())&255;if(opcode>=128)opcode=(opcode-128)<<8|((b.readUnsignedByte()-outCipher.getAsInt())&255);
                Native950Protocol.ServerPacket kind=null;for(Native950Protocol.ServerPacket k:Native950Protocol.ServerPacket.values())if(k.opcode()==opcode){kind=k;break;}require(kind!=null,"known current output opcode");
                int length=kind.size();if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();require(length>=0&&length<=b.readableBytes(),"exact encrypted frame boundary");byte[] body=new byte[length];b.readBytes(body);output.add(body);frames++;
            }
        }finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"transport remains synchronized");}
        public void close(){if(closed)return;closed=true;session.close();encoder.release(player);channel.finishAndReleaseAll();}
    }
}
