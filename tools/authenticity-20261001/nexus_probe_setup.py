from pathlib import Path
import re
p=Path('tools/authenticity-20261001')
s=(p/'RunePouchCacheProbe.java').read_text().replace('RunePouchCacheProbe','NexusCacheProbe');s=re.sub(r'new int\[\]\{[^}]+\}','new int[]{56141,56142,56143,59360,55630,55632,55634,55636,55638,55603,2355,1607}',s);(p/'NexusCacheProbe.java').write_text(s)
s=(p/'fetch_nexus.py').read_text();s=s.replace("'Deathwarden nexus',", "\"The Devourer's Nexus\",'Nexuses','Transcript:Deathwarden nexus',");s=s.replace("'nexus-wiki.json'","'nexus-more-wiki.json'");(p/'fetch_nexus_more.py').write_text(s)
