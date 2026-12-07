package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/**
 * SKILLS11P2 magic: <b>NPC Contact</b> (Lunar, level 67, 2 air 1 cosmic 1 astral, 63 XP). RuneScape Wiki, <i>NPC Contact</i>
 * (read 29 Sep 2026): "allows the caster to contact various non-player characters around RuneScape directly without having
 * to go to them personally"; the NPCs table lists 29 contacts and their uses (below, in the wiki's order).
 * <p>The retail contact panel is not bound: the list is a paged native options dialogue. The runes and XP are paid when a
 * contact is chosen. What a contact can do remotely on this server:</p>
 * <ul>
 *   <li><b>Dark mage</b> - "Abyssal book and Runecrafting pouches repairs": repairs every pouch (Native950RunecraftingPouches.repair,
 *       the same service as his Repair-pouches option);</li>
 *   <li><b>Slayer masters</b> - report the current assignment (the slayer state's own description); a remote NEW assignment
 *       needs the Slayer module's proximity rule relaxed and is not built (listed in the report);</li>
 *   <li><b>Advisor Ghrim</b> - approval rating and resource collection only (Native950KingdomUi.contact; NPCSPAWNS3 kingdom);</li>
 *   <li>every other contact answers that the service is not reachable remotely here yet (APPROX presentation).</li>
 * </ul>
 */
public final class Native950NpcContact {
    private Native950NpcContact() { }

    /** {name, wiki "Uses" column}. */
    static final String[][] CONTACTS = {
        {"Honest Jimmy", "Trouble Brewing"}, {"Bert the Sandman", "Daily Sand Delivery"}, {"Advisor Ghrim", "Managing Miscellania"},
        {"Lanthus", "Castle Wars"}, {"Turael", "Slayer Master"}, {"Mazchna", "Slayer Master"}, {"Chaeldar", "Slayer Master"},
        {"Duradel", "Slayer Master"}, {"Sumona", "Slayer Master"}, {"Vannaka", "Slayer Master"}, {"Murphy", "Fishing Trawler"},
        {"Cyrisus", "Quest"}, {"Larry", "Penguin Hide and Seek"}, {"Chuck", "Penguin Hide and Seek"}, {"Kuradal", "Slayer Master"},
        {"Dark mage", "Abyssal book and Runecrafting pouches repairs"}, {"Pikkupstix", "Familiarisation"},
        {"Pauline Polaris", "Livid Farm"}, {"Oneiromancer", "Lunar spells"}, {"Eluned", "Crystal teleport seed"},
        {"Mieliki Tapio", "Big Chinchompa"}, {"Morvran", "Slayer Master"}, {"Urluk", "City Quests"}, {"Laniakea", "Slayer Master"},
        {"Estate agent", "Construction Contracts"}, {"Jacquelyn", "Slayer Master"}, {"Mandrith", "Slayer Master"},
        {"Polletix", "Garden of Kharid"}, {"The Raptor", "Slayer Master"},
    };
    static final int PER_PAGE = 4;

    /** Book click on NPC Contact (Native950LunarSpells.cast): opens the contact list. Nothing is paid until a contact is chosen. */
    static boolean open(final Player p, final Native950Magic.Spell spell) {
        if (Native950Magic.cost(p, spell) == null) { p.sendMessage("You do not have the runes to cast " + spell.name + ": " + Native950Magic.billOf(spell) + "."); return false; }
        p.getDialogueManager().startDialogue(new Dialogue() {
            int page;
            @Override public void start() { send(); }
            void send() {
                int first = page * PER_PAGE, n = Math.min(PER_PAGE, CONTACTS.length - first);
                boolean more = first + n < CONTACTS.length;
                String[] rows = new String[n + 1];
                for (int i = 0; i < n; i++) rows[i] = CONTACTS[first + i][0];
                rows[n] = more ? "More contacts." : "Back to the first contacts.";
                sendOptionsDialogue("Who would you like to contact?", rows);
            }
            @Override public void run(int face, int component) {
                int choice = Native950MagicBooks.optionIndex(face, component);
                if (choice < 0) return;
                int first = page * PER_PAGE, n = Math.min(PER_PAGE, CONTACTS.length - first);
                if (choice >= n) { page = first + n < CONTACTS.length ? page + 1 : 0; send(); return; }
                end();
                contact(player, spell, first + choice);
            }
            @Override public void finish() { }
        });
        return true;
    }

    /** One contact: pays the spell, then the contact's remote service. */
    public static boolean contact(Player p, Native950Magic.Spell spell, int index) {
        if (index < 0 || index >= CONTACTS.length) return false;
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[0])) return false;
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) p.setNextGraphics(new Graphics(spell.graphic));
        p.getSkills().addXp(Skills.MAGIC, Native950LunarSpells.xp(spell));
        Native950MagicBooks.spellCast(p, spell); // wiki patch 15 Feb 2021: via Spellbook Swap it returns to the previous book
        String name = CONTACTS[index][0], use = CONTACTS[index][1];
        if ("Dark mage".equals(name)) { Native950RunecraftingPouches.repair(p); return true; }
        if ("Advisor Ghrim".equals(name)) { Native950KingdomUi.contact(p); return true; } // NPCSPAWNS3 kingdom: approval and collection only (wiki)
        if ("Slayer Master".equals(use)) {
            Native950Slayer.State state = p.getNative950Slayer();
            p.sendMessage(name + ": " + (state != null && state.hasTask() ? state.description()
                    : "You have no Slayer assignment. Come and see me in person for one.")); // APPROX (wiki silent): wording
            return true;
        }
        p.sendMessage(name + " (" + use + ") cannot be reached remotely on this server yet.");
        return true;
    }

    /** Index of a contact by name, -1 when not on the wiki list. */
    public static int index(String name) {
        for (int i = 0; i < CONTACTS.length; i++) if (CONTACTS[i][0].equalsIgnoreCase(name)) return i;
        return -1;
    }
}
