import re,sys
src=open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\cooking\Module_Skill_calc_Cooking_data.wikitext",encoding="utf-8").read()
cat=None
out=[]
for m in re.finditer(r'methods\["([^"]+)"\]\s*=|\{\s*\n\s*name\s*=\s*"([^"]+)"(.*?)\n\s*\}',src,re.S):
    if m.group(1): cat=m.group(1); continue
    name=m.group(2); body=m.group(3)
    def g(k,default=""):
        mm=re.search(r'\b'+k+r'\s*=\s*("([^"]*)"|([\d.]+)|(true|false))',body)
        if not mm: return default
        return mm.group(2) if mm.group(2) is not None else (mm.group(3) or mm.group(4))
    mat=re.search(r'material\s*=\s*\{([^}]*)\}',body)
    mats=mat.group(1).replace('\n',' ').strip() if mat else ""
    out.append((cat,name,g("title"),g("level"),g("xp"),mats,g("members"),g("noBurn")))
for r in out: print("\t".join(r))
print(len(out),file=sys.stderr)
