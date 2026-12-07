package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.thieving.PickPocketAction;
import com.rs.game.player.actions.thieving.def.PickPocketableNPC;
import com.rs.game.player.actions.thieving.def.Stalls;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Native boundaries around the original pickpocket action and stall data; no parallel skill
 * scheduler. Since the fourth pass every level, base XP, stun, respawn, success chance and loot
 * weight comes from this skill's own RS3-wiki tables ({@link Native950ThievingTables}); the 910
 * enums remain only as the id source for the legacy, non-native code path.
 */
public final class Native950Thieving {
    private static final int[] ANIMATIONS={24887,5074,5075,5078};
    private static final int STALL_ANIMATION=881,STUN_ANIMATION=424;
    private static final Map<String,Object> DEPLETED=new HashMap<>();
    private static final Map<String,Object> SWAPPED=new HashMap<>();
    /** Fresh-target attempt counter: the target key and the attempts made against it. */
    private static final String ATTEMPT_TARGET="native950.thieving.target",ATTEMPT_COUNT="native950.thieving.attempts";
    private Native950Thieving(){}
    /** r6 skillingfix: wiki life points to engine hit points (10 LP each); a remainder rounds up with probability remainder/10. */
    private static int engineHitpointsFromWikiLifePoints(int lifePoints,IntUnaryOperator rolls){
        if(lifePoints<=0)return 0;int whole=lifePoints/10,remainder=lifePoints%10;
        return remainder>0&&rolls.applyAsInt(10)<remainder?whole+1:whole;
    }
    public static boolean verifyCacheBindings(){return Native950ThievingHunterAssets.verifyAll()&&Native950ThievingAssets.verifyAll();}
    public static Set<Integer> pickpocketIds(){return Native950ThievingTables.npcIds();}
    public static Set<Integer> stallIds(){return Native950ThievingTables.stallIds();}
    public static Set<Integer> chestIds(){return Native950ThievingTables.chestParentIds();}
    public static boolean isPickpocket(NPC npc,int option){return target(npc,option)!=null;}

    /** The wiki row bound to this NPC, provided the 950 identity still matches and the option is Pickpocket. */
    public static Native950ThievingTables.Target target(NPC npc,int option){
        if(npc==null||option<1||option>5||!"Pickpocket".equalsIgnoreCase(npc.getNative950MenuOption(option))
                ||!Native950ThievingAssets.npc(npc.getId()))return null;
        return Native950ThievingTables.target(npc.getId());
    }
    public static boolean startPickpocket(Player p,NPC npc,int option){
        Native950ThievingTables.Target data=target(npc,option);
        return p!=null&&p.isNative950()&&data!=null&&p.getActionManager().setAction(new PickPocketAction(npc,new Journey(npc,option,data)));
    }
    public static boolean isStall(WorldObject object,int option){return stall(object,option)!=null;}
    public static Native950ThievingTables.Stall stall(WorldObject object,int option){
        if(object==null||option<1||option>5||!Native950Scenery.isHarvestableShape(object)
                ||!Native950ThievingAssets.object(object.getId()))return null;
        Native950ThievingTables.Stall data=Native950ThievingTables.stall(object.getId());
        if(data==null)return null;
        ObjectDefinitions d=object.getDefinitions();
        if(!d.loaded||d.transforms!=null||d.sizeX<1||d.sizeY<1||d.sizeX>16||d.sizeY>16
                ||d.options==null||option>d.options.length||!isStealOption(d.options[option-1]))return null;
        return data.loot()==null?null:data;
    }
    static boolean isStealOption(String option){return "Steal-from".equalsIgnoreCase(option)||"Steal from".equalsIgnoreCase(option);}
    public static boolean startStall(Player p,WorldObject object,int option){Native950ThievingTables.Stall data=stall(object,option);
        return p!=null&&p.isNative950()&&data!=null&&p.getActionManager().setAction(new StallAction(object,option,data));}
    static boolean underCombat(Player p){return p.getAttackedBy()!=null&&p.getAttackedByDelay()>Utils.currentTimeMillis();}
    /**
     * Wiki "Thieving" #Boost types and stacking: Ring of Vitur +5% and the Magpie familiar +3% on every Thieving
     * action; "Gloves of silence or exoskeleton bracers (+5%)" while pickpocketing - one or the other, never both.
     * The worn-item rules live in {@link Native950ThievingBoosts}.
     */
    public static final int GLOVES_OF_SILENCE=10075,RING_OF_VITUR=59954;
    /**
     * Wiki "Thieving" #Useful items: the four-piece Trahaearn exoskeleton set (the wearable inventory ids; the
     * RS3-wiki pass of 26 Sep 2026 replaced 31766-31769, which carry no Wear option in the 950 cache).
     */
    public static final int EXOSKELETON_HEADBAND=31814,EXOSKELETON_TORSO=31816,EXOSKELETON_LEGS=31818,EXOSKELETON_BRACERS=31820;
    static double equipmentBonus(Player p,boolean pickpocketing){
        if(p==null||p.getEquipment()==null)return 0.0;
        return Native950ThievingBoosts.globalBonus(p)+(pickpocketing?Native950ThievingBoosts.pickpocketBonus(p):0.0);
    }
    /** Thieving XP after the black ibis outfit bonus. */
    static void addXp(Player p,double base){Native950ProductionGloves.award(p,Skills.THIEVING,Native950ThievingBoosts.experience(p,base));}
    /** Wiki respawn seconds, converted at the engine's 0.6 s tick. */
    static int stallRespawnTicks(Native950ThievingTables.Stall data){return data.respawnTicks();}
    private static String key(WorldObject o){return o.getPlane()+":"+o.getX()+":"+o.getY()+":"+Region.OBJECT_SLOTS[o.getType()];}

