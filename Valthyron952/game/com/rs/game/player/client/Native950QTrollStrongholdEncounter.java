package com.rs.game.player.client;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
import static com.rs.game.player.client.Native950QTrollStronghold.*;

/** Private quest actors; real combat deaths mint keys, and Dad's committed lethal interception opens his choice. */
final class Native950QTrollStrongholdEncounter {
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(2913,3597,2930,3618,0);
    static final int[] IDS={DAD,1115,1116,1117,1128,1129,GODRIC,EADGAR};
    static final WorldTile[] HOMES={DAD_TILE,t(2831,10086,2),t(2822,10073,2),t(2829,10100,2),t(2832,10079,0),t(2832,10083,0),GODRIC_TILE,EADGAR_TILE};
    static final Map<Player,Run> RUNS=new IdentityHashMap<>();
    static final class Run { final Player player;final Object channel;final NPC[] npcs=new NPC[8];final long[] respawn=new long[8],escaping=new long[8];Dad dad;Run(Player p){player=p;channel=p.getRealChannel();} }
    static boolean owns(Player p,NPC n){Run r=RUNS.get(p);if(r==null||r.channel!=p.getRealChannel()||n==null||Native950QuestNpcs.owner(n)!=p)return false;for(int i=0;i<r.npcs.length;i++)if(r.npcs[i]==n&&Native950QuestKills.find(p,module(),i)==n)return true;return false;}
    static boolean here(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static void clear(Player p){Run r=RUNS.remove(p);if(r==null)return;if(r.dad!=null)r.dad.closed=true;for(int i=0;i<8;i++)Native950QuestKills.retire(p,module(),i);}
    static NPC summon(Run r,int slot){NPC old=r.npcs[slot];if(old!=null&&World.containsNPC(old)&&!old.hasFinished())return old;
        if(Native950QuestNpcs.tick()<r.respawn[slot])return null;
        Native950NpcCombatProfile profile=slot==0?profile(DAD,23550,55):slot<4?profile(IDS[slot],14550,65):slot<6?profile(IDS[slot],9200,54):null;
        NPC n=Native950QuestNpcs.summon(r.player,Native950QuestKills.tag(module(),slot),IDS[slot],HOMES[slot],profile,0,64);r.npcs[slot]=n;return n;
    }
    static Native950NpcCombatProfile profile(int id,int lp,int level){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(id);int max=param(n,641)/10,acc=param(n,29),arm=param(n,2865);return new Native950NpcCombatProfile(id,n.size,n.combatLevel,lp/10,level,level,max/10,param(n,14),6,60,-1,-1,-1,(int)Math.round(acc/com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),(int)Math.round(arm/com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),n.name,true,true,true,0,arm,acc,param(n,26),param(n,2848),new int[]{param(n,2849),param(n,2850),param(n,2851),param(n,2852)},Native950CombatStyles.MELEE,1,false,true,Native950CombatStyles.MELEE,641,max);}
    static int param(NPCDefinitions n,int id){Object x=n.clientScriptData.get(id);if(!(x instanceof Integer))throw new IllegalStateException("Missing troll parameter "+id);return(Integer)x;}
    static void startDad(Native950QTrollStronghold q,Player p){if(!q.active(p)||q.flag(p,DAD_DEFEATED)||!here(p)||!ARENA.contains(p))return;Run r=RUNS.computeIfAbsent(p,Run::new);if(r.channel!=p.getRealChannel()){clear(p);return;}NPC n=summon(r,0);if(n==null){p.sendMessage("Dad cannot challenge you just now. Try again in a moment.");return;}if(r.dad==null||r.dad.n!=n){r.dad=new Dad(q,r,n);r.dad.f=Native950World.getInstance().nativeCombat().attachEncounter(n,n.getNative950CombatProfile(),r.dad,null);}n.setNextForceTalk(new ForceTalk("No human pass through arena without defeating Dad!"));r.dad.f.aggress(p);}
    static void tick(Native950QTrollStronghold q,Player p){
        Run r=RUNS.get(p);if(!q.active(p)||!here(p)){if(r!=null)clear(p);return;}
        boolean strong=p.getX()>=2816&&p.getX()<=2855&&p.getY()>=10045&&p.getY()<=10112;
        if(r!=null&&(r.channel!=p.getRealChannel()||!strong&&!ARENA.contains(p))){clear(p);r=null;}
        if(strong&&q.flag(p,DAD_DEFEATED)){if(r==null)r=RUNS.computeIfAbsent(p,Run::new);for(int i=1;i<8;i++){if(i>=4&&!q.flag(p,PRISON_OPEN))continue;if(i==6&&q.freed(p,GODRIC)||i==7&&q.freed(p,EADGAR))continue;if(p.getPlane()==HOMES[i].getPlane()&&p.withinDistance(HOMES[i],16))summon(r,i);}}
        if(ARENA.contains(p)&&!q.flag(p,DAD_DEFEATED)&&p.getNextWorldTile()==null){
            if(r!=null&&r.dad!=null&&r.dad.closed){clear(p);r=null;}
            if(r==null||r.dad==null){startDad(q,p);r=RUNS.get(p);}
        }
        if(r!=null){for(int i=6;i<8;i++)if(r.escaping[i]>0){NPC n=r.npcs[i];if(n==null||!World.containsNPC(n)||Native950QuestNpcs.tick()>=r.escaping[i]||n.getY()<=10050){Native950QuestKills.retire(p,q,i);r.npcs[i]=null;r.escaping[i]=0;}else if(n.getNextWorldTile()==null){if(n.getY()>10052)n.addWalkSteps(2835,n.getY()-1,1,true);else n.addWalkSteps(2824,10050,1,true);}}if(r.dad!=null)r.dad.publishChoice();}
    }
    static String attackRefusal(Native950QTrollStronghold q,Player p,NPC n){
        if(n==null)return null;
        if(n.getId()==DAD&&ARENA.contains(n)){if(q.at(p,COMPLETE))return null;if(!q.active(p)||q.flag(p,DAD_DEFEATED))return "You don't need to fight him again.";if(!owns(p,n))return "Try passing through the arena gate to challenge Dad.";}
        if(Native950QuestNpcs.owned(n)&&Native950QuestNpcs.owner(n)!=p)return "That is not your opponent.";
        return null;
    }
    static boolean visible(Native950QTrollStronghold q,Player p,NPC n){if(p==null||n==null)return true;if(Native950QuestNpcs.owner(n)!=null)return true;
        if(n.getId()==DAD&&ARENA.contains(n))return !q.active(p)||q.flag(p,DAD_DEFEATED);
        if((n.getId()==GODRIC||n.getId()==1114)&&n.getPlane()==0&&n.withinDistance(GODRIC_TILE,8))return false;
        if((n.getId()==EADGAR||n.getId()==1113)&&n.getPlane()==0&&n.withinDistance(EADGAR_TILE,8))return false;
        if(q.active(p)&&q.flag(p,DAD_DEFEATED))for(int i=1;i<6;i++)if(n.getPlane()==HOMES[i].getPlane()&&n.withinDistance(HOMES[i],5)&&(n.getId()==IDS[i]||i==4&&n.getId()==1126||i==5&&n.getId()==1127))return false;
        if(n.getId()==EADGAR&&n.getPlane()==2&&n.withinDistance(t(2890,10086,2),8))return q.freed(p,EADGAR);
        return true;
    }
    static void died(Native950QTrollStronghold q,Player p,NPC n){if(!here(p)||!q.active(p)||!owns(p,n)||!n.isDead())return;Run r=RUNS.get(p);int slot=-1;for(int i=1;i<6;i++)if(r.npcs[i]==n)slot=i;if(slot<0||!q.flag(p,DAD_DEFEATED)||slot>=4&&!q.flag(p,PRISON_OPEN))return;
        if(!Native950QuestKills.creditOnce(q,p,n))return;r.respawn[slot]=Native950QuestNpcs.tick()+60;int key=slot<4?PRISON_KEY:slot==4?CELL_KEY_1:CELL_KEY_2;
        if(slot<4&&q.flag(p,PRISON_OPEN)||slot==4&&q.freed(p,GODRIC)||slot==5&&q.freed(p,EADGAR))return;
        Native950QuestGroundItems.ensurePrivate(p,key,new WorldTile(n));
    }
    static void pickpocket(Native950QTrollStronghold q,Player p,NPC n){if(!here(p)||!q.active(p)||!q.flag(p,PRISON_OPEN)||!owns(p,n)||!Native950QuestReach.nearNpc(p,n)||n.isDead())return;int slot=n.getId()==1128?4:n.getId()==1129?5:-1;if(slot<0)return;int key=slot==4?CELL_KEY_1:CELL_KEY_2;
        if(p.getSkills().getLevel(Skills.THIEVING)<30){p.sendMessage("You need level 30 Thieving to pick this guard's pocket.");return;}
        p.sendMessage("You attempt to pick the guard's pocket.");if(Native950QuestExchange.owns(p,key)||q.freed(p,slot==4?GODRIC:EADGAR)){p.sendMessage("You pick the guard's pocket but find nothing.");return;}
        int chance=Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING),60,300);
        if(Native950BossRandom.live().between(0,9999)>=chance){p.sendMessage("You fail to pick the guard's pocket.");n.setNative950Definition(slot==4?1126:1127);n.setNextForceTalk(new ForceTalk("What you think you doing?"));Native950World.getInstance().nativeCombat().provoke(p,n);return;}
        if(Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(key)},()->q.word(p),()->q.active(p)&&q.flag(p,PRISON_OPEN)&&owns(p,n)&&!n.isDead()&&n.getId()==IDS[slot]&&Native950QuestReach.nearNpc(p,n)&&!Native950QuestExchange.owns(p,key),()->{}))p.sendMessage("You pick the guard's pocket and find a key.");else p.sendMessage("You need room in your backpack for the key.");
    }
    static NPC prisoner(Player p,int who){Run r=RUNS.get(p);int slot=who==GODRIC?6:7;NPC n=r==null?null:r.npcs[slot];return n!=null&&owns(p,n)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&n.getId()==who&&n.matches(HOMES[slot])&&n.getNextWorldTile()==null?n:null;}
    static void released(Player p,int who){Run r=RUNS.get(p);if(r==null)return;int slot=who==GODRIC?6:7;NPC n=r.npcs[slot];if(n!=null){n.setNextForceTalk(new ForceTalk(who==GODRIC?"Thank you my friend.":"Thanks! I'm off back home!"));n.setNextWorldTile(t(2834,who==GODRIC?10078:10082,0));r.escaping[slot]=Native950QuestNpcs.tick()+80;}}
    static final class Dad implements Native950BossEncounter {
        final Native950QTrollStronghold q;final Run r;final Player p;final NPC n;Native950BossFight f;boolean pending,choice,kill,closed;long choiceGeneration;
        Dad(Native950QTrollStronghold q,Run r,NPC n){this.q=q;this.r=r;p=r.player;this.n=n;}
        boolean valid(){return !closed&&RUNS.get(p)==r&&r.dad==this&&owns(p,n)&&here(p)&&ARENA.contains(p)&&q.active(p)&&!q.flag(p,DAD_DEFEATED)&&World.containsNPC(n)&&!n.hasFinished();}
        public Native950BossAreas.Area arena(Native950BossFight f){return ARENA;}
        public boolean aggressive(Native950BossFight f){return !pending&&!choice;}
        public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){return valid()&&eligible.contains(p)?p:null;}
        public String attackRequested(Native950BossFight f,Player a){return a!=p||!valid()?"That is not your challenge.":pending||choice?"Dad has surrendered.":null;}
        public void attached(Native950BossFight f){this.f=f;f.setRespawn(Native950BossFight.Respawn.NEVER);f.setDefences(Native950BossDefences.builder().stunImmune(true).build());f.setNextAttack(f.profile().attackSpeed);}
        public boolean move(Native950BossFight f){return pending||choice;}
        public boolean tick(Native950BossFight f){if(!valid()||pending||choice||!f.inMelee(p)||f.now()<f.nextAttackTick())return false;f.setNextAttack(f.profile().attackSpeed);
            boolean swing=f.random().chance(0.2);Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name(swing?"Dad giant swing":"Dad melee").range(0,1925).build();
            Native950BossFight.Result hit=f.hit(p,a);if(swing&&hit.applied()&&!hit.missed()&&!p.isDead()&&valid()){int dx=Integer.signum(p.getX()-(n.getX()+1)),dy=Integer.signum(p.getY()-(n.getY()+1));if(Math.abs(p.getX()-(n.getX()+1))>=Math.abs(p.getY()-(n.getY()+1)))dy=0;else dx=0;WorldTile last=new WorldTile(p);for(int i=1;i<=4;i++){WorldTile to=t(p.getX()+i*dx,p.getY()+i*dy,p.getPlane());if(!ARENA.contains(to)||!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1)||!World.checkWalkStep(last.getPlane(),last.getX(),last.getY(),dx,dy,1))break;last=to;}if(!last.matches(p))f.knockback(p,last,2);f.stun(p,3);}return false;
        }
        public int lethal(Native950BossFight f,Native950BossFight.Incoming h){if(f!=this.f||!valid()||h.source()!=p)return 10;if(kill)return 0;pending=true;choiceGeneration++;return 10;}
        void publishChoice(){if(!valid())return;if(pending&&n.getHitpoints()==1&&!n.isDead()){pending=false;choice=true;f.setUntargetable(true);f.disengage();f.clearPlayerDots();}if(choice&&p.getDialogueManager().getDialogue()==null)Native950QTrollStrongholdTalk.surrender(q,p,this,choiceGeneration);}
        void decide(long generation,boolean finish){if(!valid()||!choice||generation!=choiceGeneration||n.isDead()||n.getHitpoints()!=1)return;choice=false;if(finish){kill=true;f.setUntargetable(false);f.aggress(p);}else{q.dadDefeated(p);closed=true;f.disengage();Native950QuestKills.retire(p,q,0);r.npcs[0]=null;}}
        public void died(Native950BossFight f,Player credited){if(f==this.f&&valid()&&n.isDead()&&kill&&credited==p){q.dadDefeated(p);closed=true;}}
        public void reset(Native950BossFight f){if(!pending&&!choice)closed=true;}
        public void left(Native950BossFight f,Player who,Native950BossFight.Leave why){if(who==p&&!pending&&!choice)closed=true;}
    }
}
