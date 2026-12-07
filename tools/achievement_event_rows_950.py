"""Build reviewed achievement item bindings from the paired cache name dump.

Only explicitly selected action/checklist families are eligible. This is a build tool,
not runtime name matching: the resulting item ids and condition labels are committed.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
tasks = {d['id']: d for d in json.loads((ROOT/'protocol-analysis/achievements-950/catalogue.json').read_text())}
items = {}
for line in (ROOT/'dumps/items.txt').read_text(encoding='utf-8').splitlines():
    row = line.split('\t')
    if len(row) == 3 and row[0].isdigit() and not row[2]:
        items.setdefault(row[1].lower(), []).append(int(row[0]))

families = {337:'EAT',338:'EAT',339:'EAT',340:'EAT',2502:'COOK',2504:'COOK',2517:'CUT',2589:'HARVEST',2659:'BURN',2787:'MINE',2807:'BURY',2824:'RUNE',4041:'MINE'}
families.update({task:'SUMMON' for task in range(2891,2896)})
aliases = {'Porcelain':'Porcelain clay','Achey':'Achey tree logs','Logs':'Logs','Curly root':'Curly root','Driftwood':'Driftwood','Oomlie wrap':'Cooked oomlie wrap','Choc saturday':'Chocolate Saturday'}
# These are the actual ordinary outputs, not identically named quest items.
preferred = {'Cooked meat':[2142], 'Cooked chicken':[2140], 'Cheesecake':[47387],
             'Bones':[526], 'Ourg bones':[4834,14793], 'Monkey bones':[3183]}
def table_ids(file):
    return {int(line.split('\t')[0]) for line in (ROOT/'Valthyron952/resources/native950'/file).read_text().splitlines() if line and line[0].isdigit()}
allowed = {'BURN':table_ids('firemaking-logs-950.tsv') | {21350},
           'BURY':table_ids('prayer-remains-950.tsv'),
           'RUNE':set(range(554,567)) | {9075,58450,21773,4696,4699,4695,4698,4697,4694,55337,55338,55339,55340},
           'CUT':{1609,1611,1613,1607,1605,1603,1601,1615,56400,6573,31855},
           'MINE':set(range(17630,17649,2)) | set(range(57175,57194,2)) | {59205,59207,434,1436,7936,440,3211,453,442,447,449,451,444,50768,44820,44822,44824,44826,21778,44828,44830,44832,6983,6971,6973,6975,6977,6979,6981,1625,1627,1629,1623,1621,1619,1617}}
rows = []
for task, event in families.items():
    conditions = []
    for op, data in tasks[task].items():
        if op in ('13','14','23','35','36'): conditions.extend(data)
    for step, cond in enumerate(conditions):
        label = cond['text']
        if not label: continue
        if label in ('Copper and tin ore','Limestone'): continue # Joint ores and location-specific limestone are handled explicitly.
        name = aliases.get(label,label)
        if event == 'BURN' and label not in aliases: name += ' logs'
        if event == 'RUNE': name += ' rune'
        if event == 'SUMMON': name = (label.replace('Spirit ','') if label.endswith(' pig') else label)+' pouch'
        if event == 'SUMMON' and label == 'Karamthulhu overlord': name='Karam. overlord pouch'
        ids = preferred.get(label,items.get(name.lower(),[]))
        if event == 'HARVEST': ids=[min(items[('Grimy '+label).lower()]),min(items[('Clean '+label).lower()])]
        if label == 'Uncut gemstone': ids=[1625,1627,1629,1623,1621,1619,1617]
        if label == 'Rune essence': ids=[1436,7936]
        if label == 'Sandstone': ids=[6971,6973,6975,6977]
        if label == 'Granite': ids=[6979,6981,6983]
        if event in allowed: ids = [i for i in ids if i in allowed[event]]
        if event == 'CUT':
            if label == 'Hydrix': inputs = items['uncut hydrix']
            else: inputs = [min(items.get(('Uncut '+label).lower(),[]))]
        elif event == 'SUMMON':
            ids=[min(ids)] if ids else []
            inputs=[{2891:31334,2892:12163,2893:12160,2894:12158,2895:12159}[task]]
        else: inputs = [0]
        if not ids or not inputs: raise ValueError((task,step,label,name,ids,inputs))
        for item in ids:
            for source in inputs: rows.append((event,item,source,task,step,label))
        # Sampling any remaining portion counts; raw and burnt products never do.
        if event == 'EAT':
            for portion in ('Half '+name, 'Half a '+name, 'Half an '+name, '1/2 '+name, '2/3 '+name, '1/3 '+name):
                for item in items.get(portion.lower(),[]): rows.append((event,item,0,task,step,label))
out = ROOT/'Valthyron952/resources/native950/achievement-events-950.tsv'
out.write_text('# event\titem\trequired input (0 = none)\tachievement\tcondition\tcache label\n' +
               ''.join('\t'.join(map(str,r))+'\n' for r in rows),encoding='utf-8')
print(f'{len(rows)} item bindings for {len(families)} checklists -> {out}')

