const fs=require('fs');const p='Valthyron952/game/com/rs/game/player/client/Native950Interactions.java';let s=fs.readFileSync(p,'latin1');
s=s.replace('else productionMenu.openChoices("Invention workbench",Native950Invention.choices(player,object));','else Native950InventionManufactureUi.open(player,object);');
s=s.replace('else if(mode==7)productionMenu.openChoices("Invention workbench",Native950Invention.choices(player,object));','else if(mode==7)Native950InventionManufactureUi.open(player,object);');
s=s.replace('productionMenu.openChoices("Invention pouch",Native950Invention.pouchChoices(player)); return;','Native950InventionInfoUi.openMaterials(player); return;');
if(!s.includes('Native950InventionDiscoveryUi.dialogue(player,action)'))s=s.replace('        if (Native950DivinationOutfitTeleports.handle(player,action)) return;','        if (Native950InventionDiscoveryUi.dialogue(player,action)) return;\r\n        if (Native950DivinationOutfitTeleports.handle(player,action)) return;');
fs.writeFileSync(p,s,'latin1');
