package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.io.*;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Ordinary life signs/portents at the native PvM death boundary; no legacy death callback.
 * The worn Defence cape (round 6) "provides the effects of a sign of life/portent of life once an hour,
 * and unlike them, it is not destroyed upon activation. It has a 1 hour cooldown, shared with the sign of
 * life, portent of life ..." (RS3 wiki Template:Skill cape perks): it is the first, non-consumed candidate.
 */
public final class Native950LifeSigns {
    public static final int TAG=16,SIGN=29290,PORTENT=29292;
    public static final long COOLDOWN_MILLIS=3600000L;
    private static final long MAX_TIMESTAMP=253402300799999L;
    private static Object verified;
    private Native950LifeSigns(){}

    /** HP must already be zero, immediately before native death escrow and prayer cleanup. */
    public static boolean revive(Player player){return revive(player,Utils.currentTimeMillis());}
    static boolean revive(Player player,long now) {
        if(player==null||!player.isNative950()||!player.isDead())return false;
        Candidate candidate=choose(player);
        if(candidate==null||!eligible(player)||now<0||now>MAX_TIMESTAMP-COOLDOWN_MILLIS)return false;
        Native950Containers containers=Native950Skilling.containers(player);
        if(containers==null||!containers.ownsInventory(player))return false;
        long deadline;
        try{deadline=decode(Native950FeatureState.stored(player).get(TAG));}
        catch(IllegalArgumentException corrupt){player.sendMessage("Your life-item cooldown needs repair; no life item was consumed.");return false;}
        if(deadline>now)return false;
        verify();
        int maximum=player.getMaxHitpoints();if(maximum<1)return false;
        int restored=Native950DivinationPortents.reviveHeal(candidate.id,maximum); // SKILLS11 divination: 25% life items, 15% death items
        byte[] cooldown=encode(now+COOLDOWN_MILLIS);
        // Capacity must be proved before consuming an item. No controller callbacks or delayed
        // tasks occur between this exact identity check and the single world-thread commit.
        if(!eligible(player)||candidate.current(player)!=candidate.item||!plain(candidate.item,candidate.id))return false;
        Native950FeatureState next;
        // The checkpoint also captures live mill and bank preferences. Reserve their bytes now,
        // and commit that same complete snapshot so a later save cannot exceed the feature cap.
        try{next=Native950FeatureState.capture(player).with(TAG,cooldown);}
        catch(IllegalArgumentException full){player.sendMessage("Your life-item cooldown could not be saved; no life item was consumed.");return false;}
        next.commit(player);   // a mid-session checkpoint records the snapshot; it must not re-apply other features' blocks

        if(candidate.consumed&&candidate.worn)player.getEquipment().getItems().set(candidate.slot,null);
        else if(candidate.consumed)player.getInventory().items.set(candidate.slot,null);
        player.setHitpoints(restored);
        // Native950Hits does not yet prove healing splat identities; publish HP/bar only.
        player.addHitBars();
        Native950Abilities.resurrect(player);
        if(candidate.consumed&&candidate.worn){player.getEquipment().refresh(candidate.slot);Native950MeleeGear.refreshLifeBonus(player);}
        else if(candidate.consumed)player.getInventory().refresh(candidate.slot);
        player.refreshHitPoints();
        // The sign/portent line is retail; the Defence cape has no published line, so this one is local wording.
        if(!candidate.consumed)player.sendMessage("Your "+Native950CacheItems.definition(candidate.id).getName()+" returns you to life!");
        else player.sendMessage("Your "+(candidate.worn?"Sign":"Portent")+(Native950DivinationPortents.isDeathItem(candidate.id)?" of death":" of life")+" is consumed, returning you to life!"); // SKILLS11 divination
        if(candidate.consumed)Native950DivinationPortents.armDeath(player,candidate.id); // SKILLS11P2 divination: 15% target damage (reflected by the combat engine)
        if (!Native950DivinationPortents.isDeathItem(candidate.id)) Native950AchievementEvents.add(player,351,0,1);
        return true;
    }
    private static boolean eligible(Player p) {
        return p.isActive()&&p.isRunning()&&!p.hasFinished()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
                &&Native950DeathLedger.durable(p)&&!p.isCanPvp()&&p.getNextWorldTile()==null
                &&p.getControlerManager().getControler()==null&&!Native950Dungeoneering.inAnyRoom(p);
    }
    /** A worn earned Defence cape (never consumed) first, then an equipped sign, then a backpack portent. */
    static Candidate choose(Player p) {
        Item cape=p.getEquipment().getItems().get(Equipment.SLOT_CAPE);
        if(cape!=null&&Native950SkillcapeBoost.defence(p)&&plain(cape,cape.getId()))return new Candidate(true,Equipment.SLOT_CAPE,cape,cape.getId(),false);
        Item sign=p.getEquipment().getItems().get(Equipment.SLOT_POCKET);
        if(plain(sign,SIGN))return new Candidate(true,Equipment.SLOT_POCKET,sign,SIGN,true);
        for(int slot=0;slot<p.getInventory().items.getSize();slot++) {
            Item item=p.getInventory().items.get(slot);
            if(plain(item,PORTENT))return new Candidate(false,slot,item,PORTENT,true);
        }
        return Native950DivinationPortents.deathCandidate(p); // SKILLS11 divination: sign/portent of death after the life items
    }
    static final class Candidate {
        final boolean worn,consumed;final int slot,id;final Item item;
        Candidate(boolean worn,int slot,Item item,int id,boolean consumed){this.worn=worn;this.slot=slot;this.item=item;this.id=id;this.consumed=consumed;}
        Item current(Player p){return worn?p.getEquipment().getItems().get(slot):p.getInventory().items.get(slot);}
    }
    static boolean plain(Item item,int id){return item!=null&&item.getId()==id&&item.getAmount()==1
            &&item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null;}
    static byte[] encode(long deadline) {
        if(deadline<0||deadline>MAX_TIMESTAMP)throw new IllegalArgumentException("Invalid life-item cooldown");
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(1);out.writeLong(deadline);return bytes.toByteArray();}
        catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static long decode(byte[] bytes) {
        if(bytes==null)return 0;
        if(bytes.length!=9||bytes[0]!=1)throw new IllegalArgumentException("Invalid life-item cooldown record");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));in.readUnsignedByte();long deadline=in.readLong();if(deadline<0||deadline>MAX_TIMESTAMP)throw new IllegalArgumentException("Invalid life-item cooldown time");return deadline;}
        catch(IOException invalid){throw new IllegalArgumentException("Invalid life-item cooldown",invalid);}
    }
    static long remaining(Player p,long now){long deadline=decode(Native950FeatureState.stored(p).get(TAG));return deadline<=now?0:deadline-now;}
    /** The paired item definitions put Check cooldown at ordinary inventory option3. */
    public static boolean checkInventory(Player p,int slot,int id,int option) {
        boolean cape=option>0&&Native950SkillcapeBoost.defenceCheckOption(id)==option;
        if(!cape&&((id!=SIGN&&id!=PORTENT)||option!=3))return false;
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()==null||!p.getRealChannel().isActive())return true;
        if(slot<0||slot>=p.getInventory().items.getSize()||!plain(p.getInventory().items.get(slot),id))return true;
        reportCooldown(p);
        return true;
    }
    /** The shared tag-16 cooldown readout (sign/portent Check cooldown and the Defence cape's own option). */
    static void reportCooldown(Player p) {
        verify();
        try{long millis=remaining(p,Utils.currentTimeMillis());
            p.sendMessage(millis==0?"Your signs and portents of life are ready.":"Your signs and portents of life will be ready in "+((millis+999)/1000)+" seconds.");
        }catch(IllegalArgumentException corrupt){p.sendMessage("Your life-item cooldown needs repair; no life item was changed.");}
    }
    public static synchronized void verify() {
        if(verified!=null&&verified==Cache.STORE)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Life signs require current950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950LifeSigns.class.getResourceAsStream("/native950/life-signs-950.properties")) {
            if(in==null)throw new IOException("Missing life-item bindings");pins.load(in);if(pins.size()!=2)throw new IOException("Incomplete life-item bindings");
            for(int id:new int[]{SIGN,PORTENT}) {
                byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);if(raw==null)throw new IOException("Missing life item "+id);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                NativeCacheVerification.requireBinding("Life item",Integer.toString(id),pins.getProperty(Integer.toString(id)),hash.toString());
                ItemDefinitions d=Native950CacheItems.definition(id);
                if(d==null||!d.loaded||d.certTemplateId!=-1||d.lendTemplateId!=-1||d.bindTemplateId!=-1||d.shardTemplateId!=-1||d.isStackable()
                        ||d.equipSlot!=(id==SIGN?Equipment.SLOT_POCKET:-1)||!d.getName().equals(id==SIGN?"Sign of life":"Portent of life")
                        ||d.inventoryOptions==null||!"Check cooldown".equals(d.inventoryOptions[2]))throw new IOException("Unsupported life-item identity "+id);
            }
        }catch(Exception failure){throw new IllegalStateException("Life-item cache verification failed",failure);}
        verified=Cache.STORE;
    }
}
