from pathlib import Path
import shutil
p=Path('Valthyron952/game/com/rs/game/player/client/Native950BankExtras.java');dest=Path('backups/authenticity-20261001')/p;dest.parent.mkdir(parents=True,exist_ok=True)
if not dest.exists():shutil.copy2(p,dest)
s=p.read_bytes().decode('latin1');old='''        if (deposit) {''';new='''        if (deposit) {
            if (op == 9 && Native950RunePouches.filled(a.itemId())) {
                Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected==null||selected.getId()!=a.itemId()||changedInventorySlots.contains(a.slot())){reject.accept("The item in that slot has changed");refresh.run();return true;}
                Native950RunePouchBank.retrieve(player,a.slot(),available);refresh.run();return true;
            }''';assert s.count(old)==1,s.count(old);p.write_bytes(s.replace(old,new).encode('latin1'))
