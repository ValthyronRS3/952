package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;

import static com.rs.game.player.client.Native950QDeathOfChivalry.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Ritual chamber: materials, circle, candles, chalk, chants, portal. */
final class Native950QDeathOfChivalryRitual {
    private Native950QDeathOfChivalryRitual() { }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> Native950QuestReach.ready(p)));
    }

    static void use(Native950QDeathOfChivalry q, Player p, WorldObject o, int option) {
        if (!q.valid(p) || q.stage(p) < GRAVES_DONE) { p.sendMessage("Nothing interesting happens."); return; }
        int id = o.getId();
        if (id == WARDROBE || id == WARDROBE_OPEN) { take(q, p, LETTER, LETTER_ITEM, 1, "You find a letter from Lord Daquarius."); return; }
        if (id == CANDLE_BOX) { take(q, p, CANDLES, RED_CANDLE, 3, "You take three red candles."); return; }
        if (id == SHELF) { take(q, p, CHALK, CHALK_ITEM, 1, "You take a stick of chalk."); return; }
        if (id == GRIMOIRE_MULTI || id == GRIMOIRE_OBJ) {
            if (Native950QuestExchange.owns(p, GRIMOIRE_ITEM) || q.flag(p, GRIMOIRE_READ)) {
                p.sendMessage("The lectern is empty."); return;
            }
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(GRIMOIRE_ITEM)}, () -> q.word(p),
                    () -> q.valid(p) && q.stage(p) >= GRAVES_DONE && !Native950QuestExchange.owns(p, GRIMOIRE_ITEM), () -> { });
            if (ok) { p.sendMessage("You take the Grimoire."); q.publish(p); }
            else p.sendMessage("You need space for the Grimoire.");
            return;
        }
        if (id == LECTERN) { p.sendMessage("The lectern is empty."); return; }
        if (id == CIRCLE_MULTI || (id >= 86720 && id <= 86725) || id == CIRCLE_FIXED_OBJ) {
            if (q.flag(p, CIRCLE_FIXED)) { p.sendMessage("The ritual circle is repaired."); return; }
            if (!q.flag(p, RITUAL_MATS)) { p.sendMessage("You should gather the ritual materials first."); return; }
            if (q.setFlags(p, CIRCLE_FIXED)) {
                p.sendMessage("You repair the ritual circle.");
                maybeRitualSet(q, p);
            }
            return;
        }
        if (id == CANDLE_MULTI_NW || (id == MELTED && atCandle(o, CANDLE_NW_TILE))) { candle(q, p, 0, option); return; }
        if (id == CANDLE_MULTI_NE || (id == MELTED && atCandle(o, CANDLE_NE_TILE))) { candle(q, p, 1, option); return; }
        if (id == CANDLE_MULTI_SE || (id == MELTED && atCandle(o, CANDLE_SE_TILE))) { candle(q, p, 2, option); return; }
        if (id == UNLIT || id == LIT) {
            int idx = candleIndex(o);
            if (idx >= 0) candle(q, p, idx, option);
            return;
        }
        if (id == PORTAL_MULTI || id == PORTAL_ENTER) { enterPortal(q, p); return; }
    }

    private static boolean atCandle(WorldObject o, com.rs.game.WorldTile tile) {
        return o.getX() == tile.getX() && o.getY() == tile.getY() && o.getPlane() == tile.getPlane();
    }
    private static int candleIndex(WorldObject o) {
        if (atCandle(o, CANDLE_NW_TILE) || o.getId() == CANDLE_MULTI_NW) return 0;
        if (atCandle(o, CANDLE_NE_TILE) || o.getId() == CANDLE_MULTI_NE) return 1;
        if (atCandle(o, CANDLE_SE_TILE) || o.getId() == CANDLE_MULTI_SE) return 2;
        // Multiloc child clicks may not match tile exactly - use closest.
        int best = -1, bestD = 99;
        com.rs.game.WorldTile[] tiles = {CANDLE_NW_TILE, CANDLE_NE_TILE, CANDLE_SE_TILE};
        for (int i = 0; i < 3; i++) {
            int d = Math.abs(o.getX() - tiles[i].getX()) + Math.abs(o.getY() - tiles[i].getY());
            if (o.getPlane() == tiles[i].getPlane() && d < bestD) { bestD = d; best = i; }
        }
        return bestD <= 2 ? best : -1;
    }

    private static void take(Native950QDeathOfChivalry q, Player p, int flag, int item, int amount, String msg) {
        if (q.flag(p, flag)) { p.sendMessage("You have already taken that."); return; }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, amount)}, () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= GRAVES_DONE && !q.flag(p, flag),
                () -> {
                    int next = q.questFlags(p) | flag;
                    int s = q.stage(p);
                    if ((next & RITUAL_MATS) == RITUAL_MATS && s == GRAVES_DONE) q.set(p, RITUAL_PREP, next);
                    else q.set(p, s, next);
                });
        if (ok) p.sendMessage(msg);
        else p.sendMessage("You need more backpack space.");
    }

    static void readGrimoire(Native950QDeathOfChivalry q, Player p, int slot) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != GRIMOIRE_ITEM || !q.valid(p) || q.stage(p) < GRAVES_DONE) return;
        if (q.flag(p, GRIMOIRE_READ)) { p.sendMessage("You already studied the Grimoire."); return; }
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, GRIMOIRE_ITEM, new Item[0], () -> q.word(p),
                () -> q.valid(p) && !q.flag(p, GRIMOIRE_READ),
                () -> {
                    int next = q.questFlags(p) | GRIMOIRE_READ;
                    int s = q.stage(p);
                    if ((next & RITUAL_MATS) == RITUAL_MATS && s == GRAVES_DONE) q.set(p, RITUAL_PREP, next);
                    else q.set(p, s, next);
                    p.getSkills().addNative950RewardXp(Skills.MAGIC, 250);
                });
        if (ok) {
            p.sendMessage("You study the Grimoire and gain 250 Magic XP.");
            q.publish(p);
        }
    }

    static void itemOnObject(Native950QDeathOfChivalry q, Player p, WorldObject o, int slot, int itemId) {
        if (itemId == RED_CANDLE) {
            int idx = candleIndex(o);
            if (idx < 0) return;
            placeCandle(q, p, slot, idx);
            return;
        }
        if (itemId == CHALK_ITEM) {
            if (q.flag(p, CIRCLE_FIXED) && q.flag(p, CANDLES_ALL_LIT)) {
                // chalk seals the circle after candles - already counted in CIRCLE_FIXED repair path; mark ready
                maybeRitualSet(q, p);
                Native950QuestExchange.exchangeSlot(p, slot, CHALK_ITEM, new Item[0], () -> q.word(p),
                        () -> q.valid(p) && q.flag(p, CIRCLE_FIXED), () -> { });
                p.sendMessage("You reinforce the circle with chalk.");
                maybeRitualSet(q, p);
            } else if (!q.flag(p, CIRCLE_FIXED)) {
                p.sendMessage("Repair the circle first.");
            } else p.sendMessage("Light the candles first.");
        }
    }

    private static final int[] PLACED = {CANDLE0_PLACED, CANDLE1_PLACED, CANDLE2_PLACED};
    private static final int[] LIT_F = {CANDLE0_LIT, CANDLE1_LIT, CANDLE2_LIT};

    private static void placeCandle(Native950QDeathOfChivalry q, Player p, int slot, int idx) {
        if (q.flag(p, PLACED[idx])) { p.sendMessage("There is already a candle here."); return; }
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, RED_CANDLE, new Item[0], () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= RITUAL_PREP && !q.flag(p, PLACED[idx]),
                () -> q.setFlags(p, PLACED[idx]));
        if (ok) { p.sendMessage("You place a red candle."); q.publish(p); }
    }

    private static void candle(Native950QDeathOfChivalry q, Player p, int idx, int option) {
        int s = q.stage(p);
        if (s < RITUAL_PREP) { p.sendMessage("Nothing interesting happens."); return; }
        if (!q.flag(p, PLACED[idx])) {
            // Replace from inventory
            if (!Native950QuestExchange.ordinaryHeld(p, RED_CANDLE, 1)) {
                p.sendMessage("You need a red candle."); return;
            }
            int slot = -1;
            for (int i = 0; i < 28; i++) {
                Item it = p.getInventory().getItem(i);
                if (it != null && it.getId() == RED_CANDLE) { slot = i; break; }
            }
            if (slot >= 0) placeCandle(q, p, slot, idx);
            return;
        }
        if (!q.flag(p, LIT_F[idx])) {
            if (q.setFlags(p, LIT_F[idx])) {
                p.sendMessage("You light the candle.");
                q.publish(p);
                maybeRitualSet(q, p);
            }
            return;
        }
        // Lit: Chant over (option 1) or Extinguish (option 2)
        if (option == 2) {
            p.sendMessage("You leave the candle lit for the ritual.");
            return;
        }
        chant(q, p, idx);
    }

    private static void maybeRitualSet(Native950QDeathOfChivalry q, Player p) {
        if (!q.at(p, RITUAL_PREP)) return;
        if (!q.flag(p, CIRCLE_FIXED) || !q.flag(p, CANDLES_ALL_PLACED) || !q.flag(p, CANDLES_ALL_LIT)) return;
        q.set(p, RITUAL_SET, q.questFlags(p));
    }

    private static void chant(Native950QDeathOfChivalry q, Player p, int idx) {
        if (!q.at(p, RITUAL_SET) && !q.at(p, CHANTED)) {
            if (q.stage(p) < RITUAL_SET) p.sendMessage("Finish preparing the ritual first.");
            return;
        }
        if (idx == 0 && q.flag(p, CHANT0)) { p.sendMessage("You already chanted here."); return; }
        if (idx == 1 && (!q.flag(p, CHANT0) || q.flag(p, CHANT1))) {
            p.sendMessage(q.flag(p, CHANT0) ? "You already chanted here." : "Chant over the north-west candle first.");
            return;
        }
        if (idx == 2 && (!q.flag(p, CHANT1) || q.flag(p, CHANT2))) {
            p.sendMessage(q.flag(p, CHANT1) ? "You already chanted here." : "Chant over the north-east candle first.");
            return;
        }
        if (idx == 0) start(p, () -> chantNw(q, p));
        else if (idx == 1) start(p, () -> chantNe(q, p));
        else start(p, () -> chantSe(q, p));
    }

    private static List<Step> wrong() { return steps(box("That is not the correct word. The candle sputters."), END); }
    private static List<Step> chantSuccess(Native950QDeathOfChivalry q, Player p, int flag) {
        return steps(perform(() -> {
                    int next = q.questFlags(p) | flag;
                    if ((next & CHANTS_ALL) == CHANTS_ALL && q.at(p, RITUAL_SET)) q.set(p, CHANTED, next);
                    else q.set(p, q.stage(p), next);
                }),
                box(flag == CHANT2 ? "The portal opens with a roar of magic." : "The candle flares as the word takes hold."),
                END);
    }

    // NW: Arom, Nahrea, Imperium (3-4-2) - 0-based indices 2,3,1
    private static List<Step> chantNw(Native950QDeathOfChivalry q, Player p) {
        return steps(box("Choose the first word of power."),
                menu("Chant:", labels("Imperium.", "Sepulchrum.", "Arom.", "Nahrea.", "Feritas."),
                        wrong(), wrong(),
                        steps(act(() -> steps(box("Choose the second word of power."),
                                menu("Chant:", labels("Imperium.", "Ebulam.", "Feritas.", "Nahrea.", "Silenti."),
                                        wrong(), wrong(), wrong(),
                                        steps(act(() -> steps(box("Choose the third word of power."),
                                                menu("Chant:", labels("Arom.", "Imperium.", "Sepulchrum.", "Ebulam.", "Feritas."),
                                                        wrong(),
                                                        steps(act(() -> chantSuccess(q, p, CHANT0))),
                                                        wrong(), wrong(), wrong()), END))),
                                        wrong()), END))),
                        wrong()), END);
    }
    // NE: Feritas, Silenti, Sepulchrum (2-4-2) - indices 1,3,1
    private static List<Step> chantNe(Native950QDeathOfChivalry q, Player p) {
        return steps(box("Choose the first word of power."),
                menu("Chant:", labels("Arom.", "Feritas.", "Igasac.", "Nahrea.", "Imperium."),
                        wrong(),
                        steps(act(() -> steps(box("Choose the second word of power."),
                                menu("Chant:", labels("Arom.", "Imperium.", "Ebulam.", "Silenti.", "Nahrea."),
                                        wrong(), wrong(), wrong(),
                                        steps(act(() -> steps(box("Choose the third word of power."),
                                                menu("Chant:", labels("Feritas.", "Sepulchrum.", "Arom.", "Igasac.", "Ebulam."),
                                                        wrong(),
                                                        steps(act(() -> chantSuccess(q, p, CHANT1))),
                                                        wrong(), wrong(), wrong()), END))),
                                        wrong()), END))),
                        wrong(), wrong(), wrong()), END);
    }
    // SE: Igasac, Perdimit, Ebulam (4-2-4) - indices 3,1,3
    private static List<Step> chantSe(Native950QDeathOfChivalry q, Player p) {
        return steps(box("Choose the first word of power."),
                menu("Chant:", labels("Arom.", "Feritas.", "Imperium.", "Igasac.", "Nahrea."),
                        wrong(), wrong(), wrong(),
                        steps(act(() -> steps(box("Choose the second word of power."),
                                menu("Chant:", labels("Ebulam.", "Perdimit.", "Arom.", "Feritas.", "Silenti."),
                                        wrong(),
                                        steps(act(() -> steps(box("Choose the third word of power."),
                                                menu("Chant:", labels("Arom.", "Feritas.", "Imperium.", "Ebulam.", "Nahrea."),
                                                        wrong(), wrong(), wrong(),
                                                        steps(act(() -> chantSuccess(q, p, CHANT2))),
                                                        wrong()), END))),
                                        wrong(), wrong(), wrong()), END))),
                        wrong()), END);
    }

    private static void enterPortal(Native950QDeathOfChivalry q, Player p) {
        if (q.stage(p) < CHANTED) {
            if (q.stage(p) >= STAIR2_DONE && q.stage(p) < CHANTED)
                p.sendMessage("The portal is not open yet.");
            else p.sendMessage("Nothing interesting happens.");
            return;
        }
        if (q.armourWornAny(p)) {
            start(p, () -> steps(box("You must remove the Black Knight captain's armour before entering."), END));
            return;
        }
        start(p, () -> steps(
                menu("Enter the portal?", labels("Yes.", "No."),
                        steps(me("Yes."),
                                perform(() -> {
                                    if (q.at(p, CHANTED)) {
                                        q.set(p, CRYPT, q.questFlags(p));
                                        p.setNextWorldTile(new com.rs.game.WorldTile(CRYPT_LAND));
                                        Native950QDeathOfChivalryCrypt.ensureKnights(q, p);
                                    }
                                }), END),
                        steps(me("No."), END)),
                END));
    }
}
