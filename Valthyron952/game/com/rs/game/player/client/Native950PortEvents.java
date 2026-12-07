package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PortState.Member;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Port random events (RS3 wiki "Player-owned port/Random events", fetched 27 Sep 2026): whenever a ship returns there
 * is a chance of an event, one a day, blocked while another waits; the player "relives" it by talking to Felix the
 * Black Marketeer (A Simple Favour), Surula the Barmaid (Last Orders) or Seasinger Umi (Helping Hand), and is
 * rewarded with a reroll or a voyage effect, each held up to its cap (3; captain and voyage rerolls 2; lifeboat 1;
 * "You already have as many of this item as you are allowed.").
 *
 * <p>Pass 2: all three are played in the port ({@link Native950PortScenes}): Last Orders at the bar, A Simple Favour on
 * the dock, and Helping Hand in the lodgings' storehouse with the wiki's own table ({@link #REQUESTS}: the warehouse
 * worker's request, Umi's description and the container type - closed barrels: cog, rope, rum; open barrels:
 * cannonball, cutlass, saw; double crates: fishing rod, cloth, chain; single crates: hammer, lantern, oak plank,
 * marlinspike). APPROXIMATION: the event chance per returning ship (20%, plus the Pandora's Box totem percentage, plus
 * 10% with a Good Fortune crewman) is not published.
 */
public final class Native950PortEvents {
    private Native950PortEvents() { }

    static final int FELIX = 1, SURULA = 2, UMI = 3;
    static final String[] NOTICES = {"",
            "The Black Marketeer had a little trouble with some assassins. Speak to him to relive the event.",
            "The Barmaid had a tricky time while the Ship was away. Speak to her to relive the events.",
            "Seasinger Umi had a small issue when helping out around port. Speak to her to relive the event."};

    /** Rewards: 0..3 adventurer/captain/crew/voyage rerolls, 4..10 the seven effects. */
    static final String[] REWARDS = {"an Adventurer reroll", "a Captain reroll", "a Crew reroll", "a Voyage reroll",
            "a Bag of Winds", "a Ration Pack", "a Powder Keg", "a Seasinger's Bottled Cry", "a Lifeboat", "some Lotus-Tint Spectacles", "a Fortune of the Sea"};
    static final int[] CAPS = {3, 2, 3, 2, 3, 3, 3, 3, 1, 3, 3};

    /** Called after every welcomed ship. */
    static void afterVoyage(Player p, Native950PortState s, List<Member> crew, Native950Port.Result r) {
        long today = Native950Port.day(Native950Port.now());
        if (s.eventPending != 0 || s.eventDay == today) return;
        int chance = 20 + Native950Port.totemPercent(s, Native950Port.TOTEM_PANDORA);
        for (Member m : crew) { Native950PortData.Crew c = Native950PortData.crew(m.item); if (c != null && c.goodFortune > 0) { chance += 10; break; } }
        if (Native950Port.random.nextInt(100) >= chance) return;
        s.eventPending = 1 + Native950Port.random.nextInt(3); s.eventDay = today;
        r.lines.add(NOTICES[s.eventPending]);
    }

    static int held(Native950PortState s, int reward) {
        switch (reward) {
            case 0: return s.adventurerRerollItems; case 1: return s.captainRerollItems; case 2: return s.crewRerollItems; case 3: return s.voyageRerollItems;
            default: return s.effectStore[reward - 4];
        }
    }
    static void add(Native950PortState s, int reward) {
        switch (reward) {
            case 0: s.adventurerRerollItems++; break; case 1: s.captainRerollItems++; break; case 2: s.crewRerollItems++; break; case 3: s.voyageRerollItems++; break;
            default: s.effectStore[reward - 4]++;
        }
    }
    /** Player-owned ports enhancer (32719, "Convert"; wiki "Player-owned ports enhancer"): five charges, each a random
     *  event reward among those not at their cap ("If all rewards are currently maxed out it will not use up a
     *  charge"). APPROXIMATION: Wythien's enhancer management is not built, so Convert claims the charges at once and any
     *  left over (every reward capped) are kept and claimed at the next daily reset. */
    public static final int ENHANCER = 32719, ENHANCER_CHARGES = 5;
    public static String convertEnhancer(Player p, int slot) {
        com.rs.game.item.Item it = p.getInventory().getItem(slot);
        if (it == null || it.getId() != ENHANCER) return "Nothing interesting happens.";
        Native950PortState s = Native950Port.port(p);
        p.getInventory().deleteItem(slot, it);
        s.enhancerCharges = Math.min(255, s.enhancerCharges + ENHANCER_CHARGES);
        String claimed = claimEnhancer(p);
        Native950Port.save(p);
        return claimed;
    }
    /** Spends stored enhancer charges on uncapped rewards; returns what happened. */
    static String claimEnhancer(Player p) {
        Native950PortState s = Native950Port.port(p);
        java.util.List<String> got = new java.util.ArrayList<>();
        while (s.enhancerCharges > 0) {
            java.util.List<Integer> open = new java.util.ArrayList<>();
            for (int r = 0; r < REWARDS.length; r++) if (held(s, r) < CAPS[r]) open.add(r);
            if (open.isEmpty()) break;
            int r = open.get(Native950Port.random.nextInt(open.size()));
            add(s, r); s.enhancerCharges--; got.add(REWARDS[r]);
        }
        Native950PortUi.refreshVars(p);
        if (got.isEmpty()) return "You have already maxed out every reward available from this." + (s.enhancerCharges > 0 ? " (" + s.enhancerCharges + " charges kept.)" : "");
        return "You receive " + String.join(", ", got) + "." + (s.enhancerCharges > 0 ? " " + s.enhancerCharges + " charges are kept until a reward is free." : "");
    }

    /** Grants a random event reward (the "Player-owned ports enhancer" path uses the same draw). */
    public static String reward(Player p) {
        Native950PortState s = Native950Port.port(p);
        int reward = Native950Port.random.nextInt(REWARDS.length);
        if (held(s, reward) >= CAPS[reward]) return "You already have as many of this item as you are allowed.";
        add(s, reward); Native950Port.save(p);
        return "You receive " + REWARDS[reward] + ".";
    }
    static void complete(Player p) {
        Native950PortState s = Native950Port.port(p);
        s.eventPending = 0; s.activeEvent = 0; Native950Port.save(p);
        p.sendMessage(reward(p));
        Native950PortUi.refresh(p);
    }

    /** True when {@code npcId} has an event waiting for this player; starts it. */
    static boolean start(Player p, int npcId) {
        Native950PortState s = Native950Port.port(p);
        int who = npcId == Native950PortArea.MARKETEER ? FELIX : npcId == Native950PortArea.BARMAID ? SURULA : npcId == Native950PortArea.UMI ? UMI : 0;
        if (who == 0 || s.eventPending != who) return false;
        if (Native950PortScenes.active(p)) { p.sendMessage("You are already reliving an event."); return true; }
        // Pass 2: all three events are played in the port (Native950PortScenes); Helping Hand moves up to the storehouse
        // and opens its help panel there.
        if (who == UMI) { Native950PortScenes.startHelpingHand(p); return true; }
        help(p, who);
        if (who == FELIX) { Native950PortScenes.startSimpleFavour(p); return true; }
        Native950PortScenes.startLastOrders(p);
        return true;
    }

    /** The event's help panel (interface 675, "Tutorial": section 2 Felix, 6 Surula, 11 Umi; 15 toggles "Never show
     *  tutorial again" = varbits 26779..26781, read by client script 3006 with the event type in varbit 17436). */
    public static final int HELP = 675;
    static final int[] HELP_SECTIONS = {0, 2, 6, 11};
    static void help(Player p, int who) {
        Native950PortState s = Native950Port.port(p);
        s.activeEvent = who; Native950PortUi.refreshVars(p);
        if ((s.eventHelpHidden & 1 << (who - 1)) != 0) return;
        Native950PortUi.open(p, HELP);
        for (int i = 1; i <= 3; i++) Native950PortUi.hide(p, HELP, HELP_SECTIONS[i], i != who);
        Native950PortUi.events(p, HELP, 15, -1, -1, 2); Native950PortUi.events(p, HELP, 21, -1, -1, 2);
    }
    static void helpButton(Player p, int component) {
        Native950PortState s = Native950Port.port(p);
        if (component == 15 && s.activeEvent >= 1 && s.activeEvent <= 3) { s.eventHelpHidden ^= 1 << (s.activeEvent - 1); Native950Port.save(p); Native950PortUi.refreshVars(p); }
        if (component == 21) Native950PortUi.close(p);
    }

    /** Seasinger Umi: Helping Hand, from the wiki table. */
    static final String[][] REQUESTS = {
        {"Ammo for the ship weapons is running low. I'm sure I saw some being sent up here.", "A hefty cannonball. Could do some serious damage to ships, or toes if you drop it.", "1"},
        {"Food supplies on the voyages can be extended by letting the sailors catch their own meals.", "A good rod. It's not super or anything.", "2"},
        {"One of the repairmen dropped a tool into the sea while working. All I know is that he was attempting to nail up a sign.", "A hammer. It's hit quite a few nails on the head.", "3"},
        {"Some of our loading equipment has had a part stolen, we need to find a spare part for the turning mechanism.", "A cog. It looks a little worn, but should still work.", "0"},
        {"Some of the crews have reported that they need more light on deck during night watch.", "A lantern. Will probably need a new candle soon, but it will do for now.", "3"},
        {"Some sailors feel they need to be better armed. We have some spare weapons in here.", "A well crafted cutlass. I'm surprised someone has misplaced this.", "1"},
        {"Someone in the dry dock underestimated how much wood they would need for a job. I think we have some extra in here.", "A fine oak plank.", "3"},
        {"The dry dock workers need some extra tools to correct the length of some misordered planks.", "A simple saw, still sharp though.", "1"},
        {"The lines on the ship are always getting damaged. Get some fresh lines so they can secure the cargo.", "A sturdy looking rope, not frayed at all.", "0"},
        {"The sailors have got themselves in a pickle - they've knotted all the rope into a big mess. Find them a tool to help them out.", "A marlinspike. Great for untangling knots.", "3"},
        {"The sailors love their drink. Surula needs restocking of the usual stuff.", "A bottle of rum. It's not the best stuff, but they won't notice.", "0"},
        {"We need to patch a hole in a sail. Find something suitable.", "A bolt of cloth, similar to sail material.", "2"},
        {"We've received a new anchor, but nothing to attach it to the ship. The inventory for the warehouse said it was sent here.", "A length of chain. Great for jobs that rope can't handle.", "2"}};

}
