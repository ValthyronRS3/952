package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The D&D participation table (wiki "Distractions and Diversions" / "Frequency") and the reset tokens:
 * <ul>
 *   <li>Distraction &amp; Diversion reset token (daily / weekly / monthly), "Claim": reset one D&amp;D of that period
 *       the player has already done this period; a token cannot reset the same D&amp;D twice in one period (wiki:
 *       "You've already used a token for the &lt;D&amp;D&gt; this month"). "Convert": seven daily tokens make one weekly,
 *       four weekly make one monthly (token pages, "Creation").</li>
 *   <li>The named D&amp;D tokens (evil tree, shooting star, ... sinkholes), "Claim": reset that D&amp;D. The Evil Tree,
 *       Shooting Star, Fish Flingers and Phoenix Lair are no longer limited, so their tokens have nothing to reset.</li>
 * </ul>
 */
final class Native950DndTracker implements Native950BossModule {
    static final String KEY = "dnd:tracker";
    static final int DAILY_TOKEN = 27234, WEEKLY_TOKEN = 27235, MONTHLY_TOKEN = 27236;

    /** One limited D&D: its state key, wiki name, reset period and plays per period. */
    static final class Entry {
        final String key, name; final Native950Dnd.Period period; final int limit; final int token;
        Entry(String key, String name, Native950Dnd.Period period, int limit, int token) { this.key = key; this.name = name; this.period = period; this.limit = limit; this.token = token; }
    }

    static final List<Entry> ENTRIES = Collections.unmodifiableList(entries());
    private static List<Entry> entries() {
        List<Entry> e = new ArrayList<>();
        Native950Dnd.Period D = Native950Dnd.Period.DAILY, W = Native950Dnd.Period.WEEKLY, M = Native950Dnd.Period.MONTHLY;
        e.add(new Entry("bigchin", "Big Chinchompa", D, 2, -1));
        e.add(new Entry("supplyrun", "Goebie Supply Runs", D, 1, -1));
        e.add(new Entry("sinkholes", "Sinkholes", D, 2, 27233));
        e.add(new Entry("pit", "The Pit", D, 1, 25411));
        e.add(new Entry("agoroth", "Agoroth", W, 2, -1));
        e.add(new Entry("circus", "Balthazar Beauregard's Big Top Bonanza", W, 1, 25415));
        e.add(new Entry("champions", "Champion's Challenge", W, 1, -1));
        e.add(new Entry("familiarisation", "Familiarisation", W, 1, 25416));
        e.add(new Entry("herbywerby", "Herby Werby", W, 1, -1));
        e.add(new Entry("jadinko", "Jadinko hunting", W, 1, -1));
        e.add(new Entry("meg", "Meg", W, 1, -1));
        e.add(new Entry("nomad", "Memory of Nomad", W, 1, -1));
        e.add(new Entry("penguins", "Penguin Hide and Seek", W, 1, 25414));
        e.add(new Entry("rushofblood", "Rush of Blood", W, 1, -1));
        e.add(new Entry("skeletalhorror", "Skeletal Horror", W, 1, -1));
        e.add(new Entry("tears", "Tears of Guthix", W, 1, 25412));
        e.add(new Entry("wisps", "Wisps of the Grove", W, 1, -1));
        e.add(new Entry("effigy", "Effigy Incubator", M, 1, -1));
        e.add(new Entry("oyster", "Giant Oyster", M, 1, -1));
        e.add(new Entry("statues", "God Statues", M, 1, 27232));
        e.add(new Entry("troll", "Troll Invasion", M, 1, 25417));
        return e;
    }
    /** Named tokens of D&Ds that are no longer limited (Dailyscape Overhaul, 16 March 2026). */
    static final int[] UNLIMITED_TOKENS = {25408, 25409, 25410, 25413};

