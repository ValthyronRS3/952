import pickle
r=pickle.load(open('client_refs.pkl','rb'))
def runs(b, minlen=6):
    refs=sorted((a,o) for o,v in r[b]['refs'].items() for a,mn,ops,fo in v if mn=='lea' and fo==0)
    out=[]
    i=0
    while i<len(refs)-1:
        j=i+1; step=refs[j][0]-refs[i][0]
        if step>0x100: i+=1; continue
        while j+1<len(refs) and refs[j+1][0]-refs[j][0]==step: j+=1
        seg=refs[i:j+1]
        if len(seg)>=minlen and len({r[b]['sizes'][o] for _,o in seg})==1 and len({o for _,o in seg})==len(seg):
            out.append((hex(seg[0][0]),hex(step),[o for _,o in seg],r[b]['sizes'][seg[0][1]]))
        i=j if j>i+1 else i+1
    return out
if __name__=='__main__':
    for b in (950,952):
        print(b)
        for x in runs(b): print('  ',x)
