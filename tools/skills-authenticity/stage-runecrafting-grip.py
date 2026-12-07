from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/runecrafting-grip-stage'
stage.mkdir(exist_ok=True)
p=base/'Native950RunecraftingMasterwork.java'
s=p.read_bytes().decode('latin1')
start=s.index('    private static void chooseStaffUse(')
end=s.index('\n    static int level(',start)
s=s[:start]+'''    private static void chooseStaffUse(Player p, WorldObject object) {
        Native950RunecraftingGripUi.choose(p, object);
    }
'''.replace('\n','\r\n')+s[end:]
old='''        return p.getActionManager().setAction(new Repeat(object, false));'''
new='''        return startGrips(p, object, p.getInventory().getAmountOf(INERT_STAFF) / GRIP_STAVES);
    }

    static boolean startGrips(Player p, WorldObject object, int amount) {
        if (amount < 1 || amount > p.getInventory().getAmountOf(INERT_STAFF) / GRIP_STAVES
                || level(p, Skills.RUNECRAFTING) < 110) return false;
        return p.getActionManager().setAction(new Repeat(object, false, amount));'''.replace('\n','\r\n')
assert old in s;s=s.replace(old,new,1)
old='''        Repeat(WorldObject object, boolean brick) { this.object = object; this.brick = brick; }'''
new='''        int remaining;
        Repeat(WorldObject object, boolean brick) { this(object, brick, Integer.MAX_VALUE); }
        Repeat(WorldObject object, boolean brick, int remaining) { this.object = object; this.brick = brick; this.remaining = remaining; }'''.replace('\n','\r\n')
assert old in s;s=s.replace(old,new,1)
old='''            xp(p, Skills.RUNECRAFTING, brick ? BRICK_XP : 1);'''
assert old in s;s=s.replace(old,old+'\r\n            remaining--;',1)
old='''            if (!carries(p, inputs(p))) { if (brick'''
assert old in s;s=s.replace(old,'''            if (remaining <= 0 || !carries(p, inputs(p))) { if (brick''',1)
old='''        private boolean environment(Player p) { return !stopped && steady(p, origin, controller) && altarHere(p, object); }'''
new='''        private boolean environment(Player p) { return !stopped && steady(p, origin, controller) && altarHere(p, object)
                && (brick || level(p, Skills.RUNECRAFTING) >= 110 && com.rs.game.World.getObjectWithType(object, object.getType()) == object); }'''.replace('\n','\r\n')
assert old in s;s=s.replace(old,new,1)
old='''            if (!Native950Skilling.exchange(p, inputs(p), new Item[]{new Item(product, 1)})) { p.sendMessage("You do not have enough space in your backpack."); return -1; }'''
new='''            boolean completed = brick ? Native950Skilling.exchange(p, inputs(p), new Item[]{new Item(product, 1)})
                    : Native950QuestExchange.exchange(p, inputs(p), new Item[]{new Item(product, 1)},
                        (java.util.function.IntSupplier) () -> remaining, () -> environment(p) && p.getActionManager().getAction() == this, () -> {});
            if (!completed) { if (p.getActionManager().getAction() != this) return 0; return -1; }'''.replace('\n','\r\n')
assert old in s;s=s.replace(old,new,1)
(stage/p.name).write_bytes(s.encode('latin1'))
print(stage/p.name)