    static Entry entry(String key) { for (Entry e : ENTRIES) if (e.key.equals(key)) return e; return null; }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireItem(DAILY_TOKEN, "Distraction & Diversion reset token (daily)");
        Native950Dnd.requireItem(WEEKLY_TOKEN, "Distraction & Diversion reset token (weekly)");
        Native950Dnd.requireItem(MONTHLY_TOKEN, "Distraction & Diversion reset token (monthly)");
        for (Entry e : ENTRIES) if (e.token > 0 && !Native950Dnd.itemName(e.token).startsWith("D&D token")) throw new IllegalStateException("token " + e.token);
    }

    public int[] itemIds() {
        List<Integer> ids = new ArrayList<>();
        ids.add(DAILY_TOKEN); ids.add(WEEKLY_TOKEN); ids.add(MONTHLY_TOKEN);
        for (Entry e : ENTRIES) if (e.token > 0) ids.add(e.token);
        for (int t : UNLIMITED_TOKENS) ids.add(t);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    public boolean handlesItem(Player p, int id, String option) {
        if (!"Claim".equalsIgnoreCase(option) && !"Convert".equalsIgnoreCase(option)) return false;
        for (int t : itemIds()) if (t == id) return true;
        return false;
    }

    public void useInventory(Player p, int slot, int id, String option) {
        if ("Convert".equalsIgnoreCase(option)) { convert(p, id); return; }
        for (int t : UNLIMITED_TOKENS) if (t == id) { p.sendMessage("That Distraction and Diversion is no longer limited; there is nothing to reset."); return; }
        if (id == DAILY_TOKEN || id == WEEKLY_TOKEN || id == MONTHLY_TOKEN) {
            Native950Dnd.Period period = id == DAILY_TOKEN ? Native950Dnd.Period.DAILY : id == WEEKLY_TOKEN ? Native950Dnd.Period.WEEKLY : Native950Dnd.Period.MONTHLY;
            List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
            for (Entry e : ENTRIES) if (e.period == period && Native950Dnd.used(p, e.key, period) > 0) {
                labels.add(e.name); branches.add(steps(perform(() -> claim(p, id, e))));
            }
            if (labels.isEmpty()) { p.sendMessage("You have no " + period.name().toLowerCase() + " Distraction and Diversion to reset."); return; }
            Native950Dnd.talk(p, steps(pages("Reset which Distraction and Diversion?", labels, branches, 0)));
            return;
        }
        for (Entry e : ENTRIES) if (e.token == id) { claim(p, id, e); return; }
    }

    private static Step pages(String title, List<String> labels, List<List<Step>> branches, int from) {
        List<String> l = new ArrayList<>(); List<List<Step>> b = new ArrayList<>();
        int shown = labels.size() - from > 5 ? 4 : labels.size() - from;
        for (int i = 0; i < shown; i++) { l.add(labels.get(from + i)); b.add(branches.get(from + i)); }
        if (from + shown < labels.size()) { final int next = from + shown; l.add("More..."); b.add(steps(act(() -> steps(pages(title, labels, branches, next))))); }
        return Native950Dnd.menuOf(title, l, b);
    }

    /** Spends one token to reset {@code e}. */
    static boolean claim(Player p, int token, Entry e) {
        if (Native950Dnd.carried(p, token) < 1) return false;
        long period = Native950Dnd.periodIndex(e.period, Native950Dnd.now());
        String mark = e.key + ".token";
        if (Native950Dnd.get(p, mark, Long.MIN_VALUE) == period) {
            p.sendMessage("You've already used a token for the " + e.name + " this " + (e.period == Native950Dnd.Period.DAILY ? "day" : e.period == Native950Dnd.Period.WEEKLY ? "week" : "month") + ".");
            return false;
        }
        if (Native950Dnd.used(p, e.key, e.period) == 0) { p.sendMessage("You haven't taken part in the " + e.name + " yet this period."); return false; }
        Native950Dnd.take(p, token, 1);
        Native950Dnd.resetUse(p, e.key);
        if ("oyster".equals(e.key)) Native950DndGiantOyster.tokenReset(p);
        if ("pit".equals(e.key)) Native950DndPit.tokenReset(p);
        if ("champions".equals(e.key)) Native950DndChampions.tokenReset(p);
        if ("herbywerby".equals(e.key)) Native950DndHerbyWerby.tokenReset(p);
        if ("effigy".equals(e.key)) Native950DndEffigy.tokenReset(p);
        if ("jadinko".equals(e.key)) Native950DndJadinko.tokenReset(p);
        Native950Dnd.put(p, mark, period);
        p.sendMessage("Your " + e.name + " Distraction and Diversion has been reset.");
        return true;
    }

    static boolean convert(Player p, int token) {
        int need = token == DAILY_TOKEN ? 7 : token == WEEKLY_TOKEN ? 4 : 0;
        int into = token == DAILY_TOKEN ? WEEKLY_TOKEN : MONTHLY_TOKEN;
        if (need == 0) return false;
        if (Native950Dnd.carried(p, token) < need) { p.sendMessage("You need " + need + " of these tokens to make a " + Native950Dnd.itemName(into) + "."); return false; }
        Native950Dnd.take(p, token, need);
        Native950Dnd.give(p, into, 1);
        p.sendMessage("You combine " + need + " tokens into a " + Native950Dnd.itemName(into) + ".");
        return true;
    }

    /** Status lines for every limited D&D (the D&D tracker's content). */
    static List<String> lines(Player p) {
        List<String> out = new ArrayList<>();
        for (Native950WorldEventStatus.Status event : Native950WorldEventStatus.events(p)) out.add(event.line());
        long now = Native950Dnd.now();
        for (Entry e : ENTRIES) {
            int used = Native950Dnd.used(p, e.key, e.period);
            out.add(e.name + ": " + (used >= e.limit ? "done; resets in " + Native950Dnd.duration(Native950Dnd.untilReset(e.period, now)) : (e.limit - used) + " of " + e.limit + " left"));
        }
        return out;
    }
}
