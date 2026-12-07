package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/** Actual-map dummy Attack points and the modern top-floor bronze-through-dragon defender loop.
 * Sources: RS Wiki Warriors' Guild, Defenders, Cyclops and Transcript:Kamfreena.
 * Only the single Attack-point payment mode is exposed; other activities and all-point bonuses
 * need their own mechanics. Dummy visibility uses this engine's 14-tick cycle/10-tick window.
 */
public final class Native950WarriorsGuild {
    public static final int FEATURE_TAG=7,ATTACK_POINTS=2,LIMIT=65535,KAMFREENA=4289,AJJAT=4288;
    private static final Object VISIT=new Object(),SHOWN=new Object();
    private static Object verifiedStore;
    private static final WorldTile OUTSIDE=new WorldTile(2845,3535,2),INSIDE=new WorldTile(2847,3535,2);
    private static final int[] CYCLOPES={4291,4292,6078,6079,6080,6081};
    private static final int[][] DUMMIES={{2860,3549,15633,1,1},{2860,3547,15634,1,0},{2859,3545,15635,2,2},
        {2857,3545,15636,2,0},{2855,3546,15637,3,0},{2855,3548,15634,3,0},{2856,3550,15631,0,0},{2858,3550,15632,0,1}};
    private static final WorldObject[] holes=new WorldObject[8],raised=new WorldObject[8];
    private static long cycleTick;
    private static boolean active;
    private static final Map<NPC,Boolean> rewarded=new IdentityHashMap<>();
    private Native950WarriorsGuild(){}

    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected cache required");
        try(InputStream in=Native950WarriorsGuild.class.getResourceAsStream("/native950/warriors-guild-950.properties")){
            if(in==null)throw new IllegalStateException("Missing guild pins");Properties pins=new Properties();pins.load(in);
            if(pins.size()!=36)throw new IllegalStateException("Incomplete guild pins");
            for(String key:pins.stringPropertyNames()){
                String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]),index=bits[0].equals("npc")?18:bits[0].equals("object")?16:19,shift=index==18?7:8;
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(raw==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);
            }
            for(int id:CYCLOPES){byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);NPCDefinitions d=NPCDefinitions.decodeStrict947(id,raw,null);
                if(!"Cyclops".equals(d.name)||d.size!=2||d.transformTo!=null||!"Attack".equals(d.menuOptions[1]))throw new IllegalStateException("Changed guild Cyclops "+id);}
            for(int[] row:DUMMIES){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(row[2]-7);
                if(!"Dummy".equals(d.name)||!"Hit".equals(d.options[0])||d.transforms!=null)throw new IllegalStateException("Changed attack dummy");}
        }catch(Exception e){throw new IllegalStateException("Guild cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    static int[] decode(byte[] data){if(data==null)return new int[5];if(data.length!=11||data[0]!=1)return null;
        ByteBuffer b=ByteBuffer.wrap(data);b.get();int[] values=new int[5];for(int i=0;i<5;i++)values[i]=b.getShort()&65535;return values;}
    static byte[] encode(int[] values){if(values==null||values.length!=5)throw new IllegalArgumentException("Five guild point counts required");
        ByteBuffer b=ByteBuffer.allocate(11);b.put((byte)1);boolean empty=true;for(int value:values){if(value<0||value>LIMIT)throw new IllegalArgumentException("Guild points out of range");b.putShort((short)value);empty&=value==0;}return empty?null:b.array();}
    static int[] points(Player p){return decode(Native950FeatureState.stored(p).get(FEATURE_TAG));}
    public static int attackPoints(Player p){int[] values=points(p);return values==null?0:values[ATTACK_POINTS];}
    private static boolean changePoints(Player p,int delta){int[] values=points(p);if(values==null||values[ATTACK_POINTS]+delta<0||values[ATTACK_POINTS]+delta>LIMIT)return false;
        values[ATTACK_POINTS]+=delta;try{Native950FeatureState.put(p,FEATURE_TAG,encode(values));return true;}catch(IllegalArgumentException full){return false;}}
    public static boolean qualifies(Player p){int attack=p.getSkills().getLevelForXp(Skills.ATTACK),strength=p.getSkills().getLevelForXp(Skills.STRENGTH);return attack>=99||strength>=99||attack+strength>=130;}
    static boolean guild(WorldTile t){return t!=null&&t.getPlane()>=0&&t.getPlane()<=2&&t.getX()>=2837&&t.getX()<=2877&&t.getY()>=3530&&t.getY()<=3555;}
    public static boolean inEnclosure(WorldTile t){return t!=null&&t.getPlane()==2&&t.getX()>=2838&&t.getX()<=2876&&t.getY()>=3531&&t.getY()<=3554&&!(t.getX()<=2846&&t.getY()<=3539);}
    private static boolean cyclopsId(int id){for(int value:CYCLOPES)if(id==value)return true;return false;}
    public static boolean isCyclops(NPC n){return n!=null&&n.isNative950()&&cyclopsId(n.getId())&&inEnclosure(n);}
    private static boolean playerReady(Player p){return Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps();}
    private static boolean objectReady(Player p,WorldObject o){return playerReady(p)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
    private static int gate(WorldObject o){if(o==null||o.getType()!=0)return 0;
        if(o.getId()==15653&&o.getX()==2877&&o.getY()==3542&&o.getPlane()==0&&o.getRotation()==0)return 1;
        return o.getPlane()==2&&o.getX()==2846&&o.getRotation()==2&&(o.getId()==66601&&o.getY()==3535||o.getId()==66599&&o.getY()==3536)?2:0;}
    private static int dummy(WorldObject o){if(o==null||o.getPlane()!=0||o.getType()!=10)return -1;for(int i=0;i<DUMMIES.length;i++){int[] r=DUMMIES[i];
        if(o.getX()==r[0]&&o.getY()==r[1]&&o.getId()==r[2]-7&&o.getRotation()==r[3])return i;}return -1;}
    public static boolean handlesObject(WorldObject o,int option){return option==1&&(gate(o)>0||dummy(o)>=0);}
    public static void useObject(Player p,WorldObject o,int option){if(!handlesObject(o,option)||!objectReady(p,o))return;verifyCacheBindings();int gate=gate(o);
        if(gate==0){hitDummy(p,o);return;}
        if(gate==1){boolean entering=p.getX()>=2877;if(entering&&!qualifies(p)){p.sendMessage("You need 130 combined base Attack and Strength, or level 99 in either, to enter.");return;}
            if(move(p,new WorldTile(entering?2876:2878,3542,0))&&entering)Native950LeaguesGlobal.warriorsGuild(p);return;}
        if(inEnclosure(p)){p.getTemporaryAttributtes().remove(VISIT);move(p,OUTSIDE);return;}
        enter(p);
    }
    private static boolean move(Player p,WorldTile tile){World.getRegion(tile.getRegionId(),true);if(!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1))return false;
        if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.useStairs(-1,tile,0,1);return true;}
    static final class Visit {final int source,target;int remaining=100;boolean exhausted;Visit(int source){this.source=source;target=Native950Defenders.after(source);}}
    static Visit visit(Player p){Object value=p.getTemporaryAttributtes().get(VISIT);return value instanceof Visit?(Visit)value:null;}
    private static boolean enter(Player p){
        if(!qualifies(p)){p.sendMessage("You do not meet the guild's base Attack and Strength requirement.");return false;}
        if(attackPoints(p)<200){p.sendMessage("Earn at least 200 Attack points in the dummy room. Entry uses 20 Attack points per minute.");return false;}
        int source=Native950Defenders.highest(p);Object shown=p.getTemporaryAttributtes().get(SHOWN);
        if(shown instanceof Integer){int selected=(Integer)shown;if(!Native950Defenders.carried(p,selected)){p.sendMessage("Bring the defender you showed Kamfreena, or speak to her to select your current highest defender.");return false;}source=selected;}
        if(!World.isFloorFree(2,INSIDE.getX(),INSIDE.getY(),1)||!changePoints(p,-20))return false;
        p.getTemporaryAttributtes().put(VISIT,new Visit(source));p.getTemporaryAttributtes().remove(SHOWN);move(p,INSIDE);
        p.sendMessage("You spend 20 Attack points. The cyclopes can now drop a "+Native950Production.name(Native950Defenders.after(source)).toLowerCase(Locale.ROOT)+".");return true;
    }
    /** A minute is 100 normal 600-ms game ticks. Insufficient points starts the published one-minute warning grace. */
    public static void tick(Player p){if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished())return;Visit v=visit(p);
        if(p.isDead()){p.getTemporaryAttributtes().remove(VISIT);return;}
        boolean inside=inEnclosure(p),pending=inEnclosure(p.getNextWorldTile());
        if(!inside){if(!pending)p.getTemporaryAttributtes().remove(VISIT);return;}
        if(v==null||!qualifies(p)){eject(p,"Speak to Kamfreena and pay for entry before fighting here.");return;}
        if(--v.remaining>0)return;
        if(v.exhausted){eject(p,"Your time in the cyclops enclosure has ended.");return;}
        v.remaining=100;if(!changePoints(p,-20)){v.exhausted=true;p.sendMessage("You have run out of Attack points. Leave the enclosure within one minute.");}
    }
    private static void eject(Player p,String message){p.getTemporaryAttributtes().remove(VISIT);move(p,OUTSIDE);p.sendMessage(message);}
    public static void onLogout(Player p){p.getTemporaryAttributtes().remove(VISIT);p.getTemporaryAttributtes().remove(SHOWN);
        if(!p.isDead()&&(inEnclosure(p)||inEnclosure(p.getNextWorldTile()))){if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.resetWalkSteps();p.setRouteEvent(null);p.setLocation(OUTSIDE);p.setNextWorldTile(null);World.updateEntityRegion(p);}}
    public static String attackRefusal(Player p,NPC n){if(!isCyclops(n))return null;
        if(!inEnclosure(p)||visit(p)==null||!qualifies(p))return "Pay Kamfreena for entry before attacking the guild's cyclopes.";
        if(Native950MeleeWeapons.resolve(p.getEquipment().getWeaponId())==null)return "The guild's cyclopes can only be harmed with melee attacks.";return null;}
    public static boolean allowsDamage(Player p,NPC n,Hit.HitLook look){return !isCyclops(n)||inEnclosure(p)&&visit(p)!=null&&qualifies(p)
        &&(look==Hit.HitLook.MELEE_DAMAGE||look==Hit.HitLook.REFLECTED_DAMAGE);}
    static Item roll(NPC n,Player p,IntUnaryOperator random){if(p==null||!p.isNative950()||!p.isActive()||!isCyclops(n)||!World.containsNPC(n)||!inEnclosure(p)||!qualifies(p))return null;
        Visit v=visit(p);if(v==null||v.source>=0&&!Native950Defenders.carried(p,v.source))return null;
        return random.applyAsInt(50)==0?new Item(v.target,1):null;}
    public static void onDeath(Player p,NPC n){onDeath(p,n,ThreadLocalRandom.current()::nextInt);}
    static FloorItem onDeath(Player p,NPC n,IntUnaryOperator random){if(n==null||!n.isDead()||rewarded.containsKey(n))return null;
        Item item=roll(n,p,random);if(!isCyclops(n))return null;rewarded.put(n,Boolean.TRUE);if(item==null)return null;
        FloorItem floor=World.addGroundItem(item,new WorldTile(n.getCoordFaceX(n.getSize()),n.getCoordFaceY(n.getSize()),n.getPlane()),p,true,Native950Loot.PRIVATE_SECONDS,2,Native950Loot.PUBLIC_SECONDS,false);
        if(floor!=null)floor.setPublicTransferAllowed(false);return floor;}

    private static boolean npcPlace(NPC n){return n!=null&&n.isNative950()&&(n.getId()==KAMFREENA&&n.getPlane()==2&&!inEnclosure(n)&&guild(n)||n.getId()==AJJAT&&n.getPlane()==0&&guild(n));}
    public static boolean handles(NPC n,int option){return npcPlace(n)&&option==1&&"Talk to".equals(n.getNative950MenuOption(option));}
    private static boolean npcReady(Player p,NPC n){return playerReady(p)&&npcPlace(n)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    public static void interact(Player p,NPC n,int option){if(!handles(n,option)||!npcReady(p,n))return;verifyCacheBindings();p.getDialogueManager().startDialogue(new Guide(n));}
    public static boolean acceptsItem(NPC n,int id){return npcPlace(n)&&n.getId()==KAMFREENA&&Native950Defenders.index(id)>=0;}
    public static void useItem(Player p,NPC n,int slot,int id){if(!acceptsItem(n,id)||!npcReady(p,n)||slot<0||slot>=28)return;Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=id)return;
        p.getTemporaryAttributtes().put(SHOWN,id);p.sendMessage("Kamfreena will release cyclopes carrying the "+Native950Production.name(Native950Defenders.after(id)).toLowerCase(Locale.ROOT)+" for your next visit. Bring this defender with you.");}
    static final class Guide extends Dialogue{
        final NPC npc;WorldTile origin;Guide(NPC n){npc=n;}
        @Override public void start(){origin=new WorldTile(player);menu();}
        private void menu(){if(npc.getId()==AJJAT)sendOptionsDialogue("Ajjat - "+attackPoints(player)+" Attack points","How do I earn Attack points?","Which weapon should I use?","Goodbye");
            else sendOptionsDialogue("Kamfreena - "+attackPoints(player)+" Attack points","Explain entry and point costs","Use my highest carried defender","Explain defender progression","Goodbye");}
        @Override public void run(int face,int component){if(!npcReady(player,npc)||!origin.matches(player)){end();return;}if(face!=1188||component<8||component>23||(component-8)%5!=0)return;int choice=(component-8)/5;
            if(npc.getId()==AJJAT){if(choice==0)player.sendMessage("Hit a raised dummy using its correct melee attack type to earn 5 Attack points and 15 base Attack XP. You need 200 points to enter the cyclops enclosure.");
                else if(choice==1)player.sendMessage("The two north-east dummies require slash, the south-east dummy requires crush, and the other five require stab. Your main-hand weapon determines the type; bare hands use crush.");else{end();return;}}
            else{if(choice==0)player.sendMessage("This entrance accepts Attack points: bring at least 200, then pay 20 on entry and every minute. If points run out, you have one minute to leave.");
                else if(choice==1){player.getTemporaryAttributtes().remove(SHOWN);player.sendMessage("Your next visit will use your highest defender in your backpack or shield slot. Banked defenders do not count.");}
                else if(choice==2)player.sendMessage("Start with bronze, then bring each defender back to unlock the next one, up to dragon. A visit keeps the same target tier until you leave. Use a lower defender on me to choose its next tier instead.");else{end();return;}}
            menu();}
        @Override public void finish(){}
    }
    /** True when this exact (id, tile) is a guild NPC {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(npcId==AJJAT)return plane==0&&x==2857&&y==3543;
        if(npcId==KAMFREENA)return plane==2&&x==2843&&y==3534;
        int[][] rows={{4291,2848,3547},{4292,2854,3538},{6078,2858,3546},{6079,2862,3546},{6080,2868,3548},{6081,2870,3537}};
        for(int[] r:rows)if(r[0]==npcId&&plane==2&&r[1]==x&&r[2]==y)return true;
        return false;
    }
    /** Initialises only the authored map anchors; no global collision edits beyond temporary dummies. */
    public static int populateRegion(int region){if(region!=new WorldTile(2857,3546,0).getRegionId())return 0;verifyCacheBindings();
        for(int i=0;i<DUMMIES.length;i++){int[] r=DUMMIES[i];WorldObject o=World.getObjectWithSlot(new WorldTile(r[0],r[1],0),2);
            if(raised[i]!=null&&o==raised[i])continue;if(o==null||o.getId()!=r[2]||o.getType()!=10||o.getRotation()!=r[3])throw new IllegalStateException("Guild dummy anchor changed at "+r[0]+","+r[1]);holes[i]=o;}
        active=true;int added=0;added+=ensureNpc(AJJAT,2857,3543,0,false);added+=ensureNpc(KAMFREENA,2843,3534,2,false);
        int[][] rows={{4291,2848,3547},{4292,2854,3538},{6078,2858,3546},{6079,2862,3546},{6080,2868,3548},{6081,2870,3537}};
        for(int[] r:rows)added+=ensureNpc(r[0],r[1],r[2],2,true);return added;}
    private static int ensureNpc(int id,int x,int y,int plane,boolean combat){WorldTile tile=new WorldTile(x,y,plane);
        for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==id&&n.getPlane()==plane&&(combat?inEnclosure(n):n.withinDistance(tile,8)))return 0;
        Native950NpcCombatProfile profile=combat?Native950NpcCombatCatalog.fromRunningCache(id):null;
        if(combat&&profile==null)throw new IllegalStateException("Guild Cyclops combat unavailable: "+id);
        if(!World.isFloorFree(plane,x,y,combat?2:1))throw new IllegalStateException("Guild NPC anchor blocked: "+id);
        NPC n=NPC.createNative950Diagnostic(id,tile);return Native950AuthoredSources.placeAuthored(n,profile,0,"warriorsGuild")?1:0;}
    /** World thread only. A hit or expiry restores the exact original hole, never a guessed object. */
    public static void worldTick(){rewarded.keySet().removeIf(n->n==null||n.hasFinished()||!World.containsNPC(n)||!n.isDead());if(!active)return;cycleTick++;
        if(cycleTick%14==11)lowerAll();if(cycleTick%14!=1)return;lowerAll();raise(ThreadLocalRandom.current().nextInt(7));}
    static void raise(int group){if(group<0||group>6)throw new IllegalArgumentException("Dummy group");
        int first=group<5?group:group+1;raiseOne(first);if(first==1)raiseOne(5);}
    private static void raiseOne(int i){WorldObject hole=holes[i];if(hole==null||World.getObjectWithSlot(hole,2)!=hole)return;int[] r=DUMMIES[i];
        WorldObject next=new WorldObject(r[2]-7,10,r[3],r[0],r[1],0);World.spawnObject(next);raised[i]=next;}
    static void lowerAll(){for(int i=0;i<raised.length;i++)lower(i);}
    private static void lower(int i){WorldObject o=raised[i];if(o!=null&&World.getObjectWithSlot(o,2)==o)World.spawnObject(holes[i]);raised[i]=null;}
    private static void hitDummy(Player p,WorldObject o){final int index=dummy(o);if(index<0||raised[index]!=o||World.getObjectWithSlot(o,2)!=o)return;
        if(!qualifies(p)){p.sendMessage("You do not meet the Warriors' Guild entrance requirement.");return;}
        Native950MeleeWeapons.Profile weapon=Native950MeleeWeapons.resolve(p.getEquipment().getWeaponId());int required=DUMMIES[index][4]+Native950MeleeFormulas.STAB;
        if(weapon==null||weapon.attackType!=required){p.sendMessage("This dummy needs a "+(required==Native950MeleeFormulas.STAB?"stab":required==Native950MeleeFormulas.SLASH?"slash":"crush")+" attack from your main hand.");return;}
        final Item equipped=p.getEquipment().getItem(3);final int weaponId=p.getEquipment().getWeaponId();
        p.getActionManager().setAction(new Action(){WorldTile origin;Object controller;boolean finished;
            @Override public boolean start(Player player){origin=new WorldTile(player);controller=player.getControlerManager().getControler();player.setNextFaceWorldTile(o);player.setNextAnimation(new Animation(weapon.attackAnimation));setActionDelay(player,1);return true;}
            @Override public boolean process(Player player){return !finished&&objectReady(player,o)&&player.matches(origin)&&controller==player.getControlerManager().getControler()&&qualifies(player)
                &&player.getEquipment().getItem(3)==equipped&&player.getEquipment().getWeaponId()==weaponId&&raised[index]==o&&World.getObjectWithSlot(o,2)==o;}
            @Override public int processWithDelay(Player player){if(!process(player))return -1;finished=true;if(!changePoints(player,5)){player.sendMessage("You cannot hold more Attack points.");return -1;}
                lower(index);player.getSkills().addXp(Skills.ATTACK,15);player.sendMessage("Correct hit: 5 Attack points. Total: "+attackPoints(player)+".");return -1;}
            @Override public void stop(Player player){player.setNextAnimation(new Animation(-1));setActionDelay(player,1);}
        });}
    /** Published current stats over the already validated animation/render profile; no legacy max-hit multiplier. */
    public static Native950NpcCombatProfile combatProfile(Native950NpcCombatProfile p){if(p==null||!cyclopsId(p.npcId))return p;verifyCacheBindings();boolean female=p.npcId==4292||p.npcId==6079||p.npcId==6081;
        return new Native950NpcCombatProfile(p.npcId,p.size,p.combatLevel,female?490:410,female?49:41,female?49:41,female?25:21,5,p.deathTicks,p.respawnTicks,
            p.attackAnim,p.blockAnim,p.deathAnim,p.meleeAttackBonus,p.meleeDefenceBonus,p.name,p.cacheAttackSpeed,p.cacheAttackBonus,p.cacheDefenceBonus,p.deathAnimationTicks,
            p.cacheArmour,p.cacheAccuracy,p.combatClass,p.weaknessType,p.affinities(),Native950CombatStyles.MELEE,1,false);}
}