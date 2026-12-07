# Generates resources/native950/construction-fourthpass-950.tsv from the committed evidence table
# reports/construction-cache-vs-wiki-950.tsv (itself produced by tools/Native950ConstructionFourthPassProbe.java
# joined to the Category:Furniture wiki extract).
#
#   awk -F'\t' -f tools/build-construction-table.awk reports/construction-cache-vs-wiki-950.tsv
#
# Output columns: itemId  family  xp  xpSource  name
#   family    FURNITURE | PLANK | REFINED | FRAME | MASONRY | PROTEAN
#   xpSource  cache  -> xp must equal the item's cache param 2697/10 (re-verified at load time)
#             wiki   -> no cache field carries this XP; the value is the wiki Infobox Recipe skill1exp
# Level, build ticks, tools, inputs and alternative-material structs always come from the cache.
BEGIN{
  split("960 8778 54860 8780 54862 54864 8782 54866 54868 54870 63190",a," ");for(i in a)fam[a[i]]="PLANK"
  split("54444 54446 54836 54448 54838 54840 54450 54842 54844 54846 63437",b," ");for(i in b)fam[b[i]]="REFINED"
  split("54452 54454 54848 54456 54850 54852 54458 54854 54856 54858 63439",c," ");for(i in c)fam[c[i]]="FRAME"
  fam["54460"]="MASONRY"
  for(id=55168;id<=55177;id++)fam[id]="PROTEAN"
  for(id=56719;id<=56728;id++)fam[id]="PROTEAN"
  # 61880 duplicates 61929 (Crude wooden chair) but consumes the unreachable starter-pack plank 63212;
  # 63212/63211 are the "Construction supplies" starter duplicates of 960/1511. Both excluded.
  skip["61880"]=1;skip["63212"]=1
  print "# itemId\tfamily\txp\txpSource\tname"
}
NR==1{next}
{
  id=$1;name=$2;cacheXp=$4;wikiXp=$13
  if(id in skip)next
  f=(id in fam)?fam[id]:((wikiXp!="")?"FURNITURE":"")
  if(f=="")next                      # Fort Forinthry buildings and the 57 undocumented decoratives
  if(f=="FURNITURE"){xp=wikiXp;src="wiki"}else{if(cacheXp=="")next;xp=cacheXp;src="cache"}
  gsub(/,/,"",xp)
  if(xp+0<=0)next
  printf "%s\t%s\t%s\t%s\t%s\n",id,f,xp,src,name
}
