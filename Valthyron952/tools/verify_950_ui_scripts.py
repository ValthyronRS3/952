#!/usr/bin/env python3
"""Compare 947/950 CS2 instructions without changing either cache or any server source.

Only --output / --self-check-output write derived evidence. The opcode map is inferred
from thousands of independently compiled script pairs, never from packet-writer output.
Equal normalized instructions prove equal script programs under that map; they do not
prove unchanged native opcode implementation or unchanged called data/scripts.

Round 3 (decoder3 stream) additions:
  * Operand widths are no longer inferred at all: both client executables register every CS2
    operation through one helper that stores {handler, u16 opcode, flag byte}, and the flag
    byte is the wide/narrow operand discriminator. The tables live in
    reports/r3-decoder3-cs2-registry-<rev>.tsv (tools/decoder3/cs2_registry_scan.py).
    Every width the previous pass had solved from the footers is reproduced by that flag,
    and the solver still runs as a cross-check that must agree.
  * The two registration orders are aligned on the opcode pairs the script corpus proves, so
    every one of the 2,244 947 opcodes gets its 950 counterpart and each proven pair is
    re-derived with itself removed from the anchor set.
  * Every 947 and 950 script now decodes with a footer-consistent instruction count.

TOP50 #2 (decoder stream) additions:
  * WIDTHS947: operand widths for the 17 947 opcodes the FOUR/THREE table never covered,
    each the unique width that makes every 947 script using it meet its own footer
    instruction count and code boundary (99 of the 100 previously refused 947 scripts decode).
  * 950 operand widths for opcodes with no exact 947 seed pair, solved the same way against
    the 950 footers ("footer" evidence); where a single-occurrence opcode is ambiguous
    between one and four bytes (opcode 0x0000 is a real mapped 950 opcode, so a wrong
    4-byte width can resynchronise on the zero high bytes of the next 4-byte operand), the
    positional alignment with the script's 947 counterpart decides ("positional" evidence:
    same instruction count, every other opcode equal through the map).
  * --self-check: decodes every 950 script and reports decoded-count-versus-footer for all
    of them, pins script 6793 at 159 instructions, and lists the scripts still refused with
    their feasible widths. Unknown opcodes are never assigned a width by assumption.
"""
import argparse, collections, difflib, hashlib, itertools, json, os, re, sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
PROJECT = Path(os.environ.get("REV950_PROJECT", r"C:\Users\developer\Desktop\950RevTest"))
NATIVE947_TOOLS = Path(os.environ.get("NATIVE947_TOOLS", r"C:\Users\developer\Desktop\AstraNXT\OpenNXT\tools"))
OLD_CACHE = Path(os.environ.get("REV947_CACHE", r"C:\Users\developer\Desktop\rs3cache\cache"))
sys.path.insert(0, str(NATIVE947_TOOLS))
import inspect_native947_interface_slots as cache
FOUR = {0x35e,0x592,0x713,0x647,0x412,0xab,0x454,0x73d,0x3f2,0x25a,0x717,0x895,0x267,0x51a,0x56,0x96,0x639,0x1ca,0x195}
THREE = {0x30,0xa2}
# Solved against the 947 footers by the previous pass. Nine 4-byte operands, eight 1-byte.
# Kept as the historical record: the client table below must reproduce every one of them.
SOLVED947 = {0xf6:4,0x18b:4,0x24d:4,0x40b:4,0x447:4,0x4d0:4,0x68b:4,0x6bb:4,0x790:4,
             0x155:1,0x1b0:1,0x2ba:1,0x411:1,0x4c3:1,0x4ec:1,0x5fa:1,0x8a6:1}
PUSH = 0x511

