from pathlib import Path
p=Path('Valthyron952/tests/modern947/Native950RunePouchesTest.java');s=p.read_text();s=s.replace('new String[]{"Check runes","Retrieve runes"},id==38453||id==52217||id==38452?13:-1,1','new String[]{"Wear","Check runes","Retrieve runes"},id==38453||id==52217?13:-1,id==38453||id==52217?1:0');p.write_text(s)
