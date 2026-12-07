package com.rs.game.player.client;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Private Desert Treasure combat. Only the current owned actor's committed real death can advance a branch. */
final class Native950QDesertCombat {
    static boolean here(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getNextWorldTile()==null;}
    static Native950NpcCombatProfile profile(int id,int lp,int attack,int defence){return profile(id,lp,attack,defence,100000);}
    static Native950NpcCombatProfile profile(int id,int lp,int attack,int defence,int respawn){
        NPCDefinitions n=NPCDefinitions.getNPCDefinitions(id);int max=param(n,641)/10,acc=param(n,29),arm=param(n,2865);
        return new Native950NpcCombatProfile(id,n.size,n.combatLevel,Math.max(1,lp/10),attack,defence,max/10,param(n,14),6,respawn,-1,-1,-1,(int)Math.round(acc/com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),(int)Math.round(arm/com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),n.name,true,true,true,0,arm,acc,param(n,26),param(n,2848),new int[]{affinity(n,2849),affinity(n,2850),affinity(n,2851),affinity(n,2852)},Native950CombatStyles.MELEE,1,false,true,Native950CombatStyles.MELEE,641,max);
    }
    private static int affinity(NPCDefinitions n,int id){Object v=n.clientScriptData==null?null:n.clientScriptData.get(id);return v instanceof Integer?(Integer)v:-1;}
    private static int param(NPCDefinitions n,int id){Object v=n.clientScriptData==null?null:n.clientScriptData.get(id);if(!(v instanceof Integer))throw new IllegalStateException("Desert Treasure NPC "+n.getId()+" lacks "+id);return(Integer)v;}
    abstract static class Actor implements Native950BossEncounter {
        final Native950QDesertBranch branch;final Player p;final Object channel,controller;final int tag,id;final WorldTile home;final Native950BossAreas.Area area;final Native950NpcCombatProfile profile;final BooleanSupplier current;
        NPC n;Native950BossFight f;boolean closed,completed;
        Actor(Native950QDesertBranch branch,Player p,int tag,int id,WorldTile home,int lifePoints,int attack,int defence,Native950BossAreas.Area area,BooleanSupplier current){this(branch,p,tag,id,home,profile(id,lifePoints,attack,defence),area,current);}
        Actor(Native950QDesertBranch branch,Player p,int tag,int id,WorldTile home,Native950NpcCombatProfile profile,Native950BossAreas.Area area,BooleanSupplier current){this.branch=branch;this.p=p;this.tag=tag;this.id=id;this.home=new WorldTile(home);this.area=area;this.current=current;channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.profile=profile;}
        final boolean spawn(){return spawn(true);}
        final boolean spawn(boolean engage){if(!base()||!area.contains(home))return false;n=Native950QuestNpcs.summon(p,Native950QuestKills.tag(branch,tag),id,home,profile,0,128);if(n==null)return false;f=Native950World.getInstance().nativeCombat().attachEncounter(n,profile,this,null);if(f==null){retire();return false;}if(engage)f.aggress(p);return true;}
        boolean questReady(){return branch.ready(p);}
        final boolean base(){return !closed&&here(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&questReady()&&current.getAsBoolean()&&area.contains(p);}
        final boolean valid(){return base()&&n!=null&&f!=null&&f.npc()==n&&f.encounter()==this&&Native950BossCombat.fight(n)==f&&World.containsNPC(n)&&!n.hasFinished()&&n.getId()==id&&Native950QuestKills.find(p,branch,tag)==n&&Native950QuestNpcs.owner(n)==p;}
        final void retire(){closed=true;if(Native950QuestKills.find(p,branch,tag)==n)Native950QuestKills.retire(p,branch,tag);}
        public final Native950BossAreas.Area arena(Native950BossFight ignored){return area;}
        public final Player selectTarget(Native950BossFight f,List<Player> eligible,Player old,Native950BossFight.Threat threat){return valid()&&combatReady()&&eligible.contains(p)?p:null;}
        boolean combatReady(){return true;}
        public final String attackRequested(Native950BossFight f,Player who){return who==p&&valid()&&combatReady()?null:"That is not your opponent.";}
        public void attached(Native950BossFight f){this.f=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setNextAttack(profile.attackSpeed);}
        public boolean aggressive(Native950BossFight f){return valid()&&combatReady();}
        public boolean tick(Native950BossFight f){return valid();}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(f!=this.f||!valid()||!combatReady()||hit.source()!=p)hit.setLifePoints(0);}
        public final void died(Native950BossFight fight,Player credited){
            if(fight!=f||completed||!valid()||!combatReady()||!n.isDead()||credited!=p||!n.getReceivedDamage().containsKey(p))return;
            if(Native950AchievementImpact.deferDeath(fight,()->died(fight,credited)))return;
            if(Native950AchievementImpact.failed(fight)){closed=true;return;}
            committedDeath();completed=true;closed=true;
        }
        /** Called once after successful enclosing impact; keep the corpse for the native death presentation. */
        abstract void committedDeath();
        public void playerDied(Native950BossFight f,Player who){if(who==p)closed=true;}
        public void left(Native950BossFight f,Player who,Native950BossFight.Leave why){if(who==p&&!(why==Native950BossFight.Leave.DESPAWN&&n!=null&&n.isDead()))closed=true;}
        public void reset(Native950BossFight f){closed=true;}
    }
    private Native950QDesertCombat(){}
}
