package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * BIG8 Archaeology: [[Research]] at the research notes (116437) in the Exam Centre (RS3 wiki, fetched 27/28 Sep 2026).
 *
 * <p>Research unlocks at the Assistant qualification. General research sends the team to a dig site for 1, 2, 4, 8,
 * 12 or 24 hours (real time, it keeps running offline). XP per hour is the wiki table (Kharid-et column; x1.05 for
 * Infernal Source / Everlight / Moonrise / Senntisten, x1.1 for Stormguard / Daemonheim / Warforge / Orthen, rounded
 * down to 0.1); cost per hour is 5M / 5.25M / 5.5M chronotes with M = level rounded down to even. Hours sent count
 * toward The Researcher achievements (qualification requirement).</p>
 *
 * <p>BIG8 PASS 2: all 63 special research ({@link Native950ArchaeologyResearchData}: level, minutes, experience and
 * chronotes from the wiki's research details, reward artefacts from the cache's table 90), unlocked by studying their
 * dig-site scenery (the monolith studies by qualification, Philosophy by owning the energised meteorite shard, the
 * Orthen portal network at 70 in sequence, Nom-Nom-Nom-Nom ungated like its quest); the hireable research team (up to
 * five researchers: each adds its speed and cost modifier, "Researchers ... offer speed buffs to the expedition,
 * generally with an extra cost") and the consultants' perks. Mysterious Monolith: Existence "reads 30 minutes on the
 * interface but actually completes instantly".</p>
 *
 * <p>APPROXIMATION (the wiki names the returns but publishes no quantities or rates): a general expedition returns
 * {@link #MATERIALS_PER_HOUR} materials per hour drawn from the dig site's hotspots (x1.25 with Resourceful, x1.5 with
 * Extra Resourceful) and a damaged artefact from the site with {@link #ARTEFACT_PERCENT_PER_HOUR}% per hour (x1.5 with
 * Elissa's artefact perk); Third Age Expert guarantees one artefact on 2 hour+ expeditions (wiki), Treasure Hoarder
 * gives a tetracompass piece with chance hours/24 (wiki), Meticulous +10% XP (wiki).</p>
 */
public final class Native950ArchaeologyResearch {
    public static final int RESEARCH_NOTES = 116437;
    /** Kharid-et XP per hour x10, levels 40..120 (wiki Research#Table of experience per hour). */
    static final int[] XP_TENTHS = {2000,2150,2300,2450,2600,2750,2900,3050,3200,3350,3500,3650,3800,3950,4100,4250,4400,4550,4700,4850,5000,5500,6000,6500,7000,7500,8000,8500,9000,9500,10000,10500,11000,11500,12000,12500,13000,13500,14000,14500,15000,15833,16666,17500,18333,19166,20000,20833,21666,22500,23333,24166,25000,26785,28571,30357,32142,33928,35714,37500,40000,42500,45000,47500,50000,52500,55000,57857,60714,63571,66428,69285,72142,75000,78571,82142,85714,89285,92857,96428,100000};
    public static final String[] SITES = {"Kharid-et", "Infernal Source", "Everlight", "Senntisten", "Stormguard Citadel", "Warforge", "Orthen", "Daemonheim", "Moonrise"};
    static final int[] SITE_GROUP = {0, 1, 1, 1, 2, 2, 2, 2, 1}, SITE_LEVEL = {40, 40, 42, 60, 70, 76, 90, 73, 52};
    public static final int[] HOURS = {1, 2, 4, 8, 12, 24};
    /** Pass-1 special research slots 0..2 = the Mysterious Monolith studies (research 38..40). */
    static final int MONOLITH_FIRST = 38;
    static final int MATERIALS_PER_HOUR = 5, ARTEFACT_PERCENT_PER_HOUR = 2;

    private Native950ArchaeologyResearch() { }

    public static boolean isNotes(WorldObject o) { return o != null && o.getId() == RESEARCH_NOTES && "Research notes".equals(o.getDefinitions().name); }

    /** XP per hour in tenths for a site group at a level (floor to 0.1, as the wiki table). */
    public static int xpTenthsPerHour(int level, int group) {
        int base = XP_TENTHS[Math.max(40, Math.min(120, level)) - 40];
        return group == 0 ? base : (int) Math.floor(base * (group == 1 ? 1.05 : 1.1));
    }
    public static int costPerHour(int level, int group) {
        int m = level - (level & 1);
        return (int) Math.floor(m * (group == 0 ? 5.0 : group == 1 ? 5.25 : 5.5));
    }

    // ------------------------------------------------------------------ team
    static List<Native950ArchaeologyResearchData.Researcher> team(Player p) {
        List<Native950ArchaeologyResearchData.Researcher> out = new ArrayList<>();
        int size = Native950ArchaeologyResearchData.teamSize(p);
        for (int id : Native950ArchaeologyState.progress(p).team) {
            if (out.size() >= size) break;
            Native950ArchaeologyResearchData.Researcher r = Native950ArchaeologyResearchData.researcher(id);
            if (r != null && Native950ArchaeologyResearchData.unlocked(p, r)) out.add(r);
        }
        return out;
    }
    static int teamMask(Player p) { int m = 0; for (Native950ArchaeologyResearchData.Researcher r : team(p)) m |= 1 << r.id; return m; }
    static boolean perk(int mask, int perk) { for (Native950ArchaeologyResearchData.Researcher r : Native950ArchaeologyResearchData.RESEARCHERS) if ((mask & (1 << r.id)) != 0 && r.perk == perk) return true; return false; }
    public static int speedPercent(Player p) { int s = Native950ConstructionFortBenefits.researchSpeed(p); /* SKILLS11P2 construction: Command Centre tier 3 */ for (Native950ArchaeologyResearchData.Researcher r : team(p)) s += r.speed; return Math.min(90, s); }
    public static int costPercent(Player p) { int c = 0; for (Native950ArchaeologyResearchData.Researcher r : team(p)) c += r.cost; return c; }
    static long duration(Player p, int minutes) { return Math.max(60_000L, Math.round(minutes * 60_000L * (100 - speedPercent(p)) / 100.0)); }
    static long cost(Player p, long base) { return (long) Math.floor(base * (100 + costPercent(p) - Native950ConstructionFortBenefits.researchCostReduction(p)) / 100.0); } // SKILLS11P2 construction: Command Centre tier 2

    // ------------------------------------------------------------------ discovery
    /** Special research this player may send now: discovered (or qualification/ownership-gated), not done, level met. */
    public static List<Native950ArchaeologyResearchData.Research> availableSpecial(Player p) {
        List<Native950ArchaeologyResearchData.Research> out = new ArrayList<>();
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        int level = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY), rank = Native950ArchaeologyGuild.rank(p);
        for (Native950ArchaeologyResearchData.Research r : Native950ArchaeologyResearchData.all()) {
            if (r.general || s.done(r.index) || level < r.level) continue;
            if (known(p, s, r, rank)) out.add(r);
        }
        return out;
    }
    static boolean known(Player p, Native950ArchaeologyState.Progress s, Native950ArchaeologyResearchData.Research r, int rank) {
        if (s.discovered(r.index)) return true;
        switch (r.index) {
            case 38: return rank >= Native950ArchaeologyState.ASSISTANT;
            case 39: return rank >= Native950ArchaeologyState.ASSOCIATE;
            case 40: return rank >= Native950ArchaeologyState.PROFESSOR;
            case 41: return Native950ArchaeologyGuild.owns(p, 49951); // Philosophy: "purchase the energised meteorite shard"
            case 53: return true;                                     // Incomplete Portal Network I-III, in sequence
            case 54: return s.done(53);
            case 55: return s.done(54);
            case 62: return true;                                     // Nom-Nom-Nom-Nom: Tomes of the Warlock is not native (ungated)
            default: return false;
        }
    }
    /** "Study" on dig-site scenery: discovers its special research and shows the studied object. */
    public static boolean study(Player p, WorldObject o) {
        if (p == null || o == null) return false;
        int index; int[] row = Native950ArchaeologyResearchData.study(o.getId());
        if (row != null) index = row[4];
        else {
            index = Native950ArchaeologyResearchData.writing(o.getId());
            if (index < 0) return false;
            if (!Native950ArchaeologyBoosts.fullMaster(p)) { p.sendMessage("The writing is too faint to make out without a master archaeologist's eye."); return true; }
        }
        Native950ArchaeologyResearchData.Research r = Native950ArchaeologyResearchData.byIndex(index);
        if (r == null) return false;
        if (row == null && Native950ArchaeologyMysteries.writing(p, index - Native950ArchaeologyResearchData.WRITING_RESEARCH,
                Native950ArchaeologyState.progress(p).done(index))) return true; // Writings on the Walls
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (s.discovered(index) || s.done(index)) { p.sendMessage("You have already studied this for your research team."); return true; }
        s.discover(index); Native950ArchaeologyState.store(p, s);
        if (row != null) Native950ArchaeologyUi.varbit(p, row[2], row[3]);
        p.sendMessage("<col=00ff00>You make some notes. Your research team can now investigate '" + r.name + "' (Archaeology level " + r.level + ").</col>");
        return true;
    }
    /** Sends the studied state of every discovered study object and the strange-writing visibility (login/tick seam). */
    public static void syncStudied(Player p) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        for (int[] row : Native950ArchaeologyResearchData.STUDY) if (s.discovered(row[4]) || s.done(row[4])) Native950ArchaeologyUi.varbit(p, row[2], row[3]);
        Native950ArchaeologyUi.varbit(p, Native950ArchaeologyResearchData.WRITING_VARBIT, Native950ArchaeologyBoosts.fullMaster(p) ? 1 : 0);
    }

    // ------------------------------------------------------------------ chooser (research notes "Manage")
    public static void object(Player p, WorldObject o, Native950ProductionMenu menu) {
        if (Native950ArchaeologyGuild.rank(p) < Native950ArchaeologyState.ASSISTANT) { p.sendMessage("Research opens up once you hold the Assistant qualification."); return; }
        if (Native950ArchaeologyResearchUi.open(p)) return; // BIG8P2: retail Research Management window 693
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        if (f.researchSite >= 0 || f.researchIndex >= 0) {
            long left = f.researchEnd - System.currentTimeMillis();
            if (left > 0) { p.sendMessage("Your research team is studying " + siteName(f) + "; they return in " + (left / 60_000L + 1) + " minutes."); return; }
            collect(p); return;
        }
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        int level = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY);
        for (Native950ArchaeologyResearchData.Research r : availableSpecial(p)) {
            choices.add(new Native950ProductionMenu.Choice("Special research: " + r.name + " (" + (long) r.xp + " XP, " + cost(p, r.chronotes) + " chronotes, "
                    + Math.max(1, duration(p, r.minutes) / 60_000L) + " min)", () -> startResearch(p, r)));
        }
        for (int s = 0; s < SITES.length; s++) {
            if (level < SITE_LEVEL[s]) continue;
            final int site = s;
            choices.add(new Native950ProductionMenu.Choice("General research: " + SITES[s] + " (" + xpTenthsPerHour(level, SITE_GROUP[s]) / 10.0 + " XP, "
                    + cost(p, costPerHour(level, SITE_GROUP[s])) + " chronotes per hour)", () -> chooseHours(p, site, menu)));
        }
        choices.add(new Native950ProductionMenu.Choice("Research team (" + team(p).size() + "/" + Native950ArchaeologyResearchData.teamSize(p) + ", +" + speedPercent(p)
                + "% speed, +" + costPercent(p) + "% cost)", () -> teamMenu(p, menu)));
        if (menu != null) menu.openChoices("Research", choices);
    }
    static String siteName(Native950ArchaeologyState.Field f) {
        if (f.researchIndex >= 0) { Native950ArchaeologyResearchData.Research r = Native950ArchaeologyResearchData.byIndex(f.researchIndex); return r == null ? "a study" : r.name; }
        return f.researchSite >= 0 && f.researchSite < SITES.length ? SITES[f.researchSite] : "a dig site";
    }
    static void chooseHours(Player p, int site, Native950ProductionMenu menu) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        int level = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY);
        for (int h : HOURS) {
            final int hours = h;
            choices.add(new Native950ProductionMenu.Choice(h + " hour" + (h == 1 ? "" : "s") + " (" + cost(p, (long) costPerHour(level, SITE_GROUP[site]) * h) + " chronotes)", () -> startGeneral(p, site, hours)));
        }
        if (menu != null) menu.openChoices(SITES[site] + " research", choices); else startGeneral(p, site, 1);
    }
    static void teamMenu(Player p, Native950ProductionMenu menu) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        List<Native950ArchaeologyResearchData.Researcher> team = team(p);
        for (Native950ArchaeologyResearchData.Researcher r : Native950ArchaeologyResearchData.RESEARCHERS) {
            if (!Native950ArchaeologyResearchData.eligible(p, r)) continue;
            final Native950ArchaeologyResearchData.Researcher x = r;
            if (!Native950ArchaeologyResearchData.unlocked(p, r)) {
                choices.add(new Native950ProductionMenu.Choice("Recruit " + r.name + " (hand over a " + Native950Production.name(r.recruitItem) + ")", () -> recruit(p, x)));
                continue;
            }
            boolean in = team.contains(r);
            choices.add(new Native950ProductionMenu.Choice((in ? "Remove " : "Add ") + r.name + " (+" + r.speed + "% speed, +" + r.cost + "% cost" + perkName(r.perk) + ")",
                    () -> { if (in) removeFromTeam(p, x.id); else addToTeam(p, x.id); }));
        }
        if (menu != null) menu.openChoices("Research team", choices);
    }
    static String perkName(int perk) {
        switch (perk) {
            case Native950ArchaeologyResearchData.RESOURCEFUL: return ", Resourceful";
            case Native950ArchaeologyResearchData.EXTRA_RESOURCEFUL: return ", Extra Resourceful";
            case Native950ArchaeologyResearchData.THIRD_AGE_EXPERT: return ", Third Age Expert";
            case Native950ArchaeologyResearchData.ARTEFACT_CHANCE: return ", finds more artefacts";
            case Native950ArchaeologyResearchData.TASKMISTRESS: return ", Taskmistress";
            case Native950ArchaeologyResearchData.METICULOUS: return ", Meticulous";
            case Native950ArchaeologyResearchData.ZEALOUS: return ", Zealous";
            case Native950ArchaeologyResearchData.TREASURE_HOARDER: return ", Treasure Hoarder";
            default: return "";
        }
    }
    public static boolean recruit(Player p, Native950ArchaeologyResearchData.Researcher r) {
        if (r == null || r.recruitItem < 0 || !Native950ArchaeologyResearchData.eligible(p, r) || Native950ArchaeologyResearchData.unlocked(p, r)) return false;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(r.recruitItem, 1)}, new Item[0])) { p.sendMessage(r.name + " wants a restored " + Native950Production.name(r.recruitItem) + "."); return false; }
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p); s.researchers |= 1 << r.id; Native950ArchaeologyState.store(p, s);
        p.sendMessage(r.name + " joins your pool of researchers.");
        return true;
    }
    public static boolean addToTeam(Player p, int id) {
        Native950ArchaeologyResearchData.Researcher r = Native950ArchaeologyResearchData.researcher(id);
        if (r == null || !Native950ArchaeologyResearchData.unlocked(p, r)) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        List<Integer> t = new ArrayList<>(); for (int v : s.team) if (v != id) t.add(v);
        if (t.size() >= Native950ArchaeologyResearchData.teamSize(p)) { p.sendMessage("Your research team is full (" + Native950ArchaeologyResearchData.teamSize(p) + " researchers at your qualification)."); return false; }
        t.add(id); s.team = new int[t.size()]; for (int i = 0; i < t.size(); i++) s.team[i] = t.get(i);
        Native950ArchaeologyState.store(p, s); p.sendMessage(r.name + " joins your research team.");
        return true;
    }
    public static boolean removeFromTeam(Player p, int id) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        List<Integer> t = new ArrayList<>(); for (int v : s.team) if (v != id) t.add(v);
        if (t.size() == s.team.length) return false;
        s.team = new int[t.size()]; for (int i = 0; i < t.size(); i++) s.team[i] = t.get(i);
        Native950ArchaeologyState.store(p, s);
        return true;
    }

    // ------------------------------------------------------------------ sending
    static boolean busy(Native950ArchaeologyState.Field f) { return f.researchSite >= 0 || f.researchIndex >= 0; }
    public static boolean startGeneral(Player p, int site, int hours) {
        if (site < 0 || site >= SITES.length || Arrays.binarySearch(HOURS, hours) < 0) return false;
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        int level = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY);
        if (busy(f) || Native950ArchaeologyGuild.rank(p) < Native950ArchaeologyState.ASSISTANT || level < SITE_LEVEL[site]) return false;
        if (site == 6 && Native950ArchaeologyGuild.rank(p) < Native950ArchaeologyState.ASSOCIATE) { p.sendMessage("Orthen research needs the Associate qualification."); return false; }
        long cost = cost(p, (long) costPerHour(level, SITE_GROUP[site]) * hours);
        if (!pay(p, cost)) { p.sendMessage("You need " + cost + " chronotes in your backpack or currency pouch to fund that research."); return false; }
        f.researchSite = site; f.researchIndex = -1; f.researchHours = hours; f.researchTeam = level; f.researchTeamMask = teamMask(p); f.researchBaseMinutes = hours * 60;
        f.researchEnd = System.currentTimeMillis() + duration(p, hours * 60);
        Native950ArchaeologyState.storeField(p, f);
        p.sendMessage("You send your research team to " + SITES[site] + " for " + hours + " hour" + (hours == 1 ? "" : "s") + ".");
        Native950AchievementArchaeology.researchStarted(p);
        return true;
    }
    /** Research window "Terminate": the team comes home at once with no report (APPROXIMATION: no refund; the wiki is silent). */
    static boolean terminate(Player p) {
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        if (!busy(f)) return false;
        f.researchSite = -1; f.researchIndex = -1; f.researchHours = 0; f.researchEnd = 0; f.researchTeamMask = 0; f.researchBaseMinutes = 0;
        Native950ArchaeologyState.storeField(p, f);
        p.sendMessage("You recall your research team. They return without a report.");
        return true;
    }
    static boolean pay(Player p, long cost) {
        if (cost <= 0) return true;
        return cost <= Integer.MAX_VALUE && Native950Skilling.exchange(p, new Item[]{new Item(Native950ArchaeologyCollections.CHRONOTES, (int) cost)}, new Item[0]);
    }
    /** Pass-1 entry: monolith study 0..2. */
    public static boolean startSpecial(Player p, int idx) {
        if (idx < 0 || idx > 2) return false;
        return startResearch(p, Native950ArchaeologyResearchData.byIndex(MONOLITH_FIRST + idx));
    }
    /** Sends the team on one special research (pays its chronotes; Existence completes at once). */
    public static boolean startResearch(Player p, Native950ArchaeologyResearchData.Research r) {
        if (p == null || r == null || r.general) return false;
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        if (busy(f)) { p.sendMessage("Your research team is already away."); return false; }
        if (!availableSpecial(p).contains(r)) { p.sendMessage("Your team cannot research " + r.name + " yet."); return false; }
        long cost = cost(p, r.chronotes);
        if (!pay(p, cost)) { p.sendMessage("You need " + cost + " chronotes in your backpack or currency pouch to fund that research."); return false; }
        f.researchSite = -1; f.researchIndex = r.index; f.researchHours = 0; f.researchTeam = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY);
        f.researchTeamMask = teamMask(p); f.researchBaseMinutes = r.minutes;
        f.researchEnd = r.index == MONOLITH_FIRST ? 0 : System.currentTimeMillis() + duration(p, r.minutes);
        Native950ArchaeologyState.storeField(p, f);
        Native950AchievementArchaeology.researchStarted(p);
        if (r.index == MONOLITH_FIRST) return collect(p); // "reads 30 minutes on the interface but actually completes instantly"
        p.sendMessage("Your research team begins " + r.name + ".");
        return true;
    }

    // ------------------------------------------------------------------ returning
    /** Collects a finished expedition or study. */
    public static boolean collect(Player p) {
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        if (!busy(f) || f.researchEnd > System.currentTimeMillis()) return false;
        int site = f.researchSite, index = f.researchIndex, hours = f.researchHours, level = f.researchTeam, mask = f.researchTeamMask, minutes = f.researchBaseMinutes;
        f.researchSite = -1; f.researchIndex = -1; f.researchHours = 0; f.researchEnd = 0; f.researchTeamMask = 0; f.researchBaseMinutes = 0;
        Native950ArchaeologyState.storeField(p, f);
        if (index >= 0) return completeSpecial(p, Native950ArchaeologyResearchData.byIndex(index), mask, minutes);
        if (site < 0 || site >= SITES.length) return false;
        double xp = xpTenthsPerHour(level, SITE_GROUP[site]) * hours / 10.0;
        if (perk(mask, Native950ArchaeologyResearchData.METICULOUS)) xp *= 1.1;
        p.getSkills().addXp(Skills.ARCHAEOLOGY, xp); Native950SkillingPets.experience(p, Skills.ARCHAEOLOGY, xp); // the table XP, unboosted
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        s.researchMinutes += hours * 60; Native950ArchaeologyState.store(p, s);
        p.sendMessage("Your research team has returned from " + SITES[site] + ". You gain " + xp + " Archaeology experience.");
        returns(p, site, hours, level, mask);
        return true;
    }
    static boolean completeSpecial(Player p, Native950ArchaeologyResearchData.Research r, int mask, int minutes) {
        if (r == null) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        s.complete(r.index); s.discover(r.index); s.researchMinutes += minutes;
        if (r.index >= MONOLITH_FIRST && r.index <= MONOLITH_FIRST + 2) s.researchEarly |= 1 << (r.index - MONOLITH_FIRST);
        Native950ArchaeologyState.store(p, s);
        double xp = r.xp * (perk(mask, Native950ArchaeologyResearchData.METICULOUS) ? 1.1 : 1.0);
        if (xp > 0) { p.getSkills().addXp(Skills.ARCHAEOLOGY, xp); Native950SkillingPets.experience(p, Skills.ARCHAEOLOGY, xp); }
        List<Item> items = new ArrayList<>();
        for (int[] rw : r.rewards) if (Native950CacheItems.definition(rw[0]) != null) items.add(new Item(rw[0], rw[1]));
        deliver(p, items);
        if (r.index >= MONOLITH_FIRST && r.index <= MONOLITH_FIRST + 2)
            p.sendMessage("<col=00ff00>" + r.name + ": we have discovered a way to harness more energy from the monolith. (Monolith energy " + Native950ArchaeologyRelics.energyLimit(p) + ")</col>");
        else p.sendMessage("<col=00ff00>Your research team has finished '" + r.name + "'." + (xp > 0 ? " You gain " + xp + " Archaeology experience." : "") + "</col>");
        Native950ArchaeologyRelicsUi.sync(p);
        Native950ArchaeologyMysteries.researchCompleted(p, r.index); // Secrets of the Monolith
        return true;
    }
    /** Materials and artefacts from a general expedition (see the class comment for which parts are approximations). */
    static void returns(Player p, int site, int hours, int level, int mask) {
        String digsite = SITES[site] + " Dig Site";
        List<Integer> materials = new ArrayList<>(), artefacts = new ArrayList<>();
        for (Native950ArchaeologyData.Hotspot h : Native950ArchaeologyData.hotspots()) {
            if (!digsite.equals(h.digsite) || h.level > level) continue;
            for (int m : h.materials) if (!materials.contains(m)) materials.add(m);
            for (int a : h.artefacts) if (!artefacts.contains(a)) artefacts.add(a);
        }
        List<Item> out = new ArrayList<>();
        double mult = perk(mask, Native950ArchaeologyResearchData.EXTRA_RESOURCEFUL) ? 1.5 : perk(mask, Native950ArchaeologyResearchData.RESOURCEFUL) ? 1.25 : 1.0;
        int count = (int) Math.floor(hours * MATERIALS_PER_HOUR * mult);
        Map<Integer, Integer> tally = new TreeMap<>();
        for (int i = 0; i < count && !materials.isEmpty(); i++) tally.merge(materials.get(com.rs.utils.Utils.random(materials.size())), 1, Integer::sum);
        for (Map.Entry<Integer, Integer> e : tally.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        int artefactsFound = 0;
        if (!artefacts.isEmpty()) {
            double chance = hours * ARTEFACT_PERCENT_PER_HOUR * (perk(mask, Native950ArchaeologyResearchData.ARTEFACT_CHANCE) ? 1.5 : 1.0);
            if (hours >= 2 && perk(mask, Native950ArchaeologyResearchData.THIRD_AGE_EXPERT)) artefactsFound = 1; // wiki: guarantees an artefact (2h+)
            else if (com.rs.utils.Utils.random(10000) < (int) Math.round(chance * 100)) artefactsFound = 1;
            for (int i = 0; i < artefactsFound; i++) out.add(new Item(artefacts.get(com.rs.utils.Utils.random(artefacts.size())), 1));
        }
        if (perk(mask, Native950ArchaeologyResearchData.TREASURE_HOARDER) && com.rs.utils.Utils.random(24) < Math.min(24, hours)) { // wiki: chance research time/24
            Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
            out.add(new Item(Native950ArchaeologyCollections.TETRA_PIECES[s.tetraNext & 3], 1));
            s.tetraNext = (s.tetraNext + 1) & 3; Native950ArchaeologyState.store(p, s);
        }
        deliver(p, out);
    }
    /** Research findings go to the backpack, else the bank (materials to the material storage when there is room). */
    static void deliver(Player p, List<Item> items) {
        for (Item i : items) {
            if (Native950Archaeology.materialSlot(i.getId()) >= 0 && Native950ArchaeologyInvention.toStorage(p, i.getId(), i.getAmount())) {
                p.sendMessage("Your research team stores " + i.getAmount() + " x " + Native950Production.name(i.getId()) + " in your material storage.");
                continue;
            }
            if (Native950Skilling.canGiveItems(p, new Item[]{i}) && Native950Skilling.giveItems(p, new Item[]{i})) { p.sendMessage("Your research team brings back " + i.getAmount() + " x " + Native950Production.name(i.getId()) + "."); continue; }
            Native950InventionToolPerks.bank(p, i.getId(), i.getAmount());
            p.sendMessage("Your research team sends " + i.getAmount() + " x " + Native950Production.name(i.getId()) + " to your bank.");
        }
    }
}
