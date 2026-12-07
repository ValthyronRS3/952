from pathlib import Path
base=Path('Valthyron952/game/com/rs/game/player/client')
def edit(p,old,new):
 s=p.read_bytes().decode('latin1');assert old in s,(p,old);p.write_bytes(s.replace(old,new).encode('latin1'))
p=Path('Valthyron952/game/com/rs/game/player/TemporaryAttributes.java');edit(p,'ITEM_QUIVER_DATA,','ITEM_QUIVER_DATA,\r\n        ITEM_RUNE_POUCH_DATA,')
p=base/'Native950ItemState.java'
edit(p,'key!=Key.ITEM_QUIVER_DATA)throw','key!=Key.ITEM_QUIVER_DATA&&key!=Key.ITEM_RUNE_POUCH_DATA)throw')
edit(p,'quiver=attributes.get(Key.ITEM_QUIVER_DATA);','quiver=attributes.get(Key.ITEM_QUIVER_DATA),pouch=attributes.get(Key.ITEM_RUNE_POUCH_DATA);')
edit(p,'if(charges==0&&invention==null&&degradation==null&&quiver==null)return EMPTY;', '''if(pouch!=null&&(!(pouch instanceof Native950RunePouches.Data)||!Native950RunePouches.acceptsData(item.getId(),(Native950RunePouches.Data)pouch)||charges!=0||invention!=null||degradation!=null||quiver!=null))throw invalid();
        if(charges==0&&invention==null&&degradation==null&&quiver==null&&pouch==null)return EMPTY;''')
edit(p,'out.writeByte(typed?3:quiver==null?1:2);','out.writeByte(pouch!=null?4:typed?3:quiver==null?1:2);')
edit(p,'|(quiver==null?0:4));','|(quiver==null?0:4)|(pouch==null?0:8));')
edit(p,'if(quiver!=null)((Native950PernixQuiver.Data)quiver).write(out);','if(quiver!=null)((Native950PernixQuiver.Data)quiver).write(out);\n            if(pouch!=null)((Native950RunePouches.Data)pouch).write(out);')
edit(p,'version!=1&&version!=2&&version!=3','version!=1&&version!=2&&version!=3&&version!=4')
edit(p,'flags>(version==1?3:7)','flags>(version==4?8:version==1?3:7)')
edit(p,'(version==3&&(flags&1)==0))','(version==3&&(flags&1)==0)||(version==4&&(flags!=8||charges!=0)))')
edit(p,'if(in.available()!=0)throw invalid();','''if((flags&8)!=0){Native950RunePouches.Data data=Native950RunePouches.Data.read(in);if(id!=0&&!Native950RunePouches.acceptsData(id,data))throw invalid();attributes.put(Key.ITEM_RUNE_POUCH_DATA,data);}
            if(in.available()!=0)throw invalid();''')
p=base/'Native950Containers.java';edit(p,'    private boolean returnEquipment(Item[] carried, Item item, int preferred) {','''    /** Add a validated output to a detached inventory plan; publication remains the plan's responsibility. */
    boolean addPlannedOutput(EquipmentChange plan,Item item) {
        if(plan==null||plan.container!=this||item==null||item.getAmount()<1)return false;
        try {validateItem(item);return returnEquipment(plan.nextInventory,item,-1);}
        catch(IllegalArgumentException|IllegalStateException invalid){return false;}
    }

    private boolean returnEquipment(Item[] carried, Item item, int preferred) {''')
