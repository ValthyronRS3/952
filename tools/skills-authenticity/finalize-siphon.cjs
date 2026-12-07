const fs=require('fs');const base='Valthyron952/game/com/rs/game/player/client/';
let file=base+'Native950Invention.java',s=fs.readFileSync(file,'latin1');
let old='if(p.getSkills().getLevelForXp(Skills.INVENTION)<r.level)return "You need Invention level "';
if(!s.includes(old))throw Error('Missing recipe level gate');s=s.replace(old,'if(p.getSkills().getLevel(Skills.INVENTION)<r.level)return "You need Invention level "');fs.writeFileSync(file,s,'latin1');
file=base+'Native950InventionPocketDevicesAcceptance.java';s=fs.readFileSync(file,'latin1');s=s.replace('LIMIT: the retail Gizmo Bag (1900) and Mechanised Siphon (1899) screens are not bound (chatbox menus).','LIMIT: the retail Gizmo Bag (1900) remains a chatbox menu; Mechanised Siphon uses native1899.');fs.writeFileSync(file,s,'latin1');
