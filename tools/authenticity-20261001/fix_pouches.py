from pathlib import Path
import shutil
p=Path('Valthyron952/game/com/rs/game/player/client/Native950Containers.java');s=p.read_bytes().decode('latin1');s=s.replace('requireType(item.getId()).equipSlot != slot || (!requireType', '(requireType(item.getId()).equipSlot != slot && !Native950RunePouches.emptyWorn(item,slot)) || (!requireType');s=s.replace('|| requireType(item.getId()).equipSlot != slot)', '|| (requireType(item.getId()).equipSlot != slot && !Native950RunePouches.emptyWorn(item,slot)))');p.write_bytes(s.encode('latin1'))
p=Path('Valthyron952/game/com/rs/game/player/client/Native950EquipmentActions.java');dest=Path('backups/authenticity-20261001')/p;dest.parent.mkdir(parents=True,exist_ok=True)
if not dest.exists():shutil.copy2(p,dest)
s=p.read_bytes().decode('latin1');s=s.replace('if (worn == null) continue;','if (worn == null || Native950RunePouches.emptyWorn(worn,wornSlot)) continue;');p.write_bytes(s.encode('latin1'))
p=Path('tools/authenticity-20261001/pouch_tooltip_pins.py');s=p.read_text();s=s.replace("label=('script.'+str(group)) if idx==12 else ('enum.11885' if idx==17 else 'varbit.'+str(file))", "label=str(idx)+'.'+str(group)+'.'+str(file)");s=s.replace("write_text('\\n'.join(lines)+'\\n')", "write_text('count='+str(len(lines))+'\\n'+'\\n'.join(lines)+'\\n')");p.write_text(s)
