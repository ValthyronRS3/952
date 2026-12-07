package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.utils.Utils;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Round 7 stream {@code reach}: NPC options that reached the diagnostic gate although the RuneScape
 * Wiki says what they do and the engine can say it truthfully.
 *
 * <p>The router refuses every option of a 950 identity the 910 comparison calls unsafe unless a native
 * owner claims it (running 910 content for a repurposed id would play a different NPC's content). The
 * 22 September live session hit that gate on Hans (NPC 0, placed by the clue-step population) option 3,
 * "Buy veteran capes" - index 235, identified by replaying the session's region drains. The census
 * ({@code tools/reach/NpcReachCensus.java}, report {@code reports/r7-reach-2026-09-22.md}) measures the
 * whole class; the bankers among it are now served by {@link Native950Bankers}, and this class answers
 * the rest that have an honest answer. Everything else that still reaches the gate is refused with a
 * sentence that names the NPC and the option ({@link #unported}) instead of "This diagnostic NPC's
 * interaction has not been ported yet".</p>
 *
 * <p>Hans (RuneScape Wiki, Transcript:Hans, "Buy veteran capes option": jumps to the veteran cape
 * selection). Veteran capes are sold only to accounts at least five years old; the transcript's lines
 * for an account that is not yet eligible are what Hans says here, with the account's own creation date
 * for the day count (omitted when the date is unknown). No account on this server can be five years old
 * (the server began in 2026), so the purchase branch - which would need the veteran cape items and a
 * purchase record - is not built; an account that somehow is eligible gets a plain game message saying
 * so, never an invented Hans line.</p>
 */
public final class Native950NpcAnswers {
    private Native950NpcAnswers() { }

    static final int HANS = 0;
    static final String VETERAN_CAPES = "Buy veteran capes";

    private static String label(NPC npc, int option) {
        if (npc == null || !npc.isNative950() || option < 1 || option > 5) return null;
        try { return npc.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return null; }
    }

    public static boolean handles(NPC npc, int option) {
        return npc != null && npc.getId() == HANS && VETERAN_CAPES.equals(label(npc, option));
    }

    public static void interact(Player player, NPC npc, int option) {
        if (player == null || !player.isNative950() || !handles(npc, option)) return;
        if (World.getNPCs().get(npc.getIndex()) != npc || npc.isDead() || npc.hasFinished()
                || !Native950NpcReach.canInteract(player, npc)) return;
        if (!player.getControlerManager().processNPCClick3(npc)) return;
        npc.faceEntity(player); player.faceEntity(npc);
        if (daysUntilFiveYears(player.getCreationDate(), Utils.currentTimeMillis()) == 0) {
            // Eligible by age, but the purchase itself (the cape items and a purchase record) is not built.
            player.sendMessage("Veteran capes cannot be bought in this world yet.");
            return;
        }
        player.getDialogueManager().startDialogue(new VeteranCapes(npc));
    }

    /** The refusal for an option that still reaches the diagnostic gate: which NPC, which option, why. */
    public static String unported(NPC npc, int option) {
        String name;
        try { name = npc.getName(); } catch (RuntimeException unavailable) { name = null; }
        String label = label(npc, option);
        return (name == null ? "That NPC" : name) + (label == null ? "" : ": \"" + label + "\"")
                + " is not available in this world yet";
    }

    /** Days until the account is five years old, or Long.MIN_VALUE when the creation date is unknown. */
    static long daysUntilFiveYears(long created, long now) {
        if (created <= 0 || created > now) return Long.MIN_VALUE;
        Calendar eligible = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        eligible.setTimeInMillis(created);
        eligible.add(Calendar.YEAR, 5);
        long remaining = eligible.getTimeInMillis() - now;
        return remaining <= 0 ? 0 : (remaining + 86_399_999L) / 86_400_000L;
    }

    /** Transcript:Hans, the not-yet-eligible branch of the veteran cape offer. */
    static final class VeteranCapes extends Dialogue {
        private final NPC hans;
        private int page;
        VeteranCapes(NPC hans) { this.hans = hans; }

        @Override public void start() {
            page = 1;
            sendNPCDialogue(hans.getId(), 9827, "Sadly you are not eligible for the five-year veteran cape.");
        }

        @Override public void run(int interfaceId, int componentId) {
            if (page == 1) {
                page = 2;
                long days = daysUntilFiveYears(player.getCreationDate(), Utils.currentTimeMillis());
                String line = days == Long.MIN_VALUE || days > 365 ? "It'll be longer than a year for you yet I'm afraid."
                        : days > 30 ? "I'm sure you'll get there soon, within a year if my senses are correct."
                        : days == 1 ? "Not long until you are now too, only 1 day!"
                        : "Not long until you are now too, only " + days + " days.";
                sendNPCDialogue(hans.getId(), 9827, line);
                if (days != Long.MIN_VALUE) player.sendMessage(days == 1
                        ? "You will be able to claim the five-year veteran cape from Hans tomorrow!"
                        : "You will be able to claim the five-year veteran cape from Hans in " + days + " days.");
                return;
            }
            end();
        }

        @Override public void finish() { }
    }
}