# --- the client's own operand-width table -------------------------------------------------
# Both clients register every CS2 operation through one helper that stores a 16-byte record
# {handler pointer, u16 opcode, flag byte}; tools/decoder3/cs2_registry_scan.py extracts all
# of them read-only into reports/r3-decoder3-cs2-registry-<rev>.tsv. The flag byte is the
# wide/narrow operand discriminator: in 947 the 37 opcodes carrying it are exactly the 19
# FOUR opcodes, the 2 THREE opcodes, PUSH and the nine 4-byte opcodes the footer search had
# solved - and none of the eight 1-byte opcodes it had solved. No opcode carrying the flag
# was ever decoded as 1-byte in the 20,576 exactly-decoding 947 scripts.
REGISTRY = {947: HERE.parent / "reports/r3-decoder3-cs2-registry-947.tsv",
            950: HERE.parent / "reports/r3-decoder3-cs2-registry-950.tsv"}


def load_registry(rev):
    rows = []
    for line in REGISTRY[rev].read_text(encoding="utf-8").splitlines()[1:]:
        f = line.split("\t")
        rows.append((int(f[0], 16), int(f[1], 16), int(f[2], 16), f[3]))
    return rows


REG947 = load_registry(947)
REG950 = load_registry(950)

# Operation names a minority of handlers pass to their own diagnostic formatter and that
# survive as .rdata strings; recovered per revision by tools/decoder3/cs2_opcode_names.py,
# kept only where the handler reaches exactly one name and the name exactly one handler.
OPNAMES = HERE.parent / "reports/r3-decoder3-cs2-opnames.tsv"


def load_opnames():
    a947, a950 = {}, {}
    for line in OPNAMES.read_text(encoding="utf-8").splitlines()[1:]:
        o947, o950, name, h947, h950 = line.split("\t")
        if o947:
            a947[int(o947, 16)] = name
        if o950:
            a950[int(o950, 16)] = name
    return a947, a950


CLIENT_NAMES947, CLIENT_NAMES950 = load_opnames()
WIDE947 = {op for op, h, s, fl in REG947 if fl == "1"}
WIDE950 = {op for op, h, s, fl in REG950 if fl == "1"}
# 947 keeps the packed varbit id+flag operand at three bytes; 950 widens it to four.
WIDTHS947 = {op: ((3 if op in THREE else 4) if op in WIDE947 else 1) for op, h, s, fl in REG947}
WIDTHS950_CLIENT = {op: (4 if op in WIDE950 else 1) for op, h, s, fl in REG950}
for _op in FOUR:
    assert WIDTHS947[_op] == 4, hex(_op)
for _op in THREE:
    assert WIDTHS947[_op] == 3, hex(_op)
for _op, _w in SOLVED947.items():
    assert WIDTHS947[_op] == _w, (hex(_op), _w, WIDTHS947[_op])
NATIVE950 = 0x10000   # marker: an unmapped 950 opcode decoded by its solved width (old = NATIVE950 | opcode950)
CANDIDATE_WIDTHS = (1,2,3,4,8)
NAMES = {0x35e:'iload',0x592:'istore',0x25a:'sload',0x717:'sstore',0x895:'gosub',0x495:'return',0x713:'branch',0x647:'branch_eq',0x412:'branch_ne',0x511:'push',0x51a:'switch',0x1ca:'getvar',0x195:'setvar',0x30:'getvarbit',0xa2:'setvarbit',0x1d:'add',0x51e:'multiply',0x585:'divide',0x59d:'scale',0x1f9:'max',0x4d3:'min',0x4d8:'current_stat'}

def width947(op):
    return WIDTHS947.get(op, 4 if op in FOUR else 3 if op in THREE else 1)

def all_scripts(path):
    cache.FLAT=Path(path)
    cache.archive.cache_clear()
    cache.reference.cache_clear()
    ids=list(cache.reference(12))
    print("READ",path,"scripts",len(ids),flush=True)
    with ThreadPoolExecutor(max_workers=12) as pool:
        rows=list(pool.map(lambda sid:(sid,cache.archive(12,sid)[0]),ids))
    print("READ COMPLETE",path,flush=True)
    return dict(rows)

def footer(data):
    end=len(data)-int.from_bytes(data[-2:],'big')-18
    return end,int.from_bytes(data[end:end+4],'big')

