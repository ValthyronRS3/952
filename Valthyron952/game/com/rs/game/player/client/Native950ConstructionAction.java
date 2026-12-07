package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One Construction production loop with the two mechanics the plain production action does not model:
 * the level-gated build-speed milestones (Construction training#Method overview) and nail bending
 * (Nails#Construction use). Everything else - refusal checks, atomic exchange, XP, cancellation - stays
 * on the shared {@link Native950ProductionAction} and {@link Native950Skilling} boundary.
 */
public class Native950ConstructionAction extends Native950ProductionAction {
    private final Native950ConstructionTables.Row row;
    /** Consecutive bends carried across completions; the 11th use in a row is a guaranteed success. */
    private int consecutiveBends;

    public Native950ConstructionAction(Native950ConstructionTables.Row row, int repetitions) {
        super(row.recipe, repetitions);
        this.row = row;
        this.left = repetitions;
    }

    public Native950ConstructionAction(Native950ConstructionTables.Row row,int repetitions,WorldObject station){this(row,repetitions);this.station=station;}

    /** Pieces still to build (the base class keeps its own count private). */
    private int left;
    /** Planks the current piece takes from the plank box (set by {@link #effective}). */
    private int boxed;
    private int proficient;
    private boolean portableSaved;
    private WorldObject station;

    /**
     * SKILLS11P2: the plank box at the furniture workbench (RS3 wiki "Plank box": "When constructing with the plank box
     * in the backpack, planks stored inside it will automatically be used without them needing to be withdrawn ... If the
     * player has both a filled plank box and planks in the backpack, the planks in their backpack will be used first").
     * The piece's recipe with the missing planks covered by the box, or the recipe itself.
     */
    Native950Production.Recipe effective(Player player) {
        boxed = 0;
        if (row.family != Native950ConstructionTables.Family.FURNITURE || row.plank <= 0) return recipe;
        long need = 0;
        for (Item in : recipe.consumed()) if (in.getId() == row.plank) need += in.getAmount();
        int loose = held(player, row.plank);
        if (need <= 0 || loose >= need || loose + Native950ConstructionPlankBox.held(player, row.plank) < need) return recipe;
        Native950Production.Recipe without = recipe.without(row.plank);
        if (without == recipe) return recipe;
        boxed = (int) (need - loose);
        return loose > 0 ? without.withExtraInput(new Item(row.plank, loose)) : without;
    }

    @Override public boolean start(Player player) {
        String refusal = Native950ConstructionMaterials.refusal(player, row, effectiveLevel(player));
        if (refusal != null) { player.sendMessage(refusal); return false; }
        if (!environment(player)) return false;
        setActionDelay(player, 1); return true;
    }
    @Override public boolean process(Player player) {
        if (left < 1 || !environment(player)) return false;
        String reason = Native950ConstructionMaterials.refusal(player, row, effectiveLevel(player));
        if (reason != null && !reported && Native950Production.Recipe.ready(player)) { player.sendMessage(reason); reported = true; }
        return reason == null;
    }

    /**
     * Merge round 2: this branch used to return the intended cadence verbatim and assert
     * {@code spacing == delay + 1} in its own acceptance, and its report claimed Cooking, Smithing
     * and Fletching did the same. They do not - all three already return T-1, and
     * {@code tools/Native950TickConventionProbe} measured that as the true convention, so a build
     * here was one tick slower than retail. {@link Native950Skilling#cadence} is now the one rule.
     */
    @Override protected int delay(Player player) {
        int ticks = Native950ConstructionTables.delay(row, player.getSkills().getLevel(recipe.skill));
        if (row.family == Native950ConstructionTables.Family.PLANK) ticks = Native950ConstructionCape.plankTicks(player, ticks); // SKILLS11P2: master cape, planks in 1 tick
        return Native950Skilling.cadence(ticks);
    }

    /**
     * The crystal saw and sculpting chisel raise the level requirement for furniture only, never the
     * build speed and never the experience (RS3 wiki, Furniture workbench). Plank, refined-plank,
     * frame and masonry processing is unboosted.
     */
    @Override protected int effectiveLevel(Player player) {
        int level = player.getSkills().getLevel(recipe.skill);
        return row.family == Native950ConstructionTables.Family.FURNITURE
                ? level + Native950ConstructionTables.hiddenBoost(player) : level;
    }

    /**
     * Retail rolls a stat_random for every nail fitted; a bent nail is destroyed and another is drawn.
     * Modelled as: pre-roll the bends for this piece, then consume (needed + bent) nails of the selected
     * grade in the same atomic exchange as the planks. Nothing is consumed and no XP is granted unless
     * the whole exchange succeeds - a deliberately slightly-kinder reading of retail, which destroys the
     * nails it has already drawn before stopping. Stated in reports/construction.md.
     */
    /**
     * SKILLS11 construction: the constructor's outfit (+1% per piece, +1% set) and an equipped sculpting chisel (+1%)
     * add their share of the piece's base experience (RS3 wiki "Constructor's outfit", "Sculpting chisel").
     */
    @Override protected boolean complete(Player player) {
        if (!completeBase(player)) return false;
        if (row.itemId == 62387) Native950LeaguesGlobal.demonicThrone(player);
        // SKILLS11P2: Construction cape - 5% (master 7%) to save one plank per piece at the furniture workbench.
        if (row.family == Native950ConstructionTables.Family.FURNITURE && row.plank > 0 && Native950ConstructionCape.savesPlank(player)
                && Native950Skilling.giveItem(player, row.plank, 1)) player.sendMessage(Native950ConstructionCape.SAVE_MESSAGE);
        if(portableSaved)player.sendMessage("The portable workbench saves you a plank.");
        int percent = Native950ConstructionOutfit.percent(player)+(Native950ConstructionProteans.bonus(player,station)?10:0);
        if (percent > 0 && recipe.xp > 0) player.getSkills().addXp(recipe.skill, recipe.xp * percent / 100.0);
        if (recipe.xp > 0) player.getSkills().addXp(recipe.skill, Native950CraftingPerks.experienceBonus(player, recipe.xp));
        if (proficient > 0) {
            Native950ConstructionProficiency.retained(player, row.plank, proficient);
            Native950CraftingPerks.savedMaterial(player);
        }
        return true;
    }

    private boolean completeBase(Player player) {
        proficient = 0; portableSaved=false;
        if (Native950ConstructionMaterials.plank(row) < 0) {
            boolean done = completePiece(player, recipe);
            if (done) left--;
            return done;
        }
        if (Native950ConstructionMaterials.refusal(player, row, effectiveLevel(player)) != null) return false;
        Native950ConstructionMaterials.Piece piece = new Native950ConstructionMaterials.Piece(player, row);
        Item[] inputs = piece.inputs;
        int bends = 0;
        for (int i = 0; i < inputs.length; i++) if (Native950ConstructionTables.isNail(inputs[i].getId())) {
            bends = rollBends(player, inputs[i].getId(), inputs[i].getAmount());
            if (bends > 0) inputs[i] = new Item(inputs[i].getId(), inputs[i].getAmount() + bends);
            if (held(player, inputs[i].getId()) < inputs[i].getAmount()) {
                player.sendMessage("You don't have enough nails left."); reported = true; return false;
            }
        }
        int saved = row.family != Native950ConstructionTables.Family.FURNITURE ? 0
                : Native950ConstructionProficiency.saved(player, piece.plank, Native950ConstructionMaterials.required(row),
                    Native950CraftingPerks.savingChance(player, Native950ConstructionProficiency.probability(piece.plank)));
        portableSaved=row.family==Native950ConstructionTables.Family.FURNITURE&&piece.plank>0&&saved<Native950ConstructionMaterials.required(row)&&Native950ConstructionProteans.saved(player,station);
        if (!Native950ConstructionMaterials.exchange(player, piece, inputs, saved+(portableSaved?1:0), effectiveLevel(player))) return false;
        if (bends > 0) player.sendMessage("You accidentally bend a nail.");
        if (recipe.xp > 0) { player.getSkills().addXp(recipe.skill, recipe.xp); Native950SkillingPets.experience(player, recipe.skill, recipe.xp); }
        left--; proficient = saved;
        return true;
    }
    private boolean completePiece(Player player, Native950Production.Recipe recipe) {
        if (!row.usesNails()) return recipe.complete(player, effectiveLevel(player));
        Item[] consumed = recipe.consumed(player);
        int slot = -1;
        for (int i = 0; i < consumed.length; i++)
            if (Native950ConstructionTables.isNail(consumed[i].getId())) slot = i;
        if (slot < 0) return super.complete(player);
        int grade = consumed[slot].getId(), needed = consumed[slot].getAmount();
        int bends = rollBends(player, grade, needed);
        if (bends > 0) consumed[slot] = new Item(grade, needed + bends);
        if (held(player, grade) < needed + bends) {
            player.sendMessage("You don't have enough nails left.");
            reported = true;
            return false;
        }
        Item[] produced = recipe.produced();
        if (!Native950Skilling.canExchange(player, consumed, produced)
                || !Native950Skilling.exchange(player, consumed, produced)) return false;
        if (bends > 0) player.sendMessage("You accidentally bend a nail.");
        if (recipe.xp > 0) {player.getSkills().addXp(recipe.skill, recipe.xp);Native950SkillingPets.experience(player,recipe.skill,recipe.xp);}
        return true;
    }

    /** Bends incurred while fitting {@code needed} nails of this grade at the player's current level. */
    private int rollBends(Player player, int grade, int needed) {
        int success = Native950ConstructionTables.nailSuccess(player.getSkills().getLevel(recipe.skill), grade);
        if (success <= 0) return 0;
        int bends = 0;
        for (int fitted = 0; fitted < needed; ) {
            if (consecutiveBends >= Native950ConstructionTables.MAX_CONSECUTIVE_BENDS
                    || ThreadLocalRandom.current().nextInt(256) < success) {
                consecutiveBends = 0;
                fitted++;
            } else {
                consecutiveBends++;
                if (++bends > needed * (Native950ConstructionTables.MAX_CONSECUTIVE_BENDS + 1)) break;
            }
        }
        return bends;
    }

    private static int held(Player player, int id) {
        return player.getInventory().items.getNumberOf(id);
    }
}
