package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.combat.rs2.Rs2CombatFormula;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.*;

/** r6 combatmath: >= 10,000-roll distributions of the new swing and NPC hit on real cache profiles, plus a catalogue census. */
public final class R6CmDistributionProbe {
    static final int N = 20000;
    static final class Seeded implements Native950MeleeCombat.Rolls {
        final Random r; Seeded(long seed){r=new Random(seed);}
        public boolean accurate(long a,long d){return r.nextDouble()<Rs2CombatFormula.hitChance(a,d);}
        public int damage(int max){return max<=0?0:r.nextInt(max+1);}
        public double unit(){return r.nextDouble();}
        public double round(){return r.nextDouble();}
        public boolean hits(double c){return r.nextDouble()<c;}
    }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950CombatUnits.verifyCacheBindings();
        EmbeddedChannel channel = new EmbeddedChannel();
        Player p = Player.createNative950("r6cmprobe", new WorldTile(3222, 3218, 0), channel);
        level(p, Skills.ATTACK, 10); level(p, Skills.STRENGTH, 1); level(p, Skills.DEFENCE, 1); level(p, Skills.HITPOINTS, 10);
        for (int weapon : new int[]{1307, -1}) {
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, weapon < 0 ? null : new Item(weapon));
            Native950MeleeCombat.Loadout gear = Native950MeleeCombat.loadout(p);
            for (int npc : new int[]{7873, 12355, 5920}) {
                Native950NpcCombatProfile t = Native950NpcCombatCatalog.fromRunningCache(npc);
                if (t == null) { System.out.println("npc " + npc + " refused"); continue; }
                Native950AbilityLoadout l = Native950AbilityLoadout.basic(p, gear, t, t.defenceLevel);
                Seeded rolls = new Seeded(npc * 31L + weapon);
                double sum = 0, min = 1e9, max = 0; long engine = 0; TreeMap<Integer,Integer> hist = new TreeMap<>();
                for (int i = 0; i < N; i++) {
                    double lp = Native950BasicAttack.lifePoints(p, gear, t, t.defenceLevel, rolls);
                    int e = Native950CombatUnits.engine(lp, rolls.round());
                    sum += lp; min = Math.min(min, lp); max = Math.max(max, lp); engine += e; hist.merge(e * 10, 1, Integer::sum);
                }
                double expected = l.base * 1.20 * l.chance * (1 + 0.10 * (Native950OffensiveAbilities.criticalMultiplier(1) - 1));
                System.out.printf(Locale.ROOT, "SWING weapon=%d vs %d %s: AD=%.0f H=%.3f window LP [%.2f..%.2f] observed [%.2f..%.2f] meanLP=%.3f expected=%.3f meanShownLP=%.3f hist(LP->count)=%s%n",
                        weapon, npc, t.name, l.base, l.chance, l.base*1.1*l.chance, l.base*1.3*l.chance*1.1, min, max, sum / N, expected, engine * 10.0 / N, hist);
            }
        }
        // The swing of the creature on this player: RS3 hit chance and LP landings, against the baseline RS2 roll.
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307));
        Native950NpcCombatProfile man = Native950NpcCombatCatalog.fromRunningCache(7873);
        double h = Native950CombatUnits.npcHitChance(p, null, man);
        int maxLp = Native950CombatUnits.npcMaxHitLifePoints(man);
        Seeded rolls = new Seeded(7873);
        int landed = 0; long engine = 0; TreeMap<Integer,Integer> hist = new TreeMap<>();
        for (int i = 0; i < N; i++) {
            if (!rolls.hits(h)) { hist.merge(-1, 1, Integer::sum); continue; }
            landed++; int e = Native950CombatUnits.engine(rolls.damage(maxLp), rolls.round()); engine += e; hist.merge(e * 10, 1, Integer::sum);
        }
        long rs2a = Rs2CombatFormula.roll(Rs2CombatFormula.npcEffectiveLevel(man.attackLevel), man.meleeAttackBonus);
        long rs2d = Rs2CombatFormula.roll(Rs2CombatFormula.effectiveLevel(1, 0, 0, 1), 0);
        System.out.printf(Locale.ROOT, "MAN->PLAYER accuracy=%d armourRating=%d H(RS3)=%.3f H(baseline RS2)=%.3f maxLP=%d landed=%d/%d meanShownLP/landing=%.3f (expected %.3f) hist(-1=miss)=%s%n",
                Native950CombatUnits.npcBaseAccuracy(man), Native950MeleeFormulas.armourRating(0, 1), h, Rs2CombatFormula.hitChance(rs2a, rs2d), maxLp, landed, N,
                landed == 0 ? 0 : engine * 10.0 / landed, maxLp / 2.0, hist);
        // Armour and Defence matter now: the same Man against Defence 40 in a bronze helm, body and legs.
        level(p, Skills.DEFENCE, 40);
        p.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(1155)); p.getEquipment().getItems().set(Equipment.SLOT_CHEST, new Item(1117)); p.getEquipment().getItems().set(Equipment.SLOT_LEGS, new Item(1075));
        double[] worn = Native950CombatUnits.wornArmour(p);
        System.out.printf(Locale.ROOT, "MAN->ARMOURED worn=%s affinity(melee)=%.1f d=%d H=%.3f%n", Arrays.toString(worn),
                Native950CombatUnits.playerAffinity(worn, 0), Native950MeleeFormulas.armourRating(worn[0]+worn[1]+worn[2]+worn[3], 40), Native950CombatUnits.npcHitChance(p, null, man));
        // Catalogue census: where each admitted creature's accuracy comes from, and legacy rows the classic ceiling truncates.
        int admitted = 0, typed = 0, via29 = 0, vialevel = 0, legacy = 0, legacyTruncated = 0, exact = 0;
        TreeMap<String,Integer> byType = new TreeMap<>();
        Set<Integer> ids = new TreeSet<>(com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.getDefinitions().keySet());
        List<String> fallbackExamples = new ArrayList<>();
        for (int id : ids) {
            Native950NpcCombatProfile prof;
            try { prof = Native950NpcCombatCatalog.fromRunningCache(id); } catch (RuntimeException e) { continue; }
            if (prof == null) continue;
            admitted++;
            byType.merge(prof.damageType == 1 ? "ranged" : prof.damageType == 2 ? "magic" : "melee", 1, Integer::sum);
            int base = Native950CombatUnits.npcBaseAccuracy(prof);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.decodeStrict947(id, raw, null);
            Object stored = d.clientScriptData == null ? null : d.clientScriptData.get(Native950CombatUnits.accuracyParam(prof.damageType));
            if (stored instanceof Integer && (Integer) stored > 0) typed++;
            else if (prof.cacheAccuracy > 0) via29++;
            else { vialevel++; if (fallbackExamples.size() < 12) fallbackExamples.add(id + " " + prof.name + " lvl" + prof.attackLevel + "->" + base); }
            if (prof.exactMaxHit) exact++; else { legacy++; if (prof.maxHit % 10 != 0) legacyTruncated++; }
        }
        System.out.println("CENSUS admitted=" + admitted + " " + byType + " accuracy: typed param=" + typed + " param29 fallback=" + via29
                + " level fallback=" + vialevel + " " + fallbackExamples + "; max hit: exact=" + exact + " legacy=" + legacy
                + " (legacy maxHit not a multiple of 10: " + legacyTruncated + ")");
        System.exit(0);
    }
    static void level(Player p, int skill, int level) { p.getSkills().setXp(skill, Skills.getXPForLevel(skill, level)); p.getSkills().set(skill, level); }
}
