from pathlib import Path
p=Path('game/com/rs/game/player/client/Native950DndHerbyWerby.java')
s=p.read_text(encoding='latin1')
a=s.index('    boolean buy(Player p, Offer o) {')
b=s.index('    static Step pages(',a)
s=s[:a]+'''    boolean buy(Player p, Offer o) {
        if (!Native950HerbloreBag.live(p)) return false;
        Native950HerbloreBag.State state = Native950HerbloreBag.state(p);
        if (!state.valid) { p.sendMessage("Your saved reward state is unavailable."); return false; }
        if (o.unique && owned(p, o) || o == Offer.BAG && Native950QuestExchange.owns(p, HERB_BAG)) { p.sendMessage("You already own that."); return false; }
        if (o == Offer.BAG_UPGRADE && !owned(p, Offer.BAG)) { p.sendMessage("You must own the herb bag before purchasing this."); return false; }
        Object controller = p.getControlerManager().getControler();
        io.netty.channel.Channel channel = p.getRealChannel(); WorldTile origin = new WorldTile(p);
        List<Integer> slots = new ArrayList<>(), ids = new ArrayList<>(), amounts = new ArrayList<>(); int needed = o.cost;
        for (int slot = 0; slot < 28 && needed > 0; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null || item.getId() != POTENT_HERBS || !Native950ItemState.capture(item).isEmpty()) continue;
            int take = Math.min(needed, item.getAmount()); slots.add(slot); ids.add(POTENT_HERBS); amounts.add(take); needed -= take;
        }
        if (needed > 0) { p.sendMessage("You need " + o.cost + " potent herbs in your backpack for that."); return false; }
        Item[] output = o.item > 0 ? new Item[]{new Item(o.item)} : new Item[0];
        Native950Containers.EquipmentChange change = Native950Skilling.containers(p).prepareItemExchange(ints(slots), ints(ids), ints(amounts), output);
        if (change.result.moved == 0) { p.sendMessage("You don't have enough inventory space."); return false; }
        for (int amount : amounts) if (!p.getControlerManager().canDeleteInventoryItem(POTENT_HERBS, amount)) return false;
        if (o.item > 0 && !p.getControlerManager().canAddInventoryItem(o.item, 1)) return false;
        if (!Native950HerbloreBag.live(p) || controller != p.getControlerManager().getControler() || channel != p.getRealChannel()
                || !origin.matches(p) || !state.unchanged(p) || o == Offer.BAG && Native950QuestExchange.owns(p, HERB_BAG)) return false;
        if (o.unique) state.values.put("herby.bought." + o.name(), 1L);
        Native950FeatureState.stored(p).with(Native950Dnd.TAG, state.encode());
        if (change.commit().moved == 0) return false;
        Native950HerbloreBag.save(p, state);
        p.sendMessage(o == Offer.BAG_UPGRADE ? "Your herb bag can now hold 100 of each grimy herb." : "You buy " + (o.item > 0 ? Native950Dnd.itemName(o.item) : o.name) + ".");
        return true;
    }
    private static int[] ints(List<Integer> values) { int[] out = new int[values.size()]; for (int i = 0; i < out.length; i++) out[i] = values.get(i); return out; }
    private static boolean atElder(Player p, NPC elder) {
        return Native950HerbloreBag.live(p) && elder != null && !elder.hasFinished() && elder.getId() == ELDER
                && World.getNPCs().get(elder.getIndex()) == elder && p.withinDistance(elder, 5);
    }
    boolean reclaimBag(Player p, NPC elder) {
        if (!atElder(p, elder) || !Native950HerbloreBag.state(p).valid || !owned(p, Offer.BAG) || Native950QuestExchange.owns(p, HERB_BAG)) return false;
        Object controller = p.getControlerManager().getControler(); io.netty.channel.Channel channel = p.getRealChannel();
        Native950HerbloreBag.State state = Native950HerbloreBag.state(p); WorldTile origin = new WorldTile(p);
        Native950Containers.EquipmentChange change = Native950Skilling.containers(p).prepareItemExchange(new int[0], new int[0], new int[0], new Item[]{new Item(HERB_BAG)});
        if (!p.getControlerManager().canAddInventoryItem(HERB_BAG, 1) || !atElder(p, elder) || !state.unchanged(p)
                || controller != p.getControlerManager().getControler() || channel != p.getRealChannel() || !origin.matches(p)
                || Native950QuestExchange.owns(p, HERB_BAG) || change.commit().moved == 0) return false;
        p.sendMessage("The elder hands you your herb bag."); return true;
    }
    List<Step> shop(Player p, NPC elder) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (Offer o : Offer.values()) { labels.add(o.name + " (" + o.cost + ")"); branches.add(steps(perform(() -> { if (atElder(p, elder)) buy(p, o); }))); }
        return steps(pages("Herby Werby Reward Shop - " + Native950Dnd.carried(p, POTENT_HERBS) + " potent herbs", labels, branches, 0));
    }

'''+s[b:]
a=s.index('    void fillBag(Player p) {')
b=s.index('    static final class ItemNote',a)
s=s[:a]+'''    void fillBag(Player p) { Native950HerbloreBag.fill(Native950HerbloreBag.carried(p)); }
    void emptyBag(Player p) { Native950HerbloreBag.withdraw(Native950HerbloreBag.carried(p), -1, true); }
    void inspectBag(Player p) { Native950HerbloreBagUi.open(Native950HerbloreBag.carried(p)); }

'''+s[b:]
s=s.replace('Native950Dnd.talk(p, n, shop(p))','Native950Dnd.talk(p, n, shop(p, n))')
s=s.replace('steps(perform(() -> { if (Native950Skilling.giveItem(p, HERB_BAG, 1)) p.sendMessage("The elder hands you your herb bag."); })), steps()))','steps(perform(() -> reclaimBag(p, n))), steps()))')
s=s.replace('if (id == HERB_BAG) { if ("Fill".equalsIgnoreCase(option)) fillBag(p); else if ("Empty".equalsIgnoreCase(option)) emptyBag(p); else inspectBag(p); return; }','if (id == HERB_BAG) { Native950HerbloreBag.item(p, slot, option); return; }')
s=s.replace('stores 50 (upgraded 100) of each grimy herb through Fill/Empty/Inspect but does not auto-collect.','stores 50 (upgraded 100) of each grimy herb through native interface 185, pickup and primary harvest routes.')
Path('tools/production-staged/Native950DndHerbyWerby.java').write_bytes(s.replace('\n','\r\n').encode('latin1'))
