import json,re,pathlib
p=pathlib.Path('tools/authenticity-20261001')
data=json.loads((p/'rune-pouches-wiki.json').read_text())
rows=[]
for page in data['query']['pages']:
 s=page['revisions'][0]['slots']['main']['content']
 ids=re.findall(r'^\|id[12]\s*=\s*(\d+)',s,re.M)
 print(page['title'],ids)
 rows+=list(map(int,ids))
s='''package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public class RunePouchCacheProbe {public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{IDS}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+"\\t"+d.getName()+"\\t"+Arrays.toString(d.inventoryOptions)+"\\t"+Arrays.toString(d.getEquipmentOptions())+"\\t"+d.clientScriptData);}System.exit(0);}}
'''.replace('IDS',','.join(map(str,rows)))
(p/'RunePouchCacheProbe.java').write_text(s)
