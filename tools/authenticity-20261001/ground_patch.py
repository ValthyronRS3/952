from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs/game/player/client')
def edit(name,old,new):
 p=root/(name+'.java');b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();assert old in s,name;p.write_text(s.replace(old,new,1))
edit('Native950InventoryDrop','if (amount < 1 || source.getCharges() != 0 || source.getAttributes() != null || source.getInventionData() != null','if (amount < 1 || source.getCharges() != 0 || source.getAttributes() != null && !Native950RunePouches.filledState(source) || source.getInventionData() != null')
edit('Native950InventoryDrop','        // Preserve both original controller gates.', '        Item originalState = Native950ItemState.copy(source);\n        Object originalChannel = player.getRealChannel(), originalController = player.getControlerManager().getControler();\n        WorldTile originalTile = new WorldTile(player);\n        // Preserve both original controller gates.')
edit('Native950InventoryDrop','        WorldTile tile = new WorldTile(player);','        if (!Native950ItemState.same(source, originalState) || player.getRealChannel()!=originalChannel\n                || player.getControlerManager().getControler()!=originalController || !originalTile.matches(player)\n                || player.isLocked() || player.getNextWorldTile()!=null || player.hasFinished() || player.isDead())\n            return Result.refused("The item or your location has changed.");\n        WorldTile tile = new WorldTile(player);')
edit('Native950InventoryDrop','new FloorItem(new Item(expectedId, amount), tile','new FloorItem(Native950ItemState.copy(originalState), tile')
edit('Native950Containers','        if(item==null || item.getAmount()<1 || item.getCharges()!=0 || item.getAttributes()!=null)return Result.INVALID;', '''        if (Native950RunePouches.filledState(item)) {
            EquipmentChange plan=prepareStateCheck();
            if (!addPlannedOutput(plan,Native950ItemState.copy(item))) return Result.FULL;
            return plan.commit();
        }
        if(item==null || item.getAmount()<1 || item.getCharges()!=0 || item.getAttributes()!=null)return Result.INVALID;''')
edit('Native950Containers','        if (!ordinaryResource(expected) || expected.getInventionData() != null) return false;', '        if ((!ordinaryResource(expected) && !Native950RunePouches.filledState(expected)) || expected.getInventionData() != null) return false;')
edit('Native950RunePouches','    public static boolean filled(int id)', '    static boolean filledState(Item item){return item!=null&&filled(item.getId())&&item.getAmount()==1&&Native950ItemState.supported(item)&&!Native950ItemState.capture(item).isEmpty();}\n    public static boolean filled(int id)')
edit('Native950InventoryDestroy','        final Item source;', '        final Item source;\n        final Item sourceState;')
edit('Native950InventoryDestroy','this.held = held; this.offersAll = offersAll; this.source = source;', 'this.held = held; this.offersAll = offersAll; this.source = source;\n            this.sourceState = Native950ItemState.copy(source);')
edit('Native950InventoryDestroy','held, allOffered && held > 1, source)', 'held, allOffered && held > 1 && !Native950RunePouches.pouch(expectedId), source)')
edit('Native950InventoryDestroy','if (anchor != plan.source || anchor.getId() != plan.itemId || !ordinary(type, anchor))', 'if (anchor != plan.source || anchor.getId() != plan.itemId || !ordinary(type, anchor)\n                || Native950RunePouches.pouch(plan.itemId) && !Native950ItemState.same(anchor,plan.sourceState))')
edit('Native950InventoryDestroy','        List<Integer> slots = new ArrayList<Integer>();','''        if (Native950RunePouches.filledState(anchor)) {
            Native950Containers.EquipmentChange change=containers.prepareStateCheck();
            change.nextInventory[plan.slot]=null;
            if (!player.getControlerManager().canDeleteInventoryItem(plan.itemId,1)
                    || unavailable(player,containers)!=null || change.commit().moved==0)
                return Result.refused("The item cannot be destroyed right now.");
            return new Result(1,null);
        }
        List<Integer> slots = new ArrayList<Integer>();''')
edit('Native950InventoryDestroy','        if(item!=null&&Native950SafecrackingGuild.bagId(item.getId()))', '        if(Native950RunePouches.filledState(item))return Native950RunePouches.row(item.getId())[2]==2;\n        if(item!=null&&Native950SafecrackingGuild.bagId(item.getId()))')
