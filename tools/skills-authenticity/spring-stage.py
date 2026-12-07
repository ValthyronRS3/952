from pathlib import Path
import re,sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/spring-stage';stage.mkdir(exist_ok=True)
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
def read(name):return (source/name).read_bytes().decode('latin1').replace('\r\n','\n')
def write(name,s):(stage/name).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950InventionDeviceState.java')
s=s.replace('SIPHON = 4;', 'SIPHON = 4, SPRING_GRID = 5;')
s=s.replace('boolean muted;','boolean muted;\n    // Optional native1615 per-group settings; absent means migrate the original category choices on first edit.\n    int[] springGroups; int springNoted = 511;')
s=s.replace('            for(java.util.Map.Entry<Integer,byte[]> extra:opaque.entrySet())', '            if(springGroups!=null)section(out,SPRING_GRID,o->{o.writeByte(1);for(int mode:springGroups)o.writeByte(mode);o.writeShort(springNoted);});\n            for(java.util.Map.Entry<Integer,byte[]> extra:opaque.entrySet())')
s=s.replace('                    default: s.opaque.put(id,body);break;', '                    case SPRING_GRID: if(b.readUnsignedByte()!=1)throw new IOException("Unknown spring grid");s.springGroups=new int[60];for(int n=0;n<60;n++)s.springGroups[n]=b.readUnsignedByte();s.springNoted=b.readUnsignedShort();break;\n                    default: s.opaque.put(id,body);break;')
s=s.replace('                    default: continue;', '                    case SPRING_GRID:\n                        if(b.readUnsignedByte()!=1)return false;for(int n=0;n<60;n++)if(b.readUnsignedByte()>2)return false;\n                        if(b.readUnsignedShort()>511)return false;break;\n                    default: continue;')
write('Native950InventionDeviceState.java',s)
s=read('Native950InventionSpringCleaner.java')
s=s.replace(' * <p>APPROXIMATION: the retail configuration screen is not bound; modes are chosen per category (not per item) through\n * the chatbox ("Operate"). The partial/full failure split of a failed dismantle is not published; half each is used.', ' * <p>Operate opens native1615 with60 saved item-group settings and nine noted-drop switches. The partial/full failure\n * split of a failed dismantle is not published; half each is used.')
s=s.replace('        Integer alch = salvage().get(base);', '        int group=group(base);if(group<0||(noted&&!notedEnabled(s,group)))return false;\n        int configured=mode(s,group);\n        Integer alch = salvage().get(base);')
s=s.replace('if (s.salvageMode == SALVAGE_MODE_ALCH', 'if (configured == SALVAGE_MODE_ALCH').replace('if (s.salvageMode == SALVAGE_MODE_DISASSEMBLE','if (configured == SALVAGE_MODE_DISASSEMBLE')
s=s.replace('        int mode = s.modes[row.category];','        int mode = configured;')
start=s.index('        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();',s.index('    public static void item('))
end=s.index('\n    }',start)
s=s[:start]+'        Native950InventionSpringUi.open(p,slot,id);'+s[end:]
start=s.index('    /** "Quick Upgrade":')
end=s.index('\n    public static void item(',start)
s=s[:start]+'''    /** Compatibility entry point: spend up to the next tier; native UI also supports typed amounts/Add all. */
    public static int quickUpgrade(Player p) {
        int progress=Math.max(Native950InventionDeviceState.of(p).springsUsed,UPGRADE_AT[Math.max(0,carriedTier(p))]);
        for(int target:UPGRADE_AT)if(progress<target)return Native950InventionSpringUi.spend(p,-1,target-progress,null);
        return 0;
    }
''' +s[end:]
start=s.index('        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);',s.index('    public static int addSprings('))
end=s.index('\n    }',start)
s=s[:start]+'        return Native950InventionSpringUi.spend(p,springId,wanted,null);'+s[end:]
anchor='    // ------------------------------------------------------------------ the carried cleaner'
helper='''    /** Native settings group: armour material, bow wood, jewellery gem, battlestaves, then metal/size. */
    static int group(int id) {
        String name=Native950Production.name(id).toLowerCase(Locale.ROOT);Row row=rows().get(id);
        if(row!=null){
            if(row.category==0){if(id==1169)return 0;String[] prefixes={"leather","hard leather","snakeskin","green dragonhide","blue dragonhide","red dragonhide","black dragonhide"};
                for(int n=0;n<prefixes.length;n++)if(name.startsWith(prefixes[n]))return n;}
            if(row.category==1){String[] prefixes={"oak","willow","maple","yew","magic"};for(int n=0;n<5;n++)if(name.startsWith(prefixes[n]))return 8+n;return 7;}
            if(row.category==2)return 19;
            if(row.category==3){String[] prefixes={"gold","sapphire","emerald","ruby","diamond","dragonstone"};for(int n=0;n<6;n++)if(name.startsWith(prefixes[n]))return 13+n;}
            throw new IllegalStateException("Unmapped spring cleaner recipe "+id+" "+name);
        }
        if(!salvage().containsKey(id))return -1;
        for(int m=0;m<METALS.length;m++)if(name.contains(" "+METALS[m]+" salvage"))
            for(int z=0;z<SIZES.length;z++)if(name.startsWith(SIZES[z].toLowerCase(Locale.ROOT)+" "))return 20+m*5+z;
        throw new IllegalStateException("Unmapped spring cleaner salvage "+id);
    }
    static int mode(Native950InventionDeviceState s,int group){
        if(group<0||group>=60)return 0;if(s.springGroups!=null)return s.springGroups[group];
        return group>=20?s.salvageMode:s.modes[group<7?0:group<13?1:group<19?3:2];
    }
    static void materializeGroups(Native950InventionDeviceState s){
        if(s.springGroups!=null)return;int[] values=new int[60];for(int n=0;n<60;n++)values[n]=mode(s,n);s.springGroups=values;
    }
    static int notedIndex(int group){return group<7?0:group<13?1:group<19?2:group==19?3:4+(group-20)%5;}
    static boolean notedEnabled(Native950InventionDeviceState s,int group){return (s.springNoted&(1<<notedIndex(group)))!=0;}

'''
s=s.replace(anchor,helper+anchor)
s=s.replace('        salvage();\n    }','        salvage();for(int id:rows().keySet())group(id);for(int id:salvage().keySet())group(id);\n    }')
write('Native950InventionSpringCleaner.java',s)
s=read('Native950InventionScreens.java')
s=s.replace('        Native950InventionSiphonUi.close(p);','        Native950InventionSiphonUi.close(p);\n        Native950InventionSpringUi.close(p);')
s=s.replace('return Native950InventionDiscoveryUi.handle(p,a)', 'return Native950InventionSpringUi.handle(p,a) || Native950InventionDiscoveryUi.handle(p,a)')
s=s.replace('        Native950InventionSiphonUi.tick(p);','        Native950InventionSiphonUi.tick(p);\n        Native950InventionSpringUi.tick(p);')
write('Native950InventionScreens.java',s)
bits=[int(v)>>8 for v in re.findall(r'getvarbit\s+(\d+)',(root/'protocol-analysis/skills-authenticity-validation-20260929/fixate-scripts/script-2531.txt').read_text())]
buttons=[(c.enum(9993)[n]&65535)+2 for n in range(60)]
assert len(bits)==len(set(bits))==len(set(buttons))==60
arrays='    static final int[] GROUP_BITS={'+','.join(map(str,bits))+'};\n    static final int[] GROUP_BUTTONS={'+','.join(map(str,buttons))+'};\n'
(stage/'arrays.txt').write_text(arrays)
keys=set()
def group(index,g):
 for f in c.archive(index,g):keys.add((index,g,f))
group(3,1615)
scripts=(2531,2558,2559,2561,2562,2563,2566,2573,2960,8420,11321,11322,11324,11325,11327,11328,11330,11331,11332,11334,11335)
for script in scripts:group(12,script)
for enum in (9992,9993,9994):keys.add((17,enum>>8,enum&255))
for bit in bits+[27717,27718,27719,27721,27725,27727,27728,42240,43078,43079,43080,43081,43082,43083]:keys.add((2,69,bit))
for item in (31612,34769,34770,34771,34772,34773,31613,36090):keys.add((19,item>>8,item&255))
lines=['count=%d'%len(keys)]+['%d.%d.%d=%s'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)]
(res/'invention-spring-ui-950.properties').write_text('\n'.join(lines)+'\n',encoding='ascii')
print('Spring stage prepared:',len(keys),'pins;60native controls and bits')
