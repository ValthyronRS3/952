package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;
import com.rs.network.protocol.modern950.Native950Actions;

/** Glacor Front. Cache950 map6928; Wiki Arch-Glacor oldid37193665. BOSSAUTH fronts: the instance window structs are 37267 / 41050
 * (struct 45594 is the boss-portal entry, p1266 "Arch-Glacor"); the lobby (setup panel 865, channellers) is
 * {@link Native950BArchGlacorLobby}. */
final class Native950BArchGlacor implements Native950BossModule {
    static final String KEY="arch-glacor";
    static final WorldTile PORTAL=new WorldTile(1751,1102,0), OUTSIDE=new WorldTile(1751,1104,0);
    static final WorldTile ENTRY=new WorldTile(1749,1068,1), EXIT=new WorldTile(1746,1069,1);
    static final Native950BossAreas.Area AREA=Native950BossAreas.rect(1744,1056,1778,1072,1);
    static final String[] NAMES={"Glacyte minions","Flurry","Pillars of ice","Frost cannon","Exposed core"};
    final Native950BossEntrances.Entrance[] entrances={new Native950BossEntrances.Entrance(121338,PORTAL,
        new String[]{"Enter","Join instance","Rejoin last instance","Use last custom enrage"},new Native950BossEntrances.Kind[]{
            Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE,Native950BossEntrances.Kind.CUSTOM})};
    final Map<Native950BossBattle,Native950BArchGlacorEncounter> fights=new IdentityHashMap<>();
    final Map<Native950BossInstances.Session,Integer> masks=new IdentityHashMap<>();
    final Map<Native950BossInstances.Session,Long> rearms=new IdentityHashMap<>();
    final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY)
        .template(Native950Instances.Template.timed(KEY,new WorldTile(21,44,1),Native950Instances.Copy.extended(216,128,8,8,1,0,0,1,0)))
        .arrival(ENTRY).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(50).timerMaxPlayers(1)
        .hardMode(false,false).practice(false).spawnSpeeds(false).instanceStruct(37267,-1).music("Arch-Nemesis").onBuilt(this::start).build(); // BOSSAUTH fronts: List of boss music
    final Native950BossInstanceSpec hardSpec=Native950BossInstanceSpec.builder(KEY).template(spec.template())
        .arrival(ENTRY).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(1).timerMaxPlayers(1).hardMode(true,true).practice(true).spawnSpeeds(false)
        .instanceStruct(41050,-1).music("Arch-Nemesis").entryRefusal(p->unlocked(p)?Native950BArchGlacorHardRewards.entryRefusal(p):"Defeat all five mechanics alone in normal mode first.").onBuilt(this::start).build();
    final Native950BArchGlacorHardMode hardMenu=new Native950BArchGlacorHardMode(this);
    static boolean unlocked(Player p){return Native950BossState.getInt(p,KEY,0,1)==1;}
    Native950BArchGlacor(){Native950BossLairState.register(KEY,121339,50180,v->v==1?121340:121341,false,0);Native950BossLairState.register(KEY,CHEST_LOC,50180,v->v==1||v==3?FROZEN_CHEST[0]:FROZEN_CHEST[1],false,0);} // BOSSAUTH fronts: the lobby's Frozen Chest is multiloc 121366 on the same varbit
    public String key(){return KEY;}
    public int[] objectIds(){return new int[]{121338,121339,121340,121341,121284,121366};} // BOSSAUTH fronts: 121366 = the Frozen Chest's map id
    /** BOSSAUTH fronts: the Frozen Chest (wiki 37118705: "collect drops or continue the challenge", map pin 1750,1113) is cache multiloc 121366 (map 6929, type 11 rot 3) on varbit 50180 -> 121367 open (model 70769, as 'Opened chest' 117325) when 1/3, else 121368 closed (model 68884, as 'Locked chest' 117324); the same varbit turns the arena exit into "Claim reward". */
    static final int CHEST_LOC=121366;static final int[] FROZEN_CHEST={121367,121368};static final WorldTile CHEST=new WorldTile(1750,1113,0);
    static boolean chest(WorldObject o){return o!=null&&o.getId()==CHEST_LOC&&o.getPlane()==0&&o.getX()==CHEST.getX()&&o.getY()==CHEST.getY();}
    public int[] npcIds(){return new int[]{28249,28251,28252,28254,28255,28257,28258,28260,28261,28263,28264,28266,28267};} // BOSSAUTH fronts: + Azzanadra (Hardmode)
    static int selected(Player p){return Native950BossState.getInt(p,KEY,0,0)&31;}
    static boolean select(Player p,int mask){return Native950BArchGlacorLobby.setMask(p,mask);}
    Native950BArchGlacorEncounter encounter(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s==null||!KEY.equals(s.key())?null:fights.get(s.battle());}
    Native950BArchGlacorEncounter start(Native950BossInstances.Session s){
        Integer mask=masks.get(s);if(mask==null){mask=0;for(Player p:s.members())if(p.getUsername().trim().toLowerCase().replace(' ','_').equals(s.owner()))mask=selected(p);masks.put(s,mask);}
        Native950BossBattle b=s.open(AREA,Native950BossRandom.live());
        Native950BArchGlacorEncounter e=new Native950BArchGlacorEncounter(this,b,b.hardMode()?31:mask);fights.put(b,e);b.setState(e);b.setScript(e);b.setManualCredit(true);
        b.setLootPolicy(Native950BossLoot.Policy.custom((battle,n,kit)->{if(e.hard)Native950BArchGlacorHardRewards.won(e,kit,(state,streak)->Native950AchievementArchGlacor.won(e,state,streak));else Native950BArchGlacorRewards.allocate(e,kit);}));
        for(int id:new int[]{28242,28243,28244,28245,28246,28247,28248,28249})b.setAddRewards(id,Native950BossBattle.AddRewards.NONE);
        e.spawn();return e;
    }
    void rearm(Native950BArchGlacorEncounter e){if(!e.hard&&e.battle.session()!=null)rearms.put(e.battle.session(),Native950BossClock.now()+30);}
    boolean pendingReward(Player p){Native950BArchGlacorEncounter e=encounter(p);return e!=null&&e.hard&&e.complete&&!e.battle.practice()&&(Native950BArchGlacorHardRewards.meta(p).status!=Native950BArchGlacorHardRewards.READY||!Native950BArchGlacorHardRewards.contents(p).isEmpty());}
    boolean exit(Player p,WorldObject o){Native950BArchGlacorEncounter e=encounter(p);return e!=null&&o!=null&&o.getId()>=121339&&o.getId()<=121341&&same(Native950BossAreas.sourceOf(e.battle.instance(),o),EXIT);}
    public boolean acceptsObject(Player p,WorldObject o,int option){return Native950GlacorSuperheat.handles(o,option)||exit(p,o)&&(option==1||option==2&&pendingReward(p))||chest(o)&&option==1||Native950BossEntrances.accepts(this,entrances,p,o,option);}
    public boolean matches(WorldObject o,int clicked,Player p){return (exit(p,o)||chest(o))&&Native950BossLairState.matches(o,clicked,p);}
    public WorldTile approach(Player p,WorldObject o,int option){if(Native950GlacorSuperheat.handles(o,option))return Native950GlacorSuperheat.approach(p,o);return exit(p,o)?encounter(p).real(1748,1068):null;}
    public void useObject(Player p,WorldObject o,int option){
        if(!acceptsObject(p,o,option))return;if(Native950GlacorSuperheat.handles(o,option)){Native950GlacorSuperheat.cross(p,o);return;}if(exit(p,o)){Native950BArchGlacorEncounter e=encounter(p);if(e.hard&&e.started&&!e.complete){p.sendMessage("You cannot leave during this challenge.");return;}if(pendingReward(p)&&option==1){Native950BArchGlacorHardRewards.open(p);return;}Native950BossInstances.leave(p);return;}
        if(chest(o)){Native950BArchGlacorHardRewards.open(p);return;}
        if(option==1){window(p);return;}if(option==4){lastCustomEnrage(p);return;}Native950BossEntrances.use(this,entrances,p,o,option,spec,null,null);
    }
    boolean entryCurrent(Player p,io.netty.channel.Channel channel,Object controller){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!Native950QuestScene.active(p)&&channel!=null&&channel.isActive()&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&Native950Instances.of(p)==null&&p.getPlane()==0&&Native950BArchGlacorLobby.LOBBY.contains(p);}
    /**
     * BOSSAUTH fronts: "Enter" opens the retail instance window - struct 37267 (up to 50 players; its hard-mode and practice
     * rows hidden by p7426/p7433), or 41050 "Arch-Glacor (HM)" (one fixed player, practice row shown) while hard mode is on at
     * Azzanadra / the setup panel. A hard-mode Start asks the enrage (0-4,000; "Game Jam QoL, Simpler Enrage Scaling" 20 Apr
     * 2026) before the instance is made.
     */
    void window(Player p){
        final io.netty.channel.Channel channel=p.getRealChannel();final Object controller=p.getControlerManager().getControler();
        if(!entryCurrent(p,channel,controller))return;
        final boolean hard=Native950BArchGlacorLobby.hardOn(p);
        Native950BossInstanceWindow.open(p,hard?hardSpec:spec,null,KEY,()->entryCurrent(p,channel,controller),settings->{
            if(!entryCurrent(p,channel,controller))return;
            if(hard){hardMenu.prompt(p,settings.practice);return;}
            settings.hardMode=false;settings.practice=false;Native950BossInstances.create(p,spec,settings);});
    }
    /** "Use last custom enrage": hard mode at the enrage last chosen at the prompt (APPROXIMATED: no window, no prompt). */
    void lastCustomEnrage(Player p){
        int enrage=Native950BArchGlacorLobby.lastCustom(p);
        if(enrage<0||!unlocked(p)){window(p);return;}
        if(Native950BArchGlacorHardRewards.enrage(p)!=enrage&&!Native950BArchGlacorHardRewards.select(p,enrage)){p.sendMessage("Claim your current rewards before choosing a new starting enrage.");return;}
        startHard(p,enrage,false);
    }
    public boolean handlesNpc(Player p,NPC n,int option){
        if(p==null||n==null)return false;if(Native950BArchGlacorLobby.handlesNpc(p,n,option))return true;if(option!=1)return false;Native950BArchGlacorEncounter e=encounter(p);
        return n.getId()==28249&&e!=null&&e.cores.contains(n)&&Native950BossBattle.of(n)==e.battle&&!n.hasFinished();
    }
    public void interactNpc(Player p,NPC n,int option){if(!handlesNpc(p,n,option))return;if(Native950BArchGlacorLobby.handlesNpc(p,n,option)){Native950BArchGlacorLobby.interact(p,n,option);return;}Native950BArchGlacorEncounter e=encounter(p);e.shatter(p,n);}
    // BOSSAUTH fronts: the channellers (both forms of each cache multi-NPC, per-viewer) and the setup panel
    public boolean visible(Player viewer,NPC n){return Native950BArchGlacorLobby.visible(viewer,n);}
    public int populateRegion(int region){return Native950BArchGlacorLobby.populateRegion(region);}
    public boolean isAuthoredRow(int id,int x,int y,int plane){return Native950BArchGlacorLobby.isAuthoredRow(id,x,y,plane);}
    public void afterMovement(Player p,int fromX,int fromY,int fromPlane){Native950BArchGlacorLobby.WATCH.moved(p,fromX,fromY,fromPlane);}
    /** Core Shatter is remote and leaves current combat/channelled abilities intact. */
    static boolean remoteCore(Player p,NPC n,int option){
        if(p==null||n==null||n.getId()!=28249||option!=1)return false;
        Native950BossBattle b=Native950BossBattle.of(n);Native950BArchGlacorEncounter e=b==null?null:b.state(Native950BArchGlacorEncounter.class);
        if(e==null||e.complete||b.closed()||!e.cores.contains(n)||!e.present(p))return false;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();int index=n.getIndex();
        if(!p.getControlerManager().processNPCClick1(n))return true;
        if(channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||com.rs.game.World.getNPCs().get(index)!=n
            ||Native950BossBattle.of(n)!=b||!e.present(p)||n.hasFinished()||n.isDead())return true;
        e.shatter(p,n);return true;
    }
    public String safeDeath(Player p){Native950BArchGlacorEncounter e=encounter(p);return e==null||e.hard?null:"Azzanadra teleports you to safety.";}
    boolean startHard(Player p,int enrage){return startHard(p,enrage,false);}
    boolean startHard(Player p,int enrage,boolean practice){
        if(!unlocked(p)||!Native950BArchGlacorHardRewards.live(p)||enrage<0||enrage>4000||enrage!=Native950BArchGlacorHardRewards.enrage(p))return false;
        String refusal=hardSpec.entryRefusal(p);if(refusal!=null){p.sendMessage(refusal);return false;}
        Native950BArchGlacorEncounter old=encounter(p);if(old!=null){if(!old.hard||!old.complete||!old.present(p)||old.battle.practice()!=practice||old.battle.session().expired())return false;Native950BossInstances.Session session=old.battle.session();rearms.remove(session);start(session);Native950BArchGlacorHardRewards.refresh(p);return encounter(p)!=old;}
        else if(!entryCurrent(p,p.getRealChannel(),p.getControlerManager().getControler()))return false;
        Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=1;settings.hardMode=true;settings.practice=practice;
        Native950BossInstances.Session made=Native950BossInstances.create(p,hardSpec,settings);Native950BArchGlacorHardRewards.refresh(p);return made!=null&&Native950BossInstances.of(p)==made;
    }
    public boolean text(Player p,Native950Actions.StringDialogueAction a){return hardMenu.text(p,a);}
    public boolean handleButton(Player p,Native950Actions.InterfaceAction a){return Native950BArchGlacorLobby.handleButton(p,a)||Native950BArchGlacorHardRewards.handleButton(p,a);}
    public String teleportRefusal(Player p,WorldTile to){Native950BArchGlacorEncounter e=encounter(p);return e!=null&&e.hard&&e.started&&!e.complete?"A magical force prevents your teleport!":null;}
    public void onLogin(Player p){Native950BArchGlacorHardRewards.refresh(p);Native950AchievementArchGlacor.publish(p);Native950BArchGlacorLobby.login(p);}
    public void onLogout(Player p){Native950BArchGlacorLobby.WATCH.forget(p);hardMenu.clear(p);Native950BArchGlacorEncounter e=encounter(p);if(e!=null){e.observe();if(e.started)Native950BArchGlacorHardRewards.died(p,e);}Native950BArchGlacorHardRewards.onLogout(p);}
    public void onPlayerDeath(Player p){Native950BArchGlacorEncounter e=encounter(p);if(e!=null){e.observe();if(e.started)Native950BArchGlacorHardRewards.died(p,e);}}
    public WorldTile respawnTile(Player p){return encounter(p)==null?null:new WorldTile(OUTSIDE);}
    public WorldTile graveTile(Player p){return encounter(p)==null?null:new WorldTile(OUTSIDE);}
    public void worldTick(){fights.keySet().removeIf(Native950BossBattle::closed);long now=Native950BossClock.now();
        for(Map.Entry<Native950BossInstances.Session,Long> r:new ArrayList<>(rearms.entrySet()))if(r.getValue()<=now){rearms.remove(r.getKey());if(!r.getKey().expired()&&!r.getKey().instance().released())start(r.getKey());}
        masks.keySet().removeIf(s->s.instance().released());}
    public void worldCleared(){fights.clear();masks.clear();rearms.clear();hardMenu.prompts.clear();}
    public WorldTile devTile(){return new WorldTile(OUTSIDE);}
    public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
    public String describe(Player p){Native950BArchGlacorEncounter e=encounter(p);return e==null?"Arch-Glacor front":e.describe();}
    public void verifyCacheBindings(){Native950QuestPinFile.verify(Native950BossDataTable.path(KEY,"pins.properties"));Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(entrances);Native950BArchGlacorRewards.ROWS.size();Native950BArchGlacorHardRewards.verify();Native950AchievementArchGlacor.verify();if(!Native950BossAreas.floorFree(ENTRY,1))throw new IllegalStateException("Arch-Glacor arrival blocked");}
    static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
}
