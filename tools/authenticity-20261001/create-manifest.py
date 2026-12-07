import hashlib,json,pathlib,datetime
root=pathlib.Path.cwd();backup=root/'backups/authenticity-20261001';entries=[]
start=datetime.datetime(2026,10,2,2,26,25,tzinfo=datetime.timezone.utc).timestamp()
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
for parent in ['Valthyron952/game','Valthyron952/resources','Valthyron952/tests']:
 folder=root/parent
 if not folder.exists():continue
 for p in folder.rglob('*'):
  if not p.is_file() or p.stat().st_mtime<start:continue
  rel=p.relative_to(root);b=backup/rel;new=digest(p)
  if b.exists():
   old=digest(b)
   if old==new:continue
  else:old=None
  entries.append({'path':rel.as_posix(),'originalBackup':str(b.relative_to(root)).replace('\\','/') if b.exists() else None,'beforeSha256':old,'currentSha256':new,'bytes':p.stat().st_size})
path=root/'tools/authenticity-20261001/change-manifest.json';path.write_text(json.dumps({'scope':'Files modified during the authorized work window in game/resources/test; original backups where available. Runtime deployments recorded separately.','files':entries},indent=2)+'\n')
print('Manifest:',len(entries),'source/resource/test files;',sum(e['originalBackup'] is not None for e in entries),'with original backups.')

