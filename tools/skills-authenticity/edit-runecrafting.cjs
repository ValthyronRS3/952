const fs = require('fs');
const path = require('path');
const root = path.resolve(__dirname, '../../Valthyron952/game/com/rs/game/player/client');
function edit(name, fn) {
  const file = path.join(root, name + '.java');
  const original = fs.readFileSync(file, 'latin1');
  const nl = original.includes('\r\n') ? '\r\n' : '\n';
  let text = original.replace(/\r\n/g, '\n');
  const replace = (before, after) => {
    if (!text.includes(before)) throw new Error(name + ': missing ' + before.slice(0, 100));
    text = text.replace(before, after);
  };
  fn(replace);
  fs.writeFileSync(file, text.replace(/\n/g, nl), 'latin1');
}
edit('Native950Powerbursts', replace => replace(
`    static int sorcery(Player p, int output) {
        if (output <= 0 || !active(p, Kind.SORCERY)) return output;
        state(p).until[Kind.SORCERY.ordinal()] = 0; // "dissipates immediately after the player crafts any runes"
        return output * 2;
    }`,
`    static int sorcery(Player p, int output) {
        int result = sorceryPreview(p, output);
        if (result != output) sorceryCrafted(p);
        return result;
    }
    /** Plan the inventory exchange without spending the one-craft effect on a refused craft. */
    static int sorceryPreview(Player p, int output) {
        return output > 0 && active(p, Kind.SORCERY) ? Math.multiplyExact(output, 2) : output;
    }
    static void sorceryCrafted(Player p) {
        state(p).until[Kind.SORCERY.ordinal()] = 0;
    }`));
