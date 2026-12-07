package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.Hit;
import java.io.InputStream;
import java.security.MessageDigest;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Cache-bound conjured spirits. Their damage snapshots Necromancy ability damage at summon time.
 * Conjures, commands, spirit pacts and Life Transfer share this session owner. */
public final class Native950Conjures {
    public static final int ECTOPLASM=55336,DURATION_TICKS=70;
    private static final Object KEY=new Object();
    private static final Map<NPC,Player> OWNERS=new IdentityHashMap<NPC,Player>();
    private Native950Conjures(){}
    public static final class Spirit {
        public final String name;public final int npcId,level,interval,minPercent,maxPercent;public final boolean heals;
        Spirit(String n,int id,int l,int interval,int min,int max,boolean h){name=n;npcId=id;level=l;this.interval=interval;minPercent=min;maxPercent=max;heals=h;}
    }
    public static final List<Spirit> SPIRITS=Collections.unmodifiableList(Arrays.asList(
        new Spirit("Skeleton Warrior",30265,2,5,22,28,false),new Spirit("Putrid Zombie",30266,40,6,18,22,false),
        new Spirit("Vengeful Ghost",30267,40,7,18,22,true),new Spirit("Phantom Guardian",31142,70,0,0,0,false)));
    private static final class Active{Spirit spirit;NPC npc;int remaining,nextAttack,age,rage,commandHits,valour,poisonTicks,explodeAt;long commandReady;boolean commanded;double base;}
    private static final class State{final List<Active> active=new ArrayList<Active>();final Map<Active,Integer> exiting=new IdentityHashMap<Active,Integer>();}
    private static State state(Player p){Object o=p.getTemporaryAttributtes().get(KEY);if(o instanceof State)return (State)o;State s=new State();p.getTemporaryAttributtes().put(KEY,s);return s;}
    private static Active get(Player p,int index){if(index<0||index>=SPIRITS.size())return null;for(Active a:state(p).active)if(a.spirit==SPIRITS.get(index))return a;return null;}
    public static boolean active(Player p,int index){return get(p,index)!=null;}
    public static int remaining(Player p,int index){Active a=get(p,index);return a==null?0:Math.max(0,a.remaining);}
    public static int activeCount(Player p){return state(p).active.size();}
    public static boolean isConjure(NPC n){return OWNERS.containsKey(n);}
    public static int capacity(Player p){int l=p.getSkills().getLevelForXp(Skills.NECROMANCY);return l>=106?4:l>=84?3:l>=52?2:1;}
    public static boolean hasSiphon(Player p){Item main=p.getEquipment().getItem(Equipment.SLOT_WEAPON);ItemDefinitions d=main==null?null:Native950CacheItems.definition(main.getId());return d!=null&&d.getCSOpcode(8898,0)==1;}
    public static boolean maintainsConnection(Player p){if(hasConduit(p))return true;Item off=p.getEquipment().getItem(Equipment.SLOT_SHIELD);String n=off==null?"":off.getName().toLowerCase(Locale.ROOT);return n.contains("spectral spirit shield")||n.contains("dragonfire shroud");}
    public static boolean hasConduit(Player p){Item off=p.getEquipment().getItem(Equipment.SLOT_SHIELD);ItemDefinitions d=off==null?null:Native950CacheItems.definition(off.getId());return d!=null&&d.getCSOpcode(Native950NecromancyAssets.PARAM_CONDUIT,0)==1;}
    public static void verifyCacheBindings(){if(Cache.STORE==null||!Cache.isFlatReadOnly())return;Native950NecromancyAbilityExpansion.verify();for(int i=0;i<3;i++)if(!Native950NecromancyAssets.npc(SPIRITS.get(i).npcId))throw new IllegalStateException("Unpinned spirit");if(!Native950NecromancyAssets.item(ECTOPLASM))throw new IllegalStateException("Unpinned ectoplasm");}
    public static String refusal(Player p,Spirit spirit){
        if(p.getSkills().getLevelForXp(Skills.NECROMANCY)<spirit.level)return "You need Necromancy level "+spirit.level+" to conjure a "+spirit.name.toLowerCase(Locale.ROOT)+".";
        if(!hasSiphon(p))return "Equip a death guard or another Necromancy siphon to conjure spirits.";
        if(!hasConduit(p))return "Conjuring needs a conduit: equip a skull lantern in your off hand.";
        for(Active a:state(p).active)if(a.spirit==spirit)return "You already have a "+spirit.name.toLowerCase(Locale.ROOT)+".";
        if(activeCount(p)>=capacity(p))return "You can only control "+capacity(p)+" conjure(s) at once.";
        if(ectoplasmCost(p,1)==null)return "You need one ectoplasm to conjure a spirit.";
        if(Native950ConjureFormation.find(p,null,1)==null)return "There is no clear space beside you for a spirit.";
        return null;
    }
    public static List<Native950ProductionMenu.Choice> choices(final Player p){List<Native950ProductionMenu.Choice> list=new ArrayList<Native950ProductionMenu.Choice>();
        for(int i=0;i<SPIRITS.size();i++){final int index=i;final Spirit spirit=SPIRITS.get(i);list.add(new Native950ProductionMenu.Choice((active(p,i)?"Command ":"Conjure ")+spirit.name+" (level "+spirit.level+")",new Runnable(){public void run(){
            int row=index==0?4:index==1?8:index==2?9:16;Native950AbilityBook.Ability a=Native950NecromancyAbilityExpansion.ability(row);String reason=Native950NecromancyAbilityExpansion.refusal(p,a);if(reason!=null){p.sendMessage(reason);return;}if(active(p,index))command(p,index);else conjure(p,spirit);}}));}
        list.add(new Native950ProductionMenu.Choice("Dismiss every conjure",new Runnable(){public void run(){dismissAll(p);}}));return list;
    }
    public static boolean conjure(Player p,Spirit spirit){if(p==null||!p.isNative950()||spirit==null)return false;String reason=refusal(p,spirit);if(reason!=null){p.sendMessage(reason);return false;}
        Item[] cost=ectoplasmCost(p,1);if(cost==null)return false;
        Active a=spawn(p,spirit);if(a==null){p.sendMessage("There is no clear space for that spirit.");return false;}
        if(!Native950Skilling.exchange(p,cost,new Item[0])){remove(state(p),a);return false;}
        p.sendMessage("You conjure a "+spirit.name.toLowerCase(Locale.ROOT)+".");return true;
    }
    private static Active spawn(Player p,Spirit spirit){WorldTile tile=Native950ConjureFormation.find(p,null,1);if(tile==null)return null;NPC npc=null;
        try{npc=NPC.createNative950Diagnostic(spirit.npcId,tile);npc.enableNative950Movement();World.addNative950Npc(npc);World.updateEntityRegion(npc);Native950World.getInstance().nativeNpcs().add(npc);
            Active a=new Active();a.spirit=spirit;a.npc=npc;a.base=abilityDamage(p);a.remaining=(int)Math.floor(Native950DgRingCombat.conjureDuration(p,DURATION_TICKS+Native950NecromancyAbilityExpansion.pactTicks(p))*durationMultiplier(p))+5;a.nextAttack=7;a.poisonTicks=9;
            Native950ConjurePresentation.spawn(npc,SPIRITS.indexOf(spirit));state(p).active.add(a);OWNERS.put(npc,p);return a;
        }catch(RuntimeException failed){if(npc!=null&&!npc.hasFinished()){Native950World.getInstance().nativeNpcs().remove(npc);World.removeNative950Npc(npc);}return null;}
    }
    private static List<Spirit> armySpirits(Player p){List<Spirit> list=new ArrayList<Spirit>();String[] keys={"skeleton","zombie","ghost","phantom"};for(int i=0;i<SPIRITS.size()&&list.size()+activeCount(p)<capacity(p);i++)if(!active(p,i)&&p.getSkills().getLevelForXp(Skills.NECROMANCY)>=SPIRITS.get(i).level&&Native950NecromancyAbilityExpansion.unlocked(p,keys[i]))list.add(SPIRITS.get(i));return list;}
    public static String armyRefusal(Player p){if(!hasSiphon(p))return "Equip a Necromancy siphon to conjure your army.";if(!hasConduit(p))return "Equip a conduit to conjure your army.";List<Spirit> spirits=armySpirits(p);if(spirits.isEmpty())return "There are no learned, absent spirits that fit your conjure capacity.";if(ectoplasmCost(p,spirits.size()*2)==null)return "Conjure Undead Army needs "+(spirits.size()*2)+" ectoplasm.";return null;}
    public static boolean army(Player p){String why=armyRefusal(p);if(why!=null){p.sendMessage(why);return false;}List<Spirit> spirits=armySpirits(p);Item[] cost=ectoplasmCost(p,spirits.size()*2);if(cost==null)return false;List<Active> created=new ArrayList<Active>();
        for(Spirit spirit:spirits){Active a=spawn(p,spirit);if(a==null){for(Active prior:created)remove(state(p),prior);p.sendMessage("There is not enough space to conjure the army.");return false;}created.add(a);}
        if(!Native950Skilling.exchange(p,cost,new Item[0])){for(Active a:created)remove(state(p),a);return false;}return true;
    }
    /** Actual backpack IDs, including live-floor bound/unbound ectoplasm; never creates a replenishment. */
    static Item[] ectoplasmCost(Player p,int amount){
        if(p==null||amount<1)return null;List<Item> cost=new ArrayList<>();
        for(int id:Native950DgBinds.costIds(p,ECTOPLASM)){
            long held=0;for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id&&item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null)held+=item.getAmount();
            int take=(int)Math.min(amount,held);if(take>0){cost.add(new Item(id,take));amount-=take;}if(amount==0)return cost.toArray(new Item[cost.size()]);
        }
        return null;
    }
    public static String commandRefusal(Player p,int index){Active a=get(p,index);if(a==null)return "That spirit is not active.";if(a.age<6)return "Your spirit is still materialising.";if(a.explodeAt>0)return "Your zombie is already preparing to explode.";if(a.commandReady>Native950Abilities.clock(p))return "That command is still recharging.";return null;}
    public static boolean command(Player p,int index){Active a=get(p,index);String refusal=commandRefusal(p,index);if(refusal!=null){p.sendMessage(refusal);return false;}Native950MeleeCombat combat=p.getNative950Combat();NPC target=combat==null?null:combat.engagedTarget(p);
        if(index==0){a.commandReady=Native950Abilities.clock(p)+25;a.commandHits=10;a.nextAttack=2;return true;}if(index==2){a.commanded=true;return true;}
        if(target==null||target.isDead())return false;
        if(index==1){Native950ConjurePresentation.command(a.npc,index);a.explodeAt=a.age+4;a.npc.resetWalkSteps();return true;}
        if(index==3){Native950ConjurePresentation.command(a.npc,index);a.commandReady=Native950Abilities.clock(p)+15;double multiplier=1+0.2*a.valour;a.valour=0;for(NPC n:combat.chainTargets(p,target,4,1))combat.conjureStrike(p,n,spiritDamage(a,45,55,multiplier,combat.familiarRoll()));return true;}return false;
    }
    static int spiritDamage(Active a,int min,int max,double multiplier,double unit){return Math.max(0,(int)Math.floor(a.base*(min+(max-min)*Math.max(0,Math.min(1,unit)))*multiplier/1000.0));}
    public static int incoming(Player p,int damage,boolean core){Active a=get(p,3);if(a==null||a.age<5)return damage;a.valour=Math.min(25,a.valour+1);if(!core||damage<=0)return damage;return phantomReduction(damage,a.base);}
    public static int phantomReduction(int damage,double baseLifePoints){return Math.max(0,damage-(int)Math.min(damage*0.05,baseLifePoints*.01));}
    public static int rage(Player p){Active a=get(p,0);return a==null?0:a.rage;}
    public static int valour(Player p){Active a=get(p,3);return a==null?0:a.valour;}
    public static void extend(Player p,int ticks){for(Active a:state(p).active)a.remaining=Math.min(100000,a.remaining+Math.max(0,ticks));}
    public static void tick(Player p){State s=state(p);if(s.active.isEmpty()&&s.exiting.isEmpty())return;if(p.isDead()||!maintainsConnection(p)){clear(s);return;}
        for(Active a:new ArrayList<Active>(s.exiting.keySet())){int left=s.exiting.get(a)-1;if(left<=0||a.npc.hasFinished())remove(s,a);else s.exiting.put(a,left);}
        Native950MeleeCombat combat=p.getNative950Combat();if(combat==null)combat=Native950World.getInstance().nativeCombat();NPC target=combat==null?null:combat.engagedTarget(p);
        for(Active a:new ArrayList<Active>(s.active)){NPC npc=a.npc;if(npc==null||npc.hasFinished()||npc.isDead()||!World.containsNPC(npc)){remove(s,a);continue;}a.age++;
            --a.remaining;--a.nextAttack;
            if(Native950DefensiveAbilities.ceasing(p)){if(a.remaining<=0)exit(s,a);npc.resetWalkSteps();continue;}
            if(a.spirit==SPIRITS.get(1)&&a.age>=a.poisonTicks){a.poisonTicks=a.age+3;
                if(combat!=null&&(target!=null||p.getAttackedByDelay()+10000>com.rs.utils.Utils.currentTimeMillis()))
                    for(NPC n:combat.targetsAt(p,npc,26,1))if(poisonSusceptible(n.getId()))combat.abilityDotHit(p,n,spiritDamage(a,8,12,1,combat.familiarRoll()),false,Hit.HitLook.POISON_DAMAGE,Native950CombatStyles.NECROMANCY);
            }
            if(a.explodeAt>0){if(a.age>=a.explodeAt){if(combat!=null)for(NPC n:combat.targetsAt(p,npc,26,2))combat.conjureStrike(p,n,spiritDamage(a,360,440,1,combat.familiarRoll()));remove(s,a);}continue;}
            if(a.remaining<=0){exit(s,a);continue;}if(a.age<5)continue;
            if(a.spirit==SPIRITS.get(3)){follow(p,npc);continue;}
            if(target==null||target.isDead()||target.hasFinished()||target.getPlane()!=p.getPlane()){follow(p,npc);continue;}
            int range=a.spirit==SPIRITS.get(2)?6:2;
            if(Native950MeleeCombat.distanceToFootprint(npc,target,target.getSize())>range){npc.resetWalkSteps();npc.setRun(true);npc.calcFollow(target,2,true,true);continue;}npc.resetWalkSteps();
            if(a.nextAttack>0)continue;a.nextAttack=a.commandHits>0?1:a.spirit.interval;
            int damage=spiritDamage(a,a.spirit.minPercent,a.spirit.maxPercent,(a.spirit==SPIRITS.get(0)?1+a.rage*.03:1)*basicMultiplier(p),combat.familiarRoll());
            Native950ConjurePresentation.attack(npc,SPIRITS.indexOf(a.spirit),a.commandHits>0);npc.setNextFaceEntity(target);int before=target.getHitpoints();combat.conjureStrike(p,target,damage);int actual=Math.max(0,before-target.getHitpoints());
            if(a.spirit==SPIRITS.get(0)){a.rage=Math.min(25,a.rage+1);if(Native950NecromancyAbilityExpansion.lordOfBones(p))Native950NecromancyAbilityExpansion.shatter(p,target);if(a.commandHits>0&&--a.commandHits==0)a.nextAttack=2;}
            if(a.spirit.heals){if(actual>0&&!p.isDead())p.heal(actual*140/100);if(a.commanded)Native950NecromancyAbilityExpansion.haunt(p,target,a.base);}
        }
    }
    private static final Map<Integer,Boolean> POISON=new HashMap<Integer,Boolean>();
    private static Object poisonStore;
    private static Properties poisonPins;
    /** Explicit Wiki immunity facts, pinned to this NPC definition; unknown definitions never acquire guessed immunity. */
    public static synchronized boolean poisonSusceptible(int id){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        if(poisonStore!=Cache.STORE){POISON.clear();poisonStore=Cache.STORE;}
        Boolean known=POISON.get(id);if(known!=null)return known;
        try{
            if(poisonPins==null){poisonPins=new Properties();try(InputStream in=Native950Conjures.class.getResourceAsStream("/native950/necro-poison-950.properties")){if(in==null)throw new IllegalStateException("Missing poison immunity data");poisonPins.load(in);}}
            String pin=poisonPins.getProperty(Integer.toString(id));if(pin==null){POISON.put(id,false);return false;}
            String[] fields=pin.split(",");byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            StringBuilder digest=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))digest.append(String.format("%02x",b&255));
            boolean susceptible=fields[0].equals("true")&&digest.toString().equals(fields[1]);POISON.put(id,susceptible);return susceptible;
        }catch(Exception e){throw new IllegalStateException("Poison susceptibility data failed",e);}
    }
    static int firstNecromancerPieces(Player p){int count=0;for(Item i:p.getEquipment().getItems().getItems())if(i!=null&&i.getName().toLowerCase(Locale.ROOT).contains("of the first necromancer"))count++;return Math.min(5,count);}
    static double durationMultiplier(Player p){int n=firstNecromancerPieces(p);return n>=4?1+n*.05:1;}
    static double basicMultiplier(Player p){int n=firstNecromancerPieces(p);double multiplier=n>=2?1+n*.07:1;Item amulet=p.getEquipment().getItem(Equipment.SLOT_AMULET);if(amulet!=null&&amulet.getName().equalsIgnoreCase("Conjurer's raising amulet"))multiplier*=1.05;return multiplier;}
    /** Pure ability-damage snapshot: Necromancy's own accuracy/damage tier and power bonus params. */
    static double abilityDamage(Player p){
        int level=p.getSkills().getLevel(Skills.NECROMANCY),mainTier=0,offTier=0;double bonus=0;
        Item mh=p.getEquipment().getItem(Equipment.SLOT_WEAPON),oh=p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        if(mh!=null){ItemDefinitions d=Native950CacheItems.definition(mh.getId());if(d!=null&&d.getCSOpcode(8898,0)==1)mainTier=Native950MeleeFormulas.tierFromAccuracy(d.getCSOpcode(8879,0));}
        if(oh!=null){ItemDefinitions d=Native950CacheItems.definition(oh.getId());if(d!=null&&d.getCSOpcode(8899,0)==1)offTier=Native950MeleeFormulas.tierFromAccuracy(d.getCSOpcode(8879,0));}
        for(Item item:p.getEquipment().getItems().getItems())if(item!=null){ItemDefinitions d=Native950CacheItems.definition(item.getId());if(d!=null&&d.equipSlot!=3&&d.equipSlot!=5)bonus+=d.getCSOpcode(8878,0)/10.0;}
        return Native950OffensiveAbilities.baseDamage(level,Math.max(0,mainTier),Math.max(0,offTier),false,bonus,level);
    }
    static int ownerMaximum(Player p){return (int)Math.floor(abilityDamage(p)/10.0);}
    static int roll(Player p,Spirit spirit){return Math.max(0,(int)Math.floor(abilityDamage(p)*(spirit.minPercent+(spirit.maxPercent-spirit.minPercent)*Math.random())/1000.0));}
    static void follow(Player p,NPC npc){
        if(p.isLocked()||p.getNextWorldTile()!=null||p.hasTeleported())return;
        int distance=Math.max(Math.abs(npc.getX()-p.getX()),Math.abs(npc.getY()-p.getY()));
        if(npc.getPlane()!=p.getPlane()||distance>=16||!Native950ConjureFormation.clear(p,npc,npc,npc.getSize())){
            WorldTile tile=Native950ConjureFormation.find(p,npc,npc.getSize());if(tile!=null){npc.resetWalkSteps();npc.setNextWorldTile(tile);}return;
        }
        if(distance>2){WorldTile tile=Native950ConjureFormation.find(p,npc,npc.getSize());if(tile!=null){npc.resetWalkSteps();npc.setRun(p.getRun());npc.calcFollow(tile,0,true,true);}}
        else npc.resetWalkSteps();
    }
    private static void exit(State s,Active a){
        s.active.remove(a);if(a.npc==null||a.npc.hasFinished()){remove(s,a);return;}
        a.npc.resetWalkSteps();a.npc.setNextFaceEntity(null);
        s.exiting.put(a,Native950ConjurePresentation.exit(a.npc,SPIRITS.indexOf(a.spirit)));
    }
    static void remove(State s,Active a){s.active.remove(a);s.exiting.remove(a);NPC npc=a.npc;if(npc==null)return;OWNERS.remove(npc);Native950World.getInstance().nativeNpcs().remove(npc);if(!npc.hasFinished())World.removeNative950Npc(npc);}
    private static void clear(State s){for(Active a:new ArrayList<Active>(s.active))remove(s,a);for(Active a:new ArrayList<Active>(s.exiting.keySet()))remove(s,a);}
    public static void dismissAll(Player p){State s=state(p);for(Active a:new ArrayList<Active>(s.active))exit(s,a);p.sendMessage("You dismiss your conjures.");}
    public static void onLogout(Player p){if(p==null||!p.isNative950())return;clear(state(p));p.getTemporaryAttributtes().remove(KEY);}
    public static String conjureBest(Player p){if(p==null||!p.isNative950())return "Necromancy is unavailable.";String why=null;for(int i=SPIRITS.size()-1;i>=0;i--){Spirit spirit=SPIRITS.get(i);String refusal=refusal(p,spirit);if(refusal==null)return conjure(p,spirit)?"Conjured a "+spirit.name.toLowerCase(Locale.ROOT)+".":"That spirit could not be conjured.";if(why==null)why=refusal;}return why;}
}