package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofState.Animal;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checked farm animals as items. RS3 keeps each checked animal's stats in item vars; this server keeps them in the two
 * per-instance fields {@link Native950ItemState} already saves for every unique item: the charges word and the instance
 * UUID. The UUID's most significant half stays random (instance identity, unique per item); its least significant half
 * and the charges carry the animal:
 * <pre>
 * charges (31 bits): 0x40000000 marker | stage 0-2 | female 3 | shiny 4 | trait1 5-11 | trait2 12-18 | trait3 19-25 | claimed 26-28
 * uuid lsb (64 bits): health 0-6 | happiness 7-13 | name 14-18 | seed 19-34 | favourite 35 | age minutes 36-55 | disease 56-59 | 0xA marker 60-63
 * </pre>
 * A checked-animal item without that layout (an older or traded copy) reads as a fresh animal of its breed.
 */
public final class Native950PofItems {
    private Native950PofItems() { }
    private static final int MARKER = 0x40000000;
    private static final long LSB_MARKER = 0xAL << 60, AGE_MAX = (1L << 20) - 1;

    public static Item item(Animal a) {
        Breed b = a.breedDef();
        int charges = MARKER | a.stage & 7 | (a.female ? 1 : 0) << 3 | (a.shiny ? 1 : 0) << 4 | (a.traits[0] & 127) << 5 | (a.traits[1] & 127) << 12
                | (a.traits[2] & 127) << 19 | (a.claimed & 7) << 26;
        long minutes = Math.min(AGE_MAX, a.age / 60_000L);
        long lsb = LSB_MARKER | a.health & 127 | (long) (a.happiness & 127) << 7 | (long) (a.name & 31) << 14 | (long) (a.seed & 0xffff) << 19
                | (a.favourite ? 1L : 0L) << 35 | minutes << 36 | (long) (a.disease & 15) << 56;
        ConcurrentHashMap<Key, Object> attributes = new ConcurrentHashMap<>();
        attributes.put(Key.ITEM_UUID, new UUID(new Random().nextLong() | 1L, lsb));
        return new Item(b.checked, 1, false, charges).setAttributes(attributes);
    }

    /** The animal an item stands for, or null when the item is not a checked farm animal. */
    public static Animal animal(Item item) {
        if (item == null || item.getAmount() != 1) return null;
        Breed b = Native950PofData.byChecked(item.getId());
        if (b == null) return null;
        Animal a = new Animal(); a.breed = b.index; a.stage = b.def().firstStage(); a.claimed = a.stage;
        a.female = b.gender >= 0 ? b.gender == 1 : false;
        int charges = item.getCharges();
        Object key = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        if ((charges & MARKER) == 0 || !(key instanceof UUID) || (((UUID) key).getLeastSignificantBits() & 0xFL << 60) != LSB_MARKER) {
            a.seed = item.getId() * 31 & 0xffff; return a; // unmarked copy: a fresh animal of the breed
        }
        long lsb = ((UUID) key).getLeastSignificantBits();
        a.stage = Math.max(b.def().firstStage(), Math.min(Native950PofData.ELDER, charges & 7));
        if (b.gender < 0) a.female = (charges >> 3 & 1) != 0;
        a.shiny = (charges >> 4 & 1) != 0 || b.shinyBreed;
        a.traits[0] = charges >> 5 & 127; a.traits[1] = charges >> 12 & 127; a.traits[2] = charges >> 19 & 127;
        for (int i = 0; i < 3; i++) if (Native950PofData.trait(a.traits[i]) == null) a.traits[i] = 0;
        a.claimed = Math.min(a.stage, charges >> 26 & 7);
        a.health = Math.min(100, (int) (lsb & 127)); a.happiness = Math.min(100, (int) (lsb >> 7 & 127));
        a.name = Math.min(Native950PofData.NAMES - 1, (int) (lsb >> 14 & 31)); a.seed = (int) (lsb >> 19 & 0xffff); a.favourite = (lsb >> 35 & 1) != 0;
        a.age = (lsb >> 36 & AGE_MAX) * 60_000L;
        a.disease = (int) (lsb >> 56 & 15); if (a.disease > 6) a.disease = 0;
        return a;
    }

