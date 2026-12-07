package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.util.*;

/** The actual timed torch puzzle, smoke hazard and private Fareed encounter. */
final class Native950QDesertSmoke extends Native950QDesertBranch {
    static final int KEY=4656,FAREED=1977,ICE_GLOVES=1580;
    static final int[] TORCH={6405,6407,6409,6411},UNLIT={6406,6408,6410,6412},LIT={6413,6414,6415,6416};
    static final WorldTile[] TORCH_TILE={t(3323,9398,0),t(3321,9355,0),t(3204,9350,0),t(3207,9395,0)};
    static final Native950BossAreas.Area DUNGEON=Native950BossAreas.rect(3190,9330,3340,9415,0),ARENA=Native950BossAreas.rect(3306,9364,3328,9388,0);
    final Map<Player,Run> runs=new IdentityHashMap<>();
    static WorldTile t(int x,int y,int z){return new WorldTile(x,y,z);}
    static final class Run {final Object channel;final long[]torches=new long[4];long smoke;Fareed actor;Arrival arrival;Run(Player p){channel=p.getRealChannel();smoke=Native950QuestNpcs.tick()+20;}}
    static final class Arrival{final Object channel,controller;final WorldTile to,request;final long generation;Arrival(Player p,WorldTile to){channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.to=new WorldTile(to);request=p.getNextWorldTile();generation=p.getNative950TeleportArrivalGeneration()+1;}boolean waiting(Player p){return p.getNative950TeleportArrivalGeneration()<generation&&p.getNextWorldTile()==request;}boolean reached(Player p){return Native950QDesertCombat.here(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&to.matches(p)&&p.hasNative950TeleportArrival(generation,request);}}
    Native950QDesertSmoke(Native950QDesertTreasure q){super(q,15,3);}
    int diamondId(){return 4672;}boolean validState(int s){return s==0||s==1||s==2||s==7;}
    public int[]npcIds(){return new int[]{FAREED};}public int[]objectIds(){return new int[]{36002,6439,6405,6407,6409,6411,6420,6451,6452};}public int[]itemIds(){return new int[]{KEY};}
    boolean access(Player p){return q.valid(p)&&q.stage(p)>=Native950QDesertTreasure.MIRRORS;}
    private Run run(Player p){Run r=runs.get(p);if(r!=null&&r.channel!=p.getRealChannel()){clear(p);r=null;}if(r==null){r=new Run(p);runs.put(p,r);}return r;}
    private int torch(WorldObject o){if(o==null)return -1;for(int i=0;i<4;i++)if(o.getId()==TORCH[i]&&o.matches(TORCH_TILE[i]))return i;return -1;}
    private boolean object(WorldObject o){if(o==null)return false;if(o.getId()==36002)return o.matches(t(3310,2962,0));if(o.getId()==6439)return o.matches(t(3205,9379,0));if(torch(o)>=0)return true;if(o.getId()==6420)return o.matches(t(3248,9364,0));return (o.getId()==6451&&o.matches(t(3305,9375,0)))||(o.getId()==6452&&o.matches(t(3305,9376,0)));}
    public boolean acceptsObject(Player p,WorldObject o,int op){return op==1&&object(o);}
    public boolean matches(WorldObject o,int clicked,Player p){int i=torch(o);if(i<0)return false;Run r=runs.get(p);boolean lit=r!=null&&r.channel==p.getRealChannel()&&r.torches[i]>Native950QuestNpcs.tick();return clicked==(lit?LIT[i]:UNLIT[i]);}
    public void publish(Player p){Run r=runs.get(p);long now=Native950QuestNpcs.tick();for(int i=0;i<4;i++)Native950QuestBase.writeBit(p,9484+i,r!=null&&r.channel==p.getRealChannel()&&r.torches[i]>now?1:0);}
    public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op)||!Native950QuestReach.beside(p,o))return;if(!access(p)){p.sendMessage("Discover the diamonds of Azzanadra before entering the smoke dungeon.");return;}int id=o.getId();
        if(id==36002){p.setNextWorldTile(t(3206,9379,0));return;}if(id==6439){p.setNextWorldTile(t(3310,2961,0));return;}
        Run r=run(p);int i=torch(o);if(i>=0){r.torches[i]=Native950QuestNpcs.tick()+500;publish(p);p.sendMessage("You light the torch.");if(allLit(r))p.sendMessage("The path is lit, now claim the key...");return;}
        if(id==6420){if(!allLit(r)){p.sendMessage("The chest reads: Light the path, and find the key...");return;}if(Native950QuestExchange.owns(p,KEY)){p.sendMessage("The chest is empty.");return;}
            if(!ready(p)){p.sendMessage("The chest is empty.");return;}exchange(p,new Item[0],new Item[]{new Item(KEY)},Math.max(1,state(p)),()->object(o)&&Native950QuestReach.beside(p,o)&&runs.get(p)==r&&allLit(r));return;}
        if(p.getX()>3305){if(r.actor!=null){r.actor.retire();r.actor=null;}p.setNextWorldTile(t(3304,9375,0));if(finished(p))reclaimDiamond(p,()->access(p));return;}
        if(state(p)<2&&!Native950QuestExchange.ordinaryHeld(p,KEY,1)){p.sendMessage("This gate is locked.");return;}
        if(finished(p)){reclaimDiamond(p,()->Native950QuestReach.beside(p,o));p.setNextWorldTile(t(3307,9375,0));return;}
        if(!ready(p))return;if(state(p)<2)state(p,2);if(r.actor!=null)r.actor.retire();r.actor=null;p.setNextWorldTile(t(3307,9375,0));r.arrival=new Arrival(p,t(3307,9375,0));p.sendMessage("You unlock the gate and enter the room.");
    }
    private boolean allLit(Run r){for(long t:r.torches)if(t<=Native950QuestNpcs.tick())return false;return true;}
    static boolean protectedSmoke(Player p){Item hat=p.getEquipment().getItem(Equipment.SLOT_HAT);int id=hat==null?-1:hat.getId();return id==4164||id==13277||id==1506||Native950SlayerHelmet.worn(p)||Native950SlayerMasks.protects(p,new int[]{4164});}
    public void playerTick(Player p){Run r=runs.get(p);boolean inside=DUNGEON.contains(p);if(!Native950QDesertCombat.here(p)){if(p.isDead()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())clear(p);return;}if(r!=null&&r.channel!=p.getRealChannel()){clear(p);r=null;}if(r==null&&inside&&access(p))r=run(p);if(r==null)return;
        if(r.arrival!=null&&!r.arrival.waiting(p)){Arrival a=r.arrival;r.arrival=null;if(a.reached(p)&&ready(p)&&state(p)==2&&ARENA.contains(p)){Fareed f=new Fareed(p,r);r.actor=f;if(!f.spawn()){r.actor=null;p.sendMessage("Fareed does not appear. Leave through the gate and try again.");}else f.n.setNextForceTalk(new ForceTalk("You dare trespass in my realm?"));}}
        if(r.actor!=null&&(!r.actor.valid()&&!r.actor.completed||r.actor.completed&&!World.containsNPC(r.actor.n))){r.actor.retire();r.actor=null;}
        long now=Native950QuestNpcs.tick();boolean expired=false;for(int i=0;i<4;i++)if(r.torches[i]>0&&r.torches[i]<=now){r.torches[i]=0;expired=true;p.sendMessage("One of the standing torches burns out...");}if(expired)publish(p);
        if(inside&&now>=r.smoke){r.smoke=now+20;if(!protectedSmoke(p)){int damage=Math.min(20,Math.max(0,p.getHitpoints()-1));if(damage>0)p.applyHit(new Hit(p,damage,Hit.HitLook.REGULAR_DAMAGE));if(Native950QDesertCombat.here(p)&&DUNGEON.contains(p)&&!protectedSmoke(p)){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.MAGIC,Skills.RANGE,Skills.NECROMANCY})p.getSkills().set(skill,Math.max(0,p.getSkills().getLevel(skill)-1));p.sendMessage("The smoke burns your lungs. Wear protective headgear.");}}}
    }
    public void onLogout(Player p){clear(p);}public void onPlayerDeath(Player p){clear(p);}private void clear(Player p){Run r=runs.remove(p);if(r!=null&&r.actor!=null)r.actor.retire();}
    /** Called by the paid-shot seam only for the real target, never inferred from its tile. */
    static boolean ammunition(Player p,NPC target){Native950QDesertTreasure q=Native950QDesertTreasure.module();if(q==null)return false;Run r=q.smoke.runs.get(p);return r!=null&&r.actor!=null&&r.actor.n==target&&r.actor.valid()&&!target.isDead();}
    static java.util.function.BooleanSupplier phase(Native950QDesertSmoke b,Player p,Run r){return ()->b.runs.get(p)==r&&b.state(p)==2;}
    final class Fareed extends Native950QDesertCombat.Actor{
        final Run run;int swings;
        Fareed(Player p,Run r){super(Native950QDesertSmoke.this,p,3,FAREED,t(3314,9375,0),26250,60,60,ARENA,phase(Native950QDesertSmoke.this,p,r));run=r;}
        public boolean playerCombatStep(Native950BossFight f,Player who){if(who!=p||!valid())return true;Item glove=p.getEquipment().getItem(Equipment.SLOT_HANDS);if((glove==null||glove.getId()!=ICE_GLOVES)&&p.getEquipment().getWeaponId()!=-1){Native950EquipmentActions.forcedRemove(p,Equipment.SLOT_WEAPON);p.sendMessage("Fareed's heat forces you to put away your weapon. Wear ice gloves.");return true;}return false;}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming h){super.incoming(f,h);if(h.style()==Native950CombatStyles.MAGIC&&(h.kind()==Native950BossFight.Kind.BASIC||h.kind()==Native950BossFight.Kind.ABILITY||h.kind()==Native950BossFight.Kind.DOT)&&(h.spell()==null||h.spell().element!=Native950Magic.WATER))h.setLifePoints(0);if("Command Putrid Zombie".equals(h.ability()))h.setLifePoints(0);}
        public boolean tick(Native950BossFight f){if(!valid()||f.now()<f.nextAttackTick())return false;boolean melee=f.inMelee(p);if(!melee&&!p.withinDistance(n,4))return false;f.setNextAttack(4);f.hit(p,Native950BossAttack.of(melee?Native950BossAttack.Type.MELEE:Native950BossAttack.Type.MAGIC).name(melee?"Fareed melee":"Fareed flame").range(0,864).build());return false;}
        void committedDeath(){state(p,7);reclaimDiamond(p,()->Native950QDesertCombat.here(p)&&ARENA.contains(p));p.sendMessage("You take the Diamond of Smoke from the ashes of the warrior.");}
    }
}
