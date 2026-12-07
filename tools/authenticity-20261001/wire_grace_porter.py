from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs/game/player')
def edit(name,fn):
 p=root/name;b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();n=fn(s);assert s!=n,name;p.write_text(n)
edit('client/Native950DivinationPorter.java',lambda s:s.replace('if (s[1] <= 0) return rewards;', 'if (s[1] <= 0) return Native950GracePorter.bank(p,rewards);').replace('int[] s = state(p);\n        if (s[1] < amount', 'int[] s = state(p);\n        if(s[1]<=0)return Native950GracePorter.transfer(p,new Item(id,amount),true)?amount:0;\n        if (s[1] < amount').replace('Grace of the elves is not ported.', 'Grace of the elves uses the same item eligibility list when no active sign has charges.'))
edit('client/Native950PrayerForms.java',lambda s:s.replace('if (book != 1 || curse != LIGHT_FORM || player == null || player.getEquipment() == null) return interval;', 'if (!gracePrayer(book,curse) || player == null || player.getEquipment() == null) return interval;').replace('    /** The retail chat line,', '''    private static boolean gracePrayer(int book,int curse) {return book==1&&(curse==LIGHT_FORM||curse==25||curse==29);}
    public static boolean freeDrain(Player player,int book,int curse) {
        return gracePrayer(book,curse)&&Native950GraceOfTheElves.worn(player)!=null&&Native950GraceOfTheElves.imbued(player);
    }

    /** The retail chat line,'''))
edit('Prayer.java',lambda s:s.replace('                long drainTimer = nextDrain[index];','''                if(player.isNative950()&&com.rs.game.player.client.Native950PrayerForms.freeDrain(player,prayerBook,index)) {
                    double base=prayerDrainRate[prayerBook][index]==-1?getDrainRateByTier(index):prayerDrainRate[prayerBook][index];
                    nextDrain[index]=now+drainInterval(base,prayerPoints);continue;
                }
                long drainTimer = nextDrain[index];'''))
edit('client/Native950InventoryDestroy.java',lambda s:s.replace('Native950RunePouches.pouch(itemId) ?', '(Native950RunePouches.pouch(itemId)||Native950GraceOfTheElves.necklace(itemId)) ?').replace('&& !Native950RunePouches.pouch(expectedId)', '&& !Native950RunePouches.pouch(expectedId) && !Native950GraceOfTheElves.necklace(expectedId)').replace('|| Native950RunePouches.pouch(plan.itemId) && !Native950ItemState.same(anchor,plan.sourceState)', '|| (Native950RunePouches.pouch(plan.itemId)||Native950GraceOfTheElves.necklace(plan.itemId)) && !Native950ItemState.same(anchor,plan.sourceState)').replace('if (Native950RunePouches.filledState(anchor)) {','''if(Native950GraceOfTheElves.necklace(plan.itemId)) {
            Native950Containers.EquipmentChange change=containers.prepareStateCheck();change.nextInventory[plan.slot]=null;
            Native950FeatureState state=Native950FeatureState.stored(player);
            return Native950GraceOfTheElves.commit(player,change,state,state,new Item[]{new Item(plan.itemId)},new Item[0],()->true,()->{})?new Result(1,null):Result.refused("The necklace cannot be destroyed right now.");
        }
        if (Native950RunePouches.filledState(anchor)) {''').replace('        if(Native950RunePouches.filledState(item))', '        if(item!=null&&Native950GraceOfTheElves.necklace(item.getId()))return Native950GraceOfTheElves.charges(item)>=0;\n        if(Native950RunePouches.filledState(item))'))
