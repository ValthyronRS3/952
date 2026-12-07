exec(open('tools/settings-pass/combat/final-audit-probe.py').read().split('for sid in [3873,12377]:')[0])
for sid in [13749]:
 i,t=read(sid);print('SCRIPT',sid,'\n'+'\n'.join(cs.lines(i)))
for id in [8461,8462]:print('ENUM',id,enum(id))
for raw in [12726272,12283392,15472384,7414784,7415040,10562560,10562816]:print('VARBIT',raw//256)
i,t=read(2970);print('CS2970','\n'+'\n'.join(cs.lines(i)))
i,t=read(2991);print('CS2991','\n'+'\n'.join(cs.lines(i)))
