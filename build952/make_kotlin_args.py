#!/usr/bin/env python3
"""Writes temp/kotlinc-952-root.args from temp/kotlinc-952.args: same compiler options and
classpath, with temp/stage952 in front, compiling the 952 struct/enum codec overlays into
temp/stage952kt. Run from the project root."""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
text = (ROOT / 'temp/kotlinc-952.args').read_text(encoding='utf-8-sig')

# The args file is a list of double-quoted tokens with backslash escapes.
tokens, i = [], 0
while i < len(text):
    if text[i] != '"':
        i += 1
        continue
    i += 1
    out = []
    while text[i] != '"':
        if text[i] == '\\':
            i += 1
        out.append(text[i])
        i += 1
    i += 1
    tokens.append(''.join(out))

cp = tokens.index('-classpath')
tokens[cp + 1] = str(ROOT / 'temp' / 'stage952') + ';' + str(ROOT / 'patches952' / 'classes') + ';' + tokens[cp + 1]
d = tokens.index('-d')
tokens[d + 1] = str(ROOT / 'temp' / 'stage952kt')
sources = [
    ROOT / 'build952/src-kotlin/com/opennxt/resources/config/structs/StructFilesystemCodec.kt',
    ROOT / 'build952/src-kotlin/com/opennxt/resources/config/enums/EnumFilesystemCodec.kt',
    ROOT / 'build952/src-kotlin/com/opennxt/net/login/Native950ClientScripts.kt',
    ROOT / 'build952/src-kotlin/com/opennxt/net/login/Native950Ribbon.kt',
]
tokens = tokens[:d + 2] + [str(s) for s in sources]
quoted = ' '.join('"%s"' % t.replace('\\', '\\\\') for t in tokens)
(ROOT / 'temp/kotlinc-952-root.args').write_text(quoted, encoding='utf-8')
print('options:', tokens[:cp], '| output:', tokens[d + 1], '| sources:', len(sources))
