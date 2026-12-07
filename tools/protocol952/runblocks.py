import json, sys
from maskblock import block_layout
from probe import describe
pairs=[('FACE_ENTITY',0x80,0x8),('ANIMATION',0x8,0x1),('FORCE_MOVEMENT',0x1,0x2),('COLOUR_OVERLAY',0x200000,0x10000),('FORCE_TALK',0x400000,0x200000),('FORCE_TALK_LOCAL',0x400,0x200),('FORCE_TALK?alt',0x400000,0x200),('HEAD_ICONS',0x800,0x8000),('SPOTANIM_LIST',0x4000000,0x8000000),('HITS',0x40,0x40),('APPEARANCE',0x20,0x20)]
out={}
for name,a,c in pairs:
    r0=block_layout(950,a,48); r1=block_layout(952,c,48)
    out[name]=dict(bit950=hex(a),bit952=hex(c),l950=r0,l952=r1)
    print(f'== {name} 950 {a:#x} (used {r0["used"]}, cf {r0["cf"][:6]}) | 952 {c:#x} (used {r1["used"]}, cf {r1["cf"][:6]})')
    for f in r0['fields'][:8]: print('   950',f['sink'],'=',describe(f))
    for f in r1['fields'][:8]: print('   952',f['sink'],'=',describe(f))
    sys.stdout.flush()
json.dump(out,open('mask_blocks.json','w'),indent=1,default=str)