    /** The wiki's fresh-target attempt counter. Switching target or failing resets it. */
    static int attempts(Player p,String targetKey){
        Object current=p.getTemporaryAttributtes().get(ATTEMPT_TARGET);
        if(!targetKey.equals(current))return 0;
        Object count=p.getTemporaryAttributtes().get(ATTEMPT_COUNT);
        return count instanceof Integer?(Integer)count:0;
    }
    static void recordAttempt(Player p,String targetKey,boolean success){
        if(!success){p.getTemporaryAttributtes().remove(ATTEMPT_TARGET);p.getTemporaryAttributtes().remove(ATTEMPT_COUNT);return;}
        int next=attempts(p,targetKey)+1;
        p.getTemporaryAttributtes().put(ATTEMPT_TARGET,targetKey);
        p.getTemporaryAttributtes().put(ATTEMPT_COUNT,next);
    }

    /**
     * SKILLS15 thieving: the presentation of a caught pickpocket (wiki "Thieving" #Pickpocketing video "Player is stunned by
     * an Al Kharid warrior when pickpocketing failed"; wiki "Stun" #Thieving). The player shows the stun spot animation 80
     * (model 3070, looping sequence 706; in the 910/950 identity table; INFERRED as the thieving stun, preview ;;gfx 80) for
     * the stun, and the target turns on the player with its own cache-published attack sequence
     * ({@link Native950NpcAttackAnimations}), else the human punch 422 (frame sound 4282; INFERRED, the 910 reference
     * action used it), and says the line the 910 reference action used (APPROX, the wiki records no transcript).
     */
    static final int STUN_GRAPHIC=80,PUNCH=422;
    static void caught(Player p,NPC npc,Native950ThievingTables.Target data){
        p.setNextGraphics(new Graphics(STUN_GRAPHIC,5,60)); // delay 5, height 60 as the 910 reference action
        if(npc==null||npc.hasFinished())return;
        int attack=Native950NpcAttackAnimations.attackFor(npc.getId());
        npc.setNextFaceEntity(p);
        npc.setNextAnimation(new Animation(attack>=0?attack:PUNCH));
        boolean farmer=data!=null&&(data.key.startsWith("FARMER")||data.key.startsWith("MASTER_FARMER")||"MARTIN_MASTER_GARDENER".equals(data.key));
        npc.setNextForceTalk(new ForceTalk(farmer?"Cor blimey mate, what are ye doing in me pockets?":"What do you think you're doing?"));
    }

