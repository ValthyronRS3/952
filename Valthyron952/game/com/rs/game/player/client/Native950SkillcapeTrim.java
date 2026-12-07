package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Cape of Accomplishment auto-trim: when a player reaches a second (or further) skill at 99,
 * every owned untrimmed skillcape becomes its trimmed form (wiki: "will turn into a ... cape (t)").
 *
 * <p>Pairs come from {@code skillingfix-capes-950.tsv} name pairs ({@code X cape} -> {@code X cape (t)}),
 * plus the Summoning family the Boost catalogue excludes.</p>
 */
public final class Native950SkillcapeTrim {
    private Native950SkillcapeTrim() { }

    private static final Map<Integer, Integer> UNTRIMMED_TO_TRIMMED = load();

    private static Map<Integer, Integer> load() {
        Map<String, Integer> byName = new HashMap<String, Integer>();
        try (InputStream in = Native950SkillcapeTrim.class.getResourceAsStream("/native950/skillingfix-capes-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing skillcape catalogue");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] f = line.split("\t", -1);
                if (f.length < 4) continue;
                byName.put(f[3], Integer.parseInt(f[0]));
            }
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
        Map<Integer, Integer> map = new HashMap<Integer, Integer>();
        for (Map.Entry<String, Integer> e : byName.entrySet()) {
            String name = e.getKey();
            if (name.endsWith(" (t)") || name.contains(" master cape")) continue;
            Integer trimmed = byName.get(name + " (t)");
            if (trimmed != null) map.put(e.getValue(), trimmed);
        }
        // Summoning is excluded from the Boost catalogue but still auto-trims on a second 99.
        map.put(12169, 12170);
        map.put(34296, 34297);
        return map;
    }

    /** How many skills are at least 99 (skill mastery). */
    public static int ninetyNines(Player player) {
        if (player == null || player.getSkills() == null) return 0;
        int n = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++)
            if (player.getSkills().getLevelForXp(skill) >= 99) n++;
        return n;
    }

    /**
     * After a level-up that crosses 99, trim every owned untrimmed skillcape when the player now
     * has more than one skill at 99. Worn, backpack and bank are all updated in place.
     */
    public static int afterLevelUp(Player player, int skill, int oldLevel, int newLevel) {
        if (player == null || !Native950LevelUp.crossed(oldLevel, newLevel, 99)) return 0;
        if (ninetyNines(player) < 2) return 0;
        return trimOwned(player);
    }

    /** Replaces every owned untrimmed cape with its trimmed id. Returns how many items changed. */
    public static int trimOwned(Player player) {
        if (player == null) return 0;
        int changed = 0;
        if (player.getEquipment() != null) {
            Item cape = player.getEquipment().getItem(Equipment.SLOT_CAPE);
            Integer trimmed = cape == null ? null : UNTRIMMED_TO_TRIMMED.get(Integer.valueOf(cape.getId()));
            if (trimmed != null) {
                player.getEquipment().getItems().set(Equipment.SLOT_CAPE, new Item(trimmed.intValue(), 1));
                player.getEquipment().refresh(Equipment.SLOT_CAPE);
                player.getAppearence().generateAppearenceData();
                changed++;
            }
        }
        if (player.getInventory() != null && player.getInventory().items != null) {
            Item[] items = player.getInventory().items.getItems();
            for (int i = 0; i < items.length; i++) {
                Item item = items[i];
                if (item == null) continue;
                Integer trimmed = UNTRIMMED_TO_TRIMMED.get(Integer.valueOf(item.getId()));
                if (trimmed == null) continue;
                items[i] = new Item(trimmed.intValue(), item.getAmount());
                player.getInventory().refresh(i);
                changed++;
            }
        }
        if (player.getBank() != null && player.getBank().bankTabs != null) {
            for (Item[] tab : player.getBank().bankTabs) {
                if (tab == null) continue;
                for (int i = 0; i < tab.length; i++) {
                    Item item = tab[i];
                    if (item == null) continue;
                    Integer trimmed = UNTRIMMED_TO_TRIMMED.get(Integer.valueOf(item.getId()));
                    if (trimmed == null) continue;
                    tab[i] = new Item(trimmed.intValue(), item.getAmount());
                    changed++;
                }
            }
        }
        return changed;
    }
}
