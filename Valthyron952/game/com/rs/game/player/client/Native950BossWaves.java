package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Solo wave lifecycle. Slot13 stores the interrupted/next wave; combat and scenario rules remain with its module. */
final class Native950BossWaves {
    static final class Spawn {
        final int npcId,point;
        Spawn(int npcId,int point){if(npcId<1||point<0)throw new IllegalArgumentException("Invalid wave spawn");this.npcId=npcId;this.point=point;}
    }
    static final class Wave {
        final int number;final List<Spawn> spawns;
        Wave(int number,List<Spawn> spawns){if(number<1||spawns==null||spawns.isEmpty())throw new IllegalArgumentException("Invalid wave");this.number=number;this.spawns=Collections.unmodifiableList(new ArrayList<Spawn>(spawns));}
    }
    static final class Table {
        final String key;private final List<Wave> waves;private final WorldTile[] points;
        private Table(String key,List<Wave> waves,WorldTile[] points){this.key=key;this.waves=Collections.unmodifiableList(waves);this.points=points;}
        static Table load(String key){
            List<Map<String,String>> pointRows=Native950BossDataTable.load(key,"wave-points.tsv");WorldTile[] points=new WorldTile[pointRows.size()];
            for(Map<String,String> row:pointRows){int id=number(row,"point");if(id<0||id>=points.length||points[id]!=null)throw new IllegalStateException("Wave point ids must be contiguous: "+key);int plane=number(row,"plane");if(plane<0||plane>3)throw new IllegalStateException("Invalid wave plane");points[id]=new WorldTile(number(row,"x"),number(row,"y"),plane);}
            TreeMap<Integer,List<Spawn>> groups=new TreeMap<Integer,List<Spawn>>();
            for(Map<String,String> row:Native950BossDataTable.load(key,"waves.tsv")){int wave=number(row,"wave"),point=number(row,"point"),id=number(row,"npcId");if(wave<1||wave>255||point<0||point>=points.length)throw new IllegalStateException("Invalid wave row "+key);List<Spawn> spawns=groups.get(wave);if(spawns==null){spawns=new ArrayList<Spawn>();groups.put(wave,spawns);}spawns.add(new Spawn(id,point));if(spawns.size()>64)throw new IllegalStateException("Unbounded wave "+key);}
            List<Wave> waves=new ArrayList<Wave>();for(Map.Entry<Integer,List<Spawn>> row:groups.entrySet()){if(row.getKey()!=waves.size()+1)throw new IllegalStateException("Wave numbers must be contiguous "+key);waves.add(new Wave(row.getKey(),row.getValue()));}if(waves.isEmpty()||points.length==0)throw new IllegalStateException("Empty wave table "+key);return new Table(key,waves,points);
        }
        private static int number(Map<String,String> row,String field){return Native950BossDataTable.integer(row,field);}
        int count(){return waves.size();}
        Wave wave(int n){if(n<1||n>waves.size())throw new IllegalArgumentException("Invalid wave "+n);return waves.get(n-1);}
        WorldTile[] spawnPoints(){WorldTile[] copy=new WorldTile[points.length];for(int i=0;i<copy.length;i++)copy[i]=new WorldTile(points[i]);return copy;}
    }
    interface Listener {void cleared(Run run,int wave);void finished(Run run);void died(Run run,Player p);}
    interface Controller {
        Native950BossEncounter encounter(Run run,int npcId);
        /** Scenario can rebuild the arena and adjust the authored points before spawning. */
        default void prepare(Run run,int wave){}
        default WorldTile spawnTile(Run run,Spawn spawn){return run.table.points[spawn.point];}
        default boolean required(Run run,NPC npc){return true;}
        default int betweenWaves(Run run){return 1;}
        default boolean blocksTyped(Run run){return false;}
        default void incoming(Run run,Native950BossFight f,Native950BossFight.Incoming hit){}
        default void closed(Run run,boolean preserved){}
        void resume(Player player,int wave);
    }
    private static final Map<String,Controller> CONTROLLERS=new LinkedHashMap<String,Controller>();
    private static final Map<Player,Run> RUNS=new IdentityHashMap<Player,Run>();
    static void register(String key,Controller controller){if(Native950BossModuleTable.row(key)==null||controller==null)throw new IllegalArgumentException("Invalid wave controller");Controller old=CONTROLLERS.putIfAbsent(key,controller);if(old!=null&&old!=controller)throw new IllegalStateException("Duplicate wave controller "+key);}
    static final class Run {
        private final Native950BossInstances.Session session;private final Player player;private final Table table;private final Listener listener;private final Controller controller;private final Native950BossBattle battle;
        private int wave;private boolean logout,stopped,clearing;private long clearAt=-1,nextAt=-1;
        private Run(Native950BossInstances.Session s,Player p,Table t,Listener l,Controller c){session=s;player=p;table=t;listener=l;controller=c;
            WorldTile a=s.instance().tileOf(t.points[0]);if(a==null)throw new IllegalStateException("Wave point outside instance");
            Native950BossAreas.Area arena=new Native950BossAreas.Area(){public boolean contains(WorldTile tile){return s.instance().containsTile(tile);}public WorldTile anchor(){return s.instance().entryTile();}public Native950BossAreas.Area mapped(Native950Instances.Instance i){return this;}};
            battle=s.open(arena,Native950BossRandom.live());battle.roster().admit(p);battle.resumeClock(Math.max(0,Native950BossState.getInt(p,t.key,12,0)));
        }
        Native950BossInstances.Session session(){return session;}Player player(){return player;}int wave(){return wave;}Native950BossBattle battle(){return battle;}boolean logoutRequested(){return logout;}
        boolean blocksTyped(){return controller.blocksTyped(this);}
        void incoming(Native950BossFight f,Native950BossFight.Incoming hit){controller.incoming(this,f,hit);}
        NPC spawn(int npcId,WorldTile source){return battle.spawn(npcId,source,controller.encounter(this,npcId));}
        private void saveClock(){Native950BossState.setInt(player,table.key,12,0,(int)Math.min(Integer.MAX_VALUE,battle.elapsedTicks()));}
        void start(int n){
            if(stopped||n<1||n>table.count())throw new IllegalStateException("Cannot start wave "+n);
            for(NPC npc:new ArrayList<NPC>(battle.npcs()))battle.remove(npc);
            saveClock();wave=n;clearAt=-1;nextAt=-1;clearing=false;controller.prepare(this,n);saveResume(player,table.key,n);
            for(Spawn spawn:table.wave(n).spawns)spawn(spawn.npcId,controller.spawnTile(this,spawn));hud(player,n);
        }
        private void tick(){
            if(stopped)return;
            if(player.hasFinished()){suspend(true);return;}
            if(player.isDead())return; // death hook owns partial rewards and reset
            if(session.instance().released()||!session.instance().contains(player)){stop(player,false);return;}
            long now=Native950BossClock.now();if(nextAt>=0){if(now>=nextAt)start(wave+1);return;}
            for(NPC npc:battle.npcs())if(controller.required(this,npc)&&!npc.hasFinished()&&!npc.isDead()){clearAt=-1;return;}
            if(clearAt<0){int delay=1;for(NPC npc:battle.npcs())if(controller.required(this,npc)){Native950BossFight fight=Native950BossCombat.fight(npc);if(fight!=null)delay=Math.max(delay,fight.profile().deathTicks);}clearAt=now+delay+1;return;}
            if(now<clearAt||clearing)return;clearing=true;listener.cleared(this,wave);if(stopped)return;
            if(wave==table.count()){saveResume(player,table.key,0);stopped=true;RUNS.remove(player);hud(player,0);listener.finished(this);return;}
            if(logout){saveResume(player,table.key,wave+1);suspend(false);if(player.getRealChannel()!=null)player.getRealChannel().close();return;}
            nextAt=now+Math.max(1,controller.betweenWaves(this));
        }
        private void suspend(boolean current){if(stopped)return;saveClock();if(current)saveResume(player,table.key,wave);stopped=true;RUNS.remove(player);hud(player,0);controller.closed(this,resumeWave(player,table.key)>0);if(resumeWave(player,table.key)==0)Native950BossState.setInt(player,table.key,12,0,0);battle.close();if(!session.instance().released())Native950BossInstances.leave(player);}
    }
    private Native950BossWaves() { }
    static Run start(Native950BossInstances.Session s,Player p,Table t,int wave,Listener listener){
        if(s==null||p==null||t==null||listener==null||!s.spec().localSolo()||!t.key.equals(s.key())||!s.members().contains(p)||RUNS.containsKey(p))throw new IllegalArgumentException("Invalid solo wave run");Controller controller=CONTROLLERS.get(t.key);if(controller==null)throw new IllegalStateException("Missing wave controller "+t.key);Run run=new Run(s,p,t,listener,controller);Native950AchievementCombat.waveStarted(p,t.key,wave);RUNS.put(p,run);try{run.start(wave);return run;}catch(RuntimeException|Error failure){run.suspend(false);throw failure;}
    }
    static Run of(Player p){return RUNS.get(p);}
    static String logoutRequest(Player p){Run run=of(p);if(run==null)return null;if(!run.logout){run.logout=true;return "You will log out at the end of this wave. Request logout again to leave immediately and repeat the current wave.";}run.suspend(true);return null;}
    static int resumeWave(Player p,String key){return Math.max(0,Native950BossState.getInt(p,key,13,0));}
    static void saveResume(Player p,String key,int wave){if(wave<0||wave>255)throw new IllegalArgumentException("Invalid saved wave");if(wave==0)Native950BossState.setInt(p,key,12,0,0);if(!Native950BossState.setInt(p,key,13,0,wave))throw new IllegalStateException("Cannot save wave progress");}
    static void tick(){for(Run run:new ArrayList<Run>(RUNS.values()))try{run.tick();}catch(RuntimeException failure){Native950BossHooks.failed("wave:"+run.table.key,"tick",failure);run.suspend(true);}}
    static void stop(Player p,boolean preserve){Run run=of(p);if(run==null)return;if(!preserve)saveResume(p,run.table.key,0);run.suspend(preserve);}
    static void died(Player p){Run run=of(p);if(run==null)return;saveResume(p,run.table.key,0);run.listener.died(run,p);run.suspend(false);}
    static void worldCleared(){for(Run run:new ArrayList<Run>(RUNS.values()))run.suspend(true);}
    static void onLogout(Player p){Run run=of(p);if(run!=null)run.suspend(true);}
    static void onLogin(Player p){for(Map.Entry<String,Controller> row:CONTROLLERS.entrySet()){int wave=resumeWave(p,row.getKey());if(wave>0){row.getValue().resume(p,wave);return;}}}
    /** Wave value is native; chat fallback until the current layout's minigame HUD docking host is verified. */
    static void hud(Player p,int wave){if(p==null||!p.isNative950())return;if(wave<0||wave>63)throw new IllegalArgumentException("HUD wave outside six-bit varbit");p.getVarsManager().setVarBit(15151,wave);if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitLarge(15151,wave));if(wave>0)p.sendMessage("Wave "+wave+".");}
}