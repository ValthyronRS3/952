from pathlib import Path
import sys,json
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import verify_950_lodestones as c
import verify_950_ui_scripts as d
p=Path('tools/authenticity-20261001');ins,tail=c.script(18330)
(p/'nexus-tooltip-18330.txt').write_text('\n'.join(str(i)+' '+x for i,x in enumerate(d.lines(ins))))
for page in json.loads((p/'nexus-more-wiki.json').read_text())['query']['pages']:
 if page['title'].startswith('Transcript:'):(p/(page['title'].replace(':','_').replace(' ','_')+'.wikitext')).write_text(page['revisions'][0]['slots']['main']['content'])
