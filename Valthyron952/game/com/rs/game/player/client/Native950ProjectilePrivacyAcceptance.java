package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Entity;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Two actual encrypted950 viewers; a hidden endpoint must never leak a projectile to a spectator. */
public final class Native950ProjectilePrivacyAcceptance {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS Native950ProjectilePrivacyAcceptance "+checks+" private endpoint/encrypted viewer checks");System.exit(0);
    }
    private static void run()throws Exception{
        try(Native950QuestTestFixture owner=new Native950QuestTestFixture("skulls-owner",new WorldTile(3259,3235,0),1);
            Native950QuestTestFixture observer=new Native950QuestTestFixture("skulls-observer",new WorldTile(3260,3235,0),2)){
            Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,1,30,3,63,-1,-1,-1,0,0,"Private projectile actor",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
            NPC publicNpc=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(publicNpc);World.updateEntityRegion(publicNpc);publicNpc.loadMapRegions();
            try{
                NPC from=Native950QuestNpcs.summon(owner.player,98801,12353,new WorldTile(3258,3235,0),profile,100);
                NPC to=Native950QuestNpcs.summon(owner.player,98802,12353,new WorldTile(3258,3234,0),profile,100);
                NPC foreign=Native950QuestNpcs.summon(observer.player,98803,12353,new WorldTile(3259,3234,0),profile,100);
                check(from!=null&&to!=null&&foreign!=null,"Three real private actors created through their owner");
                check(Native950QuestNpcs.visible(owner.player,from)&&!Native950QuestNpcs.visible(observer.player,from),"Source actor is visible only to owner");
                flight(owner,observer,from,to,1,0,false,"private NPC to private NPC");
                flight(owner,observer,owner.player,to,1,0,false,"player to private NPC");
                flight(owner,observer,from,publicNpc,1,0,false,"private NPC to public NPC");
                flight(owner,observer,publicNpc,to,1,0,false,"public NPC to private NPC");
                flight(owner,observer,from,owner.player,1,0,false,"private NPC return to player");
                flight(owner,observer,from,foreign,0,0,false,"incompatible private endpoints visible to nobody");
                flight(owner,observer,observer.player,foreign,0,1,false,"other owner's private NPC has reciprocal visibility");
                flight(owner,observer,owner.player,publicNpc,1,1,false,"public control reaches both nearby viewers");
                flight(owner,observer,publicNpc,owner.player,1,1,false,"public NPC return reaches both nearby viewers");
                flight(owner,observer,publicNpc,to,1,0,true,"legacy timing still respects private target");
                check(owner.transport.terminalFailure()==null&&observer.transport.terminalFailure()==null,"Both encrypted transports remain healthy");
            }finally{
                Native950QuestNpcs.onLogout(owner.player);Native950QuestNpcs.onLogout(observer.player);World.removeNative950Npc(publicNpc);
            }
        }
    }
    private static void flight(Native950QuestTestFixture a,Native950QuestTestFixture b,Entity from,Entity to,int expectedA,int expectedB,boolean legacy,String why){
        a.drain();b.drain();a.frames.clear();b.frames.clear();
        int sent=legacy?Native950Projectiles.launch(from,to,7882):Native950Projectiles.launch(from,to,7882,0,60);
        a.drain();b.drain();check(sent==expectedA+expectedB,why+": exact audience count "+sent);
        check(count(a)==expectedA&&count(b)==expectedB,why+": only authorised viewer decodes opcode114");
        for(Native950QuestTestFixture f:new Native950QuestTestFixture[]{a,b})for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==ServerPacket.MAP_PROJANIM){
            check(frame.body.length==20&&u16(frame.body,6)==7882,why+": exact authored projectile in decoded body");
            if(!legacy)check(u16(frame.body,10)==0&&u16(frame.body,12)==60,why+": explicit flight timing survives real encryption");
        }
    }
    private static int count(Native950QuestTestFixture f){int count=0;for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==ServerPacket.MAP_PROJANIM)count++;return count;}
    private static int u16(byte[] bytes,int offset){return (bytes[offset]&255)<<8|(bytes[offset+1]&255);}
}