edit('Native950RunecraftingProgress', replace => {
  replace('    static int gloveEssence(Player p, int rune, int essence) {',
`    static int gloveEssencePreview(Player p, int rune, int essence) {
        Item hands = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS);
        if (hands == null || essence <= 0) return 0;
        for (int i = 0; i < GLOVE_RUNES.length; i++)
            if (GLOVE_RUNES[i][0] == hands.getId() && GLOVE_RUNES[i][1] == rune)
                return Math.min(essence, 1000 - readAll(p)[7 + i]);
        return 0;
    }
    static int gloveEssence(Player p, int rune, int essence) {`);
  replace(`    static int animaBonus(Player p, int rune, int units, Native950BossRandom random) {
        int stone = animaStone(rune); if (stone < 0 || units <= 0) return 0;
        int stones = Math.min(units, p.getInventory().getAmountOf(stone));
        if (stones > 0) p.getInventory().deleteItem(stone, stones);
        int extra = stones * 2, perk = 0;
        if (Native950SkillcapePerks.runecrafting(p)) for (int i = stones; i < units; i++) if (random.chance(CAPE_ANIMA_CHANCE)) perk++;
        if (perk > 0) p.sendMessage("<col=3cb71e>Your skillcape perk triggers and acts as an anima stone.</col>");
        return extra + perk * 2;
    }`,
`    /** Stones and their extra runes belong to the same exchange as the essence. */
    static final class Anima {
        final int stone, stones, rune, extra, cape;
        Anima(int stone, int stones, int rune, int cape) {
            this.stone = stone; this.stones = stones; this.rune = rune; this.cape = cape;
            extra = Math.multiplyExact(stones + cape, 2);
        }
        void ingredients(java.util.List<Item> into) { if (stones > 0) into.add(new Item(stone, stones)); }
        Item[] outputs(Item[] base) {
            if (extra == 0) return base;
            java.util.List<Item> out = new java.util.ArrayList<>(); boolean merged = false;
            for (Item item : base) {
                if (item.getId() == rune && !merged) {
                    out.add(new Item(rune, Math.addExact(item.getAmount(), extra))); merged = true;
                } else out.add(item);
            }
            if (!merged) out.add(new Item(rune, extra));
            return out.toArray(new Item[0]);
        }
        void completed(Player p) {
            if (cape > 0) p.sendMessage("<col=3cb71e>Your skillcape perk triggers and acts as an anima stone.</col>");
        }
    }
    static Anima animaPlan(Player p, int rune, int units, Native950BossRandom random) {
        int stone = animaStone(rune);
        int stones = stone < 0 || units <= 0 ? 0 : Math.min(units, p.getInventory().getAmountOf(stone));
        int cape = 0;
        if (stone >= 0 && Native950SkillcapePerks.runecrafting(p))
            for (int i = stones; i < units; i++) if (random.chance(CAPE_ANIMA_CHANCE)) cape++;
        return new Anima(stone, stones, rune, cape);
    }
    static int animaBonus(Player p, int rune, int units, Native950BossRandom random) {
        Anima plan = animaPlan(p, rune, units, random);
        if (plan.stones > 0 && !Native950Skilling.consumeItem(p, plan.stone, plan.stones)) return 0;
        plan.completed(p); return plan.extra;
    }`);
});
edit('Native950InventionToolPerks', replace => {
  replace('    public static int polishRunes(Player p, Item tool, int rune) {',
`    public static int polishRunes(Player p, Item tool, int rune) { return polishRunes(p, tool, rune, true); }
    static int polishRunes(Player p, Item tool, int rune, boolean announce) {`);
  replace('        p.sendMessage("Your Polishing perk upgrades the crafted resource.");',
          '        if (announce) p.sendMessage("Your Polishing perk upgrades the crafted resource.");');
});
edit('Native950InventionSkillDevices', replace => replace(
`    public static Item[] runecraft(Player p, Item[] produced, double baseXp) {
        Item tool = tool(p, Skills.RUNECRAFTING);
        if (tool == null || produced == null || produced.length != 1 || produced[0] == null) return produced;
        Native950ChargePack.spendSeconds(p, tool, tool.getId() == CRYSTAL_BINDING_ROD ? 21 : 10.5);
        Native950InventionExperience.skilling(p, tool, Skills.RUNECRAFTING, baseXp);
        Native950InventionToolPerks.prosper(p, tool, Skills.RUNECRAFTING);
        int rune = produced[0].getId(), count = produced[0].getAmount();
        if (tool.getId() == CRYSTAL_BINDING_ROD) count = (int) Math.floor(count * 1.05);
        if (roll(p, tool, Native950InventionPerks.WILD_RUNES, 0.01)) {
            p.sendFilteredMessage("Your Wild Runes perk channels the Ourania Altar, providing you a random assortment of runes!");
            return Native950RunecraftingOurania.roll(count);
        }
        int polished = Native950InventionToolPerks.polishRunes(p, tool, rune);
        return new Item[]{new Item(polished, count)};
    }`,
`    public static Item[] runecraft(Player p, Item[] produced, double baseXp) {
        RunecraftPlan plan = planRunecraft(p, produced, baseXp);
        plan.completed(p); return plan.produced;
    }
    /** Planning is side-effect free: a full backpack must not drain a rod, award item XP or roll a clue. */
    static final class RunecraftPlan {
        final Item tool; final Item[] produced; final double baseXp; final boolean wild, polished;
        private boolean committed;
        RunecraftPlan(Item tool, Item[] produced, double baseXp, boolean wild, boolean polished) {
            this.tool = tool; this.produced = produced; this.baseXp = baseXp; this.wild = wild; this.polished = polished;
        }
        void completed(Player p) {
            if (committed || tool == null) return;
            committed = true;
            Native950ChargePack.spendSeconds(p, tool, tool.getId() == CRYSTAL_BINDING_ROD ? 21 : 10.5);
            Native950InventionExperience.skilling(p, tool, Skills.RUNECRAFTING, baseXp);
            Native950InventionToolPerks.prosper(p, tool, Skills.RUNECRAFTING);
            if (wild) p.sendFilteredMessage("Your Wild Runes perk channels the Ourania Altar, providing you a random assortment of runes!");
            if (polished) p.sendMessage("Your Polishing perk upgrades the crafted resource.");
        }
    }
    static RunecraftPlan planRunecraft(Player p, Item[] produced, double baseXp) {
        Item tool = tool(p, Skills.RUNECRAFTING);
        if (tool == null || produced == null || produced.length != 1 || produced[0] == null)
            return new RunecraftPlan(null, produced, baseXp, false, false);
        int rune = produced[0].getId(), count = produced[0].getAmount();
        if (tool.getId() == CRYSTAL_BINDING_ROD) count = (int) Math.floor(count * 1.05);
        if (roll(p, tool, Native950InventionPerks.WILD_RUNES, 0.01))
            return new RunecraftPlan(tool, Native950RunecraftingOurania.roll(count), baseXp, true, false);
        int polished = Native950InventionToolPerks.polishRunes(p, tool, rune, false);
        return new RunecraftPlan(tool, new Item[]{new Item(polished, count)}, baseXp, false, polished != rune);
    }`));