    /** Per-instance state owned by the original PickPocketAction and ActionManager. */
    public static final class Journey {
        private final NPC npc;private final int id,option;private final Native950ThievingTables.Target data;private final IntUnaryOperator rolls,bonusRolls;
        private WorldTile origin;private Object controller;private Item[] rewards;private boolean resolved;private int multiplier;private boolean warned;
        public Journey(NPC npc,int option,Native950ThievingTables.Target data){
            this(npc,option,data,bound->ThreadLocalRandom.current().nextInt(bound),bound->ThreadLocalRandom.current().nextInt(bound));
        }
        /** Legacy entry point: the 910 enum name is the table key, so the original action keeps working. */
        public Journey(NPC npc,PickPocketableNPC data){this(npc,data,bound->ThreadLocalRandom.current().nextInt(bound));}
        Journey(NPC npc,PickPocketableNPC data,IntUnaryOperator rolls){
            this(npc,3,Native950ThievingTables.targetByKey(data==null?"":data.name()),rolls,bound->bound-1);
        }
        Journey(NPC npc,int option,Native950ThievingTables.Target data,IntUnaryOperator rolls,IntUnaryOperator bonusRolls){
            this.npc=npc;this.id=npc.getId();this.option=option;this.data=data;this.rolls=rolls;this.bonusRolls=bonusRolls;
        }
        private String targetKey(){return npc.getIndex()+":"+id;}
        public boolean start(Player p){
            origin=new WorldTile(p);controller=p.getControlerManager().getControler();
            if(data==null||!valid(p)||target(npc,option)!=data)return false;
            if(!prepare(p))return false;
            Native950AchievementThieving.attempt(p,data);
            p.sendMessage("You attempt to pick the "+npc.getName().toLowerCase(Locale.ROOT)+"'s pocket.");
            p.getActionManager().setActionDelay(2);return true;
        }
        private boolean prepare(Player p){
            int level=p.getSkills().getLevel(Skills.THIEVING),agility=p.getSkills().getLevel(Skills.AGILITY);
            // The per-attempt multiple-loot chance is not published; 9.8% is a stated local approximation.
            multiplier=bonusRolls.applyAsInt(1000)<98?data.tier(level,agility):1;
            int animation=ANIMATIONS[Math.max(0,Math.min(ANIMATIONS.length-1,multiplier-1))];
            if(!Native950ThievingHunterAssets.verified("sequence",animation)
                    ||!Native950ThievingHunterAssets.verified("sequence",STUN_ANIMATION))return false;
            Native950ThievingTables.LootTable table=data.loot();
            List<Item> selected=new ArrayList<>();
            if(table!=null)for(int i=0;i<multiplier;i++)Collections.addAll(selected,Native950QTheDigSite.pickpocketLoot(p,npc,table.roll(rolls),rolls));
            rewards=Native950LeagueRelics.stolen(p,Native950ThievingBoosts.noteForCape(p,selected.toArray(new Item[0])));
            if(rewards.length>0&&!Native950Skilling.canGiveItems(p,rewards)){p.sendMessage("Your backpack has no room for the stolen items.");return false;}
            p.setNextFaceEntity(npc);p.setNextAnimation(new Animation(animation));return true;
        }
        public boolean process(Player p){return !resolved&&valid(p);}
        private boolean valid(Player p){
            if(data==null||!Native950ThievingHunterAssets.ready(p,origin,controller)||!Native950ThievingHunterAssets.npcCurrent(npc,id)
                    ||!Native950ThievingHunterAssets.npcReach(p,npc)||underCombat(p)||target(npc,option)!=data)return false;
            if(p.getSkills().getLevel(Skills.THIEVING)<data.level){p.sendMessage("You need Thieving level "+data.level+" to pick this pocket.");return false;}
            String locked=Native950ThievingSkills15LockOut.refusal(p,npc,data); // SKILLS15 thieving: Rogues' Castle / Arc / Prifddinas lock-outs
            if(locked!=null){p.sendMessage(locked);return false;}
            return true;
        }
        public int finish(Player p){
            if(!process(p))return -1;
            Native950SkillingPets.timed(p,Skills.THIEVING,3);
            int level=p.getSkills().getLevel(Skills.THIEVING),tries=attempts(p,targetKey());
            // Wiki "Blackjacks": a knocked-out target can be pickpocketed automatically, once or twice
            // depending on the target, and the Villager row pays its own experience while unconscious.
            Native950ThievingBlackjack.Knockout cosh=Native950ThievingBlackjack.spend(p,npc)
                    ?Native950ThievingBlackjack.knockoutFor(npc):null;
            if(cosh!=null){
                if(rewards.length>0&&!Native950Skilling.giveItems(p,rewards)){resolved=true;p.sendMessage("Your backpack has no room for the stolen items. You stop pickpocketing.");return -1;}
                recordAttempt(p,targetKey(),true);
                Native950AchievementThieving.picked(p,npc,data);
                Native950LeaguesLumbridge.stolen(p,data.key,rewards);
                p.addTimesStolen();addXp(p,cosh.pickpocketXp);
                p.sendMessage("You pick the unconscious target's pocket.");
                if(!valid(p)||!prepare(p)){resolved=true;return -1;}
                return 2;
            }
            int chance=Native950ThievingChance.basisPoints(level,data.level,tries,data.boostPercent,data.boostAttempts+Native950InventionSkillDevices.oblivious(p),equipmentBonus(p,true)+Native950InventionSupportDevices.distractingSoul(p)); // BIG8P2 invention: Oblivious, soul-in-a-box
            Native950InventionSkillDevices.obliviousKept(p,tries,data.boostAttempts); // BIG8P2 invention
            chance=Native950ArchaeologyRelicEffects.stickyFingersChance(p,chance,tries,data.boostAttempts); // BIG8P2 archaeology: Sticky Fingers (0.17% decay)
            if(Native950LeagueRelics.goldenTouch(p))chance=10000;
            if(chance<10000&&!warned){warned=true;p.sendMessage("Your pickpocket target becomes aware of your presence.");}
            if(rolls.applyAsInt(10000)>=chance){
                recordAttempt(p,targetKey(),false);
                Native950ThievingGloves.failedPickpocket(p);
                if(data.stunTicks<=0){resolved=true;p.sendMessage("You fail to pick the pocket.");Native950ThievingSkills15LockOut.caught(p,npc,data);return -1;} // SKILLS15 thieving: Arc / Prifddinas strikes
                // Wiki "Thieving" #Stunning: a dodge avoids the stun and damage and resets the target's success rate
                // (the failure above already reset it); the featherfingered necklace page adds that the player
                // "would continue to automatically pickpocket".
                if(Native950ThievingBoosts.dodgeStun(p,rolls,"FAIRY_TRADER".equals(data.key))!=null){
                    p.sendMessage("You fail to pick the pocket, but avoid being stunned.");
                    if(!valid(p)||!prepare(p)){resolved=true;return -1;}
                    return 2;
                }
                resolved=true;
                p.setNextAnimation(new Animation(STUN_ANIMATION));
                caught(p,npc,data); // SKILLS15 thieving: the stun spot animation and the target's reaction
                Native950ThievingSkills15LockOut.caught(p,npc,data); // SKILLS15 thieving: Rogues' Castle floor lock-out
                // Native life points/display are owned here, as in Native950MeleeCombat.damage.
                // General skill-death recovery is not yet ported, so an ordinary stun leaves 1 HP.
                // r6 skillingfix: the wiki stun ("Man": "10 + 3% of base life points") is in life points; the engine
                // counts one hit point per ten. Evaluate it on life points, then convert (round-5 applied 10 LP as 100).
                int damage=Math.min(engineHitpointsFromWikiLifePoints(data.stunDamage(p.getMaxHitpoints()*10,rolls),rolls),Math.max(0,p.getHitpoints()-1));
                p.setHitpoints(p.getHitpoints()-damage);p.getNextHits().add(new Hit(npc,damage,Hit.HitLook.MELEE_DAMAGE,0));p.addHitBars();p.refreshHitPoints();
                p.lock(data.stunTicks);p.sendMessage("You fail to pick the pocket and are stunned.");return -1;
            }
            if(rewards.length>0&&!Native950Skilling.giveItems(p,rewards)){resolved=true;p.sendMessage("Your backpack has no room for the stolen items. You stop pickpocketing.");return -1;}
            recordAttempt(p,targetKey(),true);
            Native950AchievementThieving.picked(p,npc,data);
            Native950LeaguesLumbridge.stolen(p,data.key,rewards);
            p.addTimesStolen();addXp(p,Native950ArchaeologyRelicEffects.stickyFingersXp(p,data.baseXp)); // BIG8P2 archaeology: Sticky Fingers (-33% XP)
            Native950DivinationBuffs.shard(p,Native950DivinationMemorial.Engram.TIME); // SKILLS11P2 divination: Sempiternal Souvenirs
            // Camouflage outfits: "chance to double pickpocket (gives additional loot but no additional experience)".
            int lots=multiplier,twice=Native950ThievingBoosts.doublePickpocketPercent(p);
            if(twice>0&&rewards.length>0&&rolls.applyAsInt(100)<twice&&Native950Skilling.canGiveItems(p,rewards)&&Native950Skilling.giveItems(p,rewards))lots*=2;
            p.sendMessage(lots>1?"You successfully steal "+lots+" lots of loot.":"You successfully pick the pocket.");
            if(id==613){resolved=true;return -1;} // Dig Site workmen do not repeat automatically (RS3 Wiki).
            if(!valid(p)||!prepare(p)){resolved=true;return -1;}
            // BIG8P2 merge: Sticky Fingers (archaeology) picks the repeat delay, the pickpocketing bag (invention) charges on it.
            return Native950InventionSkillDevices.pickpocketed(p,data.baseXp,Native950ArchaeologyRelicEffects.stickyFingers(p)?1:2); // ActionManager's countdown makes 2 three engine ticks per repeat
        }
        public void stop(Player p){if(!resolved)p.setNextAnimation(new Animation(-1));resolved=true;rewards=null;p.setNextFaceEntity(null);p.getActionManager().setActionDelay(3);}
    }

