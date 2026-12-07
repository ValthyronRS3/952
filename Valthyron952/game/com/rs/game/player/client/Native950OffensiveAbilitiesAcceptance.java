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

/** Current cache, real ISAAC Punish book input and the actual world-thread damage phase. */
public final class Native950OffensiveAbilitiesAcceptance {
    private static int checks,frames,actions;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950OffensiveAbilitiesAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Abilities.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(90,TimeUnit.SECONDS);
        System.out.println("PASS Punish: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded encrypted frames; current damage, execute, cooldown, queue ownership, ordinary equipment and encrypted native hit/animation frames");
    }
    private static void run(){
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        try(Fixture f=new Fixture()){
            com.rs.game.npc.NPC npc=null;Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
                public boolean accurate(long a,long d){return false;}public int damage(int maximum){return 0;}public double unit(){return 1;}
            });
            try{
                WorldTile home=new WorldTile(3258,3235,0);Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
                check(profile!=null,"actual current-cache goblin profile");
                npc=com.rs.game.npc.NPC.createNative950(12353,home,profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
                boolean reached=false;
                for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile t=new WorldTile(home.getX()+d[0],home.getY()+d[1],0);
                    if(World.isFloorFree(0,t.getX(),t.getY(),1)){f.player.setLocation(t);World.updateEntityRegion(f.player);if(Native950MeleeReach.canReachAdjacent(f.player,npc)){reached=true;break;}}}
                check(reached,"authored collision allows adjacent combat");f.player.setNextWorldTile(null);f.player.resetMasks();f.player.setHitpoints(1000);
                f.player.getSkills().setXp(com.rs.game.player.Skills.ATTACK,com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.ATTACK,60));
                f.player.getSkills().set(com.rs.game.player.Skills.ATTACK,60);
                f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307));
                check(Native950OffensiveAbilities.equipmentAllowed(f.player),"plain bronze2h admitted");
                check(Native950OffensiveAbilities.animation(14930)==18563&&Native950OffensiveAbilities.animation(14922)==18560,"enum override and authored default both supported");
                f.initFrames();combat.attach(f.player);combat.register(npc);check(combat.attack(f.player,npc)==null,"real encounter admitted");
                f.click(1450,3,9,-1,1);check(!Native950OffensiveAbilities.pending(f.player),"unmounted Powers cannot queue");
                f.player.getInterfaceManager().registerNativeOpen(1450,1448,3);Native950Abilities.opened(f.player,2,1);f.drain();
                // Dive7 and Basic Attack100 are now registered. Keep genuinely absent rows as negative endpoints.
                check(Native950AbilityBook.byRow(1,7)!=null&&Native950AbilityBook.byRow(1,100)!=null,"Dive and Basic Attack are supported current rows");
                for(int row:new int[]{99,101})check(!com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(10147).getValues().containsKey((long)row)
                        &&Native950AbilityBook.byRow(1,row)==null,"negative melee row is absent from cache and registry: "+row);
                for(int[] invalid:new int[][]{{1450,1,9,-1,1},{1450,3,99,-1,1},{1450,3,101,-1,1},{1450,3,9,1307,1},{1450,3,9,-1,2}}){
                    f.click(invalid[0],invalid[1],invalid[2],invalid[3],invalid[4]);check(!Native950OffensiveAbilities.pending(f.player),"forged row/option/item cannot queue");}
                f.player.getSkills().set(com.rs.game.player.Skills.ATTACK,59);f.click(1450,3,9,-1,1);check(!Native950OffensiveAbilities.pending(f.player),"drained level rejects Punish");f.player.getSkills().set(com.rs.game.player.Skills.ATTACK,60);
                int hp=npc.getHitpoints();f.click(1450,3,9,-1,1);check(Native950OffensiveAbilities.pending(f.player)&&npc.getHitpoints()==hp&&Native950Abilities.adrenaline(f.player)==0,"input queues without damage or payment");
                f.click(1450,3,9,-1,1);step(f,combat,npc);
                check(Native950Abilities.adrenaline(f.player)==90&&Native950OffensiveAbilities.remaining(f.player)==40,"one cast gains exactly9percent and starts40ticks");
                check(npc.getNextHits().size()==1&&npc.getHitpoints()<hp,"queued ability commits one real native hit");
                check(f.player.getNextAnimation()!=null&&f.player.getNextAnimation().getIds()[0]==18563,"authored Punish18563 enters native animation state");
                check(Native950OffensiveAbilities.bloodlust(f.player)==1,"one Bloodlust per cast");
                int normal=hp-npc.getHitpoints();
                Native950MeleeLoadout gear=Native950MeleeLoadout.of(f.player);
                int expected=Native950OffensiveAbilities.damage(Native950OffensiveAbilities.baseDamage(1,5,0,true,0),gear.hitChance(gear.main,profile),1,1,1,hp,npc.getMaxHitpoints(),1);
                check(normal==expected,"actual engine hit matches current2026 base and full110-130percent roll");
                f.click(1450,3,9,-1,1);step(f,combat,npc);check(npc.getHitpoints()==hp-normal&&Native950Abilities.adrenaline(f.player)==90,"replay within global gate cannot add hit or energy");
                combat.stop(f.player);npc.setHitpoints(npc.getMaxHitpoints());idle(f,combat,npc,17);
                check(Native950Abilities.adrenaline(f.player)==90&&Native950Abilities.idleTicks(f.player)==17,"stopped encounter keeps the combat stance for 17 ticks");
                idle(f,combat,npc,1);check(Native950Abilities.adrenaline(f.player)==40,"out-of-combat drain begins on the 18th idle tick");
                idle(f,combat,npc,20);check(Native950OffensiveAbilities.remaining(f.player)==1,"tick39 still cooldown");
                check(Native950Abilities.adrenaline(f.player)==0,"drain emptied the bar 5percent per two ticks");
                check(combat.attack(f.player,npc)==null,"retarget same real NPC");f.click(1450,3,9,-1,1);check(!Native950OffensiveAbilities.pending(f.player),"early click refused");
                f.ticks(1);npc.setHitpoints(npc.getMaxHitpoints()/2-1);hp=npc.getHitpoints();f.click(1450,3,9,-1,1);step(f,combat,npc);
                int execute=hp-npc.getHitpoints();check(execute>normal*2&&Native950Abilities.adrenaline(f.player)==90,"below-half target receives2.5x execute on second eligible cast, generating 9percent from the drained bar");
                combat.stop(f.player);Native950Abilities.reset(f.player);idle(f,combat,npc,8);npc.setHitpoints(npc.getMaxHitpoints());combat.attack(f.player,npc);
                f.click(1450,3,9,-1,1);f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307));
                // r5: the cancelled cast still pays nothing, but the swing that replaces it is an
                // ordinary basic attack, which generates 9% of its own (RS3 wiki, Basic attacks), so the
                // bar is asserted against the session's own basic-attack count instead of a flat zero.
                markBar(f);step(f,combat,npc);
                check(onlyBasicAttacks(f)&&!Native950OffensiveAbilities.pending(f.player),"equal-id replacement weapon cancels pending cast by identity");
                combat.stop(f.player);npc.setHitpoints(npc.getMaxHitpoints());idle(f,combat,npc,8);combat.attack(f.player,npc);f.click(1450,3,9,-1,1);Native950Abilities.closed(f.player,2,1);markBar(f);step(f,combat,npc);
                check(onlyBasicAttacks(f),"closing book discards queued action");Native950Abilities.opened(f.player,2,1);
                combat.stop(f.player);npc.setHitpoints(npc.getMaxHitpoints());idle(f,combat,npc,8);combat.attack(f.player,npc);f.click(1450,3,9,-1,1);f.ticks(9);markBar(f);step(f,combat,npc);
                check(onlyBasicAttacks(f),"expired queued click cannot replay later");
                combat.stop(f.player);npc.setHitpoints(npc.getMaxHitpoints());idle(f,combat,npc,8);combat.attack(f.player,npc);f.click(1450,3,9,-1,1);Native950Abilities.attach(f.player);markBar(f);step(f,combat,npc);
                check(onlyBasicAttacks(f),"replacement session state cannot replay old pending cast");
                Native950Abilities.opened(f.player,2,1);
                for(int mode=0;mode<4;mode++){
                    combat.stop(f.player);npc.setHitpoints(npc.getMaxHitpoints());idle(f,combat,npc,8);check(combat.attack(f.player,npc)==null,"fresh live guard fixture");
                    f.click(1450,3,9,-1,1);check(Native950OffensiveAbilities.pending(f.player),"guard fixture begins with real pending cast");
                    if(mode==0)f.player.setStunDelay(com.rs.utils.Utils.currentTimeMillis()+10000);
                    if(mode==1)f.player.setNextWorldTile(new WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));
                    if(mode==2)combat.cancelAttack(f.player);
                    if(mode==3)f.player.getInterfaceManager().registerNativeOpen(590,1448,3);
                    markBar(f);step(f,combat,npc);check(onlyBasicAttacks(f),"stun/teleport/cancel/replaced parent cannot spend queued cast");
                    f.player.setStunDelay(0);f.player.setNextWorldTile(null);f.player.getInterfaceManager().registerNativeOpen(1450,1448,3);
                }
                Native950Abilities.opened(f.player,2,1);f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1215));
                // r6 combatmath: was "special dragon weapon outside reviewed subset refused" - the 141-row plain-metal roster. The
                // melee rows now take any weapon the cache-driven melee resolver accepts plus unmodified worn items, the
                // same contract ranged and magic rows already had, so the dragon dagger is admitted.
                check(Native950OffensiveAbilities.equipmentAllowed(f.player),"a resolved dragon dagger is admitted by the widened melee gate");
                f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307,1,1));check(!Native950OffensiveAbilities.equipmentAllowed(f.player),"modified plain-id weapon refused");
                f.player.getEquipment().getItems().set(3,new com.rs.game.item.Item(1307));
                Native950Abilities.bootstrap(f.player);f.player.getSkills().setXp(com.rs.game.player.Skills.DEFENCE,com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.DEFENCE,3));f.player.getSkills().set(com.rs.game.player.Skills.DEFENCE,3);
                f.click(1449,1,1,-1,1);check(Native950Abilities.globalBlocked(f.player),"Anticipation starts shared3tick global gate");
                f.click(1450,3,9,-1,1);check(!Native950OffensiveAbilities.pending(f.player),"Punish cannot bypass defensive global gate");
                Native950Abilities.reset(f.player);combat.stop(f.player);
                if(f.player.getCombatDefinitions().isAutoRetaliate())f.player.getCombatDefinitions().switchAutoRelatie();
                check(combat.provoke(f.player,npc)==null&&combat.engagedTarget(f.player)==null,"quest provoke starts only creature retaliation");
                hp=npc.getHitpoints();step(f,combat,npc);check(npc.getHitpoints()==hp,"provoke does not force a player attack");
                f.drain();
            }finally{combat.detach(f.player);combat.clear();if(npc!=null)World.removeNPC(npc);}
        }
    }
    private static void idle(Fixture f,Native950MeleeCombat c,com.rs.game.npc.NPC n,int count){for(int i=0;i<count;i++)step(f,c,n);}
    /**
     * r5 adrenaline: the swing that replaces a discarded cast is an ordinary basic attack, and a
     * basic attack generates 9% (RS3 wiki, <i>Basic attacks</i>). "The queued cast paid nothing" is
     * therefore asserted as "the bar moved by the basic attacks of this window and by nothing else",
     * which is a stricter statement than the flat zero it replaces.
     */
    private static int barBefore,basicsBefore;
    private static void markBar(Fixture f){barBefore=Native950Abilities.adrenaline(f.player);basicsBefore=Native950Abilities.basicAttacks(f.player);}
    private static boolean onlyBasicAttacks(Fixture f){
        return Native950Abilities.adrenaline(f.player)==Math.min(Native950AbilityBook.MAX,barBefore
                +Native950AdrenalineMeter.BASIC_ATTACK_GAIN*(Native950Abilities.basicAttacks(f.player)-basicsBefore));
    }
    private static void step(Fixture f,Native950MeleeCombat combat,com.rs.game.npc.NPC npc){
        f.player.resetMasks();npc.resetMasks();Native950Abilities.tick(f.player);combat.beforeMovement();combat.afterMovement();
        check(Native950Hits.from(npc).refusals()==0,"real damage is renderable through proven native hitmark path");
        if(Native950EntityMasks.playerMasks(f.player)!=null)com.rs.network.protocol.modern950.Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(f.player).build());
        f.encoder.beginFrames(Collections.singletonList(f.player));
        f.encoder.encode(new Native950Frames.Frame(f.player,f.channel,Collections.singletonList(f.player),Collections.singletonList(npc),f.npcView,false,5,f.player.getX(),f.player.getY(),f.player.getPlane()));f.drain();
        boolean playerFrame=false,npcFrame=false;for(Frame frame:f.output){playerFrame|=frame.type==ServerPacket.PLAYER_INFO;npcFrame|=frame.type==ServerPacket.NPC_INFO;}
        check(playerFrame&&npcFrame,"both post-movement entity frames crossed the real encrypted transport");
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
        final Native950EntityFrames encoder=new Native950EntityFrames();
        final Native950NpcView npcView=new Native950NpcView(null,null);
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
        void initFrames(){for(com.rs.network.protocol.modern950.Native950Packets.Packet packet:encoder.admit(player,
            new Native950World.SceneConfig(player.getX(),player.getY(),player.getPlane(),player.getIndex(),5,0,0,0),Collections.singletonList(player)))channel.write(packet);drain();}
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
        public void close(){encoder.release(player);npcView.close();Native950Abilities.close(player);input.close();World.removeNative950Player(player);channel.finishAndReleaseAll();}
    }
    private static int u(byte b){return b&255;}
    private static int be(byte[] b,int o){return(u(b[o])<<24)|(u(b[o+1])<<16)|(u(b[o+2])<<8)|u(b[o+3]);}
}
