package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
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
 * Raksha VISUALS (bosses10 visuals pass): a real encrypted session in a solo instance, real ticks, and every wired
 * presentation role asserted on the DECODED wire on its tick - NPC_INFO sequence and spotanim blocks, PLAYER_INFO
 * spotanims, MAP_PROJANIM (graphic and landing time), MAP_ANIM tile graphics, LOC_ANIM loc sequences, the Inner power
 * buff script - each encoded independently here from the 950 block layouts (Native950NpcMasks bit 3 / bit 24,
 * Native950PlayerMasks spotanims, Native950Packets.mapProjAnim, Native950QuestPresentation map/loc anim packets).
 * Attacks are started inside a world tick (a battle timer), exactly as Raksha starts them, so a projectile sent on
 * tick 0 must end on the damage tick (telegraph x 30 client cycles).
 * Negative control: on master fx.properties binds nothing, so the first scenario (break free) fails by assertion.
 */
public final class Native950BRakshaVisualsAcceptance {
    static int checks;
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);System.out.println("ok "+(++checks)+" "+what);}
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.3));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-raksha-visuals-"));
        w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950BRakshaVisualsAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}

    // ------------------------------------------------------------------ independent wire encoders / decoders
    static Native950BossSeamAcceptance.Client A;
    static List<Native950BossSeamAcceptance.Frame> step(){int from=A.frames.size();Native950BossSeamAcceptance.tick(1);return new ArrayList<>(A.frames.subList(from,A.frames.size()));}
    static List<List<Native950BossSeamAcceptance.Frame>> steps(int n){List<List<Native950BossSeamAcceptance.Frame>> out=new ArrayList<>();for(int i=0;i<n;i++)out.add(step());return out;}
    static void smart2or4null(ByteArrayOutputStream out,int value){if(value==-1||value<0x7FFF){int v=value==-1?0x7FFF:value;out.write(v>>>8&255);out.write(v&255);return;}int v=value|0x80000000;out.write(v>>>24&255);out.write(v>>>16&255);out.write(v>>>8&255);out.write(v&255);}
    /** NPC_INFO bit 3: four inline smart2or4null ids (new Animation(id) fills every slot) then a plain delay 0. */
    static byte[] seqBlock(int seq){ByteArrayOutputStream o=new ByteArrayOutputStream();for(int i=0;i<4;i++)smart2or4null(o,seq);o.write(0);return o.toByteArray();}
    /** NPC_INFO bit 24 addition record: slot, id BE with +128 low, height/delay 0 in [16,24,0,8] order, 128-rotation. */
    static byte[] npcSpotRecord(int slot,int id){return new byte[]{(byte)slot,(byte)(id>>>8),(byte)(id+128),0,0,0,0,(byte)0x80};}
    /** PLAYER_INFO spotanim record: 128-slot, id LE with +128 low, packed LE 0, rotation 0. */
    static byte[] playerSpotRecord(int slot,int id){return new byte[]{(byte)(128-slot),(byte)(id+128),(byte)(id>>>8),0,0,0,0,0};}
    static boolean contains(byte[] hay,byte[] needle){outer:for(int i=0;i+needle.length<=hay.length;i++){for(int j=0;j<needle.length;j++)if(hay[i+j]!=needle[j])continue outer;return true;}return false;}
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs,ServerPacket kind,byte[] needle){for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==kind&&contains(f.body,needle))return true;return false;}
    static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs,int seq){return seq>=0&&any(fs,ServerPacket.NPC_INFO,seqBlock(seq));}
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> fs,int id){for(int s=0;s<4;s++)if(any(fs,ServerPacket.NPC_INFO,npcSpotRecord(s,id)))return true;return false;}
    static boolean npcSpotSlot(List<Native950BossSeamAcceptance.Frame> fs,int slot,int id){return any(fs,ServerPacket.NPC_INFO,npcSpotRecord(slot,id));}
    static boolean playerSpot(List<Native950BossSeamAcceptance.Frame> fs,int id){for(int s=0;s<4;s++)if(any(fs,ServerPacket.PLAYER_INFO,playerSpotRecord(s,id)))return true;return false;}
    /** MAP_PROJANIM (20 bytes): graphic at 6-7, start/end client cycles at 10-11/12-13. Returns {start,end} of each match. */
    static List<int[]> proj(List<Native950BossSeamAcceptance.Frame> fs,int gfx){List<int[]> out=new ArrayList<>();for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==ServerPacket.MAP_PROJANIM&&((f.body[6]&255)<<8|(f.body[7]&255))==gfx)out.add(new int[]{(f.body[10]&255)<<8|(f.body[11]&255),(f.body[12]&255)<<8|(f.body[13]&255)});return out;}
    /** MAP_ANIM (11 bytes): offsets, graphic BE at 1-2. */
    static int mapAnims(List<Native950BossSeamAcceptance.Frame> fs,int gfx){int n=0;for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==ServerPacket.MAP_ANIM&&((f.body[1]&255)<<8|(f.body[2]&255))==gfx)n++;return n;}
    /** LOC_ANIM (7 bytes): -info, anim bits 8-15, 0-7, 24-31, 16-23, 0, -offsets. */
    static int locAnims(List<Native950BossSeamAcceptance.Frame> fs,int seq){int n=0;for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==ServerPacket.LOC_ANIM&&((f.body[3]&255)<<24|(f.body[4]&255)<<16|(f.body[1]&255)<<8|(f.body[2]&255))==seq)n++;return n;}
    /** RUNCLIENTSCRIPT ending with the script id and carrying an int argument. */
    static boolean script(List<Native950BossSeamAcceptance.Frame> fs,int id,int arg){byte[] a={(byte)(arg>>>24),(byte)(arg>>>16),(byte)(arg>>>8),(byte)arg};
        for(Native950BossSeamAcceptance.Frame f:fs){if(f.kind!=ServerPacket.RUNCLIENTSCRIPT||f.body.length<4)continue;int n=f.body.length;int s=(f.body[n-4]&255)<<24|(f.body[n-3]&255)<<16|(f.body[n-2]&255)<<8|(f.body[n-1]&255);if(s==id&&contains(f.body,a))return true;}return false;}
    static int count(List<Native950BossSeamAcceptance.Frame> fs,ServerPacket kind){int n=0;for(Native950BossSeamAcceptance.Frame f:fs)if(f.kind==kind)n++;return n;}
    static int fx(String role){return Integer.parseInt(Native950BRakshaFight.FX.getProperty(role,"-1").trim());}
    static int landedAt(List<List<Native950BossSeamAcceptance.Frame>> ticks,int[] hp){for(int i=0;i<hp.length;i++)if(hp[i]>0)return i;return -1;}

    // ------------------------------------------------------------------ fixture helpers (server-side setup only)
    static void safe(Player p,int n){for(int i=0;i<n;i++){p.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static WorldTile free(Native950BRakshaFight e,WorldTile source){return Native950BossSeamAcceptance.nearestFree(e.tile(source));}
    static void hold(Native950BRakshaFight e){e.fight.setNextAttack(10000);e.busyUntil=Long.MAX_VALUE;}
    static void adjacent(Native950BossSeamAcceptance.Client a,Native950BRakshaFight e){WorldTile t=Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-1,e.npc.getY()+2,e.npc.getPlane()));a.player.setHitpoints(50000);a.move(t);safe(a.player,1);}
    /** Starts an attack inside the next world tick (a battle timer runs after the fighters, as Raksha's own script does). */
    static void inTick(Native950BRakshaFight e,Runnable r){e.battle.after(0,"visuals acceptance",b->r.run());}
    /** Steps n ticks; per tick, whether the player lost life points (a hit landed) with the rolls pinned to hit. */
    static int[] watch(Player p,List<List<Native950BossSeamAcceptance.Frame>> into,int n){int[] lost=new int[n];for(int i=0;i<n;i++){p.setHitpoints(50000);into.add(step());lost[i]=50000-p.getHitpoints();}return lost;}

    static void run(Native950World w,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"rakshavis",1,new int[]{29,31,37,41},Native950BRaksha.OUTSIDE,content,store,bank),b=null;A=a;
        try{
            Native950BRaksha m=(Native950BRaksha)Native950BossRegistry.module("raksha");check(m!=null,"Raksha module registered "+Native950BossRegistry.failures());
            m.verifyCacheBindings();check(true,"fx roles verified: presentation.tsv kinds, Raksha skeleton 5100 / Feral Dinosaur 5010 / pool 5103, death sequences, buff bar");
            Native950BRakshaAcceptance.prepare(a.player);
            WorldObject gate=Native950BossSeamAcceptance.objectAt(Native950BRaksha.GATE,Native950BRaksha.GATE_TILE);
            a.object(gate,1,Native950BRaksha.GATE);safe(a.player,4);Native950BossInstanceWindowAcceptance.startSolo(a);safe(a.player,6);
            Native950BRakshaFight e=m.fight(a.player);check(e!=null&&!e.duo&&e.phase==0,"solo instance with Raksha shackled");
            Native950BuffBar.attach(a.player);Native950BuffBar.bootstrap(a.player);safe(a.player,1);

            // ---- break free: shackled Raksha plays 33723 and the Shackles loc 33724 on the wake tick
            a.move(free(e,new WorldTile(5773,2847,1)));safe(a.player,2);check(e.phase==0&&!e.transition,"12 tiles away: still shackled, in view");
            a.player.resetWalkSteps();a.player.setNextWorldTile(free(e,new WorldTile(5777,2847,1)));
            List<Native950BossSeamAcceptance.Frame> wake=null;for(int i=0;i<4&&wake==null;i++){List<Native950BossSeamAcceptance.Frame> fs=step();if(e.transition||e.phase==1)wake=fs;}
            check(wake!=null&&npcAnim(wake,33723),"break free: NPC_INFO carries sequence 33723 on the wake tick");
            check(locAnims(wake,33724)==1,"break free: LOC_ANIM 33724 plays on the Shackles the same tick");
            safe(a.player,3);check(e.phase==1&&e.npc.getId()==Native950BRaksha.RAKSHA,"transformed into the fight form");hold(e);
            check(Native950BossHud.shownStruct(a.player)==45037&&Integer.valueOf(1).equals(Native950BossHud.sentVarp(a.player,10950)),"Raksha retail health HUD shows Solo after waking");

            // ---- auto-attacks: sequence + launch spot + projectile on the attack tick, damage (and impact) on the landing tick
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);adjacent(a,e);hold(e);
            int[][] autos={{0,33702,1},{1,33705,2},{2,33703,2}};
            for(int[] s:autos){final int style=s[0];inTick(e,()->e.autoStyle(a.player,style,true));List<List<Native950BossSeamAcceptance.Frame>> t=new ArrayList<>();int[] lost=watch(a.player,t,4);
                String name=style==0?"melee":style==1?"ranged":"magic";int landed=landedAt(t,lost);
                check(npcAnim(t.get(0),s[1])&&fx(name)==s[1],name+" auto: sequence "+s[1]+" on the attack tick");
                check(landed==s[2],name+" auto: the hit lands "+s[2]+" tick(s) later (landed at "+landed+", lost "+Arrays.toString(lost)+")");
                if(style==1){List<int[]> p=proj(t.get(0),7392);check(p.size()==1&&p.get(0)[1]==landed*30,"ranged auto: MAP_PROJANIM 7392 ends at "+(p.isEmpty()?-1:p.get(0)[1])+" cycles = the damage tick");}
                if(style==2){List<int[]> p=proj(t.get(0),7390);check(npcSpot(t.get(0),8),"magic auto: launch spot 8 on Raksha with the sequence");
                    check(p.size()==1&&p.get(0)[1]==landed*30,"magic auto: MAP_PROJANIM 7390 ends at "+(p.isEmpty()?-1:p.get(0)[1])+" cycles = the damage tick");
                    check(playerSpot(t.get(landed),7391)&&!playerSpot(t.get(0),7391),"magic auto: impact spot 7391 on the player on the landing tick");}
                hold(e);}

            // ---- tail sweep: 33706 + 7393 + 7394 on the attack tick; lands 2 ticks later; the pools drip from the cranes
            inTick(e,()->e.tailSweep(a.player));List<List<Native950BossSeamAcceptance.Frame>> sweep=new ArrayList<>();int[] lost=watch(a.player,sweep,4);int landed=landedAt(sweep,lost);
            check(npcAnim(sweep.get(0),33706)&&npcSpotSlot(sweep.get(0),0,7393)&&npcSpotSlot(sweep.get(0),1,7394),"tail sweep: sequence 33706 with spots 7393 (slot 0) and 7394 (slot 1) on the attack tick");
            check(landed==A_tele("Tail sweep"),"tail sweep lands on its telegraph tick "+landed);
            check(locAnims(sweep.get(landed),33743)==3,"three pools drip: LOC_ANIM 33743 on three cranes the tick they appear ("+locAnims(sweep.get(landed),33743)+")");
            safe(a.player,6);hold(e);

            // ---- a pool dies with 33741
            Native950BRakshaFight.Pool pool=e.pools.get(0);pool.npc.setHitpoints(1);w.nativeCombat().abilityHit(a.player,pool.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);
            List<List<Native950BossSeamAcceptance.Frame>> pd=steps(3);boolean poolDeath=false;for(List<Native950BossSeamAcceptance.Frame> f:pd)poolDeath|=npcAnim(f,33741);
            check(poolDeath&&pool.dead,"a destroyed shadow anima pool plays its death sequence 33741");safe(a.player,3);hold(e);

            // ---- trampling charge (target out of reach)
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-7,e.npc.getY()+2,e.npc.getPlane())));hold(e);
            inTick(e,()->e.charge(a.player));List<List<Native950BossSeamAcceptance.Frame>> ch=steps(4);check(npcAnim(ch.get(0),33708),"trampling charge: sequence 33708 on the attack tick");
            safe(a.player,8);hold(e);

            // ---- shadow bomb: 33720 + 7405, orb 7406 lands in 3 ticks on the marked tile (arrows 7410 every tick), impact 7400 + cloud 7407, stun 7408
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-6,e.npc.getY()+2,e.npc.getPlane())));hold(e);
            inTick(e,()->e.singleBombs());List<List<Native950BossSeamAcceptance.Frame>> bomb=new ArrayList<>();lost=watch(a.player,bomb,5);landed=landedAt(bomb,lost);int tele=A_tele("Shadow bomb");
            List<int[]> orb=proj(bomb.get(0),7406);
            check(npcAnim(bomb.get(0),33720)&&npcSpot(bomb.get(0),7405),"shadow bomb: sequence 33720 with launch spot 7405");
            check(orb.size()==1&&orb.get(0)[1]==tele*30&&landed==tele,"shadow bomb: MAP_PROJANIM 7406 ends at "+(orb.isEmpty()?-1:orb.get(0)[1])+" cycles, the hit lands on tick "+landed);
            check(mapAnims(bomb.get(0),7410)==1&&mapAnims(bomb.get(1),7410)==1&&mapAnims(bomb.get(2),7410)==1&&mapAnims(bomb.get(3),7410)==0,"shadow bomb: target arrows 7410 on the marked tile every tick until impact");
            check(mapAnims(bomb.get(tele),7400)==1&&mapAnims(bomb.get(tele),7407)==1,"shadow bomb: impact 7400 and cloud 7407 on the landing tick");
            check(playerSpot(bomb.get(tele),7408),"shadow bomb: stun spot 7408 on the stunned player");
            e.clouds.clear();safe(a.player,10);hold(e);

            // ---- energy waves: siphon 33713; after waveDelay ticks siphon loop 33714 + 7401 and one wave 7403 every 2 ticks; siphon end 33715 + 7402
            Native950BossStatus.clearAll(a.player);adjacent(a,e);hold(e);
            inTick(e,()->e.energyWaves());List<List<Native950BossSeamAcceptance.Frame>> wv=new ArrayList<>();lost=watch(a.player,wv,18);
            // BOSSAUTH vorago: the attack after the waves (the rotation's next auto, fired when the siphon ends) lands inside this
            // 18-tick window; only hits up to the siphon-end tick belong to the waves (the master run failed on that auto's hit at 17).
            int delay=Native950BRakshaFight.k("waveDelay"),gap=Native950BRakshaFight.k("waveInterval"),n=Native950BRakshaFight.k("waveCount");List<Integer> waves=new ArrayList<>(),hits=new ArrayList<>();for(int i=0;i<wv.size();i++){if(mapAnims(wv.get(i),7403)>0)waves.add(i);if(lost[i]>0&&i<=delay+(n-1)*gap+1)hits.add(i);}
            List<Integer> expected=new ArrayList<>();for(int i=0;i<n;i++)expected.add(delay+i*gap);
            check(npcAnim(wv.get(0),33713),"energy waves: siphon sequence 33713 on the attack tick");
            check(waves.equals(expected)&&hits.equals(expected),"energy waves: wave 7403 and its hit on ticks "+waves+" / "+hits+" (expected "+expected+")");
            check(npcAnim(wv.get(delay),33714)&&npcSpot(wv.get(delay),7401),"energy waves: siphon loop 33714 + spot 7401 with the first wave");
            int end=delay+(n-1)*gap+1;check(npcAnim(wv.get(end),33715)&&npcSpot(wv.get(end),7402),"energy waves: siphon end 33715 + spot 7402 the tick after the last wave");
            safe(a.player,2);hold(e);

            // ---- phase 1 -> 2: colossal stomp 33709 + 7395, cranes drip, rocks 7399 then dust 7396, stomp end 33710 clears the dust
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
            e.npc.setHitpoints(60001);adjacent(a,e);w.nativeCombat().abilityHit(a.player,e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);
            List<List<Native950BossSeamAcceptance.Frame>> st=new ArrayList<>();int t0=-1;for(int i=0;i<14;i++){a.player.setHitpoints(50000);st.add(step());if(t0<0&&e.phase==2)t0=i;}
            check(t0>=0&&npcAnim(st.get(t0),33709)&&npcSpot(st.get(t0),7395),"phase 2: colossal stomp 33709 + spot 7395 on the transition tick "+t0);
            check(locAnims(st.get(t0),33743)==4,"phase 2: all four cranes drip (LOC_ANIM 33743) with the eight transition pools");
            int rock=Native950BRakshaFight.k("rockInterval"),rt=A_tele("Colossal stomp rock");
            check(mapAnims(st.get(t0+1),7399)==1&&mapAnims(st.get(t0+1+rt),7396)==1,"phase 2: a falling rock 7399 is shown for its telegraph, dust 7396 on its landing tick");
            int last=(Native950BRakshaFight.k("rocksPerPlayer")-1)*rock+rt;check(npcAnim(st.get(t0+last-1),33710)&&npcSpotSlot(st.get(t0+last-1),0,-1),"phase 2: stomp end 33710 and the looping dust slot cleared as the last rock drops");
            safe(a.player,4);hold(e);

            // ---- mind flay (phase 2): 33711, 7398 on the player; an expelled orb bursts (MAP_ANIM 7409)
            inTick(e,()->e.mindFlay());List<Native950BossSeamAcceptance.Frame> mf=step();
            check(npcAnim(mf,33711)&&playerSpot(mf,7398),"mind flay: sequence 33711 and spot 7398 on the player");
            Native950BRakshaFight.Flay flay=e.flays.get(a.player);check(flay!=null&&!flay.orbs.isEmpty(),"mind flay orbs spawned");
            NPC orbNpc=flay.orbs.get(0);a.npc(orbNpc,1);List<List<Native950BossSeamAcceptance.Frame>> ex=steps(2);check(mapAnims(ex.get(0),7409)+mapAnims(ex.get(1),7409)>=1,"expel: the orb bursts (MAP_ANIM 7409)");
            safe(a.player,16);hold(e);

            // ---- shadow bombardment (phase 2): 33718 + 7404 (looping) and the slot cleared as the last bomb lands
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(e.npc.getX()-6,e.npc.getY()+2,e.npc.getPlane())));hold(e);int count=Native950BRakshaFight.bombardCount(e.anima);
            inTick(e,()->e.bombard(a.player));List<List<Native950BossSeamAcceptance.Frame>> bb=steps((count-1)*Native950BRakshaFight.k("bombardInterval")+tele+2);
            int orbs=0;for(List<Native950BossSeamAcceptance.Frame> f:bb)orbs+=proj(f,7406).size();
            check(npcAnim(bb.get(0),33718)&&npcSpot(bb.get(0),7404),"bombardment: sequence 33718 with launch spot 7404");
            check(orbs==count,"bombardment: one orb projectile per bomb ("+orbs+"/"+count+")");
            check(npcSpotSlot(bb.get((count-1)*Native950BRakshaFight.k("bombardInterval")+tele),0,-1),"bombardment: the looping launch spot is cleared as the last bomb lands");
            e.clouds.clear();safe(a.player,4);hold(e);

            // ---- phase 2 -> 3, shadow anchor 33719 summons a manifestation, which attacks with 32785
            e.npc.setHitpoints(40001);adjacent(a,e);w.nativeCombat().abilityHit(a.player,e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);safe(a.player,14);check(e.phase==3,"phase 3");hold(e);
            for(Native950BRakshaFight.Manifestation old:e.manifestations)if(!old.dead){old.dead=true;e.battle.remove(old.npc);}e.manifestations.clear();safe(a.player,1);
            inTick(e,()->e.manifest());List<Native950BossSeamAcceptance.Frame> an=step();check(npcAnim(an,33719)&&e.manifestations.size()==1,"shadow anchor: sequence 33719 as the manifestation appears");
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);boolean swung=false;for(int i=0;i<12&&!swung;i++){a.player.setHitpoints(50000);List<Native950BossSeamAcceptance.Frame> f=step();if(npcAnim(f,32785))swung=a.player.getHitpoints()<50000;}
            check(swung,"shadow manifestation: attack sequence 32785 on the tick its hit lands");
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);safe(a.player,2);hold(e);

            // ---- phase 3 -> 4: manifestation dies (32788), gate opens (33744); lured: charge 33708, gate closes (33745), trapped 33716
            e.npc.setHitpoints(20001);adjacent(a,e);w.nativeCombat().abilityHit(a.player,e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);
            List<List<Native950BossSeamAcceptance.Frame>> p4=new ArrayList<>();int open=-1;for(int i=0;i<4&&open<0;i++){a.player.setHitpoints(50000);p4.add(step());if(e.transition)open=i;}
            check(open>=0&&locAnims(p4.get(open),33744)==1,"phase 4: the Security gate plays its opening 33744");
            boolean manifestDeath=npcAnim(p4.get(open),32788);if(!manifestDeath){List<Native950BossSeamAcceptance.Frame> nx=step();p4.add(nx);manifestDeath=npcAnim(nx,32788);}
            check(manifestDeath,"phase 4: the shadow manifestation dies with 32788");
            a.player.resetWalkSteps();a.player.setNextWorldTile(free(e,new WorldTile(5752,2847,1)));
            List<List<Native950BossSeamAcceptance.Frame>> lure=new ArrayList<>();int trapped=-1;for(int i=0;i<6&&trapped<0;i++){a.player.setHitpoints(50000);lure.add(step());if(e.phase==4)trapped=lure.size()-1;}
            List<List<Native950BossSeamAcceptance.Frame>> after=steps(3);int closes=trapped<0?0:locAnims(lure.get(trapped),33745);for(List<Native950BossSeamAcceptance.Frame> f:after)closes+=locAnims(f,33745);
            check(trapped>=0&&e.npc.matches(e.tile(Native950BRaksha.GRATE)),"phase 4: Raksha is trapped on the grate (instant reposition, LIMIT)");
            check(closes==1,"phase 4: the gate closes behind the players (33745)");
            check(npcAnim(after.get(1),33716),"phase 4: \"NO! RELEASE ME!\" with the trapped roar 33716");hold(e);

            // ---- shadow detonation: 33712 + dome 7413, dome loop 7411 two ticks later, dome break 7412 when shattered; Inner power buff
            inTick(e,()->e.detonation());List<List<Native950BossSeamAcceptance.Frame>> dt=steps(3);
            check(npcAnim(dt.get(0),33712)&&npcSpot(dt.get(0),7413),"detonation: sequence 33712 with the dome 7413 (ability guide pair)");
            check(npcSpot(dt.get(2),7411),"detonation: the dome loop 7411 follows the 60-cycle dome intro");
            check(Integer.valueOf(e.shieldLeft).equals(Native950BossHud.sentVarbit(a.player,53292))&&Integer.valueOf(e.shieldMax).equals(Native950BossHud.sentVarbit(a.player,53294)),"detonation HUD displays shield health instead of Raksha's life points");
            adjacent(a,e);boolean broke=false;for(int i=0;i<14&&e.charging;i++){w.nativeCombat().abilityHit(a.player,e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);a.player.setHitpoints(50000);if(npcSpot(step(),7412))broke=true;}
            check(!e.charging&&broke,"detonation: the shattered dome plays its break 7412");
            check(Integer.valueOf(e.fight.lifePoints()).equals(Native950BossHud.sentVarbit(a.player,53292)),"shattering the dome restores Raksha's life points on the HUD");
            FloorItem frag=e.fragments.get(0);a.move(Native950BossSeamAcceptance.nearestFree(frag.getTile()));List<List<Native950BossSeamAcceptance.Frame>> ip=steps(2);
            int stacks=e.innerPower.get(a.player)==null?0:e.innerPower.get(a.player)[0];boolean shown=false;
            List<Native950BossSeamAcceptance.Frame> all=new ArrayList<>(A.frames.subList(Math.max(0,A.frames.size()-400),A.frames.size()));
            shown=script(all,Native950BuffBar.TOGGLE_SCRIPT,45036)&&script(all,Native950BuffBar.DURATION_SCRIPT,45036);
            check(stacks>0&&shown&&Native950BuffBar.shown(a.player,45036)>0,"Inner power ("+stacks+" stacks): buff 45036 toggled on the buff bar (script 10624) with its 4252 countdown");
            check(Integer.valueOf(stacks).equals(Native950AvFoundationAcceptance.varpAt(a,0,9668)),"Inner power stack count reaches the client in varp 9668: expected="+stacks+" received="+Native950AvFoundationAcceptance.varpAt(a,0,9668)+" refusals="+Native950BossPresentation.refusalReasons(e.battle));
            hold(e);

            // ---- kill: death 33700 on the kill tick; the subdued form replaces him 13 ticks later
            e.npc.setHitpoints(1);adjacent(a,e);w.nativeCombat().abilityHit(a.player,e.npc,1000,false,Hit.HitLook.RANGE_DAMAGE,1);
            long diedAt=e.complete?Native950BossClock.now():-1,subduedAt=-1;List<Native950BossSeamAcceptance.Frame> deathFrames=null;
            for(int i=0;i<20&&subduedAt<0;i++){a.player.setHitpoints(50000);List<Native950BossSeamAcceptance.Frame> f=step();
                if(deathFrames==null&&(diedAt>=0||e.complete)){if(diedAt<0)diedAt=Native950BossClock.now();deathFrames=f;}
                if(diedAt>=0)for(NPC x:e.battle.npcs())if(x.getId()==Native950BRaksha.SUBDUED)subduedAt=Native950BossClock.now();}
            check(deathFrames!=null&&npcAnim(deathFrames,33700),"kill: death sequence 33700 on the kill tick");
            check(Integer.valueOf(0).equals(Native950AvFoundationAcceptance.varpAt(a,0,9668))&&Native950BuffBar.shown(a.player,45036)==-1,"kill clears Inner power's count and icon");
            check(subduedAt-diedAt==13,"kill: the subdued form arrives when the 390-cycle death ends ("+(subduedAt-diedAt)+" ticks)");
            List<List<Native950BossSeamAcceptance.Frame>> conf=steps(14);int idle=0;for(List<Native950BossSeamAcceptance.Frame> f:conf)idle+=locAnims(f,33722);
            check(e.phase==0&&idle==1,"re-shackled: the Shackles return to their idle 33722");

            // ---- duo: ranged and magic are "launched at both players" - one projectile each and the impact on both
            WorldObject exit=Native950BossSeamAcceptance.objectAt(Native950BRaksha.GATE_INSTANCE,e.tile(Native950BRaksha.GATE_TILE));a.move(free(e,new WorldTile(5757,2847,1)));a.object(exit,2,Native950BRaksha.GATE_INSTANCE);safe(a.player,4);
            b=new Native950BossSeamAcceptance.Client(w,"rakshavis2",2,new int[]{43,47,53,59},Native950BRaksha.OUTSIDE,content,store,bank);Native950BRakshaAcceptance.prepare(b.player);
            a.object(gate,1,Native950BRaksha.GATE);safe(a.player,4);Native950BossInstanceWindowAcceptance.awaitWindow(a);Native950BossInstanceWindowAcceptance.press(a,21);Native950BossInstanceWindowAcceptance.startOpen(a);safe(a.player,6);Native950BRakshaFight d=m.fight(a.player);
            b.object(gate,2,Native950BRaksha.GATE);safe(b.player,6);b.text("rakshavis");safe(b.player,6);check(d!=null&&d.duo&&m.fight(b.player)==d,"duo instance joined by the second player");
            a.move(free(d,new WorldTile(5776,2847,1)));b.move(free(d,new WorldTile(5776,2849,1)));safe(a.player,4);check(d.phase==1,"duo Raksha awake");hold(d);
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(d.npc.getX()-6,d.npc.getY()+1,d.npc.getPlane())));b.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(d.npc.getX()-6,d.npc.getY()+4,d.npc.getPlane())));hold(d);
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
            for(int style=1;style<=2;style++){final int st2=style;inTick(d,()->d.autoStyle(a.player,st2,false));
                List<List<Native950BossSeamAcceptance.Frame>> fa=new ArrayList<>(),fb=new ArrayList<>();
                for(int i=0;i<3;i++){a.player.setHitpoints(50000);b.player.setHitpoints(50000);int ia=a.frames.size(),ib=b.frames.size();Native950BossSeamAcceptance.tick(1);fa.add(new ArrayList<>(a.frames.subList(ia,a.frames.size())));fb.add(new ArrayList<>(b.frames.subList(ib,b.frames.size())));}
                int gfx=style==1?7392:7390;List<int[]> shots=proj(fa.get(0),gfx);boolean ends=shots.size()==2;for(int[] sh:shots)ends&=sh[1]==60;
                check(ends,(style==1?"ranged":"magic")+" auto in duo: two MAP_PROJANIM "+gfx+" (one per player), each ending on the damage tick");
                if(style==2)check(playerSpot(fa.get(2),7391)&&playerSpot(fb.get(2),7391),"magic auto in duo: the impact 7391 reaches both players on the landing tick");
                hold(d);}
            // ---- live-check previews: ;;nxt boss rakshafx (registered subcommand) plays a role / a raw allow-listed id
            String listed=Native950BossDevCommand.run(a.player,new String[]{"rakshafx","list"});check(listed.contains("magicProjectile")&&listed.contains("breakFree"),"rakshafx list names the fx roles");
            String played=Native950BossDevCommand.run(a.player,new String[]{"rakshafx","magic"});int fa0=a.frames.size();Native950BossSeamAcceptance.tick(1);
            check(played.startsWith("Played magic = 33703")&&npcAnim(new ArrayList<>(a.frames.subList(fa0,a.frames.size())),33703),"rakshafx magic plays 33703 on the caller's Raksha: "+played);
            String raw=Native950BossDevCommand.run(a.player,new String[]{"rakshafx","seq","33704"});fa0=a.frames.size();Native950BossSeamAcceptance.tick(1);
            check(raw.startsWith("Played sequence 33704")&&npcAnim(new ArrayList<>(a.frames.subList(fa0,a.frames.size())),33704),"rakshafx seq 33704 previews an UNBOUND candidate: "+raw);
            String tileRole=Native950BossDevCommand.run(a.player,new String[]{"rakshafx","bombTarget"});fa0=a.frames.size();Native950BossSeamAcceptance.tick(1);
            check(tileRole.contains("on your tile")&&mapAnims(new ArrayList<>(a.frames.subList(fa0,a.frames.size())),7410)==1,"rakshafx bombTarget plays 7410 on the caller's tile");
            check(Native950BossDevCommand.run(a.player,new String[]{"rakshafx","seq","33722"}).contains("not a Raksha presentation.tsv row"),"rakshafx refuses a sequence that is not an NPC SEQ row (33722 is the Shackles' loc sequence)");
            Map<String,Integer> duoRefusals=d.battle.refusalReasons();check(!duoRefusals.containsKey("effects")&&!duoRefusals.containsKey("spotanim"),"duo: no player-effect or spotanim refusals "+duoRefusals);
            w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);

            Map<String,Integer> refusals=e.battle.refusalReasons();int presentation=0;for(String k:refusals.keySet())if(k.startsWith("presentation")||k.equals("spotanim")||k.equals("effects"))presentation+=refusals.get(k);
            check(presentation==0,"no presentation, spotanim or player-effect refusals "+refusals);
            check(Native950BossHooks.failures().isEmpty(),"no hook failures "+Native950BossHooks.failures());
            a.healthy("raksha visuals");b.healthy("raksha visuals duo");
        }finally{w.releaseForTest(a.session);a.released=true;if(b!=null){w.releaseForTest(b.session);b.released=true;}}
    }
    static int A_tele(String name){return Native950BossAttacks.load("raksha").telegraphTicks(name);}
}
