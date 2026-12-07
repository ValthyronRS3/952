package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Native skilling-pet awards and ownership, in the character's atomic feature checkpoint.
 * Only explicit ordinary-training call sites may roll: generic addXp also serves lamps/quests.
 * Rates: Mod Timbo, 2017-12-15, forums.rs/en/74,75,692,65973140.html.
 * Modifiers: RS3 wiki "Skilling pets", Experience-based table (fetched 2026-09-22), which publishes all 21
 * XP-formula skills. Combat and Slayer roll at their committed kill rewards; ordinary production
 * and offerings retain their explicit training hooks. Generic XP never rolls pets.
 * XP lock: "If experience gain is blocked via Nastroth, players are still eligible to receive skilling pets".
 */
public final class Native950SkillingPets {
    public static final int TAG=4;
    private static final int NONE=0,PENDING=1,DELIVERED=2,UNLOCKED=3;
    private static final Object DURABLE=new Object(), ROLLS=new Object();
    private static final double DENOMINATOR=50_000_000.0;
    private Native950SkillingPets() { }

    public enum Pet {
        AGILITY(Skills.AGILITY,38113,"Dojo Mojo",0),
        ATTACK(Skills.ATTACK,41422,"Sifu",48),
        CONSTITUTION(Skills.HITPOINTS,41425,"Morty",16),
        CONSTRUCTION(Skills.CONSTRUCTION,38114,"Baby Yaga's house",30),
        COOKING(Skills.COOKING,38115,"Ramsay",25),
        CRAFTING(Skills.CRAFTING,38116,"Gemi",20),
        DEFENCE(Skills.DEFENCE,41424,"Wallace",48),
        DIVINATION(Skills.DIVINATION,38117,"Willow",0),
        DUNGEONEERING(Skills.DUNGEONEERING,38118,"Gordie",25),
        FARMING(Skills.FARMING,38119,"Brains",12),
        FIREMAKING(Skills.FIREMAKING,38120,"Bernie",0),
        FISHING(Skills.FISHING,38121,"Bubbles",0),
        FLETCHING(Skills.FLETCHING,38122,"Flo",20),
        HERBLORE(Skills.HERBLORE,38123,"Herbert",45),
        HUNTER(Skills.HUNTER,38124,"Ace",0),
        INVENTION(Skills.INVENTION,38125,"Malcolm",180),
        MAGIC(Skills.MAGIC,41428,"Newton",48),
        MINING(Skills.MINING,38126,"Rocky",0),
        PRAYER(Skills.PRAYER,41427,"Ghostly",40),
        RANGED(Skills.RANGE,41426,"Sparky",48),
        RUNECRAFTING(Skills.RUNECRAFTING,38127,"Rue",28),
        SLAYER(Skills.SLAYER,38128,"Crabbe",42),
        SMITHING(Skills.SMITHING,38129,"Smithy",20),
        STRENGTH(Skills.STRENGTH,41423,"Kangali",48),
        SUMMONING(Skills.SUMMONING,41429,"Shamini",23),
        THIEVING(Skills.THIEVING,38130,"Ralph",0),
        WOODCUTTING(Skills.WOODCUTTING,38131,"Woody",0),
        ARCHAEOLOGY(Skills.ARCHAEOLOGY,50150,"Archie",40),
        NECROMANCY(Skills.NECROMANCY,55307,"Omen",48);
        public final int skill,item,divisor;
        public final String name;
        Pet(int skill,int item,String name,int divisor){this.skill=skill;this.item=item;this.name=name;this.divisor=divisor;}
    }
    public static Pet forSkill(int skill){for(Pet pet:Pet.values())if(pet.skill==skill)return pet;return null;}
    public static Pet forItem(int item){for(Pet pet:Pet.values())if(pet.item==item)return pet;return null;}
    public static void binding(Player player,boolean durable){player.getTemporaryAttributtes().put(DURABLE,durable);player.getTemporaryAttributtes().remove(ROLLS);}
    /** Package-level deterministic entropy for isolated acceptance; never persisted or exposed as a player action. */
    static void binding(Player player,boolean durable,DoubleSupplier rolls){binding(player,durable);player.getTemporaryAttributtes().put(ROLLS,rolls);}
    private static DoubleSupplier rolls(Player player){
        Object value=player==null?null:player.getTemporaryAttributtes().get(ROLLS);
        return value instanceof DoubleSupplier?(DoubleSupplier)value:ThreadLocalRandom.current()::nextDouble;
    }
    private static boolean ready(Player p){return ready(p,false);}
    private static boolean ready(Player p,boolean completedAgilitySection) {
        return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&(!p.isLocked()||completedAgilitySection)
            &&Boolean.TRUE.equals(p.getTemporaryAttributtes().get(DURABLE))&&Native950Skilling.containers(p)!=null;
    }
    private static boolean outsideDungeon(Player p){return !Native950Dungeoneering.inAnyRoom(p)
        &&!(p.getControlerManager().getControler() instanceof com.rs.game.player.controllers.DungeonController);}

