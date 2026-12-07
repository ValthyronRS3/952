package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Native companion ownership over the current familiar index, paired item/NPC links and world tick. */
public final class Native950Familiars {
    public static final int MAX_TICKS=14400;
    /** Enum 1182 slots 1..91 are the ordered surface familiars; 1000+ are pets and Dungeoneering tiers. */
    static final int INDEX_ENUM=1182,SURFACE_FAMILIARS=91;
    /** Special-move points are a second resource: always a maximum of 60, recharging 15 every 50 ticks. */
    public static final int MAX_SPECIAL=60,SPECIAL_RECHARGE=15,SPECIAL_INTERVAL=50;
    private static final Object KEY=new Object();
    private static final Map<NPC,Player> OWNERS=new IdentityHashMap<>();
    private static final Properties PINS=loadPins();
    private static Object store;
    private static Map<Integer,Profile> profiles;
    private Native950Familiars() { }
    public static synchronized Collection<Profile> profiles() {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE&&profiles!=null)return profiles.values();
        Map<Integer,Profile> next=new TreeMap<>();
        for(int id:index()) { try {
            if(!PINS.containsKey("pouch."+id))continue;
            ItemDefinitions item=Native950CacheItems.definition(id);
            int npcId=item.getCSOpcode(74,-1),level=item.getCSOpcode(394,-1),points=item.getCSOpcode(396,-1);
            int minutes=Integer.parseInt(PINS.getProperty("minutes."+id));
            byte[] raw=file(18,npcId,7);
            if((!pin("pouch."+id,file(19,id,8))||!pin("npc."+npcId,raw))&&!Lenient952.lenient())throw new IllegalStateException("Changed950 familiar binding: "+id);
            NPCDefinitions npc=NPCDefinitions.decodeStrict947(npcId,raw,null);
            // A handful of 950 pouches are named for the familiar's role ("Brawler demon pouch") while the NPC
            // carries its species ("Lesser demon brawler"); those pairs are pinned by an explicit override.
            String name=item.name==null?"":item.name.replace(" pouch","").replace(" Pouch","");
            String expected=PINS.getProperty("name."+id,name);
            int storage=npc.clientScriptData==null||!(npc.clientScriptData.get(379) instanceof Integer)?0:(Integer)npc.clientScriptData.get(379);
            if(item.certTemplateId!=-1||item.lendTemplateId!=-1||item.bindTemplateId!=-1||item.shardTemplateId!=-1
                ||item.inventoryOptions==null||!"Summon".equals(item.inventoryOptions[0])
                ||npc.transformTo!=null||npc.models==null||npc.models.length==0||npc.size<1||npc.size>4
                ||!expected.equalsIgnoreCase(npc.name)||npc.hasOption("Attack")||npc.clientScriptData==null
                ||!Integer.valueOf(id).equals(npc.clientScriptData.get(75))||level<1||level>120
                ||points<100||points>12000||points%100!=0||minutes<1||minutes>144
                ||storage<0||storage>Native950FamiliarStorage.MAX_SLOTS)
                throw new IllegalStateException("Invalid950 familiar metadata: "+id);
            next.put(id,new Profile(id,npcId,npc.size,level,points/100,minutes*100,name,
                Native950Summoning.summonXp(id),storage,options(npc)));
        } catch(RuntimeException e) { Lenient952.failed("Native950Familiars.pouch."+id,e); } }
        // 952: a familiar whose pouch or NPC no longer matches the 950 shape is left out, not fatal to login.
        try { next.put(Native950Hellhound.POUCH,Native950Hellhound.profile()); }
        catch(RuntimeException e) { Lenient952.failed("Native950Familiars.hellhound",e); }
        profiles=Collections.unmodifiableMap(next);store=Cache.STORE;return profiles.values();
    }
    private static String[] options(NPCDefinitions npc){
        String[] result=new String[5];
        for(int i=0;i<5;i++)result[i]=npc.menuOptions==null||i>=npc.menuOptions.length?null:npc.menuOptions[i];
        return result;
    }
    /** The surface familiar order the client itself uses, rather than the 910 pouch enum. */
    static List<Integer> index(){
        List<Integer> ids=new ArrayList<>();
        if(!Native950SummoningAssets.enumFile(INDEX_ENUM))return ids;
        ClientScriptMap map=ClientScriptMap.getMap(INDEX_ENUM);
        if(map==null||map.getValues()==null)return ids;
        for(long slot=1;slot<=SURFACE_FAMILIARS;slot++){
            Object value=map.getValue(slot);
            if(value instanceof Integer&&(Integer)value>0&&!ids.contains(value))ids.add((Integer)value);
        }
        return ids;
    }
    public static Profile profile(int id){profiles();return profiles==null?null:profiles.get(id);}
    public static void verifyCacheBindings(){
        if(profiles().size()!=SURFACE_FAMILIARS+1)throw new IllegalStateException("Familiar catalogue incomplete: "+profiles().size());
        Native950FamiliarCombat.verify();
    }
    private static State state(Player p){
        Object found=p.getTemporaryAttributtes().get(KEY);if(found instanceof State)return (State)found;
        State made=new State();p.getTemporaryAttributtes().put(KEY,made);return made;
    }
    public static boolean handlesItem(int id,String option){return "Summon".equalsIgnoreCase(option)&&profile(id)!=null;}
    public static boolean item(Player p,int slot,int id,String option){
        if(!handlesItem(id,option))return false;
        if(!ready(p))return true;
        Profile profile=profile(id);
        if(profile==null){p.sendMessage("This familiar's current-cache identity is not supported yet.");return true;}
        State state=state(p);
        if(state.pouchId!=0&&state.remaining>0){
            p.getDialogueManager().startDialogue(new Native950FamiliarDialogue(state.npc));return true;
        }
        String refusal=summon(p,slot,profile);if(refusal!=null)p.sendMessage(refusal);return true;
    }
    static String summon(Player p,int slot,Profile profile){
        if(!ready(p)||profile==null||state(p).pouchId!=0&&state(p).remaining>0)return "You already have a familiar, or cannot summon right now.";
        if(!allowed(p))return "You cannot summon a familiar here.";
        if(Native950Housing.building(p))return "You cannot summon a familiar while in build mode."; // POH: wiki Player-owned house instance rules
        String forbidden=Native950SummoningAreas.summonRefusal(p);if(forbidden!=null)return forbidden; // SKILLS11P2 summoning: not at a big obelisk
        if(p.getFamiliar()!=null||p.getPet()!=null)return "You already have a follower.";
        if(p.getSkills().getLevelForXp(Skills.SUMMONING)<profile.level)return "You need Summoning level "+profile.level+" to summon this familiar.";
        if(p.getSkills().getLevel(Skills.SUMMONING)<profile.pointCost)return "You need "+(profile.pointCost*10)+" Summoning points. Renew your points at a Summoning obelisk.";
        Item selected=slot<0||slot>=28?null:p.getInventory().getItem(slot);
        if(!ordinary(selected)||selected.getId()!=profile.pouchId)return "The pouch in that backpack slot has changed.";
        WorldTile tile=findSpace(p,profile.size);if(tile==null)return "There is not enough clear space beside you for this familiar.";
        if(!Native950Skilling.canExchangeSlot(p,slot,profile.pouchId,1,new Item[0]))return "That pouch cannot be consumed right now.";
        NPC npc=spawn(p,profile,tile);
        boolean committed=false;
        try {
            if(p.getInventory().getItem(slot)!=selected||!Native950Skilling.exchangeSlot(p,slot,profile.pouchId,1,new Item[0]))return "That pouch cannot be consumed right now.";
            State s=state(p);s.pouchId=profile.pouchId;s.remaining=profile.durationTicks;s.npc=npc;s.drain=0;s.heal=0;
            p.getSkills().drainSummoning(profile.pointCost);committed=true;
            if(Native950FamiliarStorage.used(p)>profile.storage)Native950FamiliarStorage.dropAll(p,"Your new familiar cannot carry the items left by your devoured familiar; they fall to the ground.");
            // The pouch has left the backpack; only now is the summon complete and its experience earned.
            if(profile.summonXp>0)p.getSkills().addXp(Skills.SUMMONING,profile.summonXp);
            p.sendMessage("You summon a "+profile.name.toLowerCase(Locale.ROOT)+" for "+(profile.durationTicks/100)+" minutes. Interact with it to check, recall, renew or dismiss it.");
            if(profile.storage>0)p.sendMessage("This beast of burden carries "+profile.storage+" items. Use Store on it, or the familiar tab at a bank.");
            return null;
        } finally {if(!committed)remove(npc);}
    }
    static NPC spawn(Player p,Profile profile,WorldTile tile){
        NPC npc=NPC.createNative950Diagnostic(profile.npcId,tile);
        try {
            Native950FamiliarCombat.configure(npc,profile);
            npc.enableNative950Movement();World.addNative950Npc(npc);World.updateEntityRegion(npc);
            Native950World.getInstance().nativeNpcs().add(npc);OWNERS.put(npc,p);return npc;
        }catch(RuntimeException failure){remove(npc);throw failure;}
    }
    public static boolean isFamiliar(NPC npc){return OWNERS.containsKey(npc);}
    static Player owner(NPC npc){return npc==null?null:OWNERS.get(npc);}
    static void afterCombatMovement(Native950MeleeCombat combat){
        for(Map.Entry<NPC,Player> entry:new ArrayList<>(OWNERS.entrySet()))
            Native950FamiliarCombat.afterMovement(combat,entry.getValue(),entry.getKey());
    }
    public static boolean handlesNpc(NPC npc,int option){return isFamiliar(npc)&&option>=1&&option<=5&&npc.getNative950MenuOption(option)!=null;}
    public static boolean interact(Player p,NPC npc,int option){
        if(!handlesNpc(npc,option))return false;
        if(OWNERS.get(npc)!=p){if(p!=null)p.sendMessage("That familiar belongs to another adventurer.");return true;}
        if(!ready(p)||npc.hasFinished()||npc.isDead()||p.getPlane()!=npc.getPlane()||!p.withinDistance(npc,5))return true;
        // Retail gives each familiar its own option set; dispatch on the cache string, not the slot.
        String name=npc.getNative950MenuOption(option);
        if("Store".equalsIgnoreCase(name)||"Withdraw".equalsIgnoreCase(name)||"Bank".equalsIgnoreCase(name)){
            Native950FamiliarStorage.openFromFamiliar(p,npc,name);return true;
        }
        p.getDialogueManager().startDialogue(new Native950FamiliarDialogue(npc));return true;
    }
    /** Renewal by using another matching pouch on the familiar, as the Follower-details Renew button does. */
    public static boolean itemOnFamiliar(Player p,NPC npc,int slot,int id){
        if(!isFamiliar(npc)||p==null)return false;
        if(OWNERS.get(npc)!=p){p.sendMessage("That familiar belongs to another adventurer.");return true;}
        if(!ready(p))return true;
        State s=state(p);Profile f=profile(s.pouchId);
        if(f==null||!controls(p,npc)){p.sendMessage("That familiar is no longer active.");return true;}
        if(id==f.pouchId){p.sendMessage(renew(p,npc,slot));return true;}
        if(Native950FamiliarInteractions.itemOnFamiliar(p,f,slot,id))return true; // SKILLS11P2 summoning: bunyip raw fish -> water runes
        // SKILLS11P2 summoning: [[Summoning scrolls]] "using their respective scrolls on them to store up to 500 scrolls" - a scroll
        // used on the familiar is stored; the special move is cast from the familiar's Interact menu (Cast) or by using a
        // combat scroll on the creature you are fighting.
        if(Native950FamiliarSpecials.isScroll(id)){p.sendMessage(Native950FamiliarScrollStore.store(p,npc,id));return true;}
        p.sendMessage("Your familiar has no use for that.");return true;
    }
    static boolean controls(Player p,NPC expected){return ready(p)&&state(p).npc==expected&&expected!=null&&OWNERS.get(expected)==p&&World.containsNPC(expected)&&!expected.hasFinished()&&!expected.isDead();}
    static String status(Player p){
        State s=state(p);Profile f=profile(s.pouchId);
        if(f==null)return "You have no active familiar.";
        StringBuilder sb=new StringBuilder();
        sb.append(f.name).append(": ").append((s.remaining*6+9)/10).append(" seconds remaining. Summoning points: ")
          .append(p.getSkills().getLevel(Skills.SUMMONING)*10).append(". Special move points: ").append(s.special).append('/').append(MAX_SPECIAL).append('.');
        if(f.storage>0)sb.append(" Carrying ").append(Native950FamiliarStorage.used(p)).append('/').append(f.storage).append(" items.");
        if(s.pouchId==12029)sb.append(" The bunyip restores 2% of your maximum life points every 15 seconds.");
        sb.append(Native950FamiliarCombat.profile(f.pouchId)!=null?" It assists your current opponent and defends you when attacked.":" This familiar has no verified combat profile yet.");
        int scrolls=Native950FamiliarScrollStore.stored(p),every=Native950FamiliarScrollStore.autofireSeconds(p); // SKILLS11P2 summoning
        sb.append(" Stored scrolls: ").append(scrolls).append('/').append(Native950FamiliarScrollStore.MAX_STORED).append(". Autofire: ").append(every==0?"off":"every "+every+" s").append('.');
        return sb.toString();
    }
    static String renew(Player p,NPC expected){return renew(p,expected,-1);}
    static String renew(Player p,NPC expected,int preferredSlot){
        if(!controls(p,expected))return "That familiar is no longer active.";
        State s=state(p);Profile f=profile(s.pouchId);
        if(p.getSkills().getLevelForXp(Skills.SUMMONING)<f.level||p.getSkills().getLevel(Skills.SUMMONING)<f.pointCost)return "You need the familiar's required Summoning level and "+(f.pointCost*10)+" Summoning points to renew it.";
        int slot=-1;
        if(preferredSlot>=0&&preferredSlot<28){Item held=p.getInventory().getItem(preferredSlot);if(ordinary(held)&&held.getId()==f.pouchId)slot=preferredSlot;}
        if(slot==-1)for(int i=0;i<28;i++){Item held=p.getInventory().getItem(i);if(ordinary(held)&&held.getId()==f.pouchId){slot=i;break;}}
        if(slot==-1)return "Bring another "+f.name.toLowerCase(Locale.ROOT)+" pouch to renew your familiar.";
        if(!Native950Skilling.exchangeSlot(p,slot,f.pouchId,1,new Item[0]))return "Your pouch could not be consumed.";
        p.getSkills().drainSummoning(f.pointCost);s.remaining=f.durationTicks;s.drain=0;
        if(f.summonXp>0)p.getSkills().addXp(Skills.SUMMONING,f.summonXp);
        return "You renew your familiar's full lifetime.";
    }
    static String recall(Player p,NPC expected){
        if(!controls(p,expected))return "That familiar is no longer active.";
        Profile f=profile(state(p).pouchId);WorldTile tile=findSpace(p,f.size);
        if(tile==null)return "There is not enough clear space beside you to recall your familiar.";
        expected.resetWalkSteps();expected.setNextWorldTile(tile);state(p).stuck=0;return "You call your familiar to your side.";
    }
    static void dismiss(Player p,NPC expected){if(!controls(p,expected))return;Native950FamiliarStorage.dropAll(p,"You dismiss your familiar; it drops everything it carried.");clear(p);p.sendMessage("You dismiss your familiar.");}
    /** A small obelisk heals the active familiar; returns true only when there was damage to undo. */
    public static boolean restoreHealth(Player p){
        if(p==null)return false;State s=state(p);NPC npc=s.npc;
        if(npc==null||!controls(p,npc))return false;
        int max=npc.getMaxHitpoints();
        if(max<=0||npc.getHitpoints()>=max)return false;
        npc.setHitpoints(max);return true;
    }
    public static int specialPoints(Player p){return state(p).special;}
    static void spendSpecial(Player p,int cost){State s=state(p);s.special=Math.max(0,s.special-cost);}
    public static Profile active(Player p){return p==null||state(p).remaining==0?null:profile(state(p).pouchId);}
    /** Capacity of retained cargo after Corporeal Beast consumption; the expired companion is never restored. */
    static int custodyCapacity(Player p){Profile f=p==null?null:profile(state(p).pouchId);return f==null?0:f.storage;}
    /** Corporeal Beast consumes the entity, retaining BoB custody until a replacement familiar is summoned. */
    static int devour(Player p){
        NPC familiar=activeNpc(p);if(familiar==null||!controls(p,familiar))return 0;
        int lifePoints=Math.max(0,familiar.getHitpoints())*10;Native950FamiliarScrollStore.returnAll(p);State s=state(p);remove(familiar);s.npc=null;s.remaining=0;s.drain=0;s.heal=0;s.stuck=0;return lifePoints; // SKILLS11P2 summoning: stored scrolls come back
    }
    public static NPC activeNpc(Player p){return p==null?null:state(p).npc;}
    /** One world-thread tick. Lifetimes pause offline; player death does not destroy a modern familiar. */
    public static void tick(Player p){
        if(p==null||!p.isNative950())return;State s=state(p);
        if(p.hasFinished()||!p.isActive())return;
        if(++s.recharge>=SPECIAL_INTERVAL){s.recharge=0;s.special=Math.min(MAX_SPECIAL,s.special+SPECIAL_RECHARGE);}
        Native950FamiliarSpecialMoves.tick(p); // SKILLS11 summoning: special-move cooldowns (Insane Ferocity, Herbcall)
        if(s.pouchId==0||s.remaining==0){if(Native950FamiliarScrollStore.stored(p)>0)Native950FamiliarScrollStore.returnAll(p);return;} // SKILLS11P2 summoning: no familiar holds scrolls
        if(s.npc!=null&&(s.npc.isDead()||s.npc.hasFinished()||!World.containsNPC(s.npc))){expire(p,"Your familiar has dropped all the items it was holding.");return;}
        // Restricted areas suspend the companion, including a pending login restore. No new
        // pouch/points are charged when returning; the hidden companion's timer is paused.
        if(!allowed(p)){remove(s.npc);s.npc=null;return;}
        if(--s.remaining<=0){expire(p,"Your familiar has dropped all the items it was holding.");p.sendMessage("Your familiar's time has run out.");return;}
        Profile f=profile(s.pouchId);
        if(f==null){clear(p);p.sendMessage("Your saved familiar is unavailable in this cache.");return;}
        s.remaining=Math.min(s.remaining,f.durationTicks);
        if(s.remaining==100||s.remaining==50)p.sendMessage("Your familiar will vanish in "+(s.remaining==100?"one minute":"30 seconds")+".");
        // Retail drains summoningLevel*10 points over a familiar's whole life, the point cost taken up front.
        // Skills works in ten-point units, so accumulate the remainder instead of rounding every minute.
        int spread=Math.max(0,f.level-f.pointCost),period=Math.max(1,f.durationTicks-1);
        // The lifetime's last tick expires the familiar above, so the spread is shared over durationTicks-1
        // drains; dividing by durationTicks instead would leave the total ten points short of level*10.
        if(spread>0){s.drain+=spread;while(s.drain>=period){s.drain-=period;p.getSkills().drainSummoning(1);}}
        if(p.isDead()||p.getNextWorldTile()!=null||p.hasTeleported())return;
        if(s.npc==null){WorldTile tile=findSpace(p,f.size);if(tile!=null)s.npc=spawn(p,f,tile);return;}
        NPC npc=s.npc;
        if(npc.isDead()||npc.hasFinished()||!World.containsNPC(npc)){expire(p,"Your familiar has dropped all the items it was holding.");return;}
        int distance=Math.max(Math.abs(npc.getX()-p.getX()),Math.abs(npc.getY()-p.getY()));
        if(npc.getPlane()!=p.getPlane()||distance>12||s.stuck>=8){WorldTile tile=findSpace(p,f.size);if(tile!=null){npc.resetWalkSteps();npc.setNextWorldTile(tile);s.stuck=0;}return;}
        if(p.isLocked()||p.isNative950ForceMovementActive()||p.getNextForceMovement()!=null)return;
        if(Native950FamiliarCombat.follow(p,npc)){s.stuck=0;}
        else if(distance>2){
            npc.resetWalkSteps();npc.setRun(p.getRun());npc.calcFollow(p,2,true,true);
            if(npc.hasWalkSteps())s.stuck=0;else s.stuck++;
        }else {npc.resetWalkSteps();s.stuck=0;}
        if(++s.heal>=25){s.heal=0;if(s.pouchId==12029&&p.withinDistance(npc,12))p.heal(Math.max(0,p.getMaxHitpoints()/50));}
        if(p.withinDistance(npc,12)){Native950FamiliarPassives.tick(p,f);Native950FamiliarForaging.tick(p,f);} // SKILLS11 summoning: passives and foragers
        Native950FamiliarScrollStore.tick(p,npc);Native950FamiliarPoison.tick(p); // SKILLS11P2 summoning: "seconds" autofire, scroll poison
    }
    private static void expire(Player p,String message){Native950FamiliarStorage.dropAll(p,message);clear(p);}
    public static int[] snapshot(Player p){State s=state(p);return new int[]{s.pouchId,s.remaining};}
    public static int[] validateSnapshot(int[] a){if(a==null||a.length!=2||a[0]<0||a[0]>65534||a[1]<0||a[1]>MAX_TICKS||a[0]==0&&a[1]!=0||a[0]!=0&&a[1]==0&&a[0]!=Native950Hellhound.POUCH&&!PINS.containsKey("pouch."+a[0]))throw new IllegalArgumentException("Invalid saved familiar");return a.clone();}
    public static void restore(Player p,int[] snapshot){validateSnapshot(snapshot);State s=state(p);if(s.npc!=null)throw new IllegalStateException("Cannot restore over a live familiar");int[] a=snapshot.clone();s.pouchId=a[0];s.remaining=a[1];s.drain=0;s.heal=0;s.stuck=0;}
    /** SKILLS11P2 summoning: [[Summoning potion]] "15 special move points per dose" and the renewal's share, onto the native familiar's bar. */
    public static void restoreSpecialPoints(Player p,int points){if(p==null||points<=0||!p.isNative950())return;State s=state(p);s.special=Math.min(MAX_SPECIAL,s.special+points);}
    static void restoreSpecial(Player p,int points){State s=state(p);s.special=Math.max(0,Math.min(MAX_SPECIAL,points));}
    /** Call after capturing state; removes the world entity without erasing the saved remaining lifetime. */
    public static void onLogout(Player p){if(p==null||!p.isNative950())return;State s=state(p);remove(s.npc);s.npc=null;}
    /** SKILLS11P2 summoning: [[Giant Chinchompa scroll (Explode)]] "destroying itself" - the familiar is gone as if it had died. */
    static void explode(Player p,NPC npc){if(controls(p,npc))expire(p,"Your familiar has dropped all the items it was holding.");}
    public static void clear(Player p){Native950FamiliarScrollStore.returnAll(p);Native950FamiliarPoison.reset(p);State s=state(p);remove(s.npc);s.npc=null;s.pouchId=0;s.remaining=0;s.drain=0;Native950FamiliarStorage.discard(p);Native950FamiliarPassives.reset(p);Native950FamiliarForaging.reset(p);}
    static NPC current(Player p){return state(p).npc;}
    static void remove(NPC npc){if(npc==null)return;Native950FamiliarCombat.clear(OWNERS.remove(npc));Native950World.getInstance().nativeNpcs().remove(npc);if(!npc.hasFinished())World.removeNative950Npc(npc);}
    static boolean allowed(Player p){return !Native950BDominionTower.restricted(p)&&(Native950BossInstances.of(p)==null||(!"dream-mentor-bosses".equals(Native950BossInstances.of(p).key())&&!"culinaromancer".equals(Native950BossInstances.of(p).key())))&&Native950BBarrowsBrothers.context(p)<0&&(Native950BossWaves.of(p)==null||!"tztok-jad".equals(Native950BossWaves.of(p).session().key()))&&p.getControlerManager().canSummonFamiliar()&&!Native950Dungeoneering.inAnyRoom(p)&&!Native950Dungeoneering.interrupted(p);}
    static boolean ready(Player p){return Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasTeleported()&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null;}
    static boolean ordinary(Item i){return i!=null&&i.getAmount()>0&&i.getAttributes()==null&&i.getCharges()==0&&i.getInventionData()==null;}
    static WorldTile findSpace(Player p,int size){
        for(int radius=1;radius<=5;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            if(Math.max(Math.abs(dx),Math.abs(dy))!=radius)continue;
            int x=p.getX()+dx,y=p.getY()+dy;if(x<0||y<0||x+size>16384||y+size>16384)continue;
            if(x<=p.getX()&&x+size>p.getX()&&y<=p.getY()&&y+size>p.getY())continue;
            if(!World.isFloorFree(p.getPlane(),x,y,size))continue;
            WorldTile tile=new WorldTile(x,y,p.getPlane());boolean occupied=false;
            for(NPC other:World.getNPCs())if(other!=state(p).npc&&other.getPlane()==tile.getPlane()&&!other.hasFinished()&&!other.isDead()
                &&x<other.getX()+other.getSize()&&x+size>other.getX()&&y<other.getY()+other.getSize()&&y+size>other.getY()){occupied=true;break;}
            if(!occupied)for(Player other:World.getPlayers())if(other!=p&&!other.hasFinished()&&other.isActive()&&other.getPlane()==tile.getPlane()&&x<=other.getX()&&x+size>other.getX()&&y<=other.getY()&&y+size>other.getY()){occupied=true;break;}
            if(!occupied)return tile;
        }return null;
    }
    private static byte[] file(int index,int id,int shift){return id<0?null:Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));}
    private static boolean pin(String key,byte[] raw){if(raw==null)return false;try{StringBuilder value=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))value.append(String.format("%02x",b&255));return value.toString().equals(PINS.getProperty(key));}catch(Exception e){throw new IllegalStateException(e);}}
    private static Properties loadPins(){Properties p=new Properties();try(InputStream in=Native950Familiars.class.getResourceAsStream("/native950/summoning-familiars-950.properties")){if(in==null)throw new IllegalStateException("Missing950 familiar bindings");p.load(in);}catch(java.io.IOException e){throw new IllegalStateException(e);}if(!"950".equals(p.getProperty("revision")))throw new IllegalStateException("Wrong familiar binding revision");return p;}
    public static final class Profile {
        public final int pouchId,npcId,size,level,pointCost,durationTicks,storage;
        public final double summonXp;
        public final String name;
        private final String[] options;
        Profile(int p,int n,int s,int l,int c,int t,String name,double xp,int storage,String[] options){
            pouchId=p;npcId=n;size=s;level=l;pointCost=c;durationTicks=t;this.name=name;summonXp=xp;this.storage=storage;this.options=options;
        }
        public String option(int index){return index<1||index>5?null:options[index-1];}
        public boolean hasOption(String name){for(String option:options)if(name.equalsIgnoreCase(option))return true;return false;}
        public boolean isBeastOfBurden(){return storage>0&&(hasOption("Store")||hasOption("Bank"));}
    }
    private static final class State {int pouchId,remaining,drain,heal,stuck,recharge;int special=MAX_SPECIAL;NPC npc;}
}