    static final class StallAction extends Action {
        private final WorldObject object;private final int option;private final Native950ThievingTables.Stall data;private final IntUnaryOperator rolls;
        private WorldTile origin;private Object controller;private Item[] reward;private boolean resolved;
        StallAction(WorldObject object,int option,Native950ThievingTables.Stall data){
            this(object,option,data,bound->ThreadLocalRandom.current().nextInt(bound));
        }
        StallAction(WorldObject object,int option,Native950ThievingTables.Stall data,IntUnaryOperator rolls){
            this.object=object;this.option=option;this.data=data;this.rolls=rolls;
        }
        @Override public boolean start(Player p){
            origin=new WorldTile(p);controller=p.getControlerManager().getControler();
            if(!process(p)||!Native950ThievingHunterAssets.verified("sequence",STALL_ANIMATION))return false;
            reward=Native950LeagueRelics.stolen(p,data.loot().roll(rolls));
            if(reward.length>0&&!Native950Skilling.canGiveItems(p,reward)){p.sendMessage("Your backpack has no room for the stolen items.");return false;}
            Native950AchievementThieving.stallAttempt(p,object);
            p.setNextFaceWorldTile(object);p.setNextAnimation(new Animation(STALL_ANIMATION));setActionDelay(p,2);return true;
        }
        @Override public boolean process(Player p){
            if(resolved||!Native950ThievingHunterAssets.ready(p,origin,controller)||underCombat(p)||stall(object,option)!=data
                    ||!Native950Woodcutting.current(object)||!Native950Mining.inReach(p,object)||DEPLETED.containsKey(key(object)))return false;
            if(p.getSkills().getLevel(Skills.THIEVING)<data.level){p.sendMessage("You need Thieving level "+data.level+" to steal from this stall.");return false;}return true;
        }
        @Override public int processWithDelay(Player p){
            if(!process(p)||(reward.length>0&&!Native950Skilling.giveItems(p,reward)))return -1;
            p.addTimesStolen();addXp(p,data.baseXp);Native950SkillingPets.timed(p,Skills.THIEVING,3);p.sendMessage("You steal from the stall.");
            Native950AchievementEvents.stall(p,data.lootTable);
            if("stall_darkmeyer_potion".equals(data.lootTable))Native950LeaguesGlobal.darkmeyerPotion(p);
            Native950AchievementThieving.stallLoot(p,object,data.lootTable);
            if(Native950LeagueRelics.goldenTouch(p)){reward=Native950LeagueRelics.stolen(p,data.loot().roll(rolls));return 2;}
            deplete(object,data);resolved=true;return -1;
        }
        @Override public void stop(Player p){if(!resolved)p.setNextAnimation(new Animation(-1));setActionDelay(p,3);}
    }

    /**
     * Take the stall out of service for its wiki respawn window. When the 950 cache publishes an
     * "empty" variant of the same stall the object is swapped to it, exactly as retail renders a
     * looted stall; otherwise the object is removed as the third-pass code did.
     */
    static void deplete(final WorldObject object,final Native950ThievingTables.Stall data){
        final String key=key(object);final Object token=new Object();DEPLETED.put(key,token);
        final int empty=data.emptyObjectId;
        final boolean swap=empty>0&&Native950ThievingAssets.object(empty);
        final WorldObject replacement=swap?new WorldObject(empty,object.getType(),object.getRotation(),object.getX(),object.getY(),object.getPlane()):null;
        if(swap){SWAPPED.put(key,token);World.spawnObject(replacement);}
        else World.removeObject(object);
        WorldTasksManager.schedule(new WorldTask(){@Override public void run(){
            if(DEPLETED.get(key)!=token)return;DEPLETED.remove(key);SWAPPED.remove(key);
            if(replacement!=null)World.removeObject(replacement);
            WorldObject current=World.getRegion(object.getRegionId()).getObjectWithType(object.getPlane(),object.getXInRegion(),object.getYInRegion(),object.getType());
            if(current==null||current.getId()!=object.getId())World.spawnObject(object);
        }},stallRespawnTicks(data));
    }

    /** Kept so the 910 stall enum still compiles against this class on the non-native path. */
    static int[] loot(Stalls data){return data.getItem();}
}
