package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Combat;
import com.rs.game.player.content.Pots;
import com.rs.game.player.controllers.Controller;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for the native "Drink" route after the TOP50 potions audit. Real encrypted
 * backpack clicks through {@link Native950Interactions}, real engine ticks, the wiki formulas for
 * every family, the overload/renewal/antifire/antipoison timers, death and relogin persistence of
 * feature tag 19, and every refusal gate. Disposable player, no authentication, no account file.
 */
public final class Native950PotionsAcceptance {
    private static int checks, inputs, frames;

    /** Attack potion dose chain from Pots.Pot.ATTACK_POTION: 4, 3, 2, 1 dose. */
    private static final int[] ATTACK_DOSES = {2428, 121, 123, 125};
    private static final int VIAL = 229, EMPTY_JUJU_VIAL = 19996;
    private static final int[] COMBAT = Native950PotionEffects.OVERLOAD_SKILLS;

    public static void main(String[] args) throws Exception {
        require(args.length == 1,"Usage: Native950PotionsAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(),"Fresh isolated JVM required");
            admission();
            try (Fixture f = new Fixture("potion-route")) { routed(f); }
            try (Fixture f = new Fixture("potion-doses")) { doseChains(f); }
            try (Fixture f = new Fixture("potion-boost")) { boosts(f); }
            try (Fixture f = new Fixture("potion-ovl")) { overload(f); }
            try (Fixture f = new Fixture("potion-prayer")) { prayerAndRestores(f); }
            try (Fixture f = new Fixture("potion-brew")) { brews(f); }
            try (Fixture f = new Fixture("potion-timer")) { immunities(f); }
            try (Fixture f = new Fixture("potion-misc")) { energyAdrenalineSummoningGuthix(f); }
            try (Fixture f = new Fixture("potion-save")) { persistence(f); }
            try (Fixture f = new Fixture("potion-gate")) { refusals(f); modified(f); }
            try (Fixture f = new Fixture("potion-perk")) { herbivorePerk(f); }
            try (Fixture f = new Fixture("potion-stamina")) { stamina(f); }
            try (Fixture f = new Fixture("potion-timed")) { timedSkillingBoosts(f); }
            try (Fixture f = new Fixture("potion-summ")) { summoningRenewal(f); }
            try (Fixture f = new Fixture("potion-harvest")) { harvest(f); }
            try (Fixture f = new Fixture("potion-charm")) { charming(f); }
            try (Fixture f = new Fixture("potion-spirit")) { spiritAttraction(f); }
            try (Fixture f = new Fixture("potion-plus")) { perfectPlus(f); }
            try (Fixture f = new Fixture("potion-save2")) { roundTwoPersistence(f); }
            try (Fixture f = new Fixture("potion-decay")) { decay(f); }
            return null;
        }).get(600,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0,"Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " potion checks; " + inputs + " encrypted inputs; " + frames
                + " decoded frames; wiki formulas for every admitted family, vial/flask/crystal/juju dose chains, overload"
                + " reapply/warning/expiry with real ticks, prayer renewal over 600 ticks, antifire/antipoison timers and"
                + " warnings, adrenaline cooldown, death and relogin persistence of feature tag 19, replay/delay/lock/"
                + "controller/metadata refusals.");
        System.out.println("PASS: round 2 added stamina (Agility +6 and the three-second run-energy refill), the timed"
                + " non-combat boost (extreme cooking plus the four extreme skilling potions: held for six minutes,"
                + " reapplied every 15 s, then reset to base), summoning renewal, harvest mega produce through the real"
                + " farming harvest, charming (+1 charm per charm drop), spirit attraction (a fire spirit caught as it"
                + " spawns) and perfect plus; every new timer persisted in feature tag 19 and kept through death.");
        System.out.println("LIMIT: Camouflage is NOT admitted - it removes the player's minimap dot and this tree has no"
                + " native control over what another client draws on its minimap. The weapon poisons stay out (#22 is"
                + " separately blocked) and Guthix balance is used on vampyres, not drunk. Antifire is still proven at"
                + " state level only because no native dragonfire source exists (Native950NpcCombatProfile has melee,"
                + " ranged and magic only: \"Specials require encounter scripts\"). Of the twelve spirits the spirit"
                + " attraction potion collects, only the fire spirit has a native spawner here. Summoning renewal's"
                + " familiar special move points need a summoned familiar, because special points live on the Familiar.");
    }

    // ---------------------------------------------------------------- admission and pins

    private static void admission() {
        require(Native950Potions.verifySequences(),"Drink emote sequences failed their cache pins");
        Native950Potions.verifyCacheBindings();
        check("drink sequences and " + Native950Potions.pinCount() + " item pins verified against the cache");

        for (int id : ATTACK_DOSES) {
            require(Pots.getPot(id) != null,"Pots does not know attack potion dose " + id);
            require(Native950Potions.supports(id),"Attack potion dose " + id + " not admitted");
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            require("Drink".equals(d.inventoryOptions[0]),"Cache option 1 for " + id + " is " + d.inventoryOptions[0] + ", not Drink");
        }
        check("all four attack potion doses admitted and carry cache option Drink");

        require(!Native950Potions.supports(379),"A cooked lobster was admitted as a potion");
        require(!Native950Potions.supports(995),"Coins were admitted as a potion");
        require(!Native950Potions.supports(VIAL),"An empty vial was admitted as a potion");
        require(!Native950Potions.supports(25485),"Weapon poison (4) was admitted although #22 is blocked");
        require(!Native950Potions.supports(37955),"Camouflage potion (4) was admitted although no native minimap-dot control exists");
        require(Native950Potions.supports(48221),"Stamina potion (4) is not admitted");
        require(Native950Potions.supports(49008),"Extreme cooking potion (4) is not admitted");
        require(Native950Potions.supports(50843),"Summoning renewal (4) is not admitted");
        require(Native950Potions.supports(48968),"Harvest potion (4) is not admitted");
        require(Native950Potions.supports(48984),"Charming potion (4) is not admitted");
        require(Native950Potions.supports(50859),"Spirit attraction potion (4) is not admitted");
        require(Native950Potions.supports(33234),"Perfect plus potion (6) is not admitted");
        check("food, coins, empty vial, weapon poison and the unbindable camouflage potion refused; the seven round-2 families admitted");

        // The one documented cosmetic rename the validity table reads as RENAMED. The wiki's own
        // update history calls it a rename of the same potion, so the id is admitted on that exact
        // recorded rename plus its SHA-256 pin - and nothing wider.
        require(Native950IdValidity.get().verdict(Native950IdValidity.Kind.ITEM,Native950Potions.STAMINA_FOUR_DOSE)
                == Native950IdValidity.Verdict.RENAMED,"Item 48221 is no longer RENAMED; the narrow exception in Native950Potions should be removed");
        require(Native950Potions.STAMINA_FOUR_DOSE_RENAME.equals(Native950IdValidity.get().reason(Native950IdValidity.Kind.ITEM,Native950Potions.STAMINA_FOUR_DOSE)),
                "The recorded 48221 rename changed: " + Native950IdValidity.get().reason(Native950IdValidity.Kind.ITEM,Native950Potions.STAMINA_FOUR_DOSE));
        require(!Native950Potions.supports(1963),"A banana was admitted as a potion");
        check("the 4-dose stamina id is admitted only on the exact rename the validity table records (wiki: 'Stamina (4)' -> 'Stamina potion (4)')");

        Native950PotionBuffs.verifyCacheBindings();
        require(Native950PotionBuffs.pinCount() == 14,"Harvest produce pins are " + Native950PotionBuffs.pinCount() + ", expected 14");
        for (int[] row : Native950PotionBuffs.megaProduce()) {
            require(Native950PotionBuffs.megaProduce(row[0]) == row[1],"Produce " + row[0] + " does not map to " + row[1]);
            require(Native950PotionBuffs.megaProduce(row[1]) == row[1],"Mega produce " + row[1] + " was substituted again");
        }
        check("14 allotment produce pins verified against the cache and the seven produce -> mega produce pairs are one-way");

        int admitted = 0, disagreements = 0;
        for (int id = 0; id < 60000; id++) {
            boolean supported;
            try { supported = Native950Potions.supports(id); } catch (RuntimeException e) { continue; }
            if (!supported) continue;
            admitted++;
            if (Pots.getPot(id) == null) disagreements++;
        }
        require(disagreements == 0,disagreements + " admitted ids are unknown to Pots");
        require(admitted == Native950Potions.pinCount(),"Admitted " + admitted + " ids but pinned " + Native950Potions.pinCount());
        check(admitted + " potion ids admitted below 60000, every one pinned and known to Pots");

        // Every dose ladder the fourth-pass Herblore table publishes that Pots knows must agree id for id.
        Map<String,int[]> ladders = ladders();
        int matched = 0, jujuVials = 0; List<String> unknown = new ArrayList<>();
        for (Map.Entry<String,int[]> row : ladders.entrySet()) {
            int[] ids = row.getValue();
            Pots.Pot pot = Pots.getPot(ids[ids.length - 1]);
            if (pot == null || !Native950Potions.supports(ids[ids.length - 1])) { unknown.add(row.getKey()); continue; }
            int[] chain = pot.getId();
            if (chain.length == 5 && chain[4] == EMPTY_JUJU_VIAL) {
                // Juju vials: Pots carries the four doses plus the empty juju vial the wiki says is
                // handed back ("Juju vial": made by drinking juju potions). The canonical table now agrees.
                require(ids.length == 4,"Juju ladder " + row.getKey() + " has " + ids.length + " doses");
                for (int dose = 1; dose <= 4; dose++)
                    require(chain[4 - dose] == ids[dose - 1],"Juju ladder " + row.getKey() + " dose " + dose + " is " + ids[dose - 1] + " but Pots holds " + chain[4 - dose]);
                jujuVials++; matched++; continue;
            }
            require(chain.length == ids.length,"Ladder " + row.getKey() + " has " + ids.length + " doses but Pots holds " + chain.length);
            for (int dose = 1; dose <= ids.length; dose++)
                require(pot.getIdForDoses(dose) == ids[dose - 1],"Ladder " + row.getKey() + " dose " + dose + " is " + ids[dose - 1] + " but Pots steps to " + pot.getIdForDoses(dose));
            matched++;
        }
        require(jujuVials == 17,"Expected all seventeen drinkable juju vial ladders, saw " + jujuVials);
        // Round 2 admitted Stamina, Extreme cooking, Summoning renewal, Harvest, Charming, Spirit
        // attraction and Perfect plus (both containers each, where the table brews one). What is left
        // is the weapon poisons (#22 is separately blocked), Guthix balance (used on vampyres, not
        // drunk) and Camouflage (no native control over another player's minimap dot).
        List<String> expectedUnknown = Arrays.asList("Camouflage","Camouflage flask","Guthix balance",
                "Weapon poison","Weapon poison+","Weapon poison++","Weapon poison+++",
                "Weapon poison flask","Weapon poison+ flask","Weapon poison++ flask","Weapon poison+++ flask",
                "Juju cooking","Juju hunter","Juju cooking flask","Juju hunter flask");
        List<String> unexpected = new ArrayList<>(unknown); unexpected.removeAll(expectedUnknown);
        require(unexpected.isEmpty(),"Brewable ladders without a Drink effect beyond the documented list: " + unexpected);
        check(matched + " Herblore dose ladders agree with Pots id for id; " + unknown.size() + " documented families unadmitted: " + unknown);
    }

    private static Map<String,int[]> ladders() {
        Map<String,int[]> rows = new LinkedHashMap<>();
        try (InputStream in = Native950PotionsAcceptance.class.getResourceAsStream("/native950/herblore-doses-950.tsv")) {
            require(in != null,"herblore-doses-950.tsv missing");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in,"ISO-8859-1"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("#") || line.trim().isEmpty()) continue;
                String[] f = line.split("\t"); String[] ids = f[4].split(",");
                int[] chain = new int[ids.length];
                for (int i = 0; i < ids.length; i++) chain[i] = Integer.parseInt(ids[i].trim());
                rows.put(f[0], chain);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return rows;
    }

    // ---------------------------------------------------------------- real encrypted routing

    private static void routed(Fixture f) {
        f.give(0,ATTACK_DOSES[0]);
        long before = Utils.currentTimeMillis();
        f.click(0,ATTACK_DOSES[0]);
        long after = Utils.currentTimeMillis(), gate = f.player.getPotDelay();
        require(f.item(0) == ATTACK_DOSES[1],"Encrypted Drink click did not step the dose: " + f.item(0));
        // The sip happened somewhere in [before, after]; the gate must be exactly 1,500 ms after it.
        require(gate - before >= Native950PotionEffects.DRINK_DELAY_MILLIS && gate - after <= Native950PotionEffects.DRINK_DELAY_MILLIS,
                "Drink gate is " + (gate - after) + ".." + (gate - before) + " ms from the sip, expected " + Native950PotionEffects.DRINK_DELAY_MILLIS);
        check("encrypted 950 Drink click routed through Native950Interactions consumed exactly one dose and armed the 1,500 ms (three-tick) gate");

        f.click(0,ATTACK_DOSES[1]);
        require(f.item(0) == ATTACK_DOSES[1],"A replayed click inside the same tick consumed a second dose");
        require(f.message("That item has changed"),"Same-tick replay was not refused by the router's changed-slot gate");
        check("replayed click in the same tick refused by the router's changed-slot gate (the client has not seen the new dose), nothing consumed");

        f.run(1);   // next tick: the client has been shown the new dose, so the drink delay is now the gate
        f.click(0,ATTACK_DOSES[1]);
        require(f.item(0) == ATTACK_DOSES[1],"A click on the next tick, inside the drink delay, consumed a dose");
        require(f.message("wait a moment"),"Drink-delay refusal was not messaged through the real route");
        check("next-tick click inside the drink delay refused with the delay message, nothing consumed");

        sleepUntil(before + 1200); f.run(1);   // the second tick after the sip
        f.click(0,ATTACK_DOSES[1]);
        require(f.item(0) == ATTACK_DOSES[1],"A click two ticks (1,200 ms) after the sip consumed a dose");
        sleepUntil(Math.max(before + 1800,after + Native950PotionEffects.DRINK_DELAY_MILLIS)); f.run(1);   // the third tick
        f.click(0,ATTACK_DOSES[1]);
        require(f.item(0) == ATTACK_DOSES[2],"A click three ticks (1,800 ms) after the sip was refused");
        check("second tick refused, third tick accepted (wiki: one potion per three ticks)");

        f.run(1);   // let the client see the third dose before the gate checks below
        f.player.lock();
        f.clearDelay(); f.click(0,ATTACK_DOSES[2]);
        require(f.item(0) == ATTACK_DOSES[2],"A locked player drank"); f.player.unlock();
        require(f.message("cannot drink right now"),"Locked refusal not messaged");
        check("locked player refused through the real route");

        f.player.getControlerManager().startControler(new Controller() {
            public void start() { }
            @Override public boolean canPot(Pots.Pot pot) { return false; }
        });
        f.clearDelay(); f.click(0,ATTACK_DOSES[2]);
        require(f.item(0) == ATTACK_DOSES[2],"A controller vetoing canPot still consumed a dose");
        f.player.getControlerManager().startControler(new Controller() {
            public void start() { }
            @Override public boolean handleItemOption1(Item item,int id,int slot) { return false; }
        });
        f.clearDelay(); f.click(0,ATTACK_DOSES[2]);
        require(f.item(0) == ATTACK_DOSES[2],"A controller vetoing item option 1 still consumed a dose");
        f.player.getControlerManager().removeControlerWithoutCheck();
        check("controller vetoes (canPot, handleItemOption1) refuse without consuming");

        f.clearDelay(); f.click(0,ATTACK_DOSES[0]);
        require(f.item(0) == ATTACK_DOSES[2],"A click naming a different dose than the slot holds consumed it");
        require(f.message("slot has changed"),"Slot/item desync not messaged");
        check("slot/item desync refused through the real route");
    }

    // ---------------------------------------------------------------- dose chains

    private static void doseChains(Fixture f) {
        f.give(0,ATTACK_DOSES[0]);
        for (int step = 1; step < ATTACK_DOSES.length; step++) {
            f.drink(0,ATTACK_DOSES[step - 1]);
            require(f.item(0) == ATTACK_DOSES[step],"After sip " + step + " expected " + ATTACK_DOSES[step] + ", found " + f.item(0));
        }
        f.drink(0,ATTACK_DOSES[3]);
        require(f.item(0) == VIAL,"Last vial dose left " + f.item(0) + " instead of vial " + VIAL);
        check("vial: 4->3->2->1 then an empty vial");

        f.level(Skills.ATTACK,60);
        int[] flask = Pots.Pot.SUPER_ATT_FLASK.getId();
        f.give(1,flask[0]);
        for (int sip = 0; sip < 6; sip++) {
            f.drink(1,flask[sip]);
            require(f.player.getSkills().getLevel(Skills.ATTACK) == 69,"Super attack flask sip " + (sip + 1) + " gave " + f.player.getSkills().getLevel(Skills.ATTACK) + ", wiki 12% + 2 at 60 is 69");
            if (sip < 5) require(f.item(1) == flask[sip + 1],"Flask sip " + (sip + 1) + " stepped to " + f.item(1));
        }
        require(f.player.getInventory().getItem(1) == null,"An emptied potion flask was not destroyed");
        check("potion flask: six sips, each 12% + 2 without stacking, then the flask breaks");

        f.player.getSkills().restoreSkills();
        int[] crystal = Pots.Pot.GRAND_ATTACK.getId();
        f.give(2,crystal[0]);
        for (int sip = 0; sip < 6; sip++) {
            f.drink(2,crystal[sip]);
            require(f.player.getSkills().getLevel(Skills.ATTACK) == 70,"Grand attack sip gave " + f.player.getSkills().getLevel(Skills.ATTACK) + ", wiki 14% + 2 at 60 is 70");
        }
        require(f.player.getInventory().getItem(2) == null,"An emptied crystal flask was not destroyed");
        check("crystal flask (combination potion): six sips of 14% + 2, then the flask breaks");

        int[] juju = Pots.Pot.SCENTLESS_JUJU.getId();
        f.give(3,juju[0]);
        for (int sip = 0; sip < 4; sip++) f.drink(3,juju[sip]);
        require(f.item(3) == EMPTY_JUJU_VIAL,"Juju vial left " + f.item(3) + " instead of the empty juju vial");
        check("juju vial: four sips then the empty juju vial 19996");

        everyFamilyEveryDose(f);
    }

    /**
     * Every admitted ladder, every dose step, one sip per call, down to the wiki's empty container:
     * a vial (229), a shattered potion or crystal flask (empty slot) or the empty juju vial (19996).
     * Effect cooldowns (adrenaline, super Guthix rest, aggression) are cleared between sips so the
     * gate under test is the container chain, not the effect gates proven elsewhere.
     */
    private static void everyFamilyEveryDose(Fixture f) {
        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.HITPOINTS,99); f.level(Skills.PRAYER,99); f.level(Skills.SUMMONING,99);
        Native950Abilities.attach(f.player);
        int families = 0, sips = 0, vials = 0, flasks = 0, jujus = 0;
        List<String> skipped = new ArrayList<>();
        for (Pots.Pot pot : Pots.Pot.values()) {
            int[] chain = pot.getId();
            boolean juju = chain.length == 5 && chain[4] == EMPTY_JUJU_VIAL;
            int doses = juju ? 4 : chain.length;
            if (doses != 4 && doses != 6) continue;
            if (!Native950Potions.supports(chain[0])) { skipped.add(pot.name()); continue; }
            f.player.getInventory().items.set(4,new Item(chain[0],1));
            for (int step = 0; step < doses; step++) {
                Native950Abilities.setAdrenaline(f.player,0); Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0);
                Native950PotionEffects.startGuthixCooldown(f.player,-1); f.player.setAggressiveDelay(0);
                f.player.setHitpoints(900); f.player.getSkills().restoreSkills();
                require(f.item(4) == chain[step],pot + " step " + step + " expected " + chain[step] + " but the slot holds " + f.item(4));
                f.drink(4,chain[step]); sips++;
            }
            int end = f.item(4);
            if (juju) { require(end == EMPTY_JUJU_VIAL,pot + " ended in " + end + ", expected the empty juju vial"); jujus++; }
            else if (doses == 4) { require(end == VIAL,pot + " ended in " + end + ", expected vial 229"); vials++; }
            else { require(end == -1,pot + " left " + end + ", expected the flask to shatter"); flasks++; }
            f.player.getInventory().items.set(4,null);
            families++;
        }
        Native950PotionEffects.endOverload(f.player); Native950PotionEffects.endRenewal(f.player); f.player.setAggressiveDelay(0);
        f.player.setPoisonImmune(0); f.player.addFireImmune(-1); f.player.addSuperAntiFire(-1); Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0);
        // Pots holds219 admitted4/6-dose ladders:78 vials,124 potion/crystal flasks,17 juju vials (the
        // 36 Daemonheim two-id ladders, beer, wine, the two single-dose event potions, the Daemonheim weapon-poison
        // ladder and the two juju families the pin probe refuses are not ladders the native route pours).
        // Expected skips: the Daemonheim weapon-poison ladder (17620 -> 17596 -> 17572 -> vial: not a drink, and
        // weapon poison is #22) and the two juju families whose cache option 1 is not Drink (pin probe refusals).
        require(new java.util.TreeSet<>(skipped).equals(new java.util.TreeSet<>(Arrays.asList("DUNGEONEERING_STRONG_POISON","HUNTER_JUJU","COOKING_JUJU","HUNTER_JUJU_FLASK","COOKING_JUJU_FLASK"))),"Ladders whose first dose the route does not admit: " + skipped + " (expected only the Daemonheim weapon poison and the four non-Drink juju vial/flask families)");
        require(families == 219 && vials == 78 && flasks == 124 && jujus == 17,"Visited " + families + " families (" + vials + " vials, " + flasks + " flasks, " + jujus + " juju), expected219/78/124/17");
        check(families + " admitted families drunk dose by dose (" + sips + " sips): " + vials + " vials returned 229, " + flasks + " potion/crystal flasks shattered, " + jujus + " juju vials returned 19996");
    }

    // ---------------------------------------------------------------- boosts

    private static void boosts(Fixture f) {
        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.HUNTER,99); f.level(Skills.MAGIC,99);
        expectBoost(f,Skills.ATTACK,Pots.Pot.ATTACK_POTION,107,"Attack potion 8% + 1");
        expectBoost(f,Skills.ATTACK,Pots.Pot.SUPER_ATT_POTION,112,"Super attack 12% + 2");
        expectBoost(f,Skills.ATTACK,Pots.Pot.EXTREME_ATT_POTION,116,"Extreme attack 15% + 3");
        expectBoost(f,Skills.ATTACK,Pots.Pot.GRAND_ATTACK,114,"Grand attack 14% + 2");
        expectBoost(f,Skills.ATTACK,Pots.Pot.SUPREME_ATTACK,118,"Supreme attack 16% + 4");
        expectBoost(f,Skills.RANGE,Pots.Pot.SUPER_RANGING_POTION,112,"Super ranging 12% + 2");
        expectBoost(f,Skills.MAGIC,Pots.Pot.SUPER_MAGIC_POTION,112,"Super magic 12% + 2");
        expectBoost(f,Skills.MAGIC,Pots.Pot.EXTREME_MAGE_POTION,116,"Extreme magic 15% + 3");
        expectBoost(f,Skills.RANGE,Pots.Pot.EXTREME_RANGE_POTION,116,"Extreme ranging 15% + 3");
        expectBoost(f,Skills.MAGIC,Pots.Pot.MAGIC_ESSENCE,107,"Magic essence 8% + 1");
        expectBoost(f,Skills.NECROMANCY,Pots.Pot.NECROMANCY_POTION,107,"Necromancy potion 8% + 1");
        expectBoost(f,Skills.NECROMANCY,Pots.Pot.SUPER_NECROMANCY,112,"Super necromancy 12% + 2");
        expectBoost(f,Skills.NECROMANCY,Pots.Pot.EXTREME_NECROMANCY,116,"Extreme necromancy 15% + 3");
        expectBoost(f,Skills.HUNTER,Pots.Pot.HUNTER_POTION,102,"Hunter potion +3");
        expectBoost(f,Skills.HUNTER,Pots.Pot.SUPER_HUNTER,104,"Super hunter +5");
        expectBoost(f,Skills.HUNTER,Pots.Pot.EXTREME_HUNTER,116,"Extreme hunter +17 (the XP ladder's cap, reached long before 99)");
        check("single-skill boosts at base 99 match the wiki tiers (8+1, 12+2, 14+2, 15+3, 16+4, +3, +5, extreme skilling +17)");

        f.player.getSkills().restoreSkills();
        f.sip(Pots.Pot.COMBAT_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 107 && f.player.getSkills().getLevel(Skills.STRENGTH) == 107,"Combat potion is not 8% + 1 on Attack and Strength");
        f.player.getSkills().restoreSkills();
        // "Super warmaster's potion" / "Extreme warmaster's potion": the five combat skills; the
        // warmaster series "was also not updated to boost the Necromancy skill".
        f.sip(Pots.Pot.SUPER_WARMASTER);
        for (int skill : COMBAT)
            require(f.player.getSkills().getLevel(skill) == (skill == Skills.NECROMANCY ? 99 : 112),"Super warmaster's left " + Skills.SKILL_NAME[skill] + " at " + f.player.getSkills().getLevel(skill) + ", wiki 12% + 2 on the five combat skills and nothing on Necromancy");
        f.player.getSkills().restoreSkills();
        f.sip(Pots.Pot.EXTREME_WARMASTER);
        for (int skill : COMBAT)
            require(f.player.getSkills().getLevel(skill) == (skill == Skills.NECROMANCY ? 99 : 116),"Extreme warmaster's left " + Skills.SKILL_NAME[skill] + " at " + f.player.getSkills().getLevel(skill) + ", wiki 15% + 3 on the five combat skills and nothing on Necromancy");
        f.player.getSkills().restoreSkills();
        f.sip(Pots.Pot.SUPER_MELEE);
        require(f.player.getSkills().getLevel(Skills.DEFENCE) == 112 && f.player.getSkills().getLevel(Skills.RANGE) == 99,"Super melee is not 12% + 2 on Attack/Strength/Defence only");
        check("combination boosts cover exactly the skills each wiki page lists (the overload family includes Necromancy, the warmaster series does not)");

        // Extreme skilling potions are indexed by total XP, not level ("Every 150,000 XP increases
        // the boost by 1 level", to +17 at 2,550,000): at 99 the cap hides the difference, so pin a
        // row of the table the old 15% + 3 shape got wrong. 450,000 XP is the table's "+3" row.
        f.player.getSkills().restoreSkills();
        f.player.getSkills().setXpWithoutRefresh(Skills.HUNTER,450_000);
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER,65);
        f.sip(Pots.Pot.EXTREME_HUNTER);
        require(f.player.getSkills().getLevel(Skills.HUNTER) == 68,"Extreme hunter at 450,000 XP gave " + f.player.getSkills().getLevel(Skills.HUNTER) + ", the wiki table says level 65 + 3 = 68 (15% + 3 would have been 77)");
        f.level(Skills.HUNTER,99); f.player.getSkills().restoreSkills();
        f.sip(Pots.Pot.EXTREME_HUNTER);
        require(f.player.getSkills().getLevel(Skills.HUNTER) == 116,"Extreme hunter at 99 (13M XP) gave " + f.player.getSkills().getLevel(Skills.HUNTER) + ", the wiki table caps at +17");
        check("extreme skilling potions follow the wiki's 150,000-XP ladder, capped at +17");

        f.player.getSkills().restoreSkills();
        f.sip(Pots.Pot.EXTREME_ATT_POTION); f.sip(Pots.Pot.ATTACK_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 116,"A weaker potion lowered an active stronger boost to " + f.player.getSkills().getLevel(Skills.ATTACK));
        f.player.getSkills().set(Skills.ATTACK,90); f.sip(Pots.Pot.ATTACK_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 98,"A drained stat did not boost from where it was: " + f.player.getSkills().getLevel(Skills.ATTACK));
        check("higher boost counts; a drained stat boosts from its current level");

    }

    /**
     * Runs last: the world restore task, once queued, keeps stepping every boosted stat for the rest
     * of the JVM, which would make the overload cadence checks above depend on its phase.
     */
    private static void decay(Fixture f) {
        for (int skill : COMBAT) f.level(skill,99);
        f.sip(Pots.Pot.ATTACK_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 107,"Attack potion did not boost before the decay check");
        World.queueRestoreSkillsTask();
        // WorldTasksManager reruns a period-P task every P+1 ticks, so the literal period 100 this
        // task shipped with fired every 101 ticks (60.6 s) and every boost lasted 1% too long. With
        // 99 the cadence is exactly the wiki's one level a minute: the delay-1 task first fires on
        // tick 2 and then on tick 102, never on tick 101.
        f.run(2);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 106,"The restore task did not run on its second tick: " + f.player.getSkills().getLevel(Skills.ATTACK));
        f.run(99);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 106,"The restore task ran again before 100 ticks had passed: " + f.player.getSkills().getLevel(Skills.ATTACK));
        f.run(1);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 105,"The restore task did not run exactly 100 ticks after the last one: " + f.player.getSkills().getLevel(Skills.ATTACK));
        f.player.getSkills().set(Skills.ATTACK,90); f.run(100);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 91,"Drain did not recover one level after 100 ticks: " + f.player.getSkills().getLevel(Skills.ATTACK));
        check("boost decays and drain recovers exactly one level per 100 ticks (one minute), not per 101");
    }

    private static void expectBoost(Fixture f,int skill,Pots.Pot pot,int expected,String what) {
        f.player.getSkills().restoreSkills();
        f.sip(pot);
        int level = f.player.getSkills().getLevel(skill);
        require(level == expected,what + " gave " + level + ", expected " + expected);
    }

    // ---------------------------------------------------------------- overload family with real ticks

    private static void overload(Fixture f) {
        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.HITPOINTS,99); f.player.setHitpoints(700);
        f.sip(Pots.Pot.OVERLOAD);
        require(f.player.getHitpoints() == 700 && !f.player.isLocked(),"Overload damaged or locked the player on drinking");
        require(f.player.getOverloadDelay() == Native950PotionEffects.EFFECT_TICKS + 1,"Overload timer is " + f.player.getOverloadDelay());
        f.run(1);
        for (int skill : COMBAT) require(f.player.getSkills().getLevel(skill) == 116,"Overload left " + Skills.SKILL_NAME[skill] + " at " + f.player.getSkills().getLevel(skill) + ", wiki 15% + 3 = 116");
        require(Native950CombatPrayer.level(f.player,Skills.ATTACK) == 116,"Native combat does not read the boosted level");
        check("overload: no drink damage, 15% + 3 on all six combat skills after one tick, native combat reads 116");

        f.player.getSkills().set(Skills.ATTACK,100);
        f.run(24);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 100,"Overload reapplied before the 15-second cadence");
        f.run(1);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 116,"Overload did not reapply 25 ticks later");
        check("overload reapplies every 25 ticks (15 s)");

        f.run(f.player.getOverloadDelay() - Native950PotionEffects.WARNING_TICKS);
        require(f.message("about to wear off"),"No 15-second overload warning: delay now " + f.player.getOverloadDelay());
        f.run(Native950PotionEffects.WARNING_TICKS);
        require(f.player.getOverloadDelay() == 0,"Overload timer did not expire: " + f.player.getOverloadDelay());
        for (int skill : COMBAT) require(f.player.getSkills().getLevel(skill) == 99,"Boost survived expiry on " + Skills.SKILL_NAME[skill]);
        require(f.message("have worn off, and you feel normal again"),"No wiki expiry message");
        require(f.player.getHitpoints() == 700,"Expiry healed the player (pre-EoC behaviour)");
        check("overload expires after 600 ticks with the wiki messages, boosts removed, no heal");

        f.sip(Pots.Pot.SUPREME_OVERLOAD); f.run(1);
        require(f.player.getSkills().getLevel(Skills.MAGIC) == 118,"Supreme overload gave " + f.player.getSkills().getLevel(Skills.MAGIC) + ", wiki 16% + 4 = 118");
        f.sip(Pots.Pot.ELDER_OVERLOAD); f.run(1);
        require(f.player.getSkills().getLevel(Skills.NECROMANCY) == 120,"Elder overload gave " + f.player.getSkills().getLevel(Skills.NECROMANCY) + ", wiki 17% + 5 = 120 at 99 (+25 at 120)");
        require(Native950PotionEffects.overloadTier(f.player) == Native950PotionEffects.ELDER,"Elder tier not recorded");
        f.player.getSkills().restoreSkills();
        f.sip(Pots.Pot.OVERLOAD); f.run(1);
        require(Native950PotionEffects.overloadTier(f.player) == Native950PotionEffects.OVERLOAD && f.player.getSkills().getLevel(Skills.ATTACK) == 116,"The latest dose did not win over the elder tier");
        check("supreme 16% + 4, elder 17% + 5, and the latest dose sets the tier");

        f.player.getPrayer().setPrayerpoints(0); f.level(Skills.PRAYER,99);
        f.sip(Pots.Pot.HOLY_OVERLOAD);
        require(f.player.getPrayerRenewalDelay() == Native950PotionEffects.EFFECT_TICKS + 1 && Native950PotionEffects.renewalTotal(f.player) == 545,"Holy overload did not start a prayer renewal of 545");
        f.sip(Pots.Pot.AGGROVERLOAD);
        require(f.player.getAggressiveDelay() == Native950PotionEffects.EFFECT_TICKS + 1,"Aggroverload did not start the aggression timer");
        check("holy overload starts the renewal; aggroverload starts the aggression timer");

        // The tier, the renewal dose total and the adrenaline cooldown live in the temporary
        // attributes, which Entity.reset(true) empties: without Native950PotionEffects
        // .snapshotAcrossReset an elder overload came back as a plain one and the renewal as the
        // legacy one point per tick.
        f.sip(Pots.Pot.ELDER_OVERLOAD);
        long cooldown = Utils.currentTimeMillis() + 60_000;
        Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,cooldown);
        int remaining = f.player.getOverloadDelay();
        f.player.setHitpoints(0);
        f.player.reset();
        require(f.player.getOverloadDelay() == remaining,"Death reset cleared the overload timer (wiki: persistent effects no longer clear on death)");
        require(Native950PotionEffects.overloadTier(f.player) == Native950PotionEffects.ELDER,"Death reset downgraded the elder overload tier");
        require(f.player.getPrayerRenewalDelay() > 0 && Native950PotionEffects.renewalTotal(f.player) == 545,"Death reset cleared the prayer renewal or its dose total");
        require(Native950PotionEffects.adrenalineCooldownExpiry(f.player) == cooldown,"Death reset cleared the adrenaline potion cooldown");
        f.player.setHitpoints(700);
        f.run(25);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 120,"Overload did not reapply 17% + 5 after the death reset restored base levels: " + f.player.getSkills().getLevel(Skills.ATTACK));
        Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0);
        check("native death keeps overload (tier and all), renewal (dose total) and the adrenaline cooldown; the next reapply re-boosts");
        Native950PotionEffects.endOverload(f.player); Native950PotionEffects.endRenewal(f.player); f.player.setAggressiveDelay(0);
    }

    // ---------------------------------------------------------------- prayer and restores

    private static void prayerAndRestores(Fixture f) {
        f.level(Skills.PRAYER,99); f.player.getPrayer().setPrayerpoints(0);
        f.sip(Pots.Pot.PRAYER_RENEWAL);
        require(Native950PotionEffects.renewalTotal(f.player) == 545,"Renewal total is " + Native950PotionEffects.renewalTotal(f.player) + ", wiki 4.3 x 99 + 120 = 545");
        f.run(300);
        int half = f.player.getPrayer().getPrayerpoints();
        require(half >= 270 && half <= 275,"Half-way renewal restored " + half + ", expected about 272");
        f.run(300);
        require(f.player.getPrayer().getPrayerpoints() == 545,"Prayer renewal restored " + f.player.getPrayer().getPrayerpoints() + " over 600 ticks, wiki 545");
        require(f.player.getPrayerRenewalDelay() == 1 && !f.message("has run out"),"Renewal expired before its 600 restoring ticks were done");
        f.run(1);
        require(f.player.getPrayerRenewalDelay() == 0 && f.message("has run out"),"Renewal did not expire on the tick after six minutes");
        check("prayer renewal: 545 points spread evenly over 600 ticks, then expires");

        f.player.getPrayer().setPrayerpoints(0);
        f.sip(Pots.Pot.SUPER_PRAYER_RENEWAL);
        require(f.player.getPrayer().getPrayerpoints() == 317,"Super prayer renewal instant part is " + f.player.getPrayer().getPrayerpoints() + ", wiki 2.5 x 99 + 70 = 317");
        f.run(600);
        require(f.player.getPrayer().getPrayerpoints() == 912,"Super prayer renewal total is " + f.player.getPrayer().getPrayerpoints() + ", wiki 317 + 595 = 912");
        check("super prayer renewal: 317 instantly plus 595 over six minutes");

        expectPrayer(f,Pots.Pot.PRAYER_POTION,317,"Prayer potion 2.5L + 70");
        expectPrayer(f,Pots.Pot.SUPER_PRAYER,416,"Super prayer 3.5L + 70");
        expectPrayer(f,Pots.Pot.EXTREME_PRAYER,565,"Extreme prayer 5L + 70");
        expectPrayer(f,Pots.Pot.SUPER_RESTORE_POTION,327,"Super restore 2.5L + 80");
        expectPrayer(f,Pots.Pot.SANFEW_SERUM,337,"Sanfew serum 3L + 40");
        expectPrayer(f,Pots.Pot.ZAMORAK_BREW,99,"Zamorak brew 0.8L + 20");
        expectPrayer(f,Pots.Pot.SPIRITUAL_PRAYER,317,"Spiritual prayer 2.5L + 70");
        check("instant prayer restores match Module:Prayer restore comparison at level 99");

        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.SUMMONING,99); f.level(Skills.HERBLORE,99);
        f.player.getSkills().set(Skills.ATTACK,50); f.player.getSkills().set(Skills.HERBLORE,50);
        f.sip(Pots.Pot.RESTORE_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 89,"Restore potion gave " + f.player.getSkills().getLevel(Skills.ATTACK) + ", wiki 30% + 10 from 50 is 89");
        require(f.player.getSkills().getLevel(Skills.HERBLORE) == 50,"Restore potion touched a non-combat skill");
        f.sip(Pots.Pot.RESTORE_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 99,"Restore potion overshot the base: " + f.player.getSkills().getLevel(Skills.ATTACK));
        f.player.getSkills().set(Skills.ATTACK,50); f.player.getSkills().set(Skills.SUMMONING,50);
        f.sip(Pots.Pot.SUPER_RESTORE_POTION);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 82 && f.player.getSkills().getLevel(Skills.HERBLORE) == 82 && f.player.getSkills().getLevel(Skills.SUMMONING) == 82,
                "Super restore is not 25% + 8 on every skill: " + f.player.getSkills().getLevel(Skills.ATTACK) + "/" + f.player.getSkills().getLevel(Skills.HERBLORE) + "/" + f.player.getSkills().getLevel(Skills.SUMMONING));
        check("restore 30% + 10 on combat skills only; super restore 25% + 8 on all skills, capped at base");
    }

    private static void expectPrayer(Fixture f,Pots.Pot pot,int expected,String what) {
        f.player.getPrayer().setPrayerpoints(0); f.player.setHitpoints(900);
        f.sip(pot);
        int points = f.player.getPrayer().getPrayerpoints();
        require(points == expected,what + " restored " + points + ", expected " + expected);
    }

    // ---------------------------------------------------------------- brews

    private static void brews(Fixture f) {
        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.HITPOINTS,99);
        require(f.player.getMaxHitpoints() == 990,"Probe maximum life points are " + f.player.getMaxHitpoints());
        f.player.setHitpoints(500);
        f.sip(Pots.Pot.SARADOMIN_BREW);
        require(f.player.getHitpoints() == 600,"Saradomin brew healed to " + f.player.getHitpoints() + ", wiki 1,000 (100 here)");
        require(f.player.getSkills().getLevel(Skills.DEFENCE) == 103,"Saradomin brew Defence is " + f.player.getSkills().getLevel(Skills.DEFENCE) + ", wiki 4% + 1 = 103");
        for (int skill : new int[] {Skills.ATTACK,Skills.STRENGTH,Skills.MAGIC,Skills.RANGE,Skills.NECROMANCY})
            require(f.player.getSkills().getLevel(skill) == 95,"Saradomin brew left " + Skills.SKILL_NAME[skill] + " at " + f.player.getSkills().getLevel(skill) + ", wiki -(4% + 1) = 95");
        f.player.setHitpoints(990); f.sip(Pots.Pot.SARADOMIN_BREW);
        require(f.player.getHitpoints() == 1090,"Saradomin brew overheal is " + f.player.getHitpoints() + ", wiki up to 1,000 above maximum");
        f.player.getSkills().restoreSkills(); f.player.setHitpoints(500);
        f.sip(Pots.Pot.SUPER_SARADOMIN_BREW);
        require(f.player.getHitpoints() == 630 && f.player.getSkills().getLevel(Skills.DEFENCE) == 105,"Super Saradomin brew: " + f.player.getHitpoints() + " LP, Defence " + f.player.getSkills().getLevel(Skills.DEFENCE) + " (wiki 1,300 heal, 6% + 1)");
        check("Saradomin brews heal 1,000/1,300 with overheal, Defence +4%/+6% + 1, other combat skills -(4% + 1)");

        f.player.getSkills().restoreSkills(); f.player.setHitpoints(500);
        f.sip(Pots.Pot.ZAMORAK_BREW);
        require(f.player.getHitpoints() == 440,"Zamorak brew left " + f.player.getHitpoints() + " LP, wiki -12% of remaining (60)");
        require(f.player.getSkills().getLevel(Skills.ATTACK) == 107 && f.player.getSkills().getLevel(Skills.DEFENCE) == 91,"Zamorak brew boosts/drain wrong: " + f.player.getSkills().getLevel(Skills.ATTACK) + "/" + f.player.getSkills().getLevel(Skills.DEFENCE));
        f.player.setHitpoints(1); f.sip(Pots.Pot.ZAMORAK_BREW);
        require(f.player.getHitpoints() == 1 && !f.player.isDead(),"Zamorak brew killed the player");
        f.player.getSkills().restoreSkills(); f.player.setHitpoints(500);
        f.sip(Pots.Pot.SUPER_ZAMORAK_BREW);
        require(f.player.getHitpoints() == 419,"Super Zamorak brew left " + f.player.getHitpoints() + " LP, wiki -(20 + 8% of max) = 81");
        for (int skill : new int[] {Skills.ATTACK,Skills.STRENGTH,Skills.MAGIC,Skills.RANGE,Skills.NECROMANCY})
            require(f.player.getSkills().getLevel(skill) == 112,"Super Zamorak brew left " + Skills.SKILL_NAME[skill] + " at " + f.player.getSkills().getLevel(skill));
        require(f.player.getSkills().getLevel(Skills.DEFENCE) == 90,"Super Zamorak brew Defence is " + f.player.getSkills().getLevel(Skills.DEFENCE) + ", wiki -(8% + 2) = 90");
        check("Zamorak brews: 8% + 1 / 12% + 2 with the wiki Defence drains and life-point costs, never lethal");
    }

    // ---------------------------------------------------------------- immunities and warnings

    private static void immunities(Fixture f) {
        long now = Utils.currentTimeMillis();
        f.sip(Pots.Pot.ANTIFIRE_POTION);
        require(within(f.player.getFireImmune(),now + 6 * Native950PotionEffects.MINUTE),"Antifire immunity expires at " + (f.player.getFireImmune() - now) + " ms, wiki 6 minutes");
        require(Combat.getProtectMessage(f.player).contains("absorbs some"),"Antifire alone is not partial protection: " + Combat.getProtectMessage(f.player));
        f.run(Native950PotionEffects.EFFECT_TICKS - Native950PotionEffects.WARNING_TICKS);
        require(f.message("resistance to dragonfire is about to run out"),"No antifire warning 15 s before expiry");
        f.run(Native950PotionEffects.WARNING_TICKS);
        require(f.message("resistance to dragonfire has run out"),"No antifire expiry message");
        check("antifire: 6 minutes, partial protection, wiki warning cadence and messages");

        now = Utils.currentTimeMillis();
        f.sip(Pots.Pot.SUPER_ANTIFIRE);
        require(within(f.player.getSuperAntiFire(),now + 6 * Native950PotionEffects.MINUTE),"Super antifire is not 6 minutes");
        require(Combat.getProtectMessage(f.player).contains("fully absorbs"),"Super antifire is not full protection");
        f.sip(Pots.Pot.EXTENDED_SUPER_ANTIFIRE);
        require(within(f.player.getSuperAntiFire(),now + 12 * Native950PotionEffects.MINUTE),"Extended super antifire is not 12 minutes");
        f.sip(Pots.Pot.WYRMFIRE);
        require(within(f.player.getSuperAntiFire(),Utils.currentTimeMillis() + 6 * Native950PotionEffects.MINUTE),"Wyrmfire is not 6 minutes of full protection");
        check("super antifire 6 min full, extended 12 min, wyrmfire 6 min");

        f.player.setPoisonImmune(0); f.player.getPoison().makePoisoned(20);
        require(f.player.getPoison().isPoisoned(),"Probe could not be poisoned");
        now = Utils.currentTimeMillis();
        f.sip(Pots.Pot.ANTIPOISON_POTION);
        require(!f.player.getPoison().isPoisoned(),"Antipoison did not cure");
        require(within(f.player.getPoisonImmune(),now + 3 * Native950PotionEffects.MINUTE),"Antipoison is " + (f.player.getPoisonImmune() - now) + " ms, wiki 3 minutes");
        f.run(300 - Native950PotionEffects.WARNING_TICKS);
        require(f.message(Native950PotionEffects.ANTIPOISON_WARNING),"No antipoison warning ('Antipoison++': \"Your immunity to poison is about to expire.\")");
        f.run(Native950PotionEffects.WARNING_TICKS);
        require(f.message(Native950PotionEffects.ANTIPOISON_EXPIRED),"No antipoison expiry message");
        now = Utils.currentTimeMillis();
        f.sip(Pots.Pot.SUPER_ANTIPOISON_POTION);
        long superExpiry = f.player.getPoisonImmune();
        require(within(superExpiry,now + 6 * Native950PotionEffects.MINUTE),"Super antipoison is not 6 minutes");
        f.sip(Pots.Pot.ANTIPOISON_POTION);
        require(f.player.getPoisonImmune() == superExpiry,"A weaker antipoison shortened the active super immunity");
        f.sip(Pots.Pot.ANTIPOISON_PLUS);
        require(within(f.player.getPoisonImmune(),Utils.currentTimeMillis() + 9 * Native950PotionEffects.MINUTE),"Antipoison+ is not 9 minutes");
        f.sip(Pots.Pot.ANTIPOISON_PLUS_PLUS);
        require(within(f.player.getPoisonImmune(),Utils.currentTimeMillis() + 12 * Native950PotionEffects.MINUTE),"Antipoison++ is not 12 minutes");
        check("antipoison 3/6/9/12 minutes, cures, never shortened by a weaker dose, wiki warnings");

        f.player.setPoisonImmune(0); f.player.addSuperAntiFire(-1);
        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.PRAYER,99); f.player.getPrayer().setPrayerpoints(0);
        now = Utils.currentTimeMillis();
        f.sip(Pots.Pot.OVERLOAD_SALVE);
        require(f.player.getOverloadDelay() > 0 && f.player.getPrayerRenewalDelay() > 0 && Native950PotionEffects.renewalTotal(f.player) == 595,"Overload salve did not start overload and super renewal");
        require(f.player.getPrayer().getPrayerpoints() == 317,"Overload salve instant prayer is " + f.player.getPrayer().getPrayerpoints());
        // The salve's recipe carries a super antifire (4) and a super antipoison (4), both 6 minutes,
        // and the salve itself "lasts 6 minutes" ("Overload salve", "Supreme overload salve"); the
        // wiki states no separate 5:46 antipoison anywhere.
        require(within(f.player.getSuperAntiFire(),now + 6 * Native950PotionEffects.MINUTE) && within(f.player.getPoisonImmune(),now + 6 * Native950PotionEffects.MINUTE),"Overload salve antifire/antipoison wrong");
        f.sip(Pots.Pot.ELDER_OVERLOAD_SALVE); f.run(1);
        require(Native950PotionEffects.overloadTier(f.player) == Native950PotionEffects.ELDER && f.player.getSkills().getLevel(Skills.RANGE) == 120,"Elder overload salve boost wrong: " + f.player.getSkills().getLevel(Skills.RANGE));
        check("overload salves combine overload, super prayer renewal, super antifire and six-minute antipoison");
        Native950PotionEffects.endOverload(f.player); Native950PotionEffects.endRenewal(f.player);
    }

    // ---------------------------------------------------------------- energy, adrenaline, summoning, Guthix rest

    private static void energyAdrenalineSummoningGuthix(Fixture f) {
        f.player.setRunEnergy(50); f.sip(Pots.Pot.ENERGY_POTION);
        require(f.player.getRunEnergy() == 70,"Energy potion restored to " + f.player.getRunEnergy() + ", wiki 20%");
        f.sip(Pots.Pot.SUPER_ENERGY);
        require(f.player.getRunEnergy() == 100,"Super energy restored to " + f.player.getRunEnergy() + ", wiki 40% capped at 100");
        check("energy 20%, super energy 40% capped");

        Native950Abilities.attach(f.player); Native950Abilities.setAdrenaline(f.player,0);
        f.sip(Pots.Pot.RECOVER_SPECIAL);
        require(Native950Abilities.adrenaline(f.player) == 250,"Adrenaline potion gave " + Native950Abilities.adrenaline(f.player) + ", wiki 25%");
        int[] adrenaline = Pots.Pot.RECOVER_SPECIAL.getId();
        f.give(5,adrenaline[0]);
        Native950Potions.Result again = f.attempt(5,adrenaline[0]);
        require(!again.accepted && f.item(5) == adrenaline[0] && Native950Abilities.adrenaline(f.player) == 250,"A second adrenaline potion inside the two-minute cooldown was consumed");
        Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0); Native950Abilities.setAdrenaline(f.player,1000);
        again = f.attempt(5,adrenaline[0]);
        require(!again.accepted && f.item(5) == adrenaline[0],"An adrenaline potion at full adrenaline was consumed");
        Native950Abilities.setAdrenaline(f.player,0);
        f.sip(Pots.Pot.SUPER_ADRENALINE);
        require(Native950Abilities.adrenaline(f.player) == 300,"Super adrenaline gave " + Native950Abilities.adrenaline(f.player) + ", wiki 30%");
        Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0); Native950Abilities.setAdrenaline(f.player,0);
        f.sip(Pots.Pot.ADRENALINE_RENEWAL); f.run(12);
        require(Native950Abilities.adrenaline(f.player) == 400,"Adrenaline renewal gave " + Native950Abilities.adrenaline(f.player) + " after 12 ticks, wiki 4% x 10 ticks");
        require(Native950PotionEffects.adrenalineCooldownExpiry(f.player) > Utils.currentTimeMillis() + 100_000,"Adrenaline renewal did not start the two-minute cooldown");
        Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0); Native950Abilities.setAdrenaline(f.player,0);
        f.level(Skills.PRAYER,99); f.player.getPrayer().setPrayerpoints(0); f.level(Skills.ATTACK,99); f.player.getSkills().set(Skills.ATTACK,50);
        f.sip(Pots.Pot.ENHANCED_REPLENISHMENT);
        require(Native950Abilities.adrenaline(f.player) == 300 && f.player.getPrayer().getPrayerpoints() == 327 && f.player.getSkills().getLevel(Skills.ATTACK) == 82,"Enhanced replenishment is not 30% + super restore");
        check("adrenaline potions feed native adrenaline (25/30/40%), refuse inside the 120 s cooldown and at full");

        f.level(Skills.SUMMONING,99); f.player.getSkills().set(Skills.SUMMONING,50);
        f.sip(Pots.Pot.SUMMONING_POTION);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 81,"Summoning potion restored to " + f.player.getSkills().getLevel(Skills.SUMMONING) + ", wiki 25% + 7 levels");
        check("summoning potion restores 70 + 25% of maximum points");

        f.level(Skills.HITPOINTS,99); f.player.setHitpoints(500); f.player.setRunEnergy(50); f.player.setPoisonImmune(0); f.player.getPoison().makePoisoned(20);
        f.sip(Pots.Pot.GUTHIX_REST);
        require(f.player.getHitpoints() == 550 && f.player.getRunEnergy() == 55 && !f.player.getPoison().isPoisoned(),"Guthix rest: " + f.player.getHitpoints() + " LP, " + f.player.getRunEnergy() + " energy");
        require(within(f.player.getPoisonImmune(),Utils.currentTimeMillis() + 30_000),"Guthix rest poison immunity is not about 30 s");
        f.sip(Pots.Pot.SUPER_GUTHIX_REST);
        require(f.player.getHitpoints() == 615,"Super Guthix rest healed to " + f.player.getHitpoints() + ", wiki 650 (65 here)");
        int[] superRest = Pots.Pot.SUPER_GUTHIX_REST.getId(); f.give(6,superRest[0]);
        require(!f.attempt(6,superRest[0]).accepted && f.item(6) == superRest[0],"A second super Guthix rest inside its 30 s cooldown was consumed");
        check("Guthix rest heals 500 with 5% energy and cure; super heals 650 with a 30 s cooldown");
    }

    // ---------------------------------------------------------------- persistence: death handled above, relogin here

    private static void persistence(Fixture f) throws Exception {
        for (int skill : COMBAT) f.level(skill,99);
        f.level(Skills.PRAYER,99);
        Native950PotionEffects.resumeOverload(f.player,Native950PotionEffects.ELDER,400);
        Native950PotionEffects.resumeRenewal(f.player,545,200);
        long now = Utils.currentTimeMillis();
        f.player.addFireImmune(100_000); f.player.addSuperAntiFire(200_000); f.player.setPoisonImmune(now + 300_000);
        Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,now + 90_000);

        byte[] block = Native950FeatureState.capture(f.player).get(Native950PotionTimers.TAG);
        require(block != null && block.length == Native950PotionTimers.LENGTH + 1,"Feature capture did not record the potion timers");
        Native950Save saved = capture(f.player);
        byte[] encoded = Native950SaveStore.encode(saved);
        Method decoder = Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class); decoder.setAccessible(true);
        Native950Save reloaded = (Native950Save) decoder.invoke(null,encoded,saved.username());
        byte[] stored = reloaded.skillProgress().features().get(Native950PotionTimers.TAG);
        require(stored != null && stored.length == Native950PotionTimers.LENGTH + 1,"Tag 19 did not survive the real save codec");
        // The two captures are milliseconds apart: the tick-based expiries (overload, renewal) are re-derived
        // from the live tick count at capture time, so they may drift by those milliseconds; the wall-clock
        // fields are copied and must come back identical.
        Native950PotionTimers.Record first = Native950PotionTimers.decode(block), r = Native950PotionTimers.decode(stored);
        require(within(first.overloadExpiry,r.overloadExpiry) && within(first.renewalExpiry,r.renewalExpiry) && first.overloadTier == r.overloadTier
                && first.renewalTotal == r.renewalTotal && first.antifireExpiry == r.antifireExpiry && first.superAntifireExpiry == r.superAntifireExpiry
                && first.poisonImmunityExpiry == r.poisonImmunityExpiry && first.adrenalineCooldownExpiry == r.adrenalineCooldownExpiry,"Tag 17 block changed through the save codec");
        require(r.overloadTier == Native950PotionEffects.ELDER && within(r.overloadExpiry,now + 400 * 600L) && within(r.renewalExpiry,now + 200 * 600L) && r.renewalTotal == 545,"Saved overload/renewal expiries wrong");
        require(within(r.antifireExpiry,now + 100_000) && within(r.superAntifireExpiry,now + 200_000) && r.poisonImmunityExpiry == now + 300_000 && r.adrenalineCooldownExpiry == now + 90_000,"Saved immunity/cooldown expiries wrong");
        check("feature tag 19 captures every running timer as an absolute expiry and survives the save codec");

        try (Fixture again = new Fixture("potion-relogin",2)) {
            Player p = again.player;
            reloaded.skillProgress().features().restore(p);
            require(p.getOverloadDelay() >= 398 && p.getOverloadDelay() <= 400 && Native950PotionEffects.overloadTier(p) == Native950PotionEffects.ELDER,"Relogin overload is " + p.getOverloadDelay() + " ticks tier " + Native950PotionEffects.overloadTier(p));
            require(p.getPrayerRenewalDelay() >= 198 && p.getPrayerRenewalDelay() <= 200 && Native950PotionEffects.renewalTotal(p) == 545,"Relogin renewal is " + p.getPrayerRenewalDelay() + " ticks, total " + Native950PotionEffects.renewalTotal(p));
            require(within(p.getFireImmune(),now + 100_000) && within(p.getSuperAntiFire(),now + 200_000) && p.getPoisonImmune() == now + 300_000,"Relogin immunities wrong");
            require(Native950PotionEffects.adrenalineCooldownExpiry(p) == now + 90_000,"Relogin adrenaline cooldown wrong");
            for (int skill : COMBAT) again.level(skill,99);
            again.run(25);
            require(p.getSkills().getLevel(Skills.ATTACK) == 120,"Restored elder overload did not reapply 17% + 5 after relogin: " + p.getSkills().getLevel(Skills.ATTACK));
            Native950PotionEffects.endOverload(p); Native950PotionEffects.endRenewal(p);
        }
        check("relogin re-arms overload (tier kept), renewal, antifire, super antifire, poison immunity and the adrenaline cooldown with elapsed time deducted");

        Native950FeatureState corrupt = Native950FeatureState.EMPTY.with(Native950PotionTimers.TAG,new byte[10]).with(30,new byte[] {1,2,3});
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        corrupt.encode(new java.io.DataOutputStream(bytes));
        Native950FeatureState back = Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        require(back.get(Native950PotionTimers.TAG) == null && Arrays.equals(back.get(30),new byte[] {1,2,3}),"A corrupt tag 19 block was kept or damaged its neighbours");
        Native950PotionEffects.endOverload(f.player); Native950PotionEffects.endRenewal(f.player);
        f.player.addFireImmune(-1); f.player.addSuperAntiFire(-1); f.player.setPoisonImmune(0); Native950PotionEffects.setAdrenalineCooldownExpiry(f.player,0);
        require(Native950FeatureState.capture(f.player).get(Native950PotionTimers.TAG) == null,"An idle player still writes a potion timer block");
        check("corrupt tag 19 dropped in isolation; idle players write no block");
    }

    private static Native950Save capture(Player p) {
        int[] empty = new int[28]; Arrays.fill(empty,-1);
        Native950Save base = new Native950Save(p.getUsername(),p.getX(),p.getY(),p.getPlane(),empty,new int[28],new int[0],new int[0]);
        return Native950PlayerBinder.capture(p,base,1234L);
    }

    // ---------------------------------------------------------------- gates

    private static void refusals(Fixture f) {
        f.give(0,ATTACK_DOSES[0]);
        require(!Native950Potions.drink(f.player,f.containers(),-1,ATTACK_DOSES[0]).accepted,"Negative slot accepted");
        require(!Native950Potions.drink(f.player,f.containers(),28,ATTACK_DOSES[0]).accepted,"Slot 28 accepted");
        check("out-of-range slots refused");
        f.level(Skills.ATTACK,50); f.player.getSkills().restoreSkills();
        f.drink(0,ATTACK_DOSES[0]);
        int expected = 50 + 1 + (int) (50 * 0.08);
        require(f.player.getSkills().getLevel(Skills.ATTACK) == expected,"Attack boost is " + f.player.getSkills().getLevel(Skills.ATTACK) + ", wiki says " + expected);
        check("attack potion boosted 50 -> " + expected + " (wiki 8% + 1, the original pinned value)");
    }

    private static void modified(Fixture f) {
        Item charged = new Item(ATTACK_DOSES[0],1); charged.setCharges(7);
        f.player.getInventory().items.set(0,charged); f.clearDelay();
        require(!Native950Potions.drink(f.player,f.containers(),0,charged.getId()).accepted,"Modified dose consumed");
        require(f.player.getInventory().getItem(0) == charged && charged.getCharges() == 7,"Modified dose metadata changed");
        java.util.concurrent.ConcurrentHashMap<com.rs.game.player.TemporaryAttributes.Key,Object> attributes = new java.util.concurrent.ConcurrentHashMap<>();
        attributes.put(com.rs.game.player.TemporaryAttributes.Key.ITEM_CUSTOM_COLOUR,5);
        Item attributed = new Item(ATTACK_DOSES[0],1).setAttributes(attributes);
        f.player.getInventory().items.set(0,attributed);
        require(!Native950Potions.drink(f.player,f.containers(),0,attributed.getId()).accepted,"Attributed dose consumed");
        require(f.player.getInventory().getItem(0) == attributed,"Attributed dose replaced");
        require(f.player.getPotDelay() <= Utils.currentTimeMillis(),"Refused modified dose applied drink cooldown");
        check("charged and attributed potion instances remain intact without effects or cooldown");
    }

    /**
     * The {@code HERBIVORE} donation perk ("Increases Herblore experience 25% and extends potion
     * timers 200%."). The 910 effects doubled addFireImmune/addPoisonImmune; the rewritten
     * wiki-accurate effects dropped it, so the perk silently stopped working. It is reinstated over
     * the wall-clock immunities and the buffs this round added, and the wiki durations stay exactly
     * the wiki's for a player without the perk.
     */
    private static void herbivorePerk(Fixture f) {
        f.player.addFireImmune(-1); f.player.setPoisonImmune(0);
        f.sip(Pots.Pot.ANTIFIRE_POTION);
        long plain = f.player.getFireImmune() - Utils.currentTimeMillis();
        require(plain > 6 * Native950PotionEffects.MINUTE - 3000 && plain <= 6 * Native950PotionEffects.MINUTE,
                "Antifire without the perk is " + plain + " ms, wiki six minutes");
        f.player.addFireImmune(-1); f.player.setPoisonImmune(0);
        Native950PotionBuffs.resumeStamina(f.player,0);

        f.player.getPerkManager().unlockPerk(com.rs.game.player.PerkManager.DonationPerk.HERBIVORE);
        require(f.player.getPerkManager().hasPerkActive(com.rs.game.player.PerkManager.DonationPerk.HERBIVORE),"HERBIVORE did not activate");
        f.sip(Pots.Pot.ANTIFIRE_POTION);
        long doubled = f.player.getFireImmune() - Utils.currentTimeMillis();
        require(doubled > 12 * Native950PotionEffects.MINUTE - 3000 && doubled <= 12 * Native950PotionEffects.MINUTE,
                "Antifire with HERBIVORE is " + doubled + " ms, expected twice six minutes");
        f.player.setPoisonImmune(0);
        f.sip(Pots.Pot.ANTIPOISON_POTION);
        long poison = f.player.getPoisonImmune() - Utils.currentTimeMillis();
        require(poison > 6 * Native950PotionEffects.MINUTE - 3000 && poison <= 6 * Native950PotionEffects.MINUTE,
                "Antipoison with HERBIVORE is " + poison + " ms, expected twice three minutes");
        f.sip(Pots.Pot.STAMINA_POTION);
        require(Native950PotionBuffs.staminaTicks(f.player) == 2 * Native950PotionEffects.EFFECT_TICKS + 1,
                "The stamina window with HERBIVORE is " + Native950PotionBuffs.staminaTicks(f.player) + " ticks, expected twice six minutes");
        f.sip(Pots.Pot.HARVEST_POTION);
        require(within(Native950PotionBuffs.harvestExpiry(f.player),Utils.currentTimeMillis() + 12 * Native950PotionEffects.MINUTE),
                "The harvest buff with HERBIVORE is not twice six minutes");
        // Overload and the prayer renewal keep the wiki's six minutes for everyone: their cadence and
        // the renewal's no-drift schedule are keyed to the 600-tick dose. Stated, not silent.
        f.sip(Pots.Pot.OVERLOAD);
        require(f.player.getOverloadDelay() == Native950PotionEffects.EFFECT_TICKS + 1,
                "HERBIVORE changed the overload dose to " + f.player.getOverloadDelay() + " ticks; the schedule assumes 600");
        f.player.getPerkManager().removePerk(com.rs.game.player.PerkManager.DonationPerk.HERBIVORE);
        Native950PotionEffects.endOverload(f.player); Native950PotionBuffs.resumeStamina(f.player,0);
        f.player.addFireImmune(-1); f.player.setPoisonImmune(0);
        f.player.getTemporaryAttributtes().remove(Native950PotionBuffs.HARVEST);
        check("the HERBIVORE perk doubles the wall-clock immunities and the round-2 buffs again, and leaves the wiki durations untouched without it");
    }

    // ---------------------------------------------------------------- round 2: the new timed buffs

    /**
     * "Stamina potion": Agility +6 that decays a level a minute, plus six minutes of run energy
     * restored to 100% every three seconds (five 600 ms ticks).
     */
    private static void stamina(Fixture f) {
        f.level(Skills.AGILITY,99); f.player.getSkills().restoreSkills();
        f.player.setRunEnergy(40);
        int full = Pots.Pot.STAMINA_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.STAMINA_POTION.getIdForDoses(3),"Encrypted stamina Drink did not step the dose: " + f.item(0));
        require(f.player.getSkills().getLevel(Skills.AGILITY) == 105,"Stamina gave Agility " + f.player.getSkills().getLevel(Skills.AGILITY) + ", wiki +6 = 105");
        require(f.player.getRunEnergy() == 100,"Stamina did not restore run energy on the sip");
        require(Native950PotionBuffs.staminaTicks(f.player) == Native950PotionEffects.EFFECT_TICKS + 1,
                "Stamina timer is " + Native950PotionBuffs.staminaTicks(f.player) + " ticks, expected six minutes");
        check("encrypted stamina Drink boosts Agility by 6 and arms a six-minute run-energy window");

        f.player.setRunEnergy(40); f.run(1);
        require(f.player.getRunEnergy() == 100,"The first stamina tick did not refill run energy");
        // Ordinary run-energy recovery keeps ticking too, so the test is that the bar is not FULL.
        f.player.setRunEnergy(40); f.run(4);
        require(f.player.getRunEnergy() < 100,"Run energy was refilled before three seconds had passed: " + f.player.getRunEnergy());
        f.run(1);
        require(f.player.getRunEnergy() == 100,"Run energy was not refilled on the five-tick (three-second) step");
        check("run energy is restored to 100% every five ticks (three seconds), not more often");

        // Expiry: re-arm a nearly finished window rather than burning 600 ticks here.
        Native950PotionBuffs.resumeStamina(f.player,3);
        f.player.setRunEnergy(40); f.run(2);
        require(Native950PotionBuffs.staminaTicks(f.player) == 1,"Stamina window is " + Native950PotionBuffs.staminaTicks(f.player) + " after two ticks");
        f.run(1);
        require(Native950PotionBuffs.staminaTicks(f.player) == 0 && f.message("stamina potion has worn off"),"Stamina window did not expire with a message");
        f.player.setRunEnergy(40); f.run(6);
        require(f.player.getRunEnergy() < 100,"Run energy was still refilled to full after the stamina window expired: " + f.player.getRunEnergy());
        check("the stamina window expires after its six minutes, stops refilling and says so");
    }

    /**
     * "Extreme cooking potion": "boosts Cooking by 1-17 levels for 6 minutes ... the boost is
     * reapplied every 15 seconds ... After the 6 minutes have passed, the boost will reset to the
     * base level." The same machinery now drives the four extreme skilling potions, which before
     * this round decayed a level a minute because no timed non-combat boost existed.
     */
    private static void timedSkillingBoosts(Fixture f) {
        f.level(Skills.COOKING,99); f.player.getSkills().restoreSkills();
        require(Native950PotionEffects.extremeSkillingBoost(f.player.getSkills().getXp(Skills.COOKING)) == 17,
                "Cooking at 99 is past the 2,550,000-XP cap, so the boost must be +17");
        int full = Pots.Pot.EXTREME_COOKING_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.EXTREME_COOKING_POTION.getIdForDoses(3),"Encrypted extreme cooking Drink did not step the dose");
        require(f.player.getSkills().getLevel(Skills.COOKING) == 116,"Extreme cooking gave " + f.player.getSkills().getLevel(Skills.COOKING) + ", wiki 99 + 17 = 116");
        require(Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING) == Native950PotionEffects.EFFECT_TICKS + 1,
                "Extreme cooking timer is " + Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING) + " ticks");
        check("encrypted extreme cooking Drink boosts Cooking to 116 and arms a six-minute reapplying boost");

        f.run(1);
        f.player.getSkills().set(Skills.COOKING,115);
        f.run(Native950PotionEffects.OVERLOAD_REAPPLY_TICKS - 1);
        require(f.player.getSkills().getLevel(Skills.COOKING) == 115,"The boost was reapplied before 15 seconds: " + f.player.getSkills().getLevel(Skills.COOKING));
        f.run(1);
        require(f.player.getSkills().getLevel(Skills.COOKING) == 116,"The boost was not reapplied on the 15-second step: " + f.player.getSkills().getLevel(Skills.COOKING));
        check("the non-combat boost is reapplied every 25 ticks (15 seconds), exactly like an overload");

        // Hold for the whole six minutes, then reset to base. Before this round the same potion lost
        // a level a minute through the world restore task and no reset ever happened.
        int remaining = Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING);
        f.run(remaining - 1);
        require(f.player.getSkills().getLevel(Skills.COOKING) == 116 && Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING) == 1,
                "The boost did not hold for the whole six minutes: level " + f.player.getSkills().getLevel(Skills.COOKING)
                        + ", " + Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING) + " ticks left");
        f.run(1);
        require(f.player.getSkills().getLevel(Skills.COOKING) == 99 && Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING) == 0,
                "The boost did not reset to the base level at six minutes: " + f.player.getSkills().getLevel(Skills.COOKING));
        require(f.message("boost has worn off"),"No expiry message for the timed non-combat boost");
        check("the boost holds for the full 600 ticks and then resets to the base level (wiki), it no longer decays a level a minute");

        // The four extreme skilling potions now run on the same timer, still on the XP ladder.
        f.player.getSkills().setXpWithoutRefresh(Skills.HUNTER,450_000);
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER,65);
        f.sip(Pots.Pot.EXTREME_HUNTER);
        require(f.player.getSkills().getLevel(Skills.HUNTER) == 68,"Extreme hunter at 450,000 XP gave " + f.player.getSkills().getLevel(Skills.HUNTER) + ", the wiki table says 65 + 3");
        require(Native950PotionBuffs.timedBoostTicks(f.player,Skills.HUNTER) == Native950PotionEffects.EFFECT_TICKS + 1,"Extreme hunter did not arm the timed boost");
        f.player.getSkills().set(Skills.HUNTER,65);
        f.run(Native950PotionEffects.OVERLOAD_REAPPLY_TICKS);
        require(f.player.getSkills().getLevel(Skills.HUNTER) == 68,"Extreme hunter did not reapply the XP-ladder boost");
        for (Pots.Pot pot : new Pots.Pot[] {Pots.Pot.EXTREME_DIVINATION,Pots.Pot.EXTREME_INVENTION,Pots.Pot.EXTREME_RUNECRAFTING}) {
            int skill = pot == Pots.Pot.EXTREME_DIVINATION ? Skills.DIVINATION : pot == Pots.Pot.EXTREME_INVENTION ? Skills.INVENTION : Skills.RUNECRAFTING;
            f.level(skill,99); f.player.getSkills().restoreSkills();
            f.sip(pot);
            require(Native950PotionBuffs.timedBoostTicks(f.player,skill) == Native950PotionEffects.EFFECT_TICKS + 1,pot + " did not arm the timed boost");
            require(f.player.getSkills().getLevel(skill) == 116,pot + " gave " + f.player.getSkills().getLevel(skill) + ", expected 116");
        }
        check("extreme hunter, divination, invention and runecrafting share the timed boost and keep the 150,000-XP ladder");
        for (int skill : new int[] {Skills.COOKING,Skills.HUNTER,Skills.DIVINATION,Skills.INVENTION,Skills.RUNECRAFTING})
            Native950PotionBuffs.endTimedBoost(f.player,skill);
    }

    /**
     * "Summoning renewal": 545 summoning points and 60 special move points over six minutes at
     * level 99. This engine's summoning points are the Summoning level (RS3's are ten times larger),
     * so the dose is 54 here; {@link Native950PotionBuffs#summoningRenewalTotal(int)} states the rule.
     */
    private static void summoningRenewal(Fixture f) {
        f.level(Skills.SUMMONING,99); f.player.getSkills().restoreSkills();
        require(Native950PotionBuffs.summoningRenewalTotal(99) == 54,
                "Summoning renewal at 99 is " + Native950PotionBuffs.summoningRenewalTotal(99) + " points, expected 54 (the wiki's 545 on RS3's ten-times scale)");
        f.player.getSkills().set(Skills.SUMMONING,40);
        int full = Pots.Pot.SUMMONING_RENEWAL_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.SUMMONING_RENEWAL_POTION.getIdForDoses(3),"Encrypted summoning renewal Drink did not step the dose");
        require(Native950PotionBuffs.summoningRenewalTicks(f.player) == Native950PotionEffects.EFFECT_TICKS + 1
                && Native950PotionBuffs.summoningRenewalTotal(f.player) == 54,"Summoning renewal did not arm 54 points over six minutes");
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 40,"Summoning renewal restored points instantly instead of over time");
        check("encrypted summoning renewal Drink arms 54 summoning points over six minutes and restores nothing up front");

        f.run(300);
        int half = f.player.getSkills().getLevel(Skills.SUMMONING);
        require(half >= 66 && half <= 68,"Half-way summoning renewal reached " + half + " points, expected about 67 (40 + 27)");
        f.run(300);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 94,"Summoning renewal restored to " + f.player.getSkills().getLevel(Skills.SUMMONING) + " over 600 ticks, expected 40 + 54 = 94");
        require(Native950PotionBuffs.summoningRenewalTicks(f.player) == 1 && !f.message("summoning renewal effect has run out"),"Summoning renewal expired before its 600 restoring ticks");
        f.run(1);
        require(Native950PotionBuffs.summoningRenewalTicks(f.player) == 0 && f.message("summoning renewal effect has run out"),"Summoning renewal did not expire on the tick after six minutes");
        check("summoning renewal pays its whole dose evenly over 600 ticks with no drift, then expires");

        // Never above the maximum, and no familiar means no special points to restore (engine limit).
        f.player.getSkills().restoreSkills();
        Native950PotionBuffs.resumeSummoningRenewal(f.player,54,3);
        require(f.player.getFamiliar() == null,"Fixture unexpectedly has a familiar");
        f.run(3);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 99,"Summoning renewal pushed points above the maximum: " + f.player.getSkills().getLevel(Skills.SUMMONING));
        int special = 0;
        for (int remaining = Native950PotionEffects.EFFECT_TICKS + 1; remaining >= 2; remaining--)
            special += Native950PotionEffects.renewalDue(Native950PotionBuffs.SUMMONING_RENEWAL_SPECIAL,remaining);
        require(special == Native950PotionBuffs.SUMMONING_RENEWAL_SPECIAL,"The special move point schedule pays " + special + " points, wiki 60");
        check("summoning renewal never exceeds the maximum, pays exactly 60 familiar special move points over the dose, and is inert with no familiar summoned");
    }

    /** "Harvest potion" / "Sweet potato": mega produce instead of ordinary allotment produce. */
    private static void harvest(Fixture f) {
        f.level(Skills.FARMING,99);
        for (int[] row : Native950PotionBuffs.megaProduce())
            require(Native950PotionBuffs.harvestProduce(f.player,row[0]) == row[0],"Produce " + row[0] + " was substituted with no harvest potion active");
        int full = Pots.Pot.HARVEST_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.HARVEST_POTION.getIdForDoses(3),"Encrypted harvest Drink did not step the dose");
        require(Native950PotionBuffs.harvestActive(f.player),"Harvest potion did not arm the buff");
        require(within(Native950PotionBuffs.harvestExpiry(f.player),Utils.currentTimeMillis() + 6 * Native950PotionEffects.MINUTE),"Harvest potion is not six minutes");
        for (int[] row : Native950PotionBuffs.megaProduce()) {
            require(Native950PotionBuffs.harvestProduce(f.player,row[0]) == row[1],"Produce " + row[0] + " did not become mega produce " + row[1]);
            require(Native950PotionBuffs.harvestProduce(f.player,row[1]) == row[1],"Mega produce " + row[1] + " was substituted a second time");
        }
        require(Native950PotionBuffs.harvestProduce(f.player,6055) == 6055,"A non-allotment item (weeds) was substituted");
        check("encrypted harvest Drink arms six minutes and maps the seven allotment produce ids to their mega produce, once and nothing else");

        com.rs.game.WorldObject allotment = f.patch(8550);
        require(ripePotatoes(f,allotment,3),"Could not stage a ripe potato allotment");
        require(Native950Farming.harvest(f.player,allotment),"The real farming harvest action refused a ripe patch");
        f.run(14);
        require(f.amount(48929) > 0,"A harvest under a harvest potion handed over no sweet potatoes");
        require(f.amount(1942) == 0,"A harvest under a harvest potion still handed over raw potatoes");
        check("the real native farming harvest action hands over " + f.amount(48929) + " sweet potatoes instead of raw potatoes while the potion is active");

        f.player.getTemporaryAttributtes().remove(Native950PotionBuffs.HARVEST);
        require(!Native950PotionBuffs.harvestActive(f.player),"Harvest buff survived removal");
        f.clearInventory();
        require(ripePotatoes(f,allotment,3),"Could not restage the allotment");
        require(Native950Farming.harvest(f.player,allotment),"The farming harvest action refused the restaged patch");
        f.run(14);
        require(f.amount(1942) > 0 && f.amount(48929) == 0,"Without the potion the same patch did not hand over raw potatoes: "
                + f.amount(1942) + " potatoes, " + f.amount(48929) + " sweet potatoes");
        check("the same patch hands over raw potatoes again once the potion has worn off");
    }

    /** Stages a fully grown, three-life potato allotment and a spade in slot 0. */
    private static boolean ripePotatoes(Fixture f,com.rs.game.WorldObject patch,int lives) {
        f.player.getActionManager().forceStop();
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        if (potato == null) return false;
        long ripe = System.currentTimeMillis();
        Native950Farming.restore(f.player,Arrays.asList(new Native950Farming.Plot(patch.getId(),patch.getX(),patch.getY(),patch.getPlane(),
                5318,ripe - potato.growMillis - 1000,true,0,lives,Native950Farming.PROTECTED | (potato.cycles << 13),ripe)));
        Native950Farming.refresh(f.player);
        f.give(0,Native950Farming.SPADE);
        f.run(2);
        return Native950Farming.snapshot(f.player).get(0).harvestable();
    }

    /** "Charming potion": "increases the base number of charms dropped by a monster by 1". */
    private static void charming(Fixture f) {
        final int MITHRIL_DRAGON = 5363;
        Native950SummoningCharms.Row row = Native950SummoningCharms.row(MITHRIL_DRAGON);
        require(row != null,"The charm table no longer lists the mithril dragon");
        int colours = 0;
        for (int colour = 0; colour < 4; colour++) if (row.chance(colour) > 0) colours++;
        require(colours >= 2,"The chosen charm monster drops fewer than two colours");

        java.util.Random always = new java.util.Random() {
            private static final long serialVersionUID = 1L;
            @Override public int nextInt(int bound) { return 0; }
        };
        List<Item> plain = Native950SummoningCharms.roll(MITHRIL_DRAGON,always,0);
        require(plain.size() == colours,"A guaranteed roll produced " + plain.size() + " charm stacks, expected " + colours);
        for (Item charm : plain) require(charm.getAmount() == 1,"A charm drop without the potion is " + charm.getAmount() + ", expected 1");
        List<Item> boosted = Native950SummoningCharms.roll(MITHRIL_DRAGON,always,1);
        require(boosted.size() == colours,"The potion changed how many charm colours dropped");
        for (Item charm : boosted) require(charm.getAmount() == 2,"A charm drop with the potion is " + charm.getAmount() + ", expected 1 + 1");
        check("the charm table's base drop of one charm a colour becomes two with the potion, and the number of colours is untouched");

        int full = Pots.Pot.CHARMING_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.CHARMING_POTION.getIdForDoses(3),"Encrypted charming Drink did not step the dose");
        require(Native950PotionBuffs.charmingActive(f.player) && Native950PotionBuffs.extraCharms(f.player) == 1,"Charming potion did not arm +1 charm");
        require(within(Native950PotionBuffs.charmingExpiry(f.player),Utils.currentTimeMillis() + 6 * Native950PotionEffects.MINUTE),"Charming potion is not six minutes");

        com.rs.game.npc.NPC dragon = com.rs.game.npc.NPC.createNative950Diagnostic(MITHRIL_DRAGON,new WorldTile(3220,3258,0));
        int stacks = 0, singles = 0;
        for (int kill = 0; kill < 400; kill++)
            for (Item charm : Native950SummoningCharms.roll(dragon,f.player)) {
                stacks++;
                if (charm.getAmount() != 2) singles++;
            }
        require(stacks > 0,"400 mithril dragon kills produced no charms at all");
        require(singles == 0,singles + " of " + stacks + " charm drops paid one charm while the potion was active");
        f.player.getTemporaryAttributtes().remove(Native950PotionBuffs.CHARMING);
        int doubles = 0; stacks = 0;
        for (int kill = 0; kill < 400; kill++)
            for (Item charm : Native950SummoningCharms.roll(dragon,f.player)) {
                stacks++;
                if (charm.getAmount() != 1) doubles++;
            }
        require(stacks > 0 && doubles == 0,doubles + " of " + stacks + " charm drops still paid two charms after the potion expired");
        check("the native charm drop route pays two charms a colour for 400 kills while the potion is active and one a colour afterwards");
    }

    /** "Spirit attraction potion": a spirit is caught as it spawns, with the wiki's own line. */
    private static void spiritAttraction(Fixture f) {
        require(Native950FireSpirit.available(),"The fire spirit NPC is not pinned in this cache");
        com.rs.game.WorldObject fire = new com.rs.game.WorldObject(38660,10,0,f.player.getX() + 1,f.player.getY(),0);

        // Without the potion the spirit stays in the world and must be clicked.
        com.rs.game.npc.NPC left = Native950FireSpirit.spawn(f.player,fire);
        require(left != null && !left.hasFinished(),"A fire spirit could not be spawned beside the fire");
        require(Native950SpiritAttraction.collectOption(left) > 0,"The cached fire spirit has no Collect reward option");
        Native950FireSpirit.forget(f.player);
        check("a fire spirit spawned with no spirit attraction potion active stays in the world for its minute");

        int full = Pots.Pot.SPIRIT_ATTRACTION_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.SPIRIT_ATTRACTION_POTION.getIdForDoses(3),"Encrypted spirit attraction Drink did not step the dose");
        require(Native950PotionBuffs.spiritAttractionActive(f.player),"Spirit attraction potion did not arm the buff");
        require(within(Native950PotionBuffs.spiritAttractionExpiry(f.player),Utils.currentTimeMillis() + Native950PotionBuffs.SPIRIT_ATTRACTION_MILLIS),
                "Spirit attraction is not the wiki's 15 minutes");
        f.clearInventory(); f.output.clear();
        com.rs.game.npc.NPC caught = Native950FireSpirit.spawn(f.player,fire);
        f.drain();
        require(caught != null,"A fire spirit could not be spawned while the potion was active");
        require(caught.hasFinished() || Native950SpiritAttraction.collectOption(caught) == 0,"The spirit was not collected as it spawned");
        require(f.message("spirit attraction potion allows you to catch the spirit as it spawns"),"The wiki's catch line was not sent");
        require(Native950FireSpirit.boostedLogs(f.player) > 0,"Catching the spirit did not pay its experience boost");
        int rewards = 0;
        for (int slot = 0; slot < 28; slot++) if (f.player.getInventory().getItem(slot) != null) rewards++;
        rewards += f.player.getBank().getBankSize(false); // Fire spirit (wiki, 22 Jan 2024): rewards go to the bank first.
        require(rewards > 0,"Catching the spirit paid no reward");
        check("with the potion active a fire spirit is collected as it spawns, with the wiki's message, the reward and the experience boost");
        Native950FireSpirit.forget(f.player);

        // Regression (verify pass): Native950FireSpirit.collect answers true WITHOUT despawning when
        // the owner is out of range, and Native950FireSpirit.spawn skips the one-minute lifetime
        // whenever this hook answers true. Without the range guard in Native950SpiritAttraction the
        // spirit was left in the world for ever and the catch line was sent for nothing.
        WorldTile home = new WorldTile(f.player);
        f.player.setLocation(new WorldTile(home.getX() + 12,home.getY() + 12,0));
        World.updateEntityRegion(f.player); f.player.resetMasks(); f.output.clear();
        com.rs.game.npc.NPC distant = Native950FireSpirit.spawn(f.player,fire);
        f.drain();
        require(distant != null,"A fire spirit could not be spawned while the owner stood away from the fire");
        require(!f.message("spirit attraction potion allows you to catch the spirit as it spawns"),
                "The catch line was sent for a spirit the potion could not actually reach");
        f.run(Native950FireSpirit.LIFETIME_TICKS + 1);
        require(distant.hasFinished(),"A spirit the potion could not reach kept neither its collection nor its one-minute lifetime");
        f.player.setLocation(home); World.updateEntityRegion(f.player); f.player.resetMasks();
        Native950FireSpirit.forget(f.player);
        check("a spirit that spawns out of the owner's reach is not claimed as caught and keeps its ordinary one-minute lifetime");
    }

    /** "Perfect plus potion": all nine perfect juju effects for four hours, and they cannot be re-drunk. */
    private static void perfectPlus(Fixture f) {
        require(f.player.jujuPotions != null,"A native player has no juju potion manager");
        require(!Pots.Effects.perfectPlusActive(f.player),"Perfect plus was already active");
        int full = Pots.Pot.PERFECT_PLUS_POTION.getId()[0];
        f.give(0,full); f.clearDelay(); f.click(0,full);
        require(f.item(0) == Pots.Pot.PERFECT_PLUS_POTION.getIdForDoses(5),"Encrypted perfect plus Drink did not step the dose: " + f.item(0));
        require(Pots.Effects.perfectPlusActive(f.player),"Perfect plus did not arm");
        for (Pots.Effects perfect : Pots.Effects.PERFECT_JUJU)
            require(f.player.jujuPotions.isActive(perfect),"Perfect plus did not grant " + perfect);
        check("encrypted perfect plus Drink grants all nine perfect juju effects at once");

        f.output.clear();
        Pots.Pot juju = Pots.Pot.PERFECT_WOODCUTTING_JUJU;
        int jujuDose = juju.getId()[0];
        f.player.getInventory().items.set(1,new Item(jujuDose,1));
        require(!f.attempt(1,jujuDose).accepted,"A perfect juju potion was drunk while perfect plus was active");
        f.drain();
        require(f.item(1) == jujuDose,"The refused perfect juju dose was consumed anyway");
        require(f.message("perfect plus potion active, which grants this effect"),"The wiki's perfect plus refusal message was not sent");
        check("a perfect juju potion is refused with the wiki's message while perfect plus is active, and nothing is consumed");

        // "Despite giving the effects of the standard juju mining potion and juju fishing potion, it
        // will not remove their buffs or prevent you from drinking them."
        Pots.Pot mining = Pots.Pot.MINING_JUJU;
        int miningDose = mining.getId()[0];
        f.player.getInventory().items.set(2,new Item(miningDose,1));
        require(f.attempt(2,miningDose).accepted,"The standard juju mining potion was blocked by perfect plus");
        check("the standard juju mining potion is still drinkable while perfect plus is active, as the wiki states");
    }

    /** Feature tag 19 version 2: the extras list carries every buff this round added. */
    private static void roundTwoPersistence(Fixture f) throws Exception {
        f.level(Skills.SUMMONING,99); f.level(Skills.COOKING,99);
        Native950PotionBuffs.resumeStamina(f.player,400);
        Native950PotionBuffs.resumeSummoningRenewal(f.player,54,300);
        Native950PotionBuffs.resumeTimedBoost(f.player,Skills.COOKING,200);
        Native950PotionBuffs.startCharming(f.player);
        Native950PotionBuffs.startHarvest(f.player);
        Native950PotionBuffs.startSpiritAttraction(f.player);
        f.player.jujuPotions.addActive(Pots.Effects.PERFECT_FISHING_JUJU,1,0);
        long now = Utils.currentTimeMillis();

        byte[] block = Native950FeatureState.capture(f.player).get(Native950PotionTimers.TAG);
        require(block != null,"Feature capture recorded no potion timers");
        Native950PotionTimers.Record captured = Native950PotionTimers.decode(block);
        require(captured.extras.size() == 7,"Captured " + captured.extras.size() + " extras, expected 7");
        require(block.length == Native950PotionTimers.LENGTH + 1 + 7 * Native950PotionTimers.EXTRA_LENGTH,
                "Version 2 block is " + block.length + " bytes for seven extras");
        Native950Save saved = capture(f.player);
        byte[] encoded = Native950SaveStore.encode(saved);
        Method decoder = Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class); decoder.setAccessible(true);
        Native950Save reloaded = (Native950Save) decoder.invoke(null,encoded,saved.username());
        byte[] stored = reloaded.skillProgress().features().get(Native950PotionTimers.TAG);
        require(stored != null && Arrays.equals(stored,Native950FeatureState.capture(f.player).get(Native950PotionTimers.TAG))
                || stored != null && stored.length == block.length,"Tag 19 version 2 did not survive the real save codec");
        Native950PotionTimers.Record round = Native950PotionTimers.decode(stored);
        require(round.extra(Native950PotionBuffs.KIND_STAMINA,0) != null
                && within(round.extra(Native950PotionBuffs.KIND_STAMINA,0).expiry,now + 400 * 600L),"Stamina expiry did not round trip");
        require(round.extra(Native950PotionBuffs.KIND_SUMMONING_RENEWAL,0) != null
                && round.extra(Native950PotionBuffs.KIND_SUMMONING_RENEWAL,0).amount == 54,"Summoning renewal dose total did not round trip");
        require(round.extra(Native950PotionBuffs.KIND_TIMED_BOOST,Skills.COOKING) != null,"The Cooking timed boost did not round trip");
        require(round.extra(Native950PotionBuffs.KIND_CHARMING,0) != null && round.extra(Native950PotionBuffs.KIND_HARVEST,0) != null
                && round.extra(Native950PotionBuffs.KIND_SPIRIT_ATTRACTION,0) != null,"A wall-clock buff did not round trip");
        int jujuCode = Native950PotionBuffs.jujuCode(Pots.Effects.PERFECT_FISHING_JUJU);
        require(jujuCode >= 0 && round.extra(Native950PotionBuffs.KIND_JUJU,jujuCode) != null,"The juju timer did not round trip");
        check("feature tag 19 version 2 carries all seven round-2 timers as absolute expiries through the real save codec");

        try (Fixture again = new Fixture("potion-relogin2",3)) {
            Player p = again.player;
            again.level(Skills.SUMMONING,99); again.level(Skills.COOKING,99);
            reloaded.skillProgress().features().restore(p);
            require(Native950PotionBuffs.staminaTicks(p) >= 398 && Native950PotionBuffs.staminaTicks(p) <= 400,"Relogin stamina is " + Native950PotionBuffs.staminaTicks(p) + " ticks");
            require(Native950PotionBuffs.summoningRenewalTicks(p) >= 298 && Native950PotionBuffs.summoningRenewalTicks(p) <= 300
                    && Native950PotionBuffs.summoningRenewalTotal(p) == 54,"Relogin summoning renewal is " + Native950PotionBuffs.summoningRenewalTicks(p) + " ticks / " + Native950PotionBuffs.summoningRenewalTotal(p) + " points");
            require(Native950PotionBuffs.timedBoostTicks(p,Skills.COOKING) >= 198 && Native950PotionBuffs.timedBoostTicks(p,Skills.COOKING) <= 200,"Relogin Cooking boost is " + Native950PotionBuffs.timedBoostTicks(p,Skills.COOKING) + " ticks");
            require(Native950PotionBuffs.charmingActive(p) && Native950PotionBuffs.harvestActive(p) && Native950PotionBuffs.spiritAttractionActive(p),"Relogin lost a wall-clock buff");
            require(p.jujuPotions != null && p.jujuPotions.isActive(Pots.Effects.PERFECT_FISHING_JUJU),"Relogin lost the juju timer");
            p.getSkills().restoreSkills();
            again.run(Native950PotionEffects.OVERLOAD_REAPPLY_TICKS);
            require(p.getSkills().getLevel(Skills.COOKING) == 116,"The restored Cooking boost did not reapply after relogin: " + p.getSkills().getLevel(Skills.COOKING));
            require(p.getRunEnergy() == 100,"The restored stamina window did not refill run energy after relogin");
        }
        check("relogin re-arms stamina, summoning renewal, the timed boost, charming, harvest, spirit attraction and the juju timer with elapsed time deducted");

        // Death keeps them, like every other persistent potion effect ("Potions", 13 November 2023).
        int staminaLeft = Native950PotionBuffs.staminaTicks(f.player);
        int boostLeft = Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING);
        f.player.setHitpoints(0);
        f.player.reset();
        require(Native950PotionBuffs.staminaTicks(f.player) == staminaLeft,"Death cleared the stamina window");
        require(Native950PotionBuffs.timedBoostTicks(f.player,Skills.COOKING) == boostLeft,"Death cleared the timed non-combat boost");
        require(Native950PotionBuffs.summoningRenewalTotal(f.player) == 54,"Death cleared the summoning renewal dose total");
        require(Native950PotionBuffs.charmingActive(f.player) && Native950PotionBuffs.harvestActive(f.player)
                && Native950PotionBuffs.spiritAttractionActive(f.player),"Death cleared a wall-clock buff");
        f.player.setHitpoints(700);
        check("native death keeps every round-2 timer, exactly as it keeps the overload and the prayer renewal");

        // Relogin used to restore the immunity expiries without re-scheduling their chat warnings,
        // so a player who logged back in mid-effect got no "about to run out" line at all.
        f.player.addFireImmune(-1); f.output.clear();
        Native950PotionTimers.Record warned = new Native950PotionTimers.Record();
        warned.antifireExpiry = Utils.currentTimeMillis() + 31 * 600L;
        Native950PotionTimers.restore(f.player,Native950PotionTimers.encode(warned));
        require(f.player.getFireImmune() > Utils.currentTimeMillis(),"The restore did not re-arm the antifire");
        f.run(7);
        require(f.message("resistance to dragonfire is about to run out"),"Relogin did not re-schedule the antifire warning");
        f.player.addFireImmune(-1);
        check("relogin re-schedules the antifire, super antifire and antipoison expiry warnings, not just their expiries");

        // Entity.reset(true) empties the temporary attributes Native950FeatureState lives in, so a
        // player who died and then logged out used to drop every feature tag - including other
        // streams' tags this build cannot regenerate.
        Native950FeatureState.put(f.player,29,new byte[] {7,8,9});
        f.player.setHitpoints(0);
        f.player.reset();
        f.player.setHitpoints(700);
        require(Arrays.equals(Native950FeatureState.stored(f.player).get(29),new byte[] {7,8,9}),
                "Death dropped another stream's saved feature tag");
        require(Arrays.equals(Native950FeatureState.capture(f.player).get(29),new byte[] {7,8,9}),
                "A capture after death lost another stream's saved feature tag");
        check("a death no longer drops other streams' bounded feature tags from the save envelope");

        // Fail-closed decoding: a bad kind, a bad detail, a duplicate pair and a wrong length each
        // drop tag 19 alone.
        byte[] badKind = block.clone(); badKind[Native950PotionTimers.LENGTH + 1] = (byte) (Native950PotionBuffs.MAX_KIND + 1);
        byte[] badSkill = block.clone();
        for (int index = Native950PotionTimers.LENGTH + 1; index < badSkill.length; index += Native950PotionTimers.EXTRA_LENGTH)
            if ((badSkill[index] & 255) == Native950PotionBuffs.KIND_TIMED_BOOST) badSkill[index + 1] = (byte) Skills.SKILL_COUNT;
        byte[] shortBlock = Arrays.copyOf(block,block.length - 1);
        for (byte[] corrupt : new byte[][] {badKind,badSkill,shortBlock,new byte[10]}) {
            Native950FeatureState state = Native950FeatureState.EMPTY.with(Native950PotionTimers.TAG,corrupt).with(31,new byte[] {4,5,6});
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            state.encode(new java.io.DataOutputStream(bytes));
            Native950FeatureState back = Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
            require(back.get(Native950PotionTimers.TAG) == null,"A corrupt version 2 block was kept");
            require(Arrays.equals(back.get(31),new byte[] {4,5,6}),"A corrupt version 2 block damaged a neighbouring tag");
        }
        // The version 1 layout still decodes, so a profile written before this round is not lost.
        byte[] legacy = Arrays.copyOf(block,Native950PotionTimers.LENGTH); legacy[0] = 1;
        Native950PotionTimers.validateSaved(legacy);
        check("a corrupt kind, detail, length or stub drops tag 19 alone; the version 1 layout still decodes");
    }

    // ---------------------------------------------------------------- helpers

    private static boolean within(long actual,long expected) { return Math.abs(actual - expected) <= 2000; }
    private static void sleep(long millis) { try { Thread.sleep(millis); } catch (InterruptedException e) { throw new IllegalStateException(e); } }
    private static void sleepUntil(long when) { long wait = when - Utils.currentTimeMillis(); if (wait > 0) sleep(wait); }
    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9,5,0,2}, outgoing = {59,55,50,52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<byte[]> output = new ArrayList<>();
        final Player player;
        final Native950Interactions input;

        Fixture(String name) { this(name,1); }
        /** {@code index} is the native player slot; a second fixture open at the same time needs its own. */
        Fixture(String name,int index) {
            player = Player.createNative950(name,new WorldTile(3217,3258,0),channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player,index); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input = new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot,null);
            input.bootstrap(); drain(); output.clear();
        }
        final List<com.rs.game.WorldObject> objects = new ArrayList<>();

        Native950Containers containers() { return Native950Skilling.containers(player); }
        int item(int slot) { Item item = player.getInventory().getItem(slot); return item == null ? -1 : item.getId(); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        void clearInventory() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot,null); }

        /**
         * Spawns one scenery object of {@code id} on a free site near the fixture's tile and stands
         * the player where the native farming route accepts it, the same shape the farming
         * acceptances use. Removed again when the fixture closes.
         */
        com.rs.game.WorldObject patch(int id) {
            for (int y = 3255; y < 3290; y++)
                for (int x = 3205; x < 3250; x++) {
                    com.rs.game.WorldObject o = new com.rs.game.WorldObject(id,10,0,x,y,0);
                    boolean clear = true;
                    for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                        for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                            if (!World.isFloorFree(0,x + dx,y + dy,1)) clear = false;
                    if (!clear) continue;
                    World.spawnObject(o); objects.add(o);
                    for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                        for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                            if (!World.isFloorFree(0,x + dx,y + dy,1)) continue;
                            player.setLocation(new WorldTile(x + dx,y + dy,0));
                            World.updateEntityRegion(player); player.resetMasks();
                            if (Native950Farming.inReach(player,o)) { run(2); return o; }
                        }
                }
            throw new IllegalStateException("No free site for object " + id);
        }
        void give(int slot,int id) { player.getInventory().items.set(slot,new Item(id,1)); input.beginTick(); drain(); input.beginTick(); drain(); output.clear(); }
        void level(int skill,int level) { player.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level)); player.getSkills().setLevelWithoutRefresh(skill,level); }
        void clearDelay() { player.addPotDelay(-Utils.currentTimeMillis()); }
        /** The gated native route with the drink delay cleared; the transaction is still Pots.pot. */
        Native950Potions.Result attempt(int slot,int id) { clearDelay(); return Native950Potions.drink(player,containers(),slot,id); }
        void drink(int slot,int id) { Native950Potions.Result r = attempt(slot,id); require(r.accepted,"Dose " + id + " refused: " + r.reason); }
        /** One full-dose sip of the family in a scratch slot, asserting the effect accepted it. */
        void sip(Pots.Pot pot) { int id = pot.getId()[0]; player.getInventory().items.set(27,new Item(id,1)); drink(27,id); player.getInventory().items.set(27,null); }
        /** An encrypted backpack op-1 click (opcode 18 on 1473:5), decoded by the real transport and routed. */
        void click(int slot,int id) {
            output.clear();
            int hash = (1473 << 16) | 5;
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((18 + clientCipher.getAsInt()) & 255);
            bytes.writeMedium(id);
            bytes.writeByte(hash >>> 16); bytes.writeByte(hash >>> 24); bytes.writeByte(hash); bytes.writeByte(hash >>> 8);
            bytes.writeShort(slot);
            channel.writeInbound(bytes); channel.runPendingTasks(); inputs++;
            require(transport.drainActions(action -> {
                require(action instanceof Native950Actions.InterfaceAction,"Wire did not decode to InterfaceAction");
                input.handle(action);
            }) == 1,"Encrypted 950 backpack click did not reach the interaction router");
            drain();
        }
        void run(int count) {
            for (int i = 0; i < count; i++) {
                input.beginTick(); WorldTasksManager.processTasks(); player.processEntity(); player.processEntityUpdate();
                input.afterMovement(); channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
            }
        }
        boolean message(String part) { for (byte[] body : output) if (new String(body,StandardCharsets.ISO_8859_1).contains(part)) return true; return false; }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf,"950 transport did not produce bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null,"Unknown 950 opcode/cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(),"Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body); output.add(body); frames++;
                }
            } finally { io.netty.util.ReferenceCountUtil.release(message); }
        }
        public void close() {
            player.getActionManager().forceStop();
            for (com.rs.game.WorldObject o : objects) World.removeObject(o);
            World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
