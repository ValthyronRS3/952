from pathlib import Path
import re,html,json
root=Path(__file__).resolve().parents[2]
pages=root/'protocol-analysis/skills-authenticity-validation-20260929/wiki'
clean=lambda s:html.unescape(re.sub('<[^>]+>','',s)).strip()
rows=[]
for level in ['Easy','Medium','Hard','Elite']:
    for ident,body in re.findall(r'<tr data-rowid="([^"]+)">(.*?)</tr>',(pages/(level+'_Daemonheim_achievements.html')).read_text(encoding='utf-8'),re.S):
        cells=[clean(t) for t in re.findall(r'<td[^>]*>(.*?)</td>',body,re.S)]
        row=dict(id=int(ident),tier=level,name=cells[1],description=cells[2])
        rows.append(row)
        print(row['id'],row['tier'],row['name'],'|',row['description'])
(pages.parent/'dg-tasks/achievement-roster.json').write_text(json.dumps(rows,indent=2))