edit('Native950Runecrafting', replace => {
  replace('Native950Powerbursts.sorcery(p,data.output', 'Native950Powerbursts.sorceryPreview(p,data.output');
  replace('Native950RunecraftingProgress.gloveEssence(p,data.rune,used)', 'Native950RunecraftingProgress.gloveEssencePreview(p,data.rune,used)');
  replace(`   if(!armadyl&&!data.randomOutput())produced=Native950InventionSkillDevices.runecraft(p,produced,xp); // BIG8P2 invention: binding rod charge/item XP, Wild Runes, Polishing, crystal rod yield
   xp*=savvyMultiplier(p);`,
`   Native950InventionSkillDevices.RunecraftPlan rod=null;
   if(!armadyl&&!data.randomOutput()){rod=Native950InventionSkillDevices.planRunecraft(p,produced,data.xp()*used);produced=rod.produced;}
   Native950RunecraftingProgress.Anima anima=null;
   if(!data.randomOutput()){
    anima=Native950RunecraftingProgress.animaPlan(p,armadyl?ARMADYL_RUNE:data.rune,used,Native950BossRandom.live());
    anima.ingredients(ingredients);produced=anima.outputs(produced);
   }
   xp*=savvyMultiplier(p);`);
  replace(`   if(!armadyl&&!data.randomOutput()){`, `   if(!armadyl&&!data.randomOutput()){`); // exact-match guard
  replace(`   if(!data.randomOutput()){int rune=armadyl?ARMADYL_RUNE:data.rune;int extra=Native950RunecraftingProgress.animaBonus(p,rune,used,Native950BossRandom.live());
    if(extra>0&&Native950Skilling.giveItem(p,rune,extra))produced=new Item[]{new Item(rune,produced[0].getAmount()+extra)};}`,
`   if(!armadyl&&!data.randomOutput()){
    Native950Powerbursts.sorceryCrafted(p);Native950RunecraftingProgress.gloveEssence(p,data.rune,used);
   }
   if(rod!=null)rod.completed(p);
   if(anima!=null)anima.completed(p);`);
});
edit('Native950RunecraftingNecrotic', replace => {
  replace('Native950Powerbursts.sorcery(p, altar.output', 'Native950Powerbursts.sorceryPreview(p, altar.output');
  replace(`            boolean exchanged = bag > 0 ? Native950Skilling.exchange(p, new Item[]{new Item(IMPURE_ESSENCE, bag)}, new Item[]{produced}) : Native950Skilling.giveItems(p, new Item[]{produced});`,
`            Native950RunecraftingProgress.Anima anima = Native950RunecraftingProgress.animaPlan(p, altar.rune, used, Native950BossRandom.live());
            java.util.List<Item> ingredients = new java.util.ArrayList<>();
            if (bag > 0) ingredients.add(new Item(IMPURE_ESSENCE, bag));
            anima.ingredients(ingredients);
            produced = anima.outputs(new Item[]{produced})[0];
            boolean exchanged = Native950Skilling.exchange(p, ingredients.toArray(new Item[0]), new Item[]{produced});`);
  replace(`            int extra = Native950RunecraftingProgress.animaBonus(p, altar.rune, used, Native950BossRandom.live());
            if (extra > 0 && Native950Skilling.giveItem(p, altar.rune, extra)) produced = new Item(altar.rune, produced.getAmount() + extra);`,
`            Native950Powerbursts.sorceryCrafted(p); anima.completed(p);`);
});
edit('Native950RunecraftingSoul', replace => {
  replace(`        if (!Native950Skilling.giveItems(p, new Item[]{new Item(SOUL_RUNE, runes)})) {`,
`        Native950RunecraftingProgress.Anima anima = Native950RunecraftingProgress.animaPlan(p, SOUL_RUNE, charges, Native950BossRandom.live());
        java.util.List<Item> ingredients = new java.util.ArrayList<>(); anima.ingredients(ingredients);
        Item[] produced = anima.outputs(new Item[]{new Item(SOUL_RUNE, runes)});
        if (!Native950Skilling.exchange(p, ingredients.toArray(new Item[0]), produced)) {`);
  replace(`        int extra = Native950RunecraftingProgress.animaBonus(p, SOUL_RUNE, charges, Native950BossRandom.live());
        if (extra > 0 && Native950Skilling.giveItem(p, SOUL_RUNE, extra)) runes += extra;`,
`        runes = produced[0].getAmount(); anima.completed(p);`);
});
console.log('Updated seven Runecrafting/Invention transaction files.');