def decode(data, inverse=None, widths950=None):
    end,count=footer(data)
    p=data.index(0)+1
    ins=[]
    while p<end:
        start=p; op=int.from_bytes(data[p:p+2],'big');p+=2
        if inverse is None: old=op
        else:
            old=inverse.get(op)
            if old is None:
                if widths950 and op in widths950: old=NATIVE950|op
                else: raise ValueError('unmapped opcode %04x at %d'%(op,start))
        if old==PUSH:
            kind=data[p];p+=1
            if kind==2:
                q=data.index(0,p);value=data[p:q].decode('cp1252',errors='replace');p=q+1
            elif kind in (0,1):
                width=8 if kind==1 else 4
                value=int.from_bytes(data[p:p+width],'big',signed=True);p+=width
            else: raise ValueError('unsupported push type %d'%kind)
            arg=(kind,value)
        else:
            if old&NATIVE950: width=widths950[op]
            elif inverse is not None and old in THREE: width=4
            else: width=width947(old)
            arg=int.from_bytes(data[p:p+width],'big',signed=width==4);p+=width
        ins.append((start,p,old,arg,data[start+2:p]))
    if p!=end or len(ins)!=count: raise ValueError('bad boundary/count %d/%d %d/%d'%(p,end,len(ins),count))
    # Include locals, arguments, switches and switch-target offsets in equality.
    return ins,data[end:]

def normalize(ins): return [(op,arg) for a,b,op,arg,raw in ins]
def opname(op): return ('950:%04x'%(op&0xffff)) if op&NATIVE950 else NAMES.get(op,'')
def lines(ins): return ['%04x %-12s %r'%(op&0xffff,opname(op),arg) for a,b,op,arg,raw in ins]
def sha(d): return hashlib.sha256(d).hexdigest()

def unknown_opcodes(data, inverse, widths950, push950):
    """Tolerant scan: the unmapped opcodes met when unknown operands are assumed one byte."""
    end,count=footer(data); p=data.index(0)+1; out=[]
    while p<end:
        op=int.from_bytes(data[p:p+2],'big'); p+=2
        if op==push950:
            kind=data[p]; p+=1
            if kind==2: p=data.index(0,p)+1
            elif kind in (0,1): p+=8 if kind==1 else 4
            else: break
        else:
            old=inverse.get(op)
            if old is not None: p+=4 if old in THREE else width947(old)
            elif op in widths950: p+=widths950[op]
            else:
                if op not in out: out.append(op)
                p+=1
    return out

def feasible(data, inverse, widths950, push950, unknown):
    """Every width assignment for `unknown` under which the script decodes exactly with no other unknown opcode."""
    sols=[]
    for ws in itertools.product(CANDIDATE_WIDTHS, repeat=len(unknown)):
        trial=dict(widths950); trial.update(dict(zip(unknown,ws)))
        try: decode(data,inverse,trial); sols.append(ws)
        except (ValueError,IndexError,KeyError): pass
    return sols

def aligns(i950, i947, inverse, push950, unknown_widths):
    """Positional agreement: equal length, pushes of equal kind, mapped opcodes equal, unknown 950 opcodes opposite a 947 opcode of the same width and operand value."""
    if len(i950)!=len(i947): return None
    opposite={}
    for (a,b,o9,arg9,raw9),(c,d,o4,arg4,raw4) in zip(i950,i947):
        if o9==PUSH or o4==PUSH:
            if not (o9==PUSH and o4==PUSH and arg9[0]==arg4[0]): return None
            continue
        if o9&NATIVE950:
            op=o9&0xffff
            if width947(o4)!=unknown_widths[op] or arg9!=arg4: return None
            if opposite.setdefault(op,o4)!=o4: return None
        elif o9!=o4: return None
    return opposite

