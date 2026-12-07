package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofData.Species;
import com.rs.game.player.client.Native950PofState.Animal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Curing a diseased farm animal ([[Disease]]): investigate the head, eyes, legs and feet and stomach (each look shows
 * one of that disease's symptoms from Template:Animal disease symptoms table), then administer a treatment. The right
 * cure clears the disease, raises health and happiness and gives 5% of the stage's gather-produce XP (1% for an elder;
 * Freak of Nature doubles it - the wiki says "more", no number); a wrong one lowers both stats by 10%.
 */
public final class Native950PofDisease {
    private Native950PofDisease() { }

    public static final String[] PARTS = {"Head", "Eyes", "Legs and feet", "Stomach"};
    /** disease name -> symptoms per body part. */
    public static final Map<String, List<List<String>>> SYMPTOMS = load();
    public static final List<String> DISEASES = Collections.unmodifiableList(new ArrayList<>(SYMPTOMS.keySet()));

    private static Map<String, List<List<String>>> load() {
        Map<String, List<List<String>>> out = new LinkedHashMap<>();
        for (String[] row : Native950PofData.rows("/native950/pof/pof-diseases-950.tsv", 3)) {
            List<List<String>> parts = out.computeIfAbsent(row[0], k -> { List<List<String>> l = new ArrayList<>(); for (int i = 0; i < 4; i++) l.add(new ArrayList<>()); return l; });
            parts.get(Integer.parseInt(row[1])).add(row[2]);
        }
        if (out.size() != 6) throw new IllegalStateException("Expected the wiki's six animal diseases, got " + out.size());
        return Collections.unmodifiableMap(out);
    }

    public static String name(int disease) { return disease >= 1 && disease <= DISEASES.size() ? DISEASES.get(disease - 1) : null; }
    public static String symptom(int disease, int part) {
        List<String> list = SYMPTOMS.get(name(disease)).get(part);
        return list.get(Native950Pof.random.nextInt(list.size()));
    }

    /** XP for a successful cure. */
    public static double cureXp(Animal a) {
        Species s = a.speciesDef();
        double stageXp = s.xp[Math.max(0, a.stage - 1)];
        if (stageXp <= 0) stageXp = s.xp[1];
        double xp = stageXp * (a.stage >= Native950PofData.ELDER ? 0.01 : 0.05);
        return a.has(Native950PofData.FREAK) ? xp * 2 : xp;
    }

    /** Applies a treatment; returns the XP earned (0 when wrong). */
    public static double treat(Native950PofState s, Animal a, int disease) {
        if (a.disease == 0) return 0;
        if (disease != a.disease) { a.health = Math.max(0, a.health - 10); a.happiness = Math.max(0, a.happiness - 10); return 0; }
        double xp = cureXp(a);
        a.disease = 0; a.health = Math.min(100, a.health + 10); a.happiness = Math.min(100, a.happiness + 10); s.cured++;
        return xp;
    }

    static void examine(Player p, int pen, Animal a) {
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int part = 0; part < 4; part++) {
            int k = part;
            labels.add("Check the " + PARTS[part].toLowerCase());
            actions.add(() -> Native950PofDialogue.open(p, Native950PofDialogue.textPage(symptom(a.disease == 0 ? 1 : a.disease, k)),
                    Native950PofDialogue.choose("Keep examining?", "Yes", (Runnable) () -> examine(p, pen, a), "Stop", (Runnable) () -> { })));
        }
        labels.add("Administer treatment");
        actions.add(() -> {
            List<String> l = new ArrayList<>(); List<Runnable> t = new ArrayList<>();
            for (int d = 1; d <= DISEASES.size(); d++) {
                int disease = d;
                l.add("Treat for " + DISEASES.get(d - 1).toLowerCase());
                t.add(() -> {
                    Native950PofState s = Native950Pof.farm(p);
                    if (!s.pens[pen].animals.contains(a) || a.disease == 0) { p.sendMessage("That animal no longer needs treating."); return; }
                    double xp = treat(s, a, disease);
                    if (xp > 0) { Native950Farming.award(p, -1, xp, Native950Farming.XP_OTHER, a.speciesDef().level); p.sendMessage("You cure your " + a.breedDef().name.toLowerCase() + "."); }
                    else p.sendMessage("That wasn't the right treatment. Your " + a.breedDef().name.toLowerCase() + " seems worse.");
                    Native950Pof.commit(p, s);
                });
            }
            Native950PofDialogue.open(p, Native950PofDialogue.options("Which treatment?", l, t));
        });
        labels.add("Leave it");
        actions.add(() -> { });
        Native950PofDialogue.open(p, Native950PofDialogue.options("Your " + a.breedDef().name.toLowerCase() + " is diseased", labels, actions));
    }
}
