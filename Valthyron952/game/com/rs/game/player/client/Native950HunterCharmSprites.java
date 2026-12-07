package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11P2 hunter: charm sprites (RS3 wiki "Charm sprite", "Yaktwee stick", "Sprite lure", "Yaktwee Swinmari Cianta",
 * "Gleaelg", "Tranart", "Slithtils").
 *
 * <p>"Charm sprites are fast, flying creatures that can be hunted with a yaktwee stick and sprite lure. They are located in
 * the charm sprite hunter area, south-west of the Tree Gnome Stronghold and require 72 Hunter to be caught (boosts cannot
 * be used)." Gleaelg 145.5 XP, Tranart 222 XP, Slithtils 400 XP. Target a neverberry bush (26808, the 30 placed bushes around
 * the cracked dolmen) with the lure in the backpack and the stick wielded: the lure is thrown and explodes, and 1-3 sprites
 * appear - "Start with 1 sprite; roll a Hunter stat_random(-143,107) to get an additional sprite; if successful, roll
 * another stat_random(-156,94)"; enhanced yaktwee stick 20% +1, elite trapper outfit 5% +1, "Cap the number of sprites to 3";
 * "You always spawn a gleaelg; ... a tranart if you rolled 2 or 3; ... a slithtils if you rolled 3". Targeting a sprite
 * catches it: one gold / green / crimson / blue charm slice, plus "an estimated 7% chance of receiving a mystical charm
 * slice in addition". Yaktwee sells the stick and the lure "for 2000 coins each" ("A player must have 72 hunter to open the
 * shop") and, after "1,000 charm sprites in total", upgrades the wielded stick to the enhanced yaktwee stick.
 *
 * <p>APPROX (wiki silent / not bound): the slice weights follow the page's hourly figures (crimson 200-240, blue 120-170,
 * green 85-100, gold 30-55 -> midpoints 220/145/92/42); every bush counts as shaking (the shake is a client animation this
 * port does not drive); the lure's ground "Target" click is folded into the bush Target (it explodes 2 ticks after the
 * throw and returns to the backpack); a sprite lives 30 ticks; catches never fail. Yaktwee's original shop and bag are implemented by
 * {@link Native950HunterYaktwee}.
 *
 * <p>Persisted in feature tag {@link #TAG} (hunter range 125-129): version byte + three ints, the catch count per sprite.
 */
public final class Native950HunterCharmSprites {
    public static final int TAG = 126, VERSION = 1, BYTES = 13;
    static final int BUSH = 26808, YAKTWEE = 12337, STICK = 19808, ENHANCED = 28084, LURE = 19805, COINS = 995, PRICE = 2000,
            LEVEL = 72, UPGRADE_AT = 1000, SPRITE_LIFE = 30, TAG_SPRITE = 0x48435300;
    /** Gleaelg, Tranart, Slithtils: NPC id and Hunter XP (wiki "Charm sprite"). */
    static final int[] SPRITES = {12342, 12343, 12344};
    static final double[] XP = {145.5, 222, 400};
    /** Gold, green, crimson, blue charm slice and their APPROX weights (hourly midpoints); mystical slice 7/100 extra. */
    static final int[][] SLICES = {{19809, 42}, {19814, 92}, {19819, 220}, {19824, 145}};
    static final int MYSTICAL = 28085;
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);
    private static final Map<Player, Boolean> THROWN = new IdentityHashMap<Player, Boolean>();

    private Native950HunterCharmSprites() { }

    // ------------------------------------------------------------------ saved counts

    public static boolean validSaved(byte[] data) { return data != null && data.length == BYTES && data[0] == VERSION; }
    static int[] counts(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(raw)) return new int[3];
        ByteBuffer b = ByteBuffer.wrap(raw, 1, 12); return new int[]{b.getInt(), b.getInt(), b.getInt()};
    }
    static int total(Player p) { long total=0;for(int n:counts(p))total+=Math.max(0,n);return (int)Math.min(Integer.MAX_VALUE,total); }
    private static void count(Player p, int kind) {
        int[] c = counts(p); if(c[kind]<Integer.MAX_VALUE)c[kind]++;
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(BYTES).put((byte) VERSION).putInt(c[0]).putInt(c[1]).putInt(c[2]).array());
        if (c[kind] == 100 || c[kind] == 1000 || c[kind] == 10000)
            p.sendMessage("You have caught " + c[kind] + " " + (kind == 0 ? "gleaelg" : kind == 1 ? "tranart" : "slithtils") + " sprites.");
    }

    // ------------------------------------------------------------------ routing

    public static boolean handlesObject(WorldObject o, int option) { return o != null && o.getId() == BUSH && option == 1 && Native950HunterAssets.verified("object", BUSH); }
    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || !Native950HunterAssets.verified("npc", npc.getId())) return false;
        if (npc.getId() == YAKTWEE) return option == 1 || option == 3 || option == 4;
        for (int id : SPRITES) if (npc.getId() == id) return option == 1;
        return false;
    }
    static int kind(int npcId) { for (int i = 0; i < 3; i++) if (SPRITES[i] == npcId) return i; return -1; }
    static boolean wielding(Player p) { int w = p.getEquipment().getWeaponId(); return w == STICK || w == ENHANCED; }

    /** Population term (spawn admission): Yaktwee's wiki spawn. */
    static boolean candidate(int npcId) { return npcId == YAKTWEE; }
    static boolean verifiedNpc(int npcId, com.rs.cache.loaders.NPCDefinitions d) {
        return candidate(npcId) && d != null && "Yaktwee Swinmari Cianta".equals(d.getName()) && Native950HunterAssets.verified("npc", npcId);
    }

    /** Neverberry bush: Target - throw the lure; it explodes and 1-3 charm sprites appear for this player. */
    public static boolean bush(final Player p, WorldObject bush) {
        if (!Native950ThievingHunterAssets.ready(p)) return false;
        if (p.getSkills().getLevelForXp(Skills.HUNTER) < LEVEL) { p.sendMessage("You need level " + LEVEL + " Hunter to hunt charm sprites."); return false; }
        if (!wielding(p)) { p.sendMessage("You need to wield a yaktwee stick to hunt charm sprites."); return false; }
        if (THROWN.containsKey(p)) { p.sendMessage("You have already thrown your sprite lure."); return false; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(LURE, 1)}, new Item[0])) { p.sendMessage("You need a sprite lure to lure out the charm sprites."); return false; }
        THROWN.put(p, Boolean.TRUE);
        p.setNextFaceWorldTile(new WorldTile(bush.getX(), bush.getY(), bush.getPlane()));
        p.sendMessage("You throw the sprite lure at the bush.");
        final WorldTile at = new WorldTile(bush.getX(), bush.getY(), bush.getPlane());
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { explode(p, at); } }, 2);
        return true;
    }

    /** Number of sprites (wiki "Number of sprites"). */
    static int sprites(Player p, IntUnaryOperator r) {
        int n = 1, level = p.getSkills().getLevelForXp(Skills.HUNTER); // "boosts cannot be used"
        if (r.applyAsInt(2550001) < Native950HunterChance.threshold(-143, 107, level, 0)) {
            n++;
            if (r.applyAsInt(2550001) < Native950HunterChance.threshold(-156, 94, level, 0)) n++;
        }
        if (Native950HunterBoosts.trapperSet(p) >= 1 && r.applyAsInt(100) < 5) n++;   // "any elite trapper outfit" 5%
        if (p.getEquipment().getWeaponId() == ENHANCED && r.applyAsInt(100) < 20) n++;
        return Math.min(3, n);
    }

    static void explode(Player p, WorldTile bush) {
        if (!THROWN.containsKey(p)) return;
        THROWN.remove(p);
        Native950Skilling.giveItems(p, new Item[]{new Item(LURE, 1)}); // the lure is recovered
        if (!p.isActive() || p.hasFinished()) return;
        int n = sprites(p, rolls);
        int[][] offsets = {{1, 0}, {-1, 1}, {0, -1}};
        for (int i = 0; i < n; i++) {
            Native950QuestNpcs.remove(p, TAG_SPRITE + i);
            WorldTile t = new WorldTile(bush.getX() + offsets[i][0], bush.getY() + offsets[i][1], bush.getPlane());
            if (Native950QuestNpcs.summon(p, TAG_SPRITE + i, SPRITES[i], t, null, SPRITE_LIFE) == null)
                Native950QuestNpcs.summon(p, TAG_SPRITE + i, SPRITES[i], new WorldTile(p), null, SPRITE_LIFE);
        }
        p.sendMessage(n == 1 ? "A charm sprite appears!" : n + " charm sprites appear!");
    }
    static NPC sprite(Player p, int i) { return Native950QuestNpcs.find(p, TAG_SPRITE + i); }

    /** Charm sprite: Target - it is transmuted into a charm slice. */
    static boolean target(Player p, NPC npc) {
        int k = kind(npc.getId());
        if (k < 0 || Native950QuestNpcs.owner(npc) != p) return false;
        if (p.getSkills().getLevelForXp(Skills.HUNTER) < LEVEL) { p.sendMessage("You need level " + LEVEL + " Hunter to hunt charm sprites."); return false; }
        if (!wielding(p)) { p.sendMessage("You need to wield a yaktwee stick to catch this sprite."); return false; }
        List<Item> out = new ArrayList<Item>();
        int total = 0; for (int[] s : SLICES) total += s[1];
        int r = rolls.applyAsInt(total);
        for (int[] s : SLICES) { if (r < s[1]) { out.add(new Item(s[0], 1)); break; } r -= s[1]; }
        if (rolls.applyAsInt(100) < 7) out.add(new Item(MYSTICAL, 1));
        Item[] give = out.toArray(new Item[out.size()]);
        if (!Native950Skilling.canGiveItems(p, give)) { p.sendMessage("You need a free backpack space."); return false; }
        if (!Native950Skilling.giveItems(p, give)) return false;
        p.setNextFaceEntity(npc);
        for (int i = 0; i < 3; i++) if (sprite(p, i) == npc) Native950QuestNpcs.remove(p, TAG_SPRITE + i);
        Native950HunterBoosts.award(p, XP[k]);
        Native950Urns.fill(p, Skills.HUNTER, LEVEL, XP[k]);
        p.addCreaturesCaught();
        Native950LeaguesGlobal.hunted(p);
        count(p, k);
        p.sendMessage("You transmute the " + npc.getName().toLowerCase(java.util.Locale.ROOT) + " into a charm slice.");
        return true;
    }

    // ------------------------------------------------------------------ Yaktwee

    static boolean owns(Player p, int id) { return p.getInventory().containsItem(id, 1) || p.getEquipment().getWeaponId() == id; }

    static boolean yaktwee(Player p, NPC npc, int option) {
        return option == 1 ? Native950HunterYaktwee.talk(p,npc) : option == 3 ? Native950HunterYaktwee.openShop(p,npc) : option == 4 && Native950HunterYaktwee.open(p,npc);
    }

    public static boolean npc(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        if (npc.getId() == YAKTWEE) return yaktwee(p, npc, option);
        p.setNextAnimation(new Animation(-1));
        return target(p, npc);
    }

    static void forget() { THROWN.clear(); }
}
