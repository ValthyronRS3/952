package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Entity;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Death Skulls37076218: each chosen bounce has its own authored7882 projectile and2/3tick flight. */
public final class Native950DeathSkullsPresentationAcceptance {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{for(int distance:new int[]{-1,2,6})run(distance,-1);run(2,55194);run(2,55262);run(-1,55189);run(6,52504);return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS Native950DeathSkullsPresentationAcceptance "+checks+" native bounce projectile/timing/geometry checks");System.exit(0);
    }
    private static void run(int distance,int cape){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.NECROMANCY,Skills.HITPOINTS,Skills.DEFENCE})f.level(skill,99);
        p.setHitpoints(990);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));p.getEquipment().getItems().set(1,cape<0?null:new Item(cape));
        int bounces=cape==55189||cape==52504?6:4;check(Native950NecromancyAbilityExpansion.deathSkullsBounces(p)==bounces,"Only exact Igneous capes grant two extra bounces");if(bounces==6){p.getEquipment().getItems().set(1,new Item(cape,2));check(Native950NecromancyAbilityExpansion.deathSkullsBounces(p)==4,"Stacked nonstackable cape cannot grant passive");p.getEquipment().getItems().set(1,new Item(cape));}
        List<byte[]> shots=new ArrayList<>();f.channel.pipeline().addLast("skull-flight-proof",new ChannelOutboundHandlerAdapter(){
            @Override public void write(ChannelHandlerContext ctx,Object message,ChannelPromise promise)throws Exception{
                if(message instanceof Native950Packets.Packet){Native950Packets.Packet packet=(Native950Packets.Packet)message;if(packet.type()==ServerPacket.MAP_PROJANIM){byte[] bytes=packet.payload();if(u16(bytes,6)==7882)shots.add(bytes);}}
                super.write(ctx,message,promise);
            }
        });
        Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return m;}public double unit(){return .5;}public double round(){return 1;}};
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls);
        NPC primary=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),other=distance<0?null:NPC.createNative950(12353,new WorldTile(3258+distance,3235,0),1);
        for(NPC n:new NPC[]{primary,other})if(n!=null){World.addNative950Npc(n);World.updateEntityRegion(n);}
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,1,30,3,63,-1,-1,-1,0,0,"Skulls target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        try{
            c.attach(p);c.register(primary,profile,true);if(other!=null)c.register(other,profile,true);Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950ActionBar.command(p,new String[]{"1","Death Skulls"});Native950Abilities.setAdrenaline(p,1000);String admission=c.attack(p,primary);
            if(cape==55262){check(admission!=null,"Internal TokHaar copy is rejected by real equipment admission");return;}
            check(admission==null,"Living target acquired: "+admission);
            f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pending(p),"Real Death Skulls native cast queued");
            for(int i=0;i<8&&Native950OffensiveAbilities.pending(p);i++){Native950Abilities.tick(p);c.beforeMovement();c.afterMovement();f.drain();}
            check(primary.getHitpoints()<50000,"Real initial Death Skulls hit landed");
            check(shots.size()==2,"Initial cast and first bounce each serialize one authored projectile");check(u16(shots.get(0),10)>0,"Initial cast preserves its existing launch timing");
            int delay=distance==6?3:2;Entity destination=other==null?p:other,origin=primary;int playerHp=p.getHitpoints();
            for(int leg=0;leg<bounces;leg++){
                byte[] shot=shots.get(leg+1);check(shot.length==20&&u16(shot,6)==7882,"Bounce graphic is exactly cache7882 in opcode114");
                check(u16(shot,10)==0&&u16(shot,12)==delay*30,"Bounce wire duration equals its authoritative world-tick arrival");
                check(shot[1]==destination.getX()-origin.getX()&&shot[2]==destination.getY()-origin.getY(),"Bounce delta starts at the previous actor and points to its chosen next actor");
                check((shot[0]&255)==((origin.getX()&7)<<3|(origin.getY()&7)),"Bounce start offset is the previous actor's tile");
                int before=destination.getHitpoints(),packets=shots.size();
                for(int tick=1;tick<delay;tick++){effects(f,c,rolls);check(destination.getHitpoints()==before,"No bounce damage before scheduled impact");check(shots.size()==packets,"No later-leg projectile launches before current arrival");}
                effects(f,c,rolls);if(destination==p)check(p.getHitpoints()==playerHp,"Return bounce deals no damage to caster");else check(destination.getHitpoints()<before,"NPC bounce damage coincides with serialized end cycle");
                check(shots.size()==packets+(leg<bounces-1?1:0),"Exactly one next leg starts on arrival, until the selected final bounce ends");
                Entity previous=origin;origin=destination;destination=previous;
            }
            for(int i=0;i<3;i++)effects(f,c,rolls);check(shots.size()==bounces+1,"Completed cast has one initial and the cape-appropriate bounce count");check(f.transport.terminalFailure()==null,"Encrypted950 transport remains healthy");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(primary);if(other!=null)World.removeNative950Npc(other);}
    }}
    private static int u16(byte[] b,int at){return (b[at]&255)<<8|(b[at+1]&255);}
    private static void effects(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,Native950MeleeCombat.Rolls rolls){f.player.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();Native950NecromancyAbilityExpansion.tick(f.player,c,rolls);f.drain();}
}
