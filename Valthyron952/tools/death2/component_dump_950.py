import sys, json, hashlib
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import verify_950_components as vc
archive = vc.archive
iface = int(sys.argv[1])
want = [int(a) for a in sys.argv[2:]]
comps = archive(3, iface)
print("interface %d components %d" % (iface, len(comps)))
for cid in sorted(comps):
    if want and cid not in want: continue
    raw = comps[cid]
    try: row = vc.decode(raw)
    except Exception as ex:
        print("  %4d DECODE-ERR %s" % (cid, ex)); continue
    keep = {k: v for k, v in row.items() if k in ("type","contentType","name","text","parent","hidden","ops","opBase","pauseText","params",
            "onLoad","onVarpTransmit","onInvTransmit","onStatTransmit","onTimer","onOp","onClick","onVarcTransmit","onVarcstrTransmit",
            "varpTransmit","invTransmit","statTransmit","varcTransmit","varcstrTransmit","optionMask","targetVerb","w","h","x","y")}
    print("  %4d %s" % (cid, json.dumps(keep, sort_keys=True)))
