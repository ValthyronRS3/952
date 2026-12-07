from pathlib import Path
import xml.etree.ElementTree as E
for p in Path('Valthyron952/build/test-results/test').glob('TEST-*.xml'):
 r=E.parse(p).getroot()
 if int(r.attrib['failures']):
  for t in r.findall('testcase'):
   fail=t.find('failure')
   if fail is not None:print(t.attrib['name'],'\n','\n'.join(fail.text.splitlines()[:9]))