def solve_widths950(new, old, old_decoded, inverse, push950):
    """Return ({opcode950: {'width','evidence','scripts',['opcode947']}}, {sid: unresolved detail})."""
    widths={}; evidence={}; positional={}
    failing={}
    for sid,data in new.items():
        try: decode(data,inverse)
        except (ValueError,IndexError): failing[sid]=data
    def unknown_of(sid): return unknown_opcodes(failing[sid],inverse,{k:v for k,v in widths.items()},push950)
    # Pass 1: unique footer solutions, iterated as shared opcodes resolve.
    for _ in range(12):
        changed=False
        for sid in list(failing):
            unk=[op for op in unknown_of(sid) if op not in widths]
            if not unk or len(unk)>4: continue
            sols=feasible(failing[sid],inverse,widths,push950,unk)
            if len(sols)==1:
                for op,w in zip(unk,sols[0]):
                    widths[op]=w; evidence.setdefault(op,{'width':w,'evidence':'footer','scripts':[]})['scripts'].append(sid)
                changed=True
        if not changed: break
    # Pass 2: positional alignment with the 947 counterpart for ambiguous single scripts.
    for _ in range(4):
        changed=False
        for sid in list(failing):
            if sid not in old_decoded: continue
            unk=[op for op in unknown_of(sid) if op not in widths]
            if not unk or len(unk)>4: continue
            sols=feasible(failing[sid],inverse,widths,push950,unk)
            if len(sols)<2: continue
            hits=[]
            for ws in sols:
                trial=dict(widths); trial.update(dict(zip(unk,ws)))
                i950,_=decode(failing[sid],inverse,trial)
                opp=aligns(i950,old_decoded[sid][0],inverse,push950,trial)
                if opp is not None: hits.append((ws,opp))
            if len(hits)==1:
                ws,opp=hits[0]
                for op,w in zip(unk,ws):
                    widths[op]=w
                    row=evidence.setdefault(op,{'width':w,'evidence':'positional','scripts':[]}); row['scripts'].append(sid)
                    if op in opp:
                        row['opcode947']=hex(opp[op]); positional.setdefault(hex(opp[op]),{'opcode950':hex(op),'width':w,'scripts':[]})['scripts'].append(sid)
                changed=True
        if not changed: break
    unresolved={}
    for sid,data in failing.items():
        try: decode(data,inverse,widths)
        except (ValueError,IndexError):
            unk=[op for op in unknown_of(sid) if op not in widths]
            sols=feasible(data,inverse,widths,push950,unk) if 0<len(unk)<=4 else []
            unresolved[sid]={'unknownOpcodes':[hex(o) for o in unk],'feasibleWidths':[list(s) for s in sols],'has947':sid in old,'947decodes':sid in old_decoded}
    return evidence,positional,unresolved

def align_registrations(exact):
    """Align the two registration orders, anchored on the pairs the script corpus proves.

    Both clients register their CS2 operations in source order; the pairs the corpus already
    proves are strictly increasing in BOTH orders, so the two lists are one sequence with
    insertions. Pairing the unmapped opcodes inside each gap positionally is forced wherever
    the gap holds the same number of opcodes on both sides. Leave-one-out removes each anchor
    in turn and re-pairs its gap: an anchor the alignment reproduces on its own is
    corroborated independently of the script corpus.
    """
    o947 = [r[0] for r in REG947]; o950 = [r[0] for r in REG950]
    i947 = {o:i for i,o in enumerate(o947)}; i950 = {o:i for i,o in enumerate(o950)}
    h947 = {r[0]:r[1] for r in REG947}; h950 = {r[0]:r[1] for r in REG950}
    anchors = sorted((i947[a], i950[b]) for a,b in exact.items() if a in i947 and b in i950)
    monotone = all(anchors[k][0] < anchors[k+1][0] and anchors[k][1] < anchors[k+1][1]
                   for k in range(len(anchors)-1))
    forced = {}; unbalanced = []
    prev = (-1,-1)
    for a in anchors + [(len(o947), len(o950))]:
        g1 = list(range(prev[0]+1, a[0])); g2 = list(range(prev[1]+1, a[1]))
        if len(g1) == len(g2):
            for x,y in zip(g1,g2): forced[o947[x]] = o950[y]
        elif g1 or g2:
            unbalanced.append({'opcodes947':[hex(o947[i]) for i in g1], 'opcodes950':[hex(o950[i]) for i in g2]})
        prev = a
    reproduced = []; notforced = []; contradicted = []
    for k,(x,y) in enumerate(anchors):
        lo = anchors[k-1] if k else (-1,-1)
        hi = anchors[k+1] if k+1 < len(anchors) else (len(o947), len(o950))
        g1 = list(range(lo[0]+1, hi[0])); g2 = list(range(lo[1]+1, hi[1]))
        a, b = o947[x], o950[y]
        if len(g1) != len(g2):
            notforced.append(hex(a)); continue
        got = dict(zip([o947[i] for i in g1],[o950[j] for j in g2]))
        (reproduced if got.get(a) == b else contradicted).append(hex(a))
    return {'registrations947':len(REG947), 'registrations950':len(REG950),
            'anchors':len(anchors), 'strictlyIncreasingInBoth':monotone,
            'forcedNewPairs':len(forced), 'totalCorrespondence':len(forced)+len(anchors),
            'newIn950':sorted(hex(o) for o in set(o950) - {forced.get(a, exact.get(a)) for a in o947}),
            'unbalancedSegments':unbalanced,
            'leaveOneOut':{'reproduced':len(reproduced), 'notForced':notforced, 'contradicted':contradicted},
            'alignment947to950':{hex(a):hex(b) for a,b in sorted(forced.items())},
            'handlers':{'947':{hex(k):hex(v) for k,v in sorted(h947.items())},
                        '950':{hex(k):hex(v) for k,v in sorted(h950.items())}}}


