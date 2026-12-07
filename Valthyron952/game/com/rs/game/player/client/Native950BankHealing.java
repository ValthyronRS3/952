package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.List;
import java.util.Locale;

/**
 * BIG8P2 bankui: bank healing (RS3 wiki "Bank", Types / Standard banks, fetched 28 Sep 2026): "Most bank areas provide
 * the player with the ability to recover life points at 10% of their total life points every tick upon entering the
 * bank. This also works with most bank chests, including the chest at the Shantay Pass, but notably excluding the
 * Culinaromancer's Chest. It does not work with bank deposit boxes. The healing does not work when the player is in
 * combat (10.2 seconds after the last combat action) unless the player is under the effect of the Constitution cape or
 * Fortitude."
 *
 * <p>APPROXIMATION: the cache carries no "bank area" flag the server can read, so "in the bank" is modelled as standing
 * within {@link #RADIUS} tiles (same plane) of a bank booth / counter (a cache menu with "Bank"), a bank chest or a
 * banker NPC. Deposit boxes do not count, and nothing heals inside an instance (Death's office keeps a bank chest,
 * boss arenas some; neither is a bank area). Worn earned Constitution capes and Fortitude both permit
 * in-combat bank healing; stored cape perks are not inferred.</p>
 */
public final class Native950BankHealing {
    private Native950BankHealing() { }

    public static final int RADIUS = 4;
    static final int FORTITUDE = 31;
    private static final Object SOURCE = new Object();

    /** Revalidate a positive witness against the current scene every tick, including while the player stands still. */
    private static final class BankSource {
        final WorldObject object;final NPC npc;final int slot;
        BankSource(WorldObject object,int slot){this.object=object;this.slot=slot;this.npc=null;}
        BankSource(NPC npc){this.npc=npc;this.object=null;this.slot=-1;}
        boolean current(Player p){
            WorldTile at=object!=null?object:npc;
            if(at.getPlane()!=p.getPlane()||Math.abs(at.getX()-p.getX())>RADIUS||Math.abs(at.getY()-p.getY())>RADIUS)return false;
            if(object!=null)try{return World.getObjectWithSlot(object,slot)==object&&healingObject(object);}catch(RuntimeException unloaded){return false;}
            // Preserve the owner's existing current-region NPC search boundary.
            return npc.getRegionId()==p.getRegionId()&&World.getNPCs().get(npc.getIndex())==npc&&!npc.hasFinished()&&!npc.isDead()&&Native950Bankers.isBanker(npc);
        }
        public String toString(){return object!=null?"object "+object.getId()+" at "+object.getX()+","+object.getY():"banker "+npc.getId()+" at "+npc.getX()+","+npc.getY();}
    }

    static void tick(Player p) {
        if (p == null || !p.isNative950() || !p.isActive() || p.hasFinished() || p.isDead()) { Native950AchievementBankStanding.reset(p); return; }
        int max = p.getMaxHitpoints(), hp = p.getHitpoints();
        boolean heal=max>0&&hp<max&&(!Native950Abilities.inCombatStance(p)||fortitude(p)||Native950Vitals.constitutionCape(p));
        boolean track=Native950AchievementBankStanding.pending(p);
        if(!heal&&!track)return;
        // Standing depends on healing range, not on missing HP, combat stance, XP or an open bank interface.
        boolean bank=!Native950Instances.inside(p)&&inBank(p);
        if(track)Native950AchievementBankStanding.tick(p,bank);
        if(!heal||!bank)return;
        int amount = Math.max(1, max / 10); // 10% of total life points (engine units are 10 LP)
        p.setHitpoints(Math.min(max, hp + amount));
        p.refreshHitPoints();
    }

    private static boolean fortitude(Player p) {
        return Native950Fortitude.active(p);
    }

    /** Standing in a bank: a booth, bank chest or banker within the radius. */
    public static boolean inBank(Player p) { return find(p) != null; }

    /** What makes the tile "in a bank" (diagnostics), or null. */
    static String source(Player p) {
        BankSource found=find(p);return found==null?null:found.toString();
    }

    private static BankSource find(Player p) {
        Object old=p.getTemporaryAttributtes().get(SOURCE);
        if(old instanceof BankSource&&((BankSource)old).current(p))return (BankSource)old;
        p.getTemporaryAttributtes().remove(SOURCE);
        int px = p.getX(), py = p.getY(), plane = p.getPlane();
        for (int dx = -RADIUS; dx <= RADIUS; dx++)
            for (int dy = -RADIUS; dy <= RADIUS; dy++) {
                WorldTile tile = new WorldTile(px + dx, py + dy, plane);
                for (int slot = 0; slot < 4; slot++) {
                    WorldObject o;
                    try { o = World.getObjectWithSlot(tile, slot); } catch (RuntimeException unloaded) { o = null; }
                    if (o != null && o.getX() == tile.getX() && o.getY() == tile.getY() && healingObject(o)) {BankSource found=new BankSource(o,slot);p.getTemporaryAttributtes().put(SOURCE,found);return found;}
                }
            }
        try {
            List<Integer> npcs = World.getRegion(p.getRegionId()).getNPCsIndexes();
            if (npcs != null) for (Integer index : npcs) {
                NPC npc = index == null ? null : World.getNPCs().get(index);
                if (npc == null || npc.hasFinished() || npc.isDead() || npc.getPlane() != plane) continue;
                if (Math.abs(npc.getX() - px) <= RADIUS && Math.abs(npc.getY() - py) <= RADIUS && Native950Bankers.isBanker(npc)) {BankSource found=new BankSource(npc);p.getTemporaryAttributtes().put(SOURCE,found);return found;}
            }
        } catch (RuntimeException unavailable) { }
        return null;
    }

    static boolean healingObject(WorldObject o) {
        // Its cache name is just "Chest" and it offers Bank, so exclude the wiki identity before menu classification.
        if(o==null||o.getId()==12309)return false; // Chest (Culinaromancer)
        String name;
        try { name = o.getDefinitions() == null || o.getDefinitions().name == null ? "" : o.getDefinitions().name.toLowerCase(Locale.ROOT); }
        catch (RuntimeException unavailable) { return false; }
        if (name.contains("culinaromancer")) return false;
        return Native950Bankers.isBankObject(o)||name.equals("bank chest") || o.getId() == Native950ActionRouter.BANK_CHEST_ID;
    }
}
