import json, subprocess, urllib.parse
F=['page_name','page_name_sub','id','name','combat_level','life_points','attack_level','ranged_level','magic_level','defence_level','melee_max_hit','ranged_max_hit','magic_max_hit','is_aggressive','primary_attack_style','slayer_level','slayer_experience','slayer_category','armour','attack_rate','combat_experience']
allrows=[]; off=0
while True:
    q="bucket('infobox_monster').select(%s).limit(500).offset(%d).run()"%(",".join("'%s'"%f for f in F),off)
    out=subprocess.run(["curl","-s","https://runescape.wiki/api.php?action=bucket&format=json&query="+urllib.parse.quote(q)],capture_output=True,text=True).stdout
    rows=json.loads(out).get("bucket",[])
    allrows+=rows
    print(off,len(rows))
    if len(rows)<500: break
    off+=500
json.dump(allrows,open("infobox_monster_all.json","w"))
print(len(allrows))