def category_source(name):
    for path in (HERE.parent/f'game/com/rs/game/player/client/Native950{name}.java', PROJECT/f'Valthyron952/game/com/rs/game/player/client/Native950{name}.java'):
        if path.is_file(): return path.read_text(encoding='latin-1')
    raise FileNotFoundError(name)

def main():
    a=argparse.ArgumentParser();a.add_argument('--old-cache',default=str(OLD_CACHE))
    a.add_argument('--new-cache',default=str(PROJECT/'cache'));a.add_argument('--output',type=Path)
    a.add_argument('--dump',nargs='*',type=int,default=[])
    a.add_argument('--self-check',action='store_true',help='decoded instruction count vs footer for every 950 script')
    a.add_argument('--self-check-output',type=Path)
    args=a.parse_args()
    old=all_scripts(args.old_cache);new=all_scripts(args.new_cache)
    old_decoded={};failed_old={};votes=collections.defaultdict(collections.Counter);seeds=[]
    for sid,data in old.items():
        try: old_decoded[sid]=decode(data)
        except (ValueError,IndexError) as ex:failed_old[sid]=str(ex)
    for sid,(ins,tail) in old_decoded.items():
        data=old[sid];other=new.get(sid)
        if other is None or data[:ins[0][0]]!=other[:ins[0][0]]:continue
        cursor=ins[0][0];pairs=[]
        for p,q,op,arg,raw in ins:
            code=int.from_bytes(other[cursor:cursor+2],'big');cursor+=2
            # 950 widens packed varbit id+flag operands from three bytes to four.
            # Comparing their numeric operand, every other literal and the exact
            # full metadata rejects a false alignment instead of accepting drift.
            width=len(raw)+(1 if op in THREE else 0)
            candidate=other[cursor:cursor+width];cursor+=width
            if op in THREE:
                same=len(candidate)==width and int.from_bytes(candidate,'big')==arg
            else:same=candidate==raw
            if not same:break
            pairs.append((op,code))
        else:
            if other[cursor:]!=tail:continue
            seeds.append(sid)
            for op,code in pairs:votes[op][code]+=1
    mapping={};ambiguity={}
    for op,c in votes.items():
        top,n=c.most_common(1)[0]
        if n>=1 and n/sum(c.values())>=0.995: mapping[op]=top
        else: ambiguity[hex(op)]=dict(c)
    # This input placeholder operation occurs only in changed script programs.
    # Native registrations and their callbacks independently establish the pair:
    # 947 0x140048ed8 -> 0x1401df4a0 -> 0x1401cea10;
    # 950 0x1400493bd -> 0x1401e69e0 -> 0x1401d5f30.
    # Both callbacks own cc_if_input_setemptytext, pop string + two ints,
    # copy the placeholder and OR/store its colour. Widget type moved 11 -> 12.
    mapping[0x576]=0x443
    inverse={v:k for k,v in mapping.items()}
    if len(inverse)!=len(mapping):raise RuntimeError('opcode map is not bijective')
    push950=mapping[PUSH]
    # The corpus solver still runs, but only as a cross-check: every width it can solve from
    # the 950 footers (or from the 947 positional alignment) must equal the client's own flag.
    widthEvidence,positional,unresolved=solve_widths950(new,old,old_decoded,inverse,push950)
    corpusDisagree={hex(op):{'corpus':row['width'],'client':WIDTHS950_CLIENT.get(op),'evidence':row['evidence']}
                    for op,row in widthEvidence.items() if WIDTHS950_CLIENT.get(op)!=row['width']}
    if corpusDisagree: raise RuntimeError('client/corpus operand width disagreement %s'%corpusDisagree)
    registration=align_registrations(mapping)
    if registration['leaveOneOut']['contradicted']:
        raise RuntimeError('registration alignment contradicts the exact map %s'%registration['leaveOneOut']['contradicted'])
    # Decode with the client's table; it is defined for every registered 950 opcode.
    widths950=dict(WIDTHS950_CLIENT)
    new_decoded={};failed_new={}
    for sid,data in new.items():
        try:new_decoded[sid]=decode(data,inverse,widths950)
        except (ValueError,IndexError) as ex:failed_new[sid]=str(ex)
    scripts={};categories={}
    for name in ('Settings','WorldMap'):
        source=category_source(name)
        ids=set(map(int,re.findall(r'pin\(12,\s*(\d+),',source)))
        # Include directly called scripts even when the source forgot to pin them.
        ids.update(map(int,re.findall(r'runClientScript\((\d+)',source)))
        if name=='WorldMap':
            ids.update(int(x) for x in re.findall(r'SCRIPT_(?:INIT|LOAD|CLOSE|OPEN)\s*=\s*(\d+)',source))
        categories[name]=sorted(ids)
        for sid in ids:
            row={'sha947':sha(old[sid]) if sid in old else None,'sha950':sha(new[sid]) if sid in new else None}
            if sid not in old_decoded or sid not in new_decoded:
                row.update(status='undecoded',oldError=failed_old.get(sid),newError=failed_new.get(sid))
            else:
                oi,ot=old_decoded[sid];ni,nt=new_decoded[sid]
                row['arguments947']=[int.from_bytes(ot[n:n+2],'big') for n in (10,12,14)]
                row['arguments950']=[int.from_bytes(nt[n:n+2],'big') for n in (10,12,14)]
                row['locals947']=[int.from_bytes(ot[n:n+2],'big') for n in (4,6,8)]
                row['locals950']=[int.from_bytes(nt[n:n+2],'big') for n in (4,6,8)]
                same=normalize(oi)==normalize(ni) and ot==nt
                row.update(status='recompiled_identical_program' if same else 'changed_program',instructions947=len(oi),instructions950=len(ni),metadataEqual=ot==nt, lowSupportOpcodes=[hex(op) for op in sorted({i[2] for i in ni}) if not op&NATIVE950 and votes[op][mapping[op]]<3],
                    calls947=sorted(set(arg for p,q,op,arg,raw in oi if op==0x895)),calls950=sorted(set(arg for p,q,op,arg,raw in ni if op==0x895)))
                if not same:row['diff']=list(difflib.unified_diff(lines(oi),lines(ni),fromfile='947',tofile='950',lineterm=''))
            scripts[str(sid)]=row
    for sid in args.dump:
        print('SCRIPT',sid)
        if sid in new_decoded:
            for i,line in enumerate(lines(new_decoded[sid][0])):print('%4d'%i,line)
        else:print('UNDECODED',failed_new.get(sid));print('947 BASELINE');print('\n'.join(lines(old_decoded[sid][0])))
    # Self-check: every decoded script met its footer by construction (decode() refuses otherwise);
    # report the refused ones explicitly and pin the historical desync fixture.
    ins6793,_=decode(new[6793],inverse,widths950)
    unresolved={sid:row for sid,row in unresolved.items() if sid in failed_new}
    correspondence=dict(mapping)
    correspondence.update({int(k,16):int(v,16) for k,v in registration['alignment947to950'].items()})
    counterpart={v:k for k,v in correspondence.items()}
    # Third, independent check on the correspondence: an opcode named in both revisions must
    # carry the same name on both sides of the pair.
    nameAgree=[];nameDisagree=[]
    for a,b in sorted(correspondence.items()):
        if a in CLIENT_NAMES947 and b in CLIENT_NAMES950:
            (nameAgree if CLIENT_NAMES947[a]==CLIENT_NAMES950[b] else nameDisagree).append(
                {'947':hex(a),'950':hex(b),'name947':CLIENT_NAMES947[a],'name950':CLIENT_NAMES950[b]})
    if nameDisagree: raise RuntimeError('client operation names contradict the correspondence %s'%nameDisagree)
    selfcheck={'950total':len(new),'950decoded':len(new_decoded),'950refused':len(failed_new),'refused':sorted(failed_new),
        'script6793':{'instructions':len(ins6793),'footer':footer(new[6793])[1],'sha256':sha(new[6793])},
        'widths950':{'client':len(WIDTHS950_CLIENT),'clientWide':len(WIDE950),
                     'corpusCrossChecked':len(widthEvidence),
                     'footer':sum(1 for r in widthEvidence.values() if r['evidence']=='footer'),
                     'positional':sum(1 for r in widthEvidence.values() if r['evidence']=='positional')},
        'registration':{k:registration[k] for k in ('registrations947','registrations950','anchors','strictlyIncreasingInBoth','forcedNewPairs','totalCorrespondence','leaveOneOut')},
        'clientOperationNames':{'named947':len(CLIENT_NAMES947),'named950':len(CLIENT_NAMES950),'pairedAndNamedInBoth':len(nameAgree),'sameName':len(nameAgree),'differentName':len(nameDisagree)},
        'unresolved':{str(k):v for k,v in unresolved.items()}}
    if len(ins6793)!=159 or footer(new[6793])[1]!=159:raise RuntimeError('script 6793 regression: %d decoded, footer %d'%(len(ins6793),footer(new[6793])[1]))
    report={'method':'Paired logical CS2 script operands and full metadata, bijective opcode normalization with per-op support counts and independent native checks for selected rare opcodes. Operand widths now come from the clients own registration table (one flag byte per opcode, read-only from both executables); the footer/positional solutions of the previous pass are kept as a cross-check and must agree. The 947->950 correspondence is corroborated, and extended to every registered opcode, by aligning the two registration orders on the pairs the corpus proves. Not proof of native handler/data/callee semantics.',
        'coverage':{'947total':len(old),'950total':len(new),'947decoded':len(old_decoded),'950decoded':len(new_decoded),'exactOperandSeedPairs':len(seeds),'opcodeMappings':len(mapping),'registrationCorrespondence':registration['totalCorrespondence'],'950widthSolvedOpcodes':len(widths950),'950unresolvedScripts':len(unresolved)},
        'opcodeMap947to950':{hex(k):{'opcode950':hex(v),'support':votes[k][v],'total':sum(votes[k].values()),
                                     'registrationLeaveOneOut':('notForced' if hex(k) in registration['leaveOneOut']['notForced'] else 'reproduced'),
                                     'clientName':CLIENT_NAMES950.get(v) or CLIENT_NAMES947.get(k)} for k,v in sorted(mapping.items())},
        'opcodeWidths947Solved':{hex(k):v for k,v in sorted(SOLVED947.items())},
        'opcodeWidthsClient947':{hex(k):v for k,v in sorted(WIDTHS947.items())},
        'opcodeWidthsClient950':{hex(k):v for k,v in sorted(WIDTHS950_CLIENT.items())},
        'opcodeWidths950':{hex(k):dict(row,counterpart947=(hex(counterpart[k]) if k in counterpart else None),
                                       client=WIDTHS950_CLIENT.get(k)) for k,row in sorted(widthEvidence.items())},
        'registrationAlignment':registration,
        'clientOperationNames':{'947':{hex(k):v for k,v in sorted(CLIENT_NAMES947.items())},'950':{hex(k):v for k,v in sorted(CLIENT_NAMES950.items())},'agreementAcrossTheCorrespondence':nameAgree},
        'opcodeMapPositional947to950':positional,
        'unresolvedScripts950':{str(k):v for k,v in sorted(unresolved.items())},
        'nativeOpcodeEvidence':{'0x576->0x443':{'947handler':'0x1401df4a0','947callback':'0x1401cea10','950handler':'0x1401e69e0','950callback':'0x1401d5f30','meaning':'cc_if_input_setemptytext: string + two ints; copy placeholder and OR/store colour; widget type11->12'},'0x339->0x4e5':{'947handler':'0x14017f0a0','950handler':'0x140184370','meaning':'same map coordinate unpack and region bounds operations'},'0x1f7->0x365':{'947handler':'0x14017e710','950handler':'0x1401839e0','meaning':'map state reset with constant1'}}, 'ambiguousOpcodes':ambiguity,'categories':categories,'scripts':scripts,'selfCheck':selfcheck}
    print('COVERAGE',report['coverage'])
    for name,ids in categories.items():
        print(name,dict(collections.Counter(scripts[str(sid)]['status'] for sid in ids)))
        for sid in ids:
            row=scripts[str(sid)]
            if row['status']!='recompiled_identical_program':print(sid,row['status'],row.get('newError'))
    if args.self_check or args.self_check_output:
        text=['CS2 950 self-check (decoded instruction count vs footer for every script)',
              '947 scripts %d decoded %d refused %d'%(len(old),len(old_decoded),len(failed_old)),
              '950 scripts %d decoded %d refused %d'%(len(new),len(new_decoded),len(failed_new)),
              'every decoded script consumed its code block exactly and matched its footer instruction count (decode() refuses otherwise)',
              'opcode mappings %d (exact operand/metadata seed pairs %d, ambiguous %d)'%(len(mapping),len(seeds),len(ambiguity)),
              'operand widths from the client registration tables: 947 %d opcodes (%d wide), 950 %d opcodes (%d wide)'%(len(WIDTHS947),len(WIDE947),len(WIDTHS950_CLIENT),len(WIDE950)),
              'corpus cross-check: %d 950 widths solved from the footers/positional alignment, %d disagreements with the client table'%(len(widthEvidence),len(corpusDisagree)),
              'registration alignment: %d anchors, strictly increasing in both %s, %d forced new pairs, %d of %d anchors reproduced leave-one-out, %d contradicted, new in 950 %d'%(
                  registration['anchors'],registration['strictlyIncreasingInBoth'],registration['forcedNewPairs'],
                  registration['leaveOneOut']['reproduced'],registration['anchors'],len(registration['leaveOneOut']['contradicted']),len(registration['newIn950'])),
              'client operation names: %d in 947, %d in 950, %d opcodes named in both and paired, %d carry the same name, %d differ'%(
                  len(CLIENT_NAMES947),len(CLIENT_NAMES950),len(nameAgree)+len(nameDisagree),len(nameAgree),len(nameDisagree)),
              'script 6793: %d instructions decoded, footer %d, sha256 %s'%(len(ins6793),footer(new[6793])[1],sha(new[6793])),
              '947 refused: %s'%sorted(failed_old),
              '950 refused: %s'%sorted(failed_new)]
        for sid,row in sorted(unresolved.items()):
            text.append('  %d unknown %s feasible widths %s 947 counterpart %s'%(sid,row['unknownOpcodes'],row['feasibleWidths'],'decodes' if row['947decodes'] else ('present' if row['has947'] else 'absent')))
        ok=(len(ins6793)==159 and not failed_new and not failed_old and not corpusDisagree
            and not registration['leaveOneOut']['contradicted'] and not nameDisagree)
        text.append('RESULT %s'%('PASS' if ok else 'FAIL'))
        print('\n'.join(text))
        if args.self_check_output:
            args.self_check_output.write_text('\n'.join(text)+'\n',encoding='utf-8');print('WROTE',args.self_check_output)
    if args.output:
        args.output.write_text(json.dumps(report,indent=2)+'\n')
        print('WROTE',args.output)
if __name__=='__main__':main()
