package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Actual paired-cache collision, engine combat phases, Entity movement and encrypted actor frames.
 * Disposable cache-authored 1/3/5-tile actors use harmless test profiles to isolate pursuit from
 * encounter specials. No mock Access, mock route finder, account files or live server required. */
public final class Native950BossApproachAcceptance {
    private static int checks,ticks,packets,scenarios;
    private static WorldTile patch;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        try{
            if(args.length!=1)throw new IllegalArgumentException("Pass current flat cache directory");
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World w=Native950World.getInstance();w.manualTicksForTest(true);
            w.execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
            System.out.println("PASS Native950BossApproachAcceptance: "+scenarios+" scenarios, "+checks+" checks, "+ticks+" real movement/combat ticks, "+packets+" encrypted native packets; 1/3/5-tile melee contact remains stable, pursuit/ordinary retaliation/script movement preserved.");System.exit(0);
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
    private static void run(){
        patch=findPatch();
        for(int id:new int[]{12353,6260,8133})for(boolean playerRun:new boolean[]{false,true})for(boolean npcRun:new boolean[]{false,true})
            for(int gap:new int[]{2,3,7})for(int[] direction:new int[][]{{1,0},{0,1},{1,1}})settle(id,playerRun,npcRun,gap,direction,true);
        for(int id:new int[]{12353,8133})for(boolean playerRun:new boolean[]{false,true})for(boolean npcRun:new boolean[]{false,true})
            for(int gap:new int[]{2,3,7})settle(id,playerRun,npcRun,gap,new int[]{1,0},false);
        pursuit();scriptMovement();rangedHold();overlapRecovery();runningTurn();
        check(Native950BossHooks.failures().isEmpty(),"no isolated boss hook failure: "+Native950BossHooks.failures());
        check(World.getPlayers().isEmpty()&&World.getNPCs().isEmpty(),"all disposable actors cleaned up");
    }
    private static void settle(int id,boolean playerRun,boolean npcRun,int gap,int[] direction,boolean boss){
        try(Fixture f=new Fixture(id,playerRun,npcRun,gap,direction,boss,null,0)){
            String label=id+" size="+f.n.getSize()+" run="+playerRun+"/"+npcRun+" gap="+gap+" direction="+direction[0]+","+direction[1]+" boss="+boss;
            f.attack();WorldTile lastPlayer=null,lastNpc=null;
            for(int t=0;t<20;t++){
                f.tick();check(Native950MeleeCombat.distanceToFootprint(f.p,f.n,f.n.getSize())>0,"no opposing-step overlap "+label+" tick="+t);
                if(t>=10){check(f.contact(),"both melee ranges reached "+label+" tick="+t);
                    if(lastPlayer!=null){check(lastPlayer.matches(f.p)&&lastNpc.matches(f.n),"settled attack tiles stable "+label+" tick="+t);}
                    lastPlayer=new WorldTile(f.p);lastNpc=new WorldTile(f.n);
                }
            }
            check(f.n.getHitpoints()<100000,"melee continues dealing damage after settling "+label);
            check(f.c.engagedTarget(f.p)==f.n,"combat ownership survives settling "+label);scenarios++;
        }
    }
    private static void pursuit(){try(Fixture f=new Fixture(6260,true,false,2,new int[]{1,0},true,null,0)){
        f.attack();f.steps(5);WorldTile before=new WorldTile(f.n);
        f.c.walkAway(f.p);f.p.resetWalkSteps();check(f.p.addWalkSteps(f.p.getX()+5,f.p.getY(),8,true),"manual retreat route admitted");f.steps(8);
        check(!before.matches(f.n),"boss still pursues a retreating player");check(Native950MeleeReach.canReach(f.n,f.p),"boss reacquires melee after manual retreat");
        f.attack();f.steps(5);check(f.contact(),"attack reengagement settles after retreat");scenarios++;
    }}
    private static void scriptMovement(){try(Fixture f=new Fixture(6260,false,false,2,new int[]{1,0},true,new Native950BossEncounter(){
        public boolean move(Native950BossFight fight){NPC n=fight.npc();n.resetWalkSteps();n.addWalkSteps(n.getX(),n.getY()+1,1,true);return true;}
    },0)){
        f.attack();int y=f.n.getY();f.steps(3);check(f.n.getY()==y+3,"encounter-owned movement is not cleared or arbitrated");scenarios++;
    }}
    private static void rangedHold(){try(Fixture f=new Fixture(6260,true,false,7,new int[]{1,0},true,null,Native950CombatStyles.RANGED)){
        f.attack();WorldTile before=new WorldTile(f.n);f.steps(12);check(before.matches(f.n),"ranged boss holds its existing attack range while melee player approaches");
        check(f.c.playerReach(f.p,f.n,f.c.loadouts.get(f.p)),"melee player reaches stationary ranged boss");scenarios++;
    }}
    private static void overlapRecovery(){try(Fixture f=new Fixture(8133,false,false,2,new int[]{1,0},true,null,0)){
        f.p.setLocation(f.n.getX()+f.n.getSize()-1,f.n.getY(),f.n.getPlane());World.updateEntityRegion(f.p);f.attack();f.steps(12);
        check(f.contact(),"existing overlapping footprint escapes and settles");scenarios++;
    }}
    private static void runningTurn(){try(Fixture f=new Fixture(12353,true,false,2,new int[]{1,0},true,null,0)){
        int x=f.n.getX(),y=f.n.getY();
        check(f.p.addWalkSteps(x+1,y,1,true)&&f.p.addWalkSteps(x+1,y+1,2,true),"running right-angle route admitted");
        check(f.n.addWalkSteps(x+1,y,1,true),"opposing NPC step admitted");
        Native950CombatApproach.reserveContact(f.n,f.p);f.p.processMovement();f.n.processNative950Movement();
        check(f.p.getX()==x+1&&f.p.getY()==y,"Entity consumes only first step of unrepresentable running turn");
        check(f.n.getX()==x&&f.n.getY()==y,"NPC yields to actual first-step destination on running turn");
        f.attack();f.steps(3);check(f.contact(),"running turn settles into combat");scenarios++;
    }}
    private static WorldTile findPatch(){
        for(int x=2975;x<2987;x++)for(int y=4373;y<4385;y++){WorldTile t=new WorldTile(x,y,2);World.getRegion(t.getRegionId(),true);if(Native950MeleeReach.clearFootprint(t,14))return t;}
        throw new AssertionError("Current Corp chamber has no clear14x14 fixture patch");
    }
    private static final class Fixture implements AutoCloseable{
        final Native950Isaac decoder=new Native950Isaac(new int[]{5,6,7,8});
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(new int[]{1,2,3,4}),new Native950Isaac(new int[]{5,6,7,8}),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final Native950EntityFrames frames=new Native950EntityFrames();final Native950NpcViewport viewport=new Native950NpcViewport();
        final Player p;final NPC n;final Native950MeleeCombat c;final boolean boss;
        Fixture(int id,boolean playerRun,boolean npcRun,int gap,int[] direction,boolean boss,Native950BossEncounter script,int npcStyle){
            this.boss=boss;int size=NPCDefinitions.getNPCDefinitions(id).size;check(size==(id==12353?1:id==6260?3:5),"cache-authored creature footprint");
            WorldTile start=patch.transform((size-1+gap)*direction[0],(size-1+gap)*direction[1],0);
            p=Player.createNative950("approachtest",start,channel);p.setActive(true);p.setRunning(playerRun);p.setRun(playerRun);p.setRunEnergyWithoutRefresh(100);
            World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.setNextWorldTile(null);p.resetMasks();Native950World.installVarpSink(p);
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}p.setHitpoints(990);p.getEquipment().getItems().set(3,new Item(1307));p.getAppearence().generateAppearenceData();
            n=NPC.createNative950(id,new WorldTile(patch),size);World.addNative950Npc(n);World.updateEntityRegion(n);n.loadMapRegions();n.setRun(npcRun);
            Native950NpcCombatProfile profile=new Native950NpcCombatProfile(id,size,100,100000,1,1,0,4,3,100,-1,-1,-1,0,0,"approach fixture",false,false,false,0,0,0,1,-1,null,npcStyle,npcStyle==0?1:7,false);
            c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return 1;}});
            c.attach(p);Native950Abilities.attach(p);if(boss)c.attachEncounter(n,profile,script==null?new Native950BossEncounter(){}:script,null);else c.register(n,profile);
            List<Player> players=Collections.singletonList(p);for(Native950Packets.Packet packet:frames.admit(p,new Native950World.SceneConfig(start.getX(),start.getY(),start.getPlane(),1,7,0,0,0),players))channel.write(packet);
            viewport.synchronize(p,channel,7,false,Collections.singletonList(n));drain();
        }
        void attack(){check(c.attack(p,n)==null,"native engine admits attack");if(!boss)c.fighters.get(n).retaliating=true;}
        boolean contact(){return c.playerReach(p,n,c.loadouts.get(p))&&c.npcReach(c.fighters.get(n),p);}
        void steps(int count){for(int i=0;i<count;i++)tick();}
        void tick(){
            int x=p.getX(),y=p.getY(),plane=p.getPlane();p.resetMasks();n.resetMasks();World.currentTime++;Native950Abilities.tick(p);
            c.beforeMovement();p.processMovement();n.processNative950Movement();c.afterMovement();ticks++;
            List<Player> players=Collections.singletonList(p);frames.beginFrames(players);frames.encode(new Native950Frames.Frame(p,channel,players,Collections.singletonList(n),null,false,7,x,y,plane));
            viewport.synchronize(p,channel,7,false,Collections.singletonList(n));channel.write(Native950Packets.tickEnd());drain();
        }
        void drain(){channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{check(message instanceof ByteBuf,"encrypted output bytes");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){int opcode=(b.readUnsignedByte()-decoder.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-decoder.getAsInt())&255);
                    ServerPacket type=null;for(ServerPacket value:ServerPacket.values())if(value.opcode()==opcode){type=value;break;}check(type!=null,"valid native opcode");
                    int size=type.size();if(size==-1)size=b.readUnsignedByte();else if(size==-2)size=b.readUnsignedShort();check(size>=0&&size<=b.readableBytes(),"native packet length");b.skipBytes(size);packets++;
                }
            }finally{ReferenceCountUtil.release(message);}channel.checkException();check(transport.terminalFailure()==null&&channel.isActive(),"native transport remains healthy");
        }
        public void close(){c.detach(p);c.clear();Native950Abilities.close(p);frames.release(p);viewport.close();World.removeNative950Npc(n);World.removeNative950Player(p);drain();channel.finishAndReleaseAll();}
    }
}
