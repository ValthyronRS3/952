from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/invention-disassemble-stage';stage.mkdir(exist_ok=True)
def read(p):return p.read_bytes().decode('latin1').replace('\r\n','\n')
def save(p,s):p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
def change(s,a,b):
 assert s.count(a)==1,(a,s.count(a))
 return s.replace(a,b)
s=read(base/'Native950InventionConfirmUi.java')
s=change(s,'View(Player p,int first,int second,String title,String body,String positive,BooleanSupplier guard,Function<BooleanSupplier,Boolean> effect){','View(Player p,int[] selectedSlots,String title,String body,String positive,BooleanSupplier guard,Function<BooleanSupplier,Boolean> effect){')
s=change(s,'''   slots=new int[]{first,second};items=new Item[]{p.getInventory().getItem(first),p.getInventory().getItem(second)};
   ids=new int[]{items[0].getId(),items[1].getId()};amounts=new int[]{items[0].getAmount(),items[1].getAmount()};
   states=new Native950ItemState[]{Native950ItemState.capture(items[0]),Native950ItemState.capture(items[1])};''','''   slots=selectedSlots.clone();items=new Item[slots.length];ids=new int[slots.length];amounts=new int[slots.length];states=new Native950ItemState[slots.length];
   for(int i=0;i<slots.length;i++){items[i]=p.getInventory().getItem(slots[i]);ids[i]=items[i].getId();amounts[i]=items[i].getAmount();states[i]=Native950ItemState.capture(items[i]);}''')
s=change(s,'for(int i=0;i<2;i++)if(p.getInventory()','for(int i=0;i<v.slots.length;i++)if(p.getInventory()')
old='''  if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950InventionScreens.centralFree(p)||first<0||first>=28||second<0||second>=28||first==second||!guard.getAsBoolean())return false;
  for(int slot:new int[]{first,second}){Item item=p.getInventory().getItem(slot);if(item==null||item.getAmount()<1||!Native950ItemState.supported(item))return false;}
  verify();View v=new View(p,first,second,title,body,positive,guard,effect);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);'''
new='''  if(first==second)return false;
  return open(p,new int[]{first,second},title,body,positive,guard,effect);
 }
 static boolean openSingle(Player p,int slot,String title,String body,String positive,BooleanSupplier guard,Function<BooleanSupplier,Boolean> effect){
  return open(p,new int[]{slot},title,body,positive,guard,effect);
 }
 private static boolean open(Player p,int[] slots,String title,String body,String positive,BooleanSupplier guard,Function<BooleanSupplier,Boolean> effect){
  if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!Native950InventionScreens.centralFree(p)||!guard.getAsBoolean())return false;
  for(int slot:slots){if(slot<0||slot>=28)return false;Item item=p.getInventory().getItem(slot);if(item==null||item.getAmount()<1||!Native950ItemState.supported(item))return false;}
  verify();View v=new View(p,slots,title,body,positive,guard,effect);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);'''
s=change(s,old,new);save(stage/'Native950InventionConfirmUi.java',s)
s=read(base/'Native950Invention.java')
s=change(s,'  if(Native950InventionAugmented.augmented(selected)||Native950InventionAugmented.gizmoItem(selected)){','  if(Native950InventionAugmented.augmented(selected)){Native950InventionDisassembleUi.open(p,slot,id);return true;}\n  if(Native950InventionAugmented.gizmoItem(selected)){')
save(stage/'Native950Invention.java',s)
print('Staged single-item native confirmation and actual augmented-disassembly route')
