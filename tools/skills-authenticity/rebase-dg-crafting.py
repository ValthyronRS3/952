"""Apply only root33's literal integration hooks to current main and retain new catalogue metadata."""
from pathlib import Path
import ast,sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as cache
stage=root/'tools/skills-authenticity/dg-crafting-stage';main=root/'Valthyron952/game/com/rs/game/player/client'
tree=ast.parse((root/'tools/skills-authenticity/stage-dg-crafting.py').read_text())
patches=next(ast.literal_eval(node.value) for node in tree.body if isinstance(node,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='patches' for t in node.targets))
for name,edits in patches.items():
 text=(main/name).read_text(encoding='cp1252');assert 'Native950DgCrafting' not in text,name
 for old,new in edits:assert text.count(old)==1,(name,old);text=text.replace(old,new)
 (stage/name).write_text(text,encoding='cp1252')
catalog=(root/'Valthyron952/resources/native950/production-ui-catalog-950.properties').read_text()
for category in list(range(6899,6919))+[3910,3911]+list(range(5181,5189)):
 parent,names=(6894,6895) if 6899<=category<=6908 else (6896,6897) if 6909<=category<=6918 else (3908,3909)
 catalog=catalog.replace(f'category.{category}.root=-1',f'category.{category}.root={parent}').replace(f'category.{category}.names=-1',f'category.{category}.names={names}')
for n in [6894,6895,6896,6897,3908,3909]:
 key=f'enum.{n}=';value=hashlib.sha256(cache.archive(17,n>>8)[n&255]).hexdigest()
 if key not in catalog:catalog+='\n'+key+value+'\n'
(stage/'resources/native950/production-ui-catalog-950.properties').write_text(catalog)
print('Rebased root33 integration hooks and catalogue, preserving published77 Smithing.')
