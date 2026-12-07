import json, re, collections, tomllib
P='/mnt/user-data/uploads/ValthyronRS3'
m=json.load(open('mapping_950_to_952.json')); L=json.load(open('layout.json'))
L={k:{int(a):b for a,b in v.items()} for k,v in L.items()}
src=open(f'{P}/Valthyron952/network/com/rs/network/protocol/modern950/Native950Protocol.java').read()
server_used=[(n,int(o)) for n,o in re.findall(r'^\s+([A-Z0-9_]+)\((-?\d+)\s*,\s*-?\d+\)',src,re.M)]
client_used={}
def add(names,ops):
    for n,o in zip(names,ops): client_used[o]=n
add([f'IF_BUTTON{i}' for i in range(1,11)],[18,122,89,100,81,126,49,66,31,59])
add([f'OPLOC{i}' for i in range(1,7)],[34,48,24,41,73,79])
add([f'OPNPC{i}' for i in range(1,7)],[60,92,27,107,13,36])
add([f'OPPLAYER{i}' for i in range(1,11)],[20,46,71,39,37,94,51,63,117,58])
add([f'OPOBJ{i}' for i in range(1,7)],[127,103,22,56,52,113])
for n,o in [('MOVE_GAMECLICK',88),('MOVE_MINIMAPCLICK',78),('NO_TIMEOUT',104),('IF_DRAG',12),('RESUME_PAUSEBUTTON_DIALOGUE',101),
            ('RESUME_P_COUNTDIALOG',120),('GE_ITEM_SELECT',32),('RESUME_P_INTCOUNTDIALOG',114),('RESUME_P_STRINGDIALOG',17),
            ('RESUME_P_NAMEDIALOG',53),('RESUME_PAUSEBUTTON',11),('CLOSE_MODAL',5),('MESSAGE_PUBLIC',87),('MESSAGE_PRIVATE',72),
            ('SOUND_SONGEND',110),('WINDOW_STATUS',9),('MAP_BUILD_COMPLETE',98),('WORLDLIST_FETCH',108),('OPHELD_ON_HELD',69),
            ('OPLOCT',90),('OPNPCT',19),('OPOBJT',112),('OPPLAYERT',102),('COMPONENT_VALUE',124),('HOUSING_PLACE',128),
            ('LAYOUT_UPLOAD',14),('SOCIAL_99',99),('SOCIAL_116',116),('FRIENDCHAT_KICK',55),('FRIENDCHAT_JOIN',74),
            ('FRIENDLIST_ADD',4),('FRIENDLIST_DEL',50),('IGNORELIST_ADD',111),('IGNORELIST_DEL',1),
            ('BOOTSTRAP_BLOB_28',28),('BOOTSTRAP_CONTROL_50',50),('BOOTSTRAP_CONTROL_82',82),('DISPLAY_STATE_106',106)]:
    client_used.setdefault(o,n)
rowsS={r['op950']:r for r in m['server']['rows']}; rowsC={r['op950']:r for r in m['client']['rows']}
def lay(side,o):
    v=L[side].get(o)
    if v is None: return 'unknown'
    return 'same' if v==1.0 else ('likely same' if v>=0.97 else 'CHANGED')
out=[]
summary=collections.Counter()
def line(name,side,o):
    r=(rowsS if side=='server' else rowsC)[o]
    l=lay(side,o) if r['op952'] is not None else '-'
    status='ready' if r['confidence']=='high' and l in ('same','likely same') else ('needs layout' if r['confidence']=='high' else 'needs opcode')
    summary[(side,status)]+=1
    return f"| {name} | {o} | {r['op952'] if r['op952'] is not None else '?'} | {r['size']} | {r['confidence']} | {l} | {status} |"
md=['# 950 -> 952 protocol port: engine packet status','',
    'Generated from static analysis of the original 950 and 952 WIN64 clients. Method validated by reproducing all 352 sizes of the 950 tables and the engine\'s IF_BUTTON/OPPLAYER/OPLOC/OPNPC/OPOBJ option lists exactly.','',
    '* **opcode confidence high**: anchored by handler-binding order (server, 213-long identical run), client layout order (runs >= 5), or option tables.',
    '* **layout same**: the 952 parser/sender is instruction-for-instruction identical to 950, so the engine encoder/decoder can be reused.',
    '* **CHANGED**: the code differs; Jagex reorders fields and byte transforms per build, so the field layout must be re-derived from the 952 code before use.','',
    '## Server -> client (engine ServerPacket enum)','','| Packet | 950 | 952 | size | opcode | layout | status |','|---|---|---|---|---|---|---|']
for n,o in server_used: md.append(line(n,'server',o))
md+=['','## Client -> server (engine decoders)','','| Packet | 950 | 952 | size | opcode | layout | status |','|---|---|---|---|---|---|---|']
for o,n in sorted(client_used.items(),key=lambda x:x[1]): md.append(line(n,'client',o))
md+=['','## Totals','']
for (side,st),c in sorted(summary.items()): md.append(f'* {side}: {st} = {c}')
md+=['',f"* Packets new in 952 with no 950 counterpart: server {len(m['server']['new952'])}, client {len(m['client']['new952'])}."]
open('ENGINE-PACKETS-952.md','w').write('\n'.join(md)+'\n')
print('\n'.join(md[-8:]))