    /** Rewrites an item in place (favourite toggles keep the same instance UUID's identity half). */
    public static void update(Item item, Animal a) {
        Item fresh = item(a);
        Object key = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        UUID id = (UUID) fresh.getAttributes().get(Key.ITEM_UUID);
        if (key instanceof UUID) id = new UUID(((UUID) key).getMostSignificantBits(), id.getLeastSignificantBits());
        ConcurrentHashMap<Key, Object> attributes = new ConcurrentHashMap<>(); attributes.put(Key.ITEM_UUID, id);
        // The legacy setter guards old + new against overflow; two packed animal words both contain bit30.
        // Preserve identity above, clear the old word, then assign the complete replacement without a callback.
        item.setCharges(0); item.setCharges(fresh.getCharges()); item.setAttributes(attributes);
    }

    /** Checking an unchecked animal: its gender, first traits, name and stats are rolled ([[Player-owned farm#Animals]]). */
    public static Animal check(int uncheckedId, Random r, int multiTraitBonus) {
        Breed b = Native950PofData.byUnchecked(uncheckedId);
        if (b == null) return null;
        Animal a = new Animal();
        if (uncheckedId == Native950PofData.CHICKEN_EGG_UNCHECKED) b = r.nextBoolean() ? Native950PofData.breed(Native950PofData.BREED_WHITE_HEN) : Native950PofData.breed(Native950PofData.BREED_ROOSTER);
        a.breed = b.index; a.stage = b.def().firstStage(); a.claimed = a.stage;
        if (uncheckedId == 43958) a.female = true; else if (uncheckedId == 43959) a.female = false;
        else a.female = b.gender >= 0 ? b.gender == 1 : r.nextBoolean();
        a.shiny = b.shinyBreed;
        Native950PofGenetics.rollTraits(a, null, null, r, multiTraitBonus, false);
        a.name = r.nextInt(Native950PofData.NAMES); a.seed = r.nextInt(0x10000); a.health = 100; a.happiness = 100;
        return a;
    }

    public static String describe(Animal a) {
        Breed b = a.breedDef();
        StringBuilder t = new StringBuilder();
        for (int trait : a.traits) if (trait != 0) { if (t.length() > 0) t.append(", "); t.append(Native950PofData.trait(trait).name); }
        return b.name + (a.shiny && !b.shinyBreed ? " (shiny)" : "") + ", " + (a.female ? "female" : "male") + ", " + Native950PofData.STAGE_NAMES[a.stage]
                + "; health " + a.health + "%, happiness " + a.happiness + "%" + (t.length() == 0 ? "" : "; traits: " + t);
    }

    /** Weight (grams), speed (gallopers) and attractiveness (beauty marks, max 2,047) derived from the animal's seed. */
    public static int[] physique(Animal a) {
        Random r = new Random(a.seed * 1_000_003L + a.breed);
        int w = 400 + r.nextInt(800), s = 20 + r.nextInt(80), at = 200 + r.nextInt(1200);
        for (int t : a.traits) {
            if (t == 0) continue;
            String n = Native950PofData.trait(t).name;
            if (n.equals("Big Boned") || n.equals("Butterface") || n.equals("Curvy") || n.equals("Perfected")) w += 150;
            if (n.equals("Prize Specimen")) { w += 300; s += 30; at += 400; }
            if (n.equals("Fussy Eater") || n.equals("Lithe")) w -= 150;
            if (n.equals("Hyperactive") || n.equals("Butterface") || n.equals("Lithe") || n.equals("Perfected")) s += 15;
            if (n.equals("Slowpoke") || n.equals("Curvy")) s -= 15;
            if (n.equals("Handsome") || n.equals("Curvy") || n.equals("Lithe") || n.equals("Perfected")) at += 200;
            if (n.equals("Plain") || n.equals("Smelly") || n.equals("Butterface")) at -= 200;
            if (n.equals("Nightmare")) at -= 400;
        }
        return new int[]{Math.max(1, w * (a.stage + 1)), Math.max(1, s), Math.max(0, Math.min(2047, at))};
    }
}
