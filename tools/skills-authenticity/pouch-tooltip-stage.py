from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/pouch-tooltip-stage';stage.mkdir(exist_ok=True)
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
def write(name,s):(stage/name).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
source=root/'Valthyron952/game/com/rs/game/player/client'
s=(source/'Native950ItemVariables.java').read_bytes().decode('latin1').replace('\r\n','\n')
s=s.replace('return Native950TravelItemVariables.supports(id)', 'return id==24205 || Native950TravelItemVariables.supports(id)')
s=s.replace('        if(Native950TravelItemVariables.supports(item.getId()))', '        if(item.getId()==24205)return Native950RunecraftingPouchTooltip.of(item);\n        if(Native950TravelItemVariables.supports(item.getId()))')
write('Native950ItemVariables.java',s)
write('Native950RunecraftingPouchTooltip.java','''package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
/** Native5828 reads the massive pouch's remaining charges through domain5 field16523. */
final class Native950RunecraftingPouchTooltip {
    private static Object store;
    static int[] of(Item item){
        if(item==null||item.getId()!=24205||item.getAmount()!=1)return new int[0];
        int charges=Native950RunecraftingPouchTxn.charges(item);if(charges<0)return new int[0];
        verify();return new int[]{0,charges<<6};
    }
    static synchronized void verify(){
        if(store==Cache.STORE&&store!=null)return;
        Native950QuestPinFile.verify("/native950/massive-pouch-tooltip-950.properties");
        VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(16523);
        if(d.varDomain!=5||d.baseVar!=0||d.startBit!=6||d.endBit!=28)throw new IllegalStateException("Changed native massive pouch charge field");
        store=Cache.STORE;
    }
}
''')
keys={(12,5828,0),(2,69,16523),(19,24205>>8,24205&255)}
(res/'massive-pouch-tooltip-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
print('Staged native massive-pouch per-item tooltip',c.archive(2,69)[16523].hex())
