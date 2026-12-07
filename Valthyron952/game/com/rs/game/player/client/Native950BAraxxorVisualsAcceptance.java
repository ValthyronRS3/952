package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Araxxor / Araxxi VISUALS (BOSS AV pass, av-araxxor): real encrypted sessions in private instances, real ticks, RNG
 * pinned, and every wired presentation role asserted on the DECODED wire on its tick - NPC_INFO sequence and spotanim
 * blocks, PLAYER_INFO sequence and spotanims, MAP_PROJANIM (graphic and landing cycle = the damage tick), MAP_ANIM tile
 * graphics, and the interface 1515 overlay (IF_OPENSUB into 1477:639, IF_SETHIDE, CLIENT_SETVARC, RUNCLIENTSCRIPT
 * 10098/10104) including the encrypted IF_BUTTON dodge on 1515:31..34. Each block is encoded independently here from
 * the 950 layouts (Native950NpcMasks bit 3 / bit 24, Native950PlayerMasks, Native950Packets).
 * Negative control: on master nothing opens 1515 and the magic auto sends no launch spot 4978, so the first overlay
 * check fails by assertion.
 */
public final class Native950BAraxxorVisualsAcceptance {
    static int checks;
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);System.out.println("ok "+(++checks)+" "+what);}
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.4));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-araxxor-visuals-"));
        w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950BAraxxorVisualsAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}

    // ------------------------------------------------------------------ independent wire encoders / decoders
    static Native950BossSeamAcceptance.Client A;
    static List<Native950BossSeamAcceptance.Frame> step(){int from=A.frames.size();Native950BossSeamAcceptance.tick(1);return new ArrayList<>(A.frames.subList(from,A.frames.size()));}
    static void smart2or4null(ByteArrayOutputStream out,int value){if(value==-1||value<0x7FFF){int v=value==-1?0x7FFF:value;out.write(v>>>8&255);out.write(v&255);return;}int v=value|0x80000000;out.write(v>>>24&255);out.write(v>>>16&255);out.write(v>>>8&255);out.write(v&255);}
    /** NPC_INFO bit 3 / PLAYER_INFO 0x8: four inline sequence smarts (new Animation(id) fills every slot) then delay 0. */
    static byte[] seqBlock(int seq){ByteArrayOutputStream o=new ByteArrayOutputStream();for(int i=0;i<4;i++)smart2or4null(o,seq);o.write(0);return o.toByteArray();}
    /** NPC_INFO bit 24 addition record: slot, id BE with +128 low, height/delay 0, 128-rotation. */
    static byte[] npcSpotRecord(int slot,int id){return new byte[]{(byte)slot,(byte)(id>>>8),(byte)(id+128),0,0,0,0,(byte)0x80};}
    /** PLAYER_INFO spotanim record: 128-slot, id LE with +128 low, packed LE 0, rotation 0. */
    static byte[] playerSpotRecord(int slot,int id){return new byte[]{(byte)(128-slot),(byte)(id+128),(byte)(id>>>8),0,0,0,0,0};}
    static boolean contains(byte[] hay,byte[] needle){outer:for(int i=0;i+needle.length<=hay.length;i++){for(int j=0;j<needle.length;j++)if(hay[i+j]!=needle[j])continue outer;return true;}return false;}
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs,ServerPacket kind,byte[] needle){for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==kind&&contains(f.body,needle))return true;return false;}
    static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs,int seq){return seq>=0&&any(fs,ServerPacket.NPC_INFO,seqBlock(seq));}
    static boolean playerAnim(List<Native950BossSeamAcceptance.Frame> fs,int seq){return seq>=0&&any(fs,ServerPacket.PLAYER_INFO,seqBlock(seq));}
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> fs,int id){for(int s=0;s<4;s++)if(any(fs,ServerPacket.NPC_INFO,npcSpotRecord(s,id)))return true;return false;}
    static boolean playerSpot(List<Native950BossSeamAcceptance.Frame> fs,int id){for(int s=0;s<4;s++)if(any(fs,ServerPacket.PLAYER_INFO,playerSpotRecord(s,id)))return true;return false;}
    /** MAP_PROJANIM (20 bytes): graphic at 6-7, start/end client cycles at 10-11/12-13. {start,end} per match. */
    static List<int[]> proj(List<Native950BossSeamAcceptance.Frame> fs,int gfx){List<int[]> out=new ArrayList<>();for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==ServerPacket.MAP_PROJANIM&&((f.body[6]&255)<<8|(f.body[7]&255))==gfx)out.add(new int[]{(f.body[10]&255)<<8|(f.body[11]&255),(f.body[12]&255)<<8|(f.body[13]&255)});return out;}
    static int mapAnims(List<Native950BossSeamAcceptance.Frame> fs,int gfx){int n=0;for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==ServerPacket.MAP_ANIM&&((f.body[1]&255)<<8|(f.body[2]&255))==gfx)n++;return n;}
    /** RUNCLIENTSCRIPT ending with the script id and carrying one int argument. */
    static boolean script(List<Native950BossSeamAcceptance.Frame> fs,int id,int arg){byte[] a={(byte)(arg>>>24),(byte)(arg>>>16),(byte)(arg>>>8),(byte)arg};
        for(Native950BossSeamAcceptance.Frame f:fs){if(f.kind!=ServerPacket.RUNCLIENTSCRIPT||f.body.length<4)continue;int n=f.body.length;int s=(f.body[n-4]&255)<<24|(f.body[n-3]&255)<<16|(f.body[n-2]&255)<<8|(f.body[n-1]&255);if(s==id&&contains(f.body,a))return true;}return false;}
    /** CLIENT_SETVARC_SMALL {id, id>>>8, 128-value} or _LARGE {id>>>8, id+128, v>>>16, v>>>24, v, v>>>8}. */
    static boolean varc(List<Native950BossSeamAcceptance.Frame> fs,int id,int value){
        byte[] small={(byte)id,(byte)(id>>>8),(byte)(128-value)},large={(byte)(id>>>8),(byte)(id+128),(byte)(value>>>16),(byte)(value>>>24),(byte)value,(byte)(value>>>8)};
        for(Native950BossSeamAcceptance.Frame f:fs){if(f.kind==ServerPacket.CLIENT_SETVARC_SMALL&&value>=-128&&value<=127&&Arrays.equals(f.body,small))return true;if(f.kind==ServerPacket.CLIENT_SETVARC_LARGE&&Arrays.equals(f.body,large))return true;}return false;}
    /** IF_OPENSUB: parent hash BE at 0-3, id+128 at 16, id>>>8 at 17. */
    static boolean opened(List<Native950BossSeamAcceptance.Frame> fs,int parent,int component,int iface){int h=parent<<16|component;
        for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==ServerPacket.IF_OPENSUB&&(f.body[0]&255)==(h>>>24&255)&&(f.body[1]&255)==(h>>>16&255)&&(f.body[2]&255)==(h>>>8&255)&&(f.body[3]&255)==(h&255)&&(f.body[16]&255)==((iface+128)&255)&&(f.body[17]&255)==(iface>>>8&255))return true;return false;}
    /** IF_SETHIDE {h>>>8, h, h>>>24, h>>>16, flag}. */
    static boolean hide(List<Native950BossSeamAcceptance.Frame> fs,int iface,int component,boolean hidden){int h=iface<<16|component;return any(fs,ServerPacket.IF_SETHIDE,new byte[]{(byte)(h>>>8),(byte)h,(byte)(h>>>24),(byte)(h>>>16),(byte)(hidden?1:0)});}
    static int fx(String role){return Native950BAraxxorVisuals.fx(role);}
    /** VARP_LARGE {id+128, id>>>8, v>>>8, v, v>>>24, v>>>16} (the foundation HUD's varp writer). */
    static boolean varp(List<Native950BossSeamAcceptance.Frame> fs,int id,int v){return any(fs,ServerPacket.VARP_LARGE,new byte[]{(byte)(id+128),(byte)(id>>>8),(byte)(v>>>8),(byte)v,(byte)(v>>>24),(byte)(v>>>16)});}
    /** NPC_INFO hit block with one headbar: {count 1, type, cycle 0, delay 0, fill+128, no size} (foundation BAR). */
    static boolean headbar(List<Native950BossSeamAcceptance.Frame> fs,int type){for(int k=0;k<=12;k++){int fill=k*255/12;if(any(fs,ServerPacket.NPC_INFO,new byte[]{1,(byte)type,0,0,(byte)(fill+128),0}))return true;}return false;}
    static List<Native950BossSeamAcceptance.Frame> all(List<List<Native950BossSeamAcceptance.Frame>> ticks){List<Native950BossSeamAcceptance.Frame> out=new ArrayList<>();for(List<Native950BossSeamAcceptance.Frame> t:ticks)out.addAll(t);return out;}

    // ------------------------------------------------------------------ fixture helpers (server-side setup only)
    static void safe(Player p,int n){for(int i=0;i<n;i++){p.setHitpoints(50000);step();}}
    static void hold(Native950BAraxxorEncounter e){e.fight.setNextAttack(10000);}
    static void inTick(Native950BAraxxorEncounter e,Runnable r){e.battle.after(0,"visuals acceptance",b->r.run());}
    static int[] watch(Player p,List<List<Native950BossSeamAcceptance.Frame>> into,int n){int[] lost=new int[n];for(int i=0;i<n;i++){p.setHitpoints(50000);into.add(step());lost[i]=50000-p.getHitpoints();}return lost;}
    static int landedAt(int[] lost){for(int i=0;i<lost.length;i++)if(lost[i]>0)return i;return -1;}
    static void prepare(Native950BossSeamAcceptance.Client a){for(int skill=0;skill<25;skill++)Native950KingBlackDragonAcceptance.level(a.player,skill,99);a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));a.player.getAppearence().generateAppearenceData();a.player.getCombatDefinitions().setAutoRetaliate(false);}
    static void rotation(int wanted){long now=Utils.currentTimeMillis();Utils.advanceClockForTests((Math.floorDiv(now,86400000L)+1)*86400000L+43200000L-now);while(Native950BossRotations.current("araxxor")!=wanted)Utils.advanceClockForTests(86400000L);}
    /** Encrypted Private entry; returns the frames up to and including Araxxor's arrival tick. */
    static Native950BAraxxorEncounter enter(Native950BossSeamAcceptance.Client a,Native950BAraxxor m,List<List<Native950BossSeamAcceptance.Frame>> seen){
        WorldObject door=Native950BossSeamAcceptance.objectAt(91500,new WorldTile(4487,6265,1));a.object(door,3,91502);Native950BossInstanceWindowAcceptance.startOpen(a);
        for(int i=0;i<40;i++){a.player.setHitpoints(50000);List<Native950BossSeamAcceptance.Frame> fs=step();seen.add(fs);Native950BAraxxorEncounter e=m.encounter(a.player);if(e!=null&&e.npc!=null)return e;}
        throw new AssertionError("Araxxor never arrived");
    }

    static void run(Native950World w,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"araxvis",1,new int[]{19,23,29,37},Native950BAraxxor.OUTSIDE,content,store,bank);A=a;
        try{
            Native950BAraxxor m=(Native950BAraxxor)Native950BossRegistry.module("araxxor");check(m!=null,"Araxxor module registered "+Native950BossRegistry.failures());
            m.verifyCacheBindings();check(true,"fx roles verified: presentation.tsv kinds, frame bases 4181 (Araxxor/Araxxi) / 4182 (minions) / 0 (players), profile sequences, interface 1515 pins");
            prepare(a);
            darknessPath(w,a,m);
            acidPathAndAttacks(w,a,m);
            minionPath(w,a,m);
            duo(w,store,content,bank,a,m);
            check(Native950BossHooks.failures().isEmpty(),"no isolated hooks "+Native950BossHooks.failures());a.healthy("Araxxor visuals");
        }finally{w.releaseForTest(a.session);a.released=true;}
    }

    // ------------------------------------------------------------------ rotation 1 (acid + darkness): darkness path, charge, phase 3, Araxxi
    static void darknessPath(Native950World w,Native950BossSeamAcceptance.Client a,Native950BAraxxor m)throws Exception{
        rotation(1);
        List<List<Native950BossSeamAcceptance.Frame>> entry=new ArrayList<>();Native950BAraxxorEncounter e=enter(a,m,entry);Native950BossFight f=e.fight;
        List<Native950BossSeamAcceptance.Frame> everything=all(entry);
        check(opened(everything,1477,639,1515)&&hide(everything,1477,637,false)&&hide(everything,1477,639,false),"interface 1515 opens in the HUD Overlays slot 1477:639 (wrapper 1477:637 and the slot shown, foundation overlay) once the player is in the arena");
        check(varc(everything,4280,0),"darkness cleared on open: varc 4280 = 0");
        List<Native950BossSeamAcceptance.Frame> arrival=entry.get(entry.size()-1);
        check(npcAnim(arrival,fx("dropIn"))&&npcSpot(arrival,fx("dropInGfx")),"spawn: Araxxor drops from the ceiling - NPC_INFO sequence 24076 + spot 4984 on the arrival tick");
        hold(e);List<List<Native950BossSeamAcceptance.Frame>> hudTicks=new ArrayList<>();watch(a.player,hudTicks,2);List<Native950BossSeamAcceptance.Frame> hud=new ArrayList<>(arrival);hud.addAll(all(hudTicks));
        check(opened(hud,1477,571,1181)&&varp(hud,10946,32142),"retail boss bar: 1181 opens in 1477:571 with varp 10946 = Araxxor's bar struct 32142 (foundation HUD)");
        check(varp(hud,10950,0)&&varp(hud,10949,0)&&varp(hud,10947,0)&&varp(hud,10948,100),"boss bar values: Enrage 0% (varp 10950), Phase 1 (varp 10949 = 0), Burn 0% (varps 10947/10948 = 0/100)");
        hold(e);

        // ---- magic auto (private + ranged weapon = magic form 19462): 24047 + launch 4978, projectile 4979 lands on the 1-tick hit, impact 4980
        a.move(e.tile(4500,6258));safe(a.player,2);hold(e);check(e.npc.getId()==19462&&f.distance(a.player)>1,"magic form at range");
        inTick(e,()->e.auto(a.player));List<List<Native950BossSeamAcceptance.Frame>> t=new ArrayList<>();int[] lost=watch(a.player,t,3);int landed=landedAt(lost);
        List<int[]> p=proj(t.get(0),fx("magicProjectile"));
        check(npcAnim(t.get(0),fx("autoMagic"))&&npcSpot(t.get(0),fx("magicLaunch")),"magic auto: sequence 24047 with launch spot 4978 (boss guide stage four) on the attack tick");
        check(landed==1&&p.size()==1&&p.get(0)[1]==30,"magic auto: MAP_PROJANIM 4979 ends at "+(p.isEmpty()?-1:p.get(0)[1])+" cycles = the 1-tick hit (landed "+landed+")");
        check(playerSpot(t.get(1),fx("magicImpact"))&&!playerSpot(t.get(0),fx("magicImpact")),"magic auto: impact 4980 on the player on the landing tick");
        hold(e);

        // ---- ranged (form 19463): launch 4981, projectile 4997 lands on the 2-tick hit, impact 4998
        f.transform(19463,false);safe(a.player,1);hold(e);
        inTick(e,()->e.auto(a.player));t=new ArrayList<>();lost=watch(a.player,t,4);landed=landedAt(lost);p=proj(t.get(0),fx("rangedProjectile"));
        check(npcAnim(t.get(0),fx("autoRanged"))&&npcSpot(t.get(0),fx("rangedLaunch")),"ranged auto: sequence 24047 with launch spot 4981");
        check(landed==2&&p.size()==1&&p.get(0)[1]==60&&playerSpot(t.get(2),fx("rangedImpact")),"ranged auto: MAP_PROJANIM 4997 ends at 60 cycles = the 2-tick hit, impact 4998 on landing (landed "+landed+")");
        hold(e);

        // ---- melee (form 19457, adjacent): 24046, hit at once
        f.transform(19457,false);WorldTile touch=Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-1,e.npc.getY()+1,e.npc.getPlane()));a.move(touch);safe(a.player,1);hold(e);
        check(f.distance(a.player)<=1,"player in melee range");
        inTick(e,()->e.auto(a.player));t=new ArrayList<>();lost=watch(a.player,t,2);
        check(npcAnim(t.get(0),fx("autoMelee"))&&proj(t.get(0),fx("rangedProjectile")).isEmpty()&&proj(t.get(0),fx("magicProjectile")).isEmpty(),"melee auto: sequence 24046, no projectile");
        hold(e);

        // ---- cleave, web shield (boss guide pairs)
        inTick(e,()->e.cleave(a.player));t=new ArrayList<>();watch(a.player,t,5);
        check(npcAnim(t.get(0),fx("cleave"))&&npcSpot(t.get(0),fx("cleaveGfx")),"cleave: 24050 + 4986 (boss guide struct 30563)");safe(a.player,2);hold(e);
        inTick(e,()->e.webShield());t=new ArrayList<>();watch(a.player,t,2);
        check(npcAnim(t.get(0),fx("webShield"))&&npcSpot(t.get(0),fx("webGfx")),"web shield: 24075 + 4987 (boss guide struct 30562)");
        check(e.webUntil-f.now()>=Native950BAraxxorEncounter.WEB_TICKS-2,"web shield lasts the guide's 10 seconds (16 ticks, the web spot's 480 cycles)");
        e.webUntil=0;safe(a.player,1);hold(e);

        // ---- cocoon: 24083 + 4983 on Araxxor, cocoon 5002 on the player, reinforcement 4991 -> 4992 on the tile, 5 real clicks -> 4993
        inTick(e,()->e.cocoon());t=new ArrayList<>();watch(a.player,t,3);
        check(npcAnim(t.get(0),fx("cocoon"))&&npcSpot(t.get(0),fx("cocoonGfx"))&&playerSpot(t.get(0),fx("cocoonPlayerGfx")),"cocoon: 24083 + 4983 on Araxxor (boss guide struct 30561), cocoon 5002 on the player");
        check(proj(t.get(1),fx("reinforceProjectile")).size()==1&&mapAnims(t.get(2),fx("reinforceImpact"))==1,"cocoon: the reinforcing web 4991 flies in and bursts (4992) on the player's tile a tick later");
        List<Native950BossSeamAcceptance.Frame> esc=new ArrayList<>();for(int i=0;i<5&&e.cocoons.containsKey(a.player);i++){a.walk(a.player.getX()+1,a.player.getY());a.player.setHitpoints(50000);esc.addAll(step());}
        check(!e.cocoons.containsKey(a.player)&&playerSpot(esc,fx("cocoonRelease")),"cocoon: five encrypted clicks break free with release spot 4993");
        safe(a.player,1);hold(e);

        // ---- egg bomb: 24085 + 4994, eggs drop (5009), the slow bomb 4995 lands on the 5-tick explosion (4996), eggs burst (5010) or hatch (5008)
        a.move(e.tile(4500,6258));safe(a.player,1);hold(e);
        inTick(e,()->e.eggBomb(a.player));t=new ArrayList<>();watch(a.player,t,15);p=proj(t.get(0),fx("eggProjectile"));
        int drops=mapAnims(t.get(0),fx("eggDrop"));
        check(npcAnim(t.get(0),fx("eggBomb"))&&npcSpot(t.get(0),fx("eggGfx")),"egg bomb: 24085 + 4994 (boss guide struct 30565)");
        check(drops==3,"egg bomb: three eggs drop - "+drops+" egg drop spots 5009 on distinct egg tiles");
        check(p.size()==1&&p.get(0)[1]==150,"egg bomb: MAP_PROJANIM 4995 ends at "+(p.isEmpty()?-1:p.get(0)[1])+" cycles = the 5-tick explosion");
        int burst=mapAnims(t.get(5),fx("eggDestroyed")),hatched=0;for(int i=6;i<15;i++)hatched+=mapAnims(t.get(i),fx("eggHatch"));
        check(mapAnims(t.get(5),fx("eggImpact"))==1&&burst+hatched<=drops,"egg bomb: explosion 4996 on the explosion tick; "+burst+" egg(s) burst (5010), "+hatched+" hatched (5008)");
        for(NPC n:new ArrayList<NPC>(e.minions))e.battle.remove(n);e.minions.clear();safe(a.player,1);hold(e);
        // eggs the explosion misses hatch (5008) into araxytes (spawn 24054/24078)
        WorldTile before=new WorldTile(a.player);inTick(e,()->e.eggBomb(a.player));t=new ArrayList<>();t.add(step());a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(before.getX()-6,before.getY(),before.getPlane())));watch(a.player,t,16);
        int hatch=0;boolean spawnSeq=false;for(List<Native950BossSeamAcceptance.Frame> fs:t){hatch+=mapAnims(fs,fx("eggHatch"));spawnSeq|=npcAnim(fs,fx("minionSpawn"))||npcAnim(fs,fx("minionSpawnAlt"));}
        check(hatch>=1&&hatch==e.minions.size()&&spawnSeq,"egg bomb far from the eggs: "+hatch+" egg(s) hatch (5008) into araxytes that arrive with their spawn sequence");
        for(NPC n:new ArrayList<NPC>(e.minions))e.battle.remove(n);e.minions.clear();a.move(before);safe(a.player,1);hold(e);

        // ---- temporary darkness: varc 4280 = 1, then 0
        inTick(e,()->e.darkness(3));t=new ArrayList<>();watch(a.player,t,6);
        check(varc(all(t.subList(0,2)),4280,1),"darkness: varc 4280 = 1 (1515:12 fades to 75 through its own onVarcTransmit 10096)");
        check(varc(all(t.subList(2,6)),4280,0),"darkness ends: varc 4280 = 0");hold(e);

        // ---- burn the darkness web: burn bar 10104(60) shown, hidden when the web is gone
        WorldObject web=e.webs[2].object();a.move(e.tile(4510,6253));hold(e);a.object(web,1,91669);t=new ArrayList<>();watch(a.player,t,4);
        check(e.path==3&&script(all(t),10104,60)&&hide(all(t),1515,18,false),"burning a web shows the 60-second burn bar: RUNCLIENTSCRIPT 10104(60) + 1515:18 shown");
        boolean burning=false;for(int v=1;v<=5;v++)burning|=varp(all(t),10947,v);check(burning,"the boss bar's Burn counter climbs (varp 10947)");
        a.move(e.tile(4513,6249));for(int i=0;i<100&&e.blockers[2]!=null&&e.blockers[2].live();i++){hold(e);safe(a.player,1);}
        t=new ArrayList<>();watch(a.player,t,2);check(e.blockers[2]==null||!e.blockers[2].live(),"the darkness web has burnt down");
        List<Native950BossSeamAcceptance.Frame> p2=new ArrayList<>();a.walk(a.player.getX()+1,a.player.getY());for(int i=0;i<3&&e.phase<2;i++){a.player.setHitpoints(50000);p2.addAll(step());}p2.addAll(step());
        check(e.phase==2&&e.path==3,"walking into the darkness path starts phase two");
        check(npcAnim(p2,fx("retreat"))&&npcSpot(p2,fx("retreatGfx")),"darkness path: Araxxor retreats to the ceiling - 24056 + 4985");
        check(varc(p2,4280,1)&&script(p2,10104,-1337)&&varc(p2,4275,100),"darkness path: darkness on (varc 4280 = 1) and the wall bar 10104(-1337) at 100% (varc 4275)");

        // ---- ceiling autos fall beside the target
        hold(e);inTick(e,()->e.auto(a.player));t=new ArrayList<>();watch(a.player,t,3);
        List<int[]> fall=new ArrayList<>(proj(t.get(0),fx("rangedProjectile")));fall.addAll(proj(t.get(0),fx("magicProjectile")));
        check(fall.size()==1,"darkness path auto: one projectile from the ceiling");hold(e);

        // ---- the charge: directional charge sequence + dodge arrows 6 ticks before, an encrypted Dodge click, the player's dodge, wall bar
        e.nextCharge=e.fight.now()+1;List<Native950BossSeamAcceptance.Frame> warn=new ArrayList<>();for(int i=0;i<3&&e.chargeEnds==0;i++){a.player.setHitpoints(50000);warn.addAll(step());}
        check(e.chargeEnds>0&&e.chargeShownAt==e.chargeEnds-6,"charge warned 25 ticks ahead; the charge shows 6 ticks before");
        a.player.getDialogueManager().finishDialogue();int dir=e.chargeDirection;
        List<Native950BossSeamAcceptance.Frame> show=new ArrayList<>();while(e.fight.now()<e.chargeShownAt){a.player.setHitpoints(50000);show=step();}
        check(npcAnim(show,fx(Native950BAraxxorEncounter.CHARGE[dir]))&&script(show,10098,0),"charge "+Native950BAraxxorEncounter.DIRECTIONS[dir]+": sequence "+fx(Native950BAraxxorEncounter.CHARGE[dir])+" and the dodge arrows (RUNCLIENTSCRIPT 10098(0)) on the show tick");
        a.button(1515,Native950BAraxxorHud.DODGE[dir],1,65535,-1);a.player.setHitpoints(50000);step();
        check(Integer.valueOf(dir).equals(e.dodges.get(a.player)),"encrypted IF_BUTTON on 1515:"+Native950BAraxxorHud.DODGE[dir]+" (Dodge-"+Native950BAraxxorEncounter.DIRECTIONS[dir]+") records the dodge");
        List<Native950BossSeamAcceptance.Frame> hit=new ArrayList<>();while(e.phase==2){a.player.setHitpoints(50000);hit.addAll(step());}hit.addAll(step());
        check(script(hit,10098,1)&&playerAnim(hit,fx(Native950BAraxxorEncounter.DODGES[dir])),"charge resolves: arrows hidden (10098(1)) and the player dodges ("+fx(Native950BAraxxorEncounter.DODGES[dir])+")");
        check(e.phase==3&&npcAnim(hit,fx("dropIn"))&&npcSpot(hit,fx("dropInGfx"))&&varc(hit,4280,0)&&hide(hit,1515,18,true),"a correct dodge breaks the wall: phase three drop-in 24076 + 4984, darkness off, bar hidden");

        // ---- phase 3 roof heal, then the Araxxi takeover and her attacks, then her death
        hold(e);a.move(e.tile(4562,6261));a.npc(e.npc,2);safe(a.player,2);hold(e);
        e.healingPool=30000;e.npc.setHitpoints(1);w.nativeCombat().abilityHit(a.player,e.npc,200000,false,Hit.HitLook.RANGE_DAMAGE,1);t=new ArrayList<>();watch(a.player,t,3);
        check(!proj(all(t.subList(0,2)),fx("healProjectile")).isEmpty()&&npcSpot(all(t),fx("healGfx")),"roof healing: heal projectile 5003 falls on Araxxor, heal spot 5004 when it lands");
        e.healingPool=0;hold(e);e.npc.setHitpoints(1);w.nativeCombat().abilityHit(a.player,e.npc,200000,false,Hit.HitLook.RANGE_DAMAGE,1);check(e.transition,"exhausted pool starts the final transition");
        List<List<Native950BossSeamAcceptance.Frame>> cut=new ArrayList<>();List<Integer> ids=new ArrayList<>();for(int i=0;i<14+Native950BAraxxorEncounter.DEVOUR_TICKS;i++){a.player.setHitpoints(50000);cut.add(step());ids.add(e.npc.getId());}
        int at=-1,formed=-1;for(int i=0;i<cut.size();i++){if(at<0&&npcAnim(cut.get(i),fx("devour"))&&npcSpot(cut.get(i),fx("devourGfx")))at=i;if(formed<0&&ids.get(i)==19464)formed=i;}
        check(at>=7&&at<=8&&ids.get(at)!=19464,"takeover: 8 ticks after the retreat Araxxor ("+(at<0?-1:ids.get(at))+") plays 24062 while Araxxi's own model (spot 5000) comes down on him (tick "+at+")");
        check(formed-at==Native950BAraxxorEncounter.DEVOUR_TICKS,"the form becomes Araxxi when the 485-cycle takeover ends ("+(formed-at)+" ticks later)");
        check(varp(all(cut.subList(formed,cut.size())),10946,32143)&&varp(all(cut.subList(formed,cut.size())),10949,3),"the boss bar switches to Araxxi's struct 32143 (varp 10946) at Phase 4 (varp 10949 = 3)");
        check(e.phase==4&&e.npc.getId()==19464&&!e.transition,"the form becomes Araxxi when the 485-cycle takeover ends ("+Native950BAraxxorEncounter.DEVOUR_TICKS+" ticks)");
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-3,e.npc.getY()+2,e.npc.getPlane())));safe(a.player,1);hold(e);
        inTick(e,()->e.auto(a.player));t=new ArrayList<>();watch(a.player,t,3);
        check((npcAnim(t.get(0),fx("araxxiMagic"))||npcAnim(t.get(0),fx("araxxiRanged")))&&!npcAnim(t.get(0),fx("autoMagic")),"Araxxi attacks with her own render set's 24095 (not Araxxor's 24047)");
        hold(e);e.npc.setHitpoints(1);w.nativeCombat().abilityHit(a.player,e.npc,200000,false,Hit.HitLook.RANGE_DAMAGE,1);t=new ArrayList<>();watch(a.player,t,3);
        check(e.complete&&npcAnim(all(t),24106),"Araxxi dies with 24106 (profile death sequence, frame base 4181)");
        t=new ArrayList<>();watch(a.player,t,2);check(!Native950BAraxxorHud.isOpen(a.player),"the overlay closes when the fight is won");
        a.player.getDialogueManager().finishDialogue();m.leave(a.player);safe(a.player,3);
    }

    // ------------------------------------------------------------------ rotation 1 again: acid path, acidic spider, acid bar
    static void acidPathAndAttacks(Native950World w,Native950BossSeamAcceptance.Client a,Native950BAraxxor m)throws Exception{
        rotation(1);
        List<List<Native950BossSeamAcceptance.Frame>> entry=new ArrayList<>();Native950BAraxxorEncounter e=enter(a,m,entry);hold(e);
        a.move(e.tile(4500,6258));safe(a.player,2);hold(e);
        // acidic spider: 24046 (boss guide 30567), acid projectile to the tile (1 tick), ooze 5006 on landing, the spider emerges (24054) and explodes (24122)
        inTick(e,()->e.bomb(a.player));List<List<Native950BossSeamAcceptance.Frame>> t=new ArrayList<>();watch(a.player,t,20);
        List<int[]> p=proj(t.get(0),fx("acidProjectile"));
        check(npcAnim(t.get(0),fx("acidSpider"))&&p.size()==1&&p.get(0)[1]==30,"acidic spider: 24046 (boss guide struct 30567) and the acid projectile lands in one tick");
        check(mapAnims(t.get(1),fx("acidOoze"))==1,"acidic spider: the puddle splashes (5006) where the acid lands");
        boolean boom=false,arrived=false,fuse=false;for(int i=5;i<20;i++){boom|=npcAnim(t.get(i),fx("acidExplode"));arrived|=npcAnim(t.get(i),fx("minionSpawn"));fuse|=headbar(t.get(i),fx("fuseBar"));}
        check(fuse,"acidic spider: its fuse fills on headbar 5 (foundation BAR, amber sprite 11515)");check(boom,"acidic spider: emerges from the puddle five ticks later"+(arrived?" (24054)":" beside the player")+" and explodes with 24122 (on contact or when its fuse ends)");
        safe(a.player,3);hold(e);
        // highly acidic spider spawn
        e.acidLeft=50;inTick(e,()->e.acidCarrier());t=new ArrayList<>();watch(a.player,t,3);
        check(npcAnim(t.get(0),fx("carrier"))&&(npcAnim(t.get(1),fx("minionSpawn"))||npcAnim(t.get(2),fx("minionSpawn"))),"highly acidic spider: Araxxor 24046, the spider plays 24054 as it appears c0="+npcAnim(t.get(0),fx("carrier"))+" s="+npcAnim(t.get(0),fx("minionSpawn"))+npcAnim(t.get(1),fx("minionSpawn"))+npcAnim(t.get(2),fx("minionSpawn"))+" carriers="+e.carriers.size()+" x="+npcAnim(all(t),fx("acidExplode"))+" ref="+e.battle.refusalReasons());
        for(Native950BAraxxorEncounter.AcidCarrier c:new ArrayList<>(e.carriers))e.battle.remove(c.npc);e.carriers.clear();
        // burn the acid web, walk in, pool absorption -> acid bar
        WorldObject web=e.webs[1].object();a.move(e.tile(4511,6264));hold(e);a.object(web,1,91668);safe(a.player,4);check(e.path==2,"acid web burnt");
        for(int i=0;i<101;i++){hold(e);safe(a.player,1);}int mark=A.frames.size();a.move(e.tile(4518,6265));safe(a.player,2);check(e.phase==2,"acid path phase two");
        List<Native950BossSeamAcceptance.Frame> in=new ArrayList<>(A.frames.subList(mark,A.frames.size()));check(hide(in,1515,23,false)&&varc(in,4277,e.acidLeft),"acid path: the acid-in-pool icon 1515:23 is shown with its tooltip count (varc 4277 = "+e.acidLeft+")");
        e.holdUntil=e.fight.now()+1000;e.fight.teleport(e.battle.tile(new WorldTile(4528,6263,1)));t=new ArrayList<>();watch(a.player,t,6);
        check(e.acidHeld>0&&script(all(t),10104,-1)&&hide(all(t),1515,18,false),"acid path: Araxxor soaks acid - the acidity bar 10104(-1) is shown");
        boolean pct=false;for(int v=1;v<=100;v++)pct|=varc(all(t),4274,v);check(pct,"acid path: varc 4274 carries the acidity percentage");
        e.battle.close();m.leave(a.player);safe(a.player,3);
    }

    // ------------------------------------------------------------------ duo: both players get the overlay and the boss bar; a magic auto shoots both when they stand together
    static void duo(Native950World w,Native950SaveStore store,Native950Content content,NPC bank,Native950BossSeamAcceptance.Client a,Native950BAraxxor m)throws Exception{
        Native950BossSeamAcceptance.Client b=new Native950BossSeamAcceptance.Client(w,"araxvisb",2,new int[]{43,47,53,59},Native950BAraxxor.OUTSIDE,content,store,bank);
        try{prepare(b);rotation(1);Native950BossEnrage.set(a.player,m.key(),0);
            int markB=b.frames.size();WorldObject door=Native950BossSeamAcceptance.objectAt(91500,new WorldTile(4487,6265,1));a.object(door,3,91502);Native950BossInstanceWindowAcceptance.startOpen(a);safe(a.player,5);b.object(door,4,91502);safe(a.player,3);b.text(a.player.getUsername());
            Native950BAraxxorEncounter e=null;for(int i=0;i<40&&(e==null||e.npc==null);i++){a.player.setHitpoints(50000);b.player.setHitpoints(50000);step();e=m.encounter(a.player);}
            check(e!=null&&e==m.encounter(b.player)&&e.duo(),"duo: both players share one encounter");hold(e);
            a.move(e.tile(4500,6258));b.move(e.tile(4499,6258));for(int i=0;i<2;i++){a.player.setHitpoints(50000);b.player.setHitpoints(50000);step();}hold(e);
            List<Native950BossSeamAcceptance.Frame> bf=new ArrayList<>(b.frames.subList(markB,b.frames.size()));
            check(opened(bf,1477,639,1515)&&opened(bf,1477,571,1181),"duo: the second player gets the 1515 overlay and the boss bar too");
            if(e.npc.getId()!=19462)e.fight.transform(19462,false);step();hold(e);
            final Native950BAraxxorEncounter en=e;int from=b.frames.size();inTick(e,()->en.auto(a.player));List<Native950BossSeamAcceptance.Frame> t0=step();a.player.setHitpoints(50000);b.player.setHitpoints(50000);List<Native950BossSeamAcceptance.Frame> t1=step();
            List<Native950BossSeamAcceptance.Frame> bt=new ArrayList<>(b.frames.subList(from,b.frames.size()));
            check(proj(t0,fx("magicProjectile")).size()==2,"duo: a magic auto sends one timed projectile to each player standing within 3 tiles ("+proj(t0,fx("magicProjectile")).size()+")");
            check(playerSpot(t1,fx("magicImpact"))&&playerSpot(bt,fx("magicImpact")),"duo: both players show the impact 4980");
            e.battle.close();m.leave(a.player);m.leave(b.player);safe(a.player,3);
        }finally{w.releaseForTest(b.session);b.released=true;}
    }

    // ------------------------------------------------------------------ rotation 0 (minions + acid): minion spawns and attacks, pulsing heal, previews
    static void minionPath(Native950World w,Native950BossSeamAcceptance.Client a,Native950BAraxxor m)throws Exception{
        rotation(0);Native950BossEnrage.set(a.player,m.key(),40);
        List<List<Native950BossSeamAcceptance.Frame>> entry=new ArrayList<>();Native950BAraxxorEncounter e=enter(a,m,entry);hold(e);
        int mark=A.frames.size();a.move(e.tile(4500,6258));safe(a.player,2);hold(e);List<Native950BossSeamAcceptance.Frame> hud=all(entry);hud.addAll(A.frames.subList(mark,A.frames.size()));
        check(e.baseRage==40&&varp(hud,10950,40),"boss bar Enrage 40% (varp 10950) for a player entering at 40% enrage");
        inTick(e,()->e.summon());List<List<Native950BossSeamAcceptance.Frame>> t=new ArrayList<>();watch(a.player,t,12);
        check(npcAnim(t.get(0),fx("summon")),"minions: Araxxor spits them out with 24047");
        int spawns=0,alt=0;for(List<Native950BossSeamAcceptance.Frame> fs:t){if(npcAnim(fs,fx("minionSpawn"))&&npcSpot(fs,fx("minionSpawnGfx")))spawns++;if(npcAnim(fs,fx("minionSpawnAlt"))&&npcSpot(fs,fx("minionSpawnAltGfx")))alt++;}
        check(spawns>=1&&alt>=1,"minions: spawn pairs 24054 + 4982 and 24078 + 5005 alternate ("+spawns+"/"+alt+" ticks)");
        for(NPC n:new ArrayList<NPC>(e.minions))e.battle.remove(n);e.minions.clear();safe(a.player,1);hold(e);
        // an imbued spider's magic: 24071 + 4988 + projectile 4989 on the 1-tick hit
        WorldTile it=e.freeNear(Native950BossAreas.sourceOf(e.battle.instance(),a.player),3,1);e.spawnMinion(19459,it);NPC imbued=e.minions.get(e.minions.size()-1);
        List<Native950BossSeamAcceptance.Frame> seen=new ArrayList<>();boolean shot=false;for(int i=0;i<16&&!shot;i++){hold(e);a.player.setHitpoints(50000);List<Native950BossSeamAcceptance.Frame> fs=step();seen.addAll(fs);List<int[]> p=proj(fs,fx("imbuedProjectile"));
            if(!p.isEmpty()){shot=true;check(p.get(0)[1]==30&&npcAnim(fs,fx("casterAttack"))&&npcSpot(fs,fx("imbuedLaunch")),"imbued spider: 24071 + launch 4988 and projectile 4989 landing on its 1-tick hit");}}
        check(shot,"imbued spider attacked");e.battle.remove(imbued);e.minions.remove(imbued);
        // a pulsing spider heals: 24071, heal projectile 5003 to Araxxor, heal spot 5004 when it lands
        e.spawnMinion(19469,it);seen=new ArrayList<>();for(int i=0;i<12;i++){hold(e);a.player.setHitpoints(50000);seen.addAll(step());}
        check(!proj(seen,fx("healProjectile")).isEmpty()&&npcSpot(seen,fx("healGfx")),"pulsing spider: heal projectile 5003 to Araxxor and heal spot 5004");
        for(NPC n:new ArrayList<NPC>(e.minions))e.battle.remove(n);e.minions.clear();
        // previews
        String list=Native950BossDevCommand.run(a.player,new String[]{"araxxorfx","list"});check(list.contains("cleave")&&list.contains("chargeUp"),"preview list names the roles: "+list.substring(0,Math.min(80,list.length())));
        String said=Native950BossDevCommand.run(a.player,new String[]{"araxxorfx","webShield"});List<Native950BossSeamAcceptance.Frame> fs=step();
        check(said.startsWith("Played webShield")&&npcAnim(fs,fx("webShield")),"preview ;;nxt boss araxxorfx webShield plays 24075 on Araxxor: "+said);
        said=Native950BossDevCommand.run(a.player,new String[]{"araxxorfx","dark"});fs=step();check(varc(fs,4280,1),"preview dark: varc 4280 = 1");
        said=Native950BossDevCommand.run(a.player,new String[]{"araxxorfx","dodge"});fs=step();check(script(fs,10098,0),"preview dodge: 10098(0)");
        said=Native950BossDevCommand.run(a.player,new String[]{"araxxorfx","seq","24113"});fs=step();check(npcAnim(fs,24113),"preview seq 24113 (the boss guide's charge)");
        e.battle.close();m.leave(a.player);safe(a.player,3);
        check(!Native950BAraxxorHud.isOpen(a.player),"leaving closes the overlay");
    }
}