    /** Called after an eligible successful action with its base XP BEFORE all multipliers. */
    public static void experience(Player p,int skill,double baseXp) {
        if(skill==Skills.DUNGEONEERING)return;
        roll(p,forSkill(skill),baseXp,0,1,rolls(p));
    }
    /** Called once per completed ordinary action/attempt, with its authored tick cadence. */
    public static void timed(Player p,int skill,int ticks) {
        roll(p,forSkill(skill),0,ticks,1,rolls(p));
    }
    /** Only completed floors qualify; supply selected difficulty party size and unboosted floor XP. */
    public static void dungeon(Player p,double baseXp,int partySize) {
        roll(p,Pet.DUNGEONEERING,baseXp,0,partySize,rolls(p));
    }
    static double chance(Pet pet,double baseXp,int ticks,int virtualLevel,double totalXp,int partySize) {
        if(pet==null||pet.divisor<0||virtualLevel<1||!Double.isFinite(totalXp)||totalXp<0)return 0;
        double value;
        if(pet.divisor==0) {
            if(ticks<1||baseXp!=0)return 0;
            value=(double)ticks*(virtualLevel+(totalXp>=200_000_000?50:0));
        } else {
            if(!Double.isFinite(baseXp)||baseXp<=0||ticks!=0)return 0;
            if(pet==Pet.DUNGEONEERING) {
                if(partySize<1||partySize>5)return 0;
                baseXp/=partySize;
            } else if(partySize!=1)return 0;
            value=baseXp/pet.divisor*(virtualLevel+(totalXp>=200_000_000?200:0));
        }
        return Math.min(1.0,value/DENOMINATOR);
    }
    /** Dojo Mojo's published Anachronia weighting is exactly 100 ticks per completed section. */
    static void anachroniaSection(Player p){roll(p,Pet.AGILITY,0,100,1,rolls(p),true);}
    static void agilityLap(Player p,int ticks){roll(p,Pet.AGILITY,0,ticks,1,rolls(p),true);} // SKILLS15 agility: Dojo Mojo roll on every course lap (Skilling pets: "the chance is generated upon completing a course lap")
    static boolean roll(Player p,Pet pet,double baseXp,int ticks,int partySize,DoubleSupplier random) {
        return roll(p,pet,baseXp,ticks,partySize,random,false);
    }
    private static boolean roll(Player p,Pet pet,double baseXp,int ticks,int partySize,DoubleSupplier random,boolean completedAgilitySection) {
        if(!ready(p,completedAgilitySection)||pet==null||(pet!=Pet.DUNGEONEERING&&!outsideDungeon(p)))return false;
        byte[] state=read(p);
        if(state==null||state[pet.ordinal()]==PENDING||state[pet.ordinal()]==UNLOCKED||hasItem(p,pet.item)||!verified(p,pet))return false;
        double probability=chance(pet,baseXp,ticks,p.getSkills().getVirtualLevel(pet.skill),p.getSkills().getXp(pet.skill),partySize);
        if(probability<=0)return false;
        double roll=random.getAsDouble();
        if(!Double.isFinite(roll)||roll<0||roll>=probability)return false;
        byte[] next=state.clone();next[pet.ordinal()]=PENDING;
        if(!canWrite(p,next))return false;
        write(p,next); // A full/blocked backpack and bank never discard an earned pet.
        p.sendMessage("You have found "+pet.name+", the "+Skills.SKILL_NAME[pet.skill]+" pet!");
        deliverPending(p);
        if(pending(p,pet))p.sendMessage("Your pet is waiting for safe delivery. It will arrive when backpack or bank space is available.");
        return true;
    }
    private static boolean hasItem(Player p,int id) {
        for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id&&item.getAmount()>0)return true;
        for(Item[] tab:p.getBank().bankTabs)for(Item item:tab)if(item!=null&&item.getId()==id&&item.getAmount()>0)return true;
        return false;
    }
    static boolean verified(Player p,Pet pet) {
        Native950ItemCatalog.Entry entry=Native950Skilling.itemType(p,pet.item);
        if(entry==null||entry.stackable||entry.equipSlot>=0||!(pet.name+" pet").equalsIgnoreCase(entry.name))return false;
        for(int option=1;option<=5;option++)if("Inspect".equalsIgnoreCase(entry.option(option)))return true;
        return false;
    }

    /** Tick hook: retry pending rewards after inventory/bank space becomes available, including login. */
    public static boolean deliverPending(Player p) {
        if(!ready(p)||!outsideDungeon(p))return false;
        byte[] state=read(p);
        if(state==null)return false;
        boolean changed=false;
        for(Pet pet:Pet.values()) {
            if(state[pet.ordinal()]!=PENDING||!verified(p,pet))continue;
            if(hasItem(p,pet.item)) {state[pet.ordinal()]=DELIVERED;write(p,state);continue;}
            if(!p.getControlerManager().canAddInventoryItem(pet.item,1))continue;
            byte[] next=state.clone();next[pet.ordinal()]=DELIVERED;
            if(!canWrite(p,next))continue;
            Native950Containers containers=Native950Skilling.containers(p);
            boolean backpack=false,bank=false;
            try {
                backpack=containers.receiveGroundItem(new Item(pet.item)).moved==1;
                if(!backpack)bank=containers.receiveBankItem(new Item(pet.item)).moved==1;
            } catch(IllegalArgumentException|IllegalStateException unsafeState) {continue;}
            if(!backpack&&!bank)continue;
            write(p,next);state=next;changed=true;
            p.sendMessage(pet.name+" has been placed in your "+(backpack?"backpack":"bank")+". Inspect the pet item to unlock it.");
            // Native950Interactions observes both container deltas after the tick.
        }
        return changed;
    }
    public static boolean handles(int itemId,String option){return forItem(itemId)!=null&&"Inspect".equalsIgnoreCase(option);}
    /** Exact selected instance; controller refusal or unsupported metadata never consumes the pet. */
    public static boolean inspect(Player p,int slot,int itemId) {
        Pet pet=forItem(itemId);
        if(!ready(p)||pet==null||!outsideDungeon(p)||!verified(p,pet))return false;
        byte[] state=read(p);
        if(state==null)return false;
        if(state[pet.ordinal()]==UNLOCKED){p.sendMessage("You have already unlocked "+pet.name+".");return false;}
        byte[] next=state.clone();next[pet.ordinal()]=UNLOCKED;
        if(!canWrite(p,next))return false;
        try {
            if(!Native950Skilling.exchangeSlot(p,slot,itemId,1,new Item[0]))return false;
        } catch(IllegalArgumentException|IllegalStateException unsafeState) {return false;}
        write(p,next);
        p.sendMessage("You have unlocked "+pet.name+".");
        return true;
    }
    public static boolean unlocked(Player p,int skill){Pet pet=forSkill(skill);byte[] state=read(p);return pet!=null&&state!=null&&state[pet.ordinal()]==UNLOCKED;}
    static boolean pending(Player p,Pet pet){byte[] state=read(p);return state!=null&&state[pet.ordinal()]==PENDING;}
    static byte[] read(Player p) {
        byte[] bytes=Native950FeatureState.stored(p).get(TAG);
        if(bytes==null)return new byte[Pet.values().length];
        try{return decode(bytes);}catch(IllegalArgumentException damaged){return null;} // Preserve unknown/corrupt state, fail closed.
    }
    static byte[] encode(byte[] state) {
        if(state==null||state.length!=Pet.values().length)throw new IllegalArgumentException("Invalid pet state length");
        byte[] bytes=new byte[state.length+2];bytes[0]=1;bytes[1]=(byte)state.length;
        for(int i=0;i<state.length;i++){if(state[i]<NONE||state[i]>UNLOCKED)throw new IllegalArgumentException("Invalid pet state");bytes[i+2]=state[i];}
        return bytes;
    }
    static byte[] decode(byte[] bytes) {
        if(bytes==null||bytes.length!=Pet.values().length+2||bytes[0]!=1||bytes[1]!=Pet.values().length)
            throw new IllegalArgumentException("Unknown pet state");
        byte[] state=Arrays.copyOfRange(bytes,2,bytes.length);encode(state);return state;
    }
    private static boolean canWrite(Player p,byte[] state) {
        try{Native950FeatureState.stored(p).with(TAG,encode(state));return true;}
        catch(IllegalArgumentException full){return false;}
    }
    private static void write(Player p,byte[] state){Native950FeatureState.put(p,TAG,encode(state));}
}
