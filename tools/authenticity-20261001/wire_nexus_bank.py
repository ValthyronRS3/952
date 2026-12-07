from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950BankExtras.java');s=p.read_text();needle='            if (op == 9 && Native950RunePouches.filled(a.itemId())) {';assert needle in s;s=s.replace(needle,'''            if (op == 9 && Native950Nexus.nexus(a.itemId())) {
                Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected==null||selected.getId()!=a.itemId()||changedInventorySlots.contains(a.slot())){reject.accept("The item in that slot has changed");refresh.run();return true;}
                Native950NexusBank.retrieve(player,a.slot(),a.itemId(),available);refresh.run();return true;
            }
'''+needle,1);p.write_text(s)
