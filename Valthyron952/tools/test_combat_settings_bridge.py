"""Static execution/negative invariants; no assertion of actual client execution."""
import copy
import os
import tempfile
import unittest
from pathlib import Path
import build_combat_settings_bridge as b


def simulate(row, value, owner=b.OWNER, kind=0, row_exists=True):
    ops=b.prefix();stack=[];actors={b.VALUE_OWNER:{99:True}};before=copy.deepcopy(actors);current=None;events=[];locals_=[owner,row,value,kind];pc=0;steps=0
    while pc<len(ops):
        steps+=1
        if steps>10000:raise AssertionError("Unbounded prefix")
        op,arg=ops[pc];pc+=1
        if op==0x511:stack.append(arg[1])
        elif op==0x35e:stack.append(locals_[arg])
        elif op==0x713:pc+=arg
        elif op in (0x412,0x647,0x3f2,0xab):
            right,left=stack.pop(),stack.pop()
            if {0x412:left!=right,0x647:left==right,0x3f2:left<right,0xab:left>right}[op]:pc+=arg
        elif op==0x5:actors[stack.pop()]={}
        elif op==0x691:
            slot,typ,parent=stack.pop(),stack.pop(),stack.pop();assert typ==4 and slot==len(actors[parent]);actors[parent][slot]=True;current=(parent,slot)
        elif op in (0x8c3,0x828):del stack[-4:]
        elif op==0x83c:assert stack.pop()=="Select" and stack.pop()==1
        elif op==0x109:
            slot,parent=stack.pop(),stack.pop();current=(parent,slot);stack.append(int((parent==owner and slot==row and row_exists) or slot in actors.get(parent,{})))
        elif op==0x3e8:assert stack.pop()==1;events.append(current)
        else:raise AssertionError(hex(op))
    assert not stack and pc==len(ops)
    return events,actors!=before


class Bridge(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.root=Path(os.environ.get("COMBAT_BRIDGE_PROJECT",r"C:\Users\developer\Desktop\950RevTest"))
        cls.cache=cls.root/"cache";cls.report=cls.root/"protocol-analysis/ui-scripts-950-evidence.json"
        cls.codec=b.Codec(cls.report.read_bytes())

    def test_all_55_rows_and_19_values_notify_row_then_value(self):
        for row in b.ROWS:
            for value in range(19):
                self.assertEqual([(b.OWNER,row),(b.VALUE_OWNER,value)],simulate(row,value)[0])

    def test_unrelated_controls_do_not_mutate_actors_or_notify(self):
        for row in (10246,10754,10755,10759,10827,-1,65535):self.assertEqual(([],False),simulate(row,2))
        for value in (-1,19,2147483647):self.assertEqual(([],False),simulate(10756,value))
        self.assertEqual(([],False),simulate(10756,1,owner=(324<<16)|30))
        self.assertEqual(([],False),simulate(10756,1,kind=1))
        self.assertEqual([],simulate(10756,1,row_exists=False)[0])

    def test_original_code_arguments_and_relative_branches_are_preserved(self):
        raw,_=b.unpack((self.cache/"12/5591.dat").read_bytes());patched=b.patch(raw,self.codec)
        old,tail,start,end=self.codec.decode(raw);new,newtail,newstart,newend=self.codec.decode(patched)
        self.assertEqual(old,new[len(b.prefix()):]);self.assertEqual(tail[4:],newtail[4:]);self.assertTrue(patched[newstart:newend].endswith(raw[start:end]))
        for i,(op,arg) in enumerate(old):
            if op in b.JUMPS:self.assertEqual(i+1+arg+len(b.prefix()),(i+len(b.prefix()))+1+new[i+len(b.prefix())][1])

    def test_changed_source_and_corrupt_footer_fail_closed(self):
        raw,_=b.unpack((self.cache/"12/5591.dat").read_bytes())
        with self.assertRaises(ValueError):b.patch(raw+b"x",self.codec)
        corrupt=bytearray(raw);corrupt[-1]^=1
        with self.assertRaises((ValueError,IndexError)):self.codec.decode(corrupt)

    def test_staged_pair_is_derived_only_from_source_and_is_reproducible(self):
        before=[(self.cache/p).read_bytes() for p in ("12/5591.dat","255/12.dat")]
        with tempfile.TemporaryDirectory(prefix="combatbridge-test-") as temporary:
            a,bdir=Path(temporary)/"a",Path(temporary)/"b"
            first=b.stage(self.cache,self.report,a);second=b.stage(self.cache,self.report,bdir)
            self.assertEqual(first["artifacts"],second["artifacts"])
            ref,_=b.unpack((a/"cache-overlay/255/12.dat").read_bytes());ids,files,offsets=b.reference(ref);i=ids.index(5591)
            raw=(a/"cache-overlay/12/5591.dat").read_bytes();data,end=b.unpack(raw)
            self.assertEqual(b.zlib.crc32(raw[:end]),int.from_bytes(ref[offsets["crc"]+4*i:offsets["crc"]+4*i+4],"big"))
            self.assertEqual(b.zlib.crc32(data),int.from_bytes(ref[offsets["plain_crc"]+4*i:offsets["plain_crc"]+4*i+4],"big"))
            self.assertEqual(first["patchedScriptSha256"],b.sha(data))
            with self.assertRaises(ValueError):b.stage(self.cache,self.report,a)
        self.assertEqual(before,[(self.cache/p).read_bytes() for p in ("12/5591.dat","255/12.dat")])


if __name__=="__main__":unittest.main()
