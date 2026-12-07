package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Current cache, real encrypted grid inputs, bit31 payloads and session-owned playback. */
public final class Native950AbilitiesAcceptance {
    private static int checks,frames,actions;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950AbilitiesAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Abilities.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(90,TimeUnit.SECONDS);
        System.out.println("PASS ability UI: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded encrypted frames; Anticipation, exact9% gain, cooldown, immunity, ownership and legacy refill isolation");
    }
    private static void run(){
        try(Fixture f=new Fixture()) {
            Native950Abilities.bootstrap(f.player);f.drain();
            check(f.player.getInterfaceManager().getInterfaceParentId(1449)==((1477<<16)|269),"authored Defence book mount");
            check(Native950Abilities.adrenaline(f.player)==0&&Integer.valueOf(0).equals(f.varp(679)),"adrenaline starts at0 on the actual wire");
            f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307));
            int sequence=Native950Abilities.animation(f.player);check(sequence>=0,"current bronze2h profile has authored Anticipation sequence");
            f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"level1 cannot cast level3 ability");
            f.player.getSkills().setXp(com.rs.game.player.Skills.DEFENCE,com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.DEFENCE,99));
            f.player.getSkills().set(com.rs.game.player.Skills.DEFENCE,99);
            f.click(1449,1,1,-1,1);
            check(Native950Abilities.adrenaline(f.player)==90&&Integer.valueOf(90).equals(f.varp(679)),"current basic gain is90/1000, not historic80");
            check(f.player.getNextAnimation()!=null&&f.player.getNextAnimation().getIds()[0]==sequence,"authored ability animation entered native update state");
            long refused=Native950EntityMasks.refusals();
            byte[] mask=com.rs.network.protocol.modern950.Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(f.player).build());
            check(Native950EntityMasks.refusals()==refused&&(mask[0]&8)!=0,"real native animation mask accepts authored sequence");
            for(int i=0;i<4;i++)check(((u(mask[mask.length-9+i*2])<<8)|u(mask[mask.length-8+i*2]))==sequence,"four encoded sequence slots");
            check(Native950Abilities.incoming(f.player,101)==90&&Native950Abilities.incoming(f.player,1)==0,"10percent integer floor after prayer");
            check(Native950Abilities.incoming(f.player,0)==0&&Native950Abilities.incoming(f.player,-1)==-1,"nonpositive damage preserved");
            check(f.player.isStunImmune(),"real Entity stun gate consults native effect");
            f.player.addStunDelay(10000,false);check(!f.player.isStunned(),"active Anticipation prevents real stun application");
            f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==90,"cooldown stops duplicate ability gain");
            f.output.clear();f.player.getCombatDefinitions().setSpecialAttackPercentage(75);f.drain();
            check(Native950Abilities.adrenaline(f.player)==750&&Integer.valueOf(750).equals(f.varp(679)),"explicit percentage setter assigns the native owner in tenths");
            check(f.player.getCombatDefinitions().getSpecialAttackPercentage()==75,"percentage getter reads the same native owner");
            f.output.clear();f.player.getCombatDefinitions().refreshSpecialAttackPercentage();f.drain();
            check(Integer.valueOf(750).equals(f.varp(679)),"explicit refresh emits the owned current value");
            f.output.clear();f.player.getCombatDefinitions().restoreSpecialAttack();f.player.getCombatDefinitions().restoreSpecialAttack(99);f.drain();
            check(Native950Abilities.adrenaline(f.player)==750&&f.varp(679)==null,"automatic legacy refill cannot grant or overwrite owned adrenaline");
            f.player.getCombatDefinitions().setSpecialAttack(9);f.drain();
            check(Native950Abilities.adrenaline(f.player)==90&&Native950Abilities.stunImmune(f.player),"explicit energy assignment preserves the active effect and cooldown");
            f.ticks(16);check(Native950Abilities.stunImmune(f.player),"effect remains through16 ticks");
            f.ticks(1);check(!Native950Abilities.stunImmune(f.player)&&Native950Abilities.incoming(f.player,101)==101,"effect expires at17 ticks,10.2seconds");
            check(Native950Abilities.remaining(f.player)==24,"41tick cooldown remains24 after17ticks");
            // Adrenaline (wiki): out of combat for 10 seconds, then 5% every 2 ticks. Anticipation activates the stance.
            check(Native950Abilities.adrenaline(f.player)==90&&Native950Abilities.idleTicks(f.player)==17,"combat stance holds adrenaline through the 17th idle tick");
            f.ticks(1);check(Native950Abilities.adrenaline(f.player)==40&&Integer.valueOf(40).equals(f.varp(679)),"first 5percent drain lands on the 18th idle tick and reaches the wire");
            f.ticks(1);check(Native950Abilities.adrenaline(f.player)==40,"drain repeats every second tick, not every tick");
            f.ticks(1);check(Native950Abilities.adrenaline(f.player)==0&&Integer.valueOf(0).equals(f.varp(679)),"drained to zero on the 20th idle tick");
            f.ticks(20);f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"tick40 still recharging");
            f.ticks(1);f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==90,"tick41 permits next9percent gain");
            f.ticks(41);Native950Abilities.setAdrenaline(f.player,950);f.click(1449,1,1,-1,1);
            check(Native950Abilities.adrenaline(f.player)==1000&&Integer.valueOf(1000).equals(f.varp(679)),"adrenaline saturates at100percent");
            // Defence row2 is the registered Freedom ability, not a forged row.
            check(com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(6736).getIntValue(2)==14711
                    &&Native950AbilityBook.byRow(3,2)!=null,"current Defence row2 is a supported ability");
            check(!com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(6736).getValues().containsKey(99L)
                    &&Native950AbilityBook.byRow(3,99)==null,"negative Defence row99 is absent from cache and registry");
            for(int[] invalid:new int[][]{{1449,0,1,-1,1},{1449,1,99,-1,1},{1449,1,1,995,1},{1449,1,1,-1,2},{1449,1,-1,-1,1},{1449,1,264,-1,1},{1880,1,1,-1,1}}){
                Native950Abilities.reset(f.player);f.click(invalid[0],invalid[1],invalid[2],invalid[3],invalid[4]);
                check(Native950Abilities.adrenaline(f.player)==0,"forged/closed row cannot activate");
            }
            for(int mutation=0;mutation<3;mutation++) {
                final int mode=mutation;Native950Abilities.reset(f.player);
                f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){
                    public void start() { }
                    public boolean processButtonClick(int face,int component,int slot,int item,int packet){
                        if(mode==0)player.lock();else if(mode==1)Native950Abilities.attach(player);else player.getSkills().set(com.rs.game.player.Skills.DEFENCE,1);
                        return true;
                    }
                });
                f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0&&!Native950Abilities.stunImmune(f.player),"controller mutation revalidated before commit");
                f.player.getControlerManager().forceStop();f.player.unlock();f.player.getSkills().set(com.rs.game.player.Skills.DEFENCE,99);
            }
            Native950Abilities.reset(f.player);f.player.lock();f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"locked player cannot activate");f.player.unlock();
            f.player.setActive(false);f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"inactive player cannot activate");f.player.setActive(true);
            f.player.getInterfaceManager().registerNativeOpen(590,1477,269);f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"replaced sidebar cannot accept stale click");
            Native950Abilities.bootstrap(f.player);f.player.getEquipment().getItems().set(3,null);f.click(1449,1,1,-1,1);
            check(Native950Abilities.adrenaline(f.player)==0,"missing authored weapon animation fails closed");f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307));
            f.player.getInterfaceManager().registerNativeOpen(1880,1448,3);Native950Abilities.opened(f.player,2,5);f.drain();
            f.click(1880,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==90,"Powers Defence grid reaches same authoritative ability");
            f.player.setHitpoints(0);check(!f.player.isStunImmune()&&Native950Abilities.incoming(f.player,100)==100,"death cancels immunity before nexttick");
            f.ticks(1);check(Native950Abilities.adrenaline(f.player)==0,"death tick resets energy and timers");f.player.setHitpoints(1000);
            f.player.setStunDelay(com.rs.utils.Utils.currentTimeMillis()+10000);f.click(1880,1,1,-1,1);
            check(Native950Abilities.adrenaline(f.player)==0,"Anticipation cannot remove an existingstun");f.player.setStunDelay(0);
            Native950Abilities.closed(f.player,2,5);f.click(1880,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"closed Powers page rejects late input");
            f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==90,"sidebar remains independent of closed Powers page");
            f.player.getCombatDefinitions().resetSpecialAttack();check(Native950Abilities.adrenaline(f.player)==0&&!Native950Abilities.stunImmune(f.player),"native reset clears effect and energy");
            combat(f);
            Native950Abilities.close(f.player);f.click(1449,1,1,-1,1);check(Native950Abilities.adrenaline(f.player)==0,"retired session cannot dispatch");
        }
    }
    private static void combat(Fixture f){
        Native950Abilities.reset(f.player);f.player.getPrayer().closeAllPrayers();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        com.rs.game.npc.NPC npc=null;Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
            public boolean accurate(long attack,long defence){return true;}public int damage(int maximum){return maximum;}
        });
        try {
            WorldTile home=new WorldTile(3258,3235,0);Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
            check(profile!=null,"real current goblin combat profile");
            npc=com.rs.game.npc.NPC.createNative950(12353,home,profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            WorldTile adjacent=null;
            for(int[] delta:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                WorldTile tile=new WorldTile(home.getX()+delta[0],home.getY()+delta[1],0);
                if(World.isFloorFree(0,tile.getX(),tile.getY(),1)){f.player.setLocation(tile);World.updateEntityRegion(f.player);
                    if(Native950MeleeReach.canReachAdjacent(f.player,npc)){adjacent=tile;break;}}
            }
            check(adjacent!=null,"actual clear adjacent combat tile");f.player.setHitpoints(1000);f.player.setNextWorldTile(null);f.player.resetMasks();
            f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307));combat.attach(f.player);combat.register(npc);
            check(combat.supports(npc)&&combat.attack(f.player,npc)==null,"actual native encounter accepts target");
            if(f.player.getCombatDefinitions().isAutoRetaliate())f.player.getCombatDefinitions().switchAutoRelatie();
            f.click(1449,1,1,-1,1);check(Native950Abilities.stunImmune(f.player),"encrypted cast before NPC swing");
            boolean reduced=false,ordinary=false;
            // combat2: read the unit off the profile instead of re-implementing the classic old-HP
            // chain inline. Goblin 12353 is now an exact-max-hit row (the cache's own 40 life
            // points), so hard-coding scaleDamageForValthyron(maxHit/10) predicts the wrong hit.
            int maximum=profile.exactMaxHit?profile.maxHit
                    :com.rs.game.player.combat.rs2.Rs2CombatFormula.scaleDamageForValthyron(profile.maxHit/10);
            for(int i=0;i<24;i++){
                f.player.resetMasks();npc.resetMasks();Native950Abilities.tick(f.player);
                combat.beforeMovement();f.player.processMovement();npc.processNative950Movement();combat.afterMovement();
                for(com.rs.game.Hit hit:f.player.getNextHits())if(hit.getSource()==npc){
                    boolean active=Native950Abilities.stunImmune(f.player);int expected=active?maximum*9/10:maximum;
                    check(hit.getDamage()==expected,"real NPC hit applies Anticipation only during active duration");
                    if(active)reduced=true;else ordinary=true;
                }
                // Shared three-tick ability gate delays the first ordinary swing. Let that
                // swing establish NPC retaliation, then stop only the player's attack action.
                if(i<2)check(npc.getNextHits().isEmpty(),"Anticipation respects the shared three-tick activation gate");
                for(com.rs.game.Hit hit:npc.getNextHits())if(hit.getSource()==f.player){combat.cancelAttack(f.player);break;}
            }
            check(reduced&&ordinary,"real combat observed reduced and expired NPC hits");f.drain();
        }finally{combat.detach(f.player);if(npc!=null)World.removeNative950Npc(npc);}
    }
    private static final class Frame {
        final ServerPacket type;final byte[] body;
        Frame(ServerPacket t,byte[] b){type=t;body=b;}
    }
    private static final class Fixture implements AutoCloseable {
        final int[] incoming={3,5,7,11},outgoing={53,55,57,61};
        final Native950Isaac client=new Native950Isaac(incoming),server=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final List<Frame> output=new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;
        Fixture(){
            player=Player.createNative950("abilityprobe",new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(false);Native950World.installVarpSink(player);
            World.addNative950Player(player,1);World.updateEntityRegion(player);
            player.loadMapRegions();player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            Native950Abilities.attach(player);drain();output.clear();
        }
        void ticks(int count){for(int i=0;i<count;i++)Native950Abilities.tick(player);drain();}
        void click(int face,int component,int slot,int item,int option){
            output.clear();int hash=(face<<16)|component;
            ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+client.getAsInt())&255);
            b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        void send(ByteBuf b){
            channel.writeInbound(b);channel.runPendingTasks();
            check(transport.drainActions(action->{actions++;
                input.handle(action);
            })==1,"one action crosses encrypted transport");drain();
        }
        Integer varp(int id) {
            Integer value=null;
            for(Frame f:output)if(f.type==ServerPacket.VARP_LARGE) {
                byte[] b=f.body;int actual=((u(b[0])-128)&255)|(u(b[1])<<8);
                if(actual==id)value=(u(b[2])<<8)|u(b[3])|(u(b[4])<<24)|(u(b[5])<<16);
            }
            return value;
        }
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                check(message instanceof ByteBuf,"transport encoded bytes");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){
                    int opcode=(b.readUnsignedByte()-server.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-server.getAsInt())&255);
                    ServerPacket type=null;for(ServerPacket t:ServerPacket.values())if(t.opcode()==opcode){type=t;break;}
                    check(type!=null,"known encrypted opcode");int size=type.size();if(size==-1)size=b.readUnsignedByte();else if(size==-2)size=b.readUnsignedShort();
                    check(size>=0&&size<=b.readableBytes(),"native frame boundary");byte[] body=new byte[size];b.readBytes(body);output.add(new Frame(type,body));frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();check(transport.terminalFailure()==null,"transport has no terminal failure");
        }
        public void close(){Native950Abilities.close(player);input.close();World.removeNative950Player(player);channel.finishAndReleaseAll();}
    }
    private static int u(byte b){return b&255;}
    private static int be(byte[] b,int o){return(u(b[o])<<24)|(u(b[o+1])<<16)|(u(b[o+2])<<8)|u(b[o+3]);}
}
