#!/usr/bin/env python3
"""Audit tool: parse Module:Skill_calc/Archaeology/data (raw Lua) into TSVs.

Usage:
  python archaeology_wiki_data.py <Module_Skill_calc_Archaeology_data.wikitext> <outdir>

Emits:
  archaeology-wiki-hotspots.tsv   name, level, successxp, failxp, artefactxp, hitpoints, soil,
                                  materials (name:weight;...), artefacts (name:weight;...)
  archaeology-wiki-artefacts.tsv  name, level, xp, chronotes, digsite, alignment, mats (name:qty;...)
  archaeology-wiki-mattocks.tsv   name, level, precision, focus, augmentable
  archaeology-wiki-collections.tsv collection, collector, artefacts
No network access; the wikitext file is the cached s4_wiki fetch.
"""
import re
import sys
import os


def _skip_ws(s, i):
    while i < len(s):
        if s[i] in ' \t\r\n':
            i += 1
        elif s.startswith('--[[', i):
            j = s.find(']]', i)
            i = len(s) if j < 0 else j + 2
        elif s.startswith('--', i):
            j = s.find('\n', i)
            i = len(s) if j < 0 else j + 1
        else:
            break
    return i


def _parse_value(s, i):
    i = _skip_ws(s, i)
    c = s[i]
    if c == '{':
        return _parse_table(s, i)
    if c in '"\'':
        quote = c
        i += 1
        out = []
        while s[i] != quote:
            if s[i] == '\\':
                out.append(s[i + 1])
                i += 2
            else:
                out.append(s[i])
                i += 1
        return ''.join(out), i + 1
    m = re.match(r'(true|false|nil)\b', s[i:])
    if m:
        return {'true': True, 'false': False, 'nil': None}[m.group(1)], i + m.end()
    m = re.match(r'-?\d+(\.\d+)?([eE][-+]?\d+)?', s[i:])
    if m:
        text = m.group(0)
        return (float(text) if ('.' in text or 'e' in text or 'E' in text) else int(text)), i + m.end()
    raise ValueError('Unparsed value at %d: %r' % (i, s[i:i + 40]))


def _parse_table(s, i):
    assert s[i] == '{'
    i += 1
    array, hashp, index = [], {}, 1
    while True:
        i = _skip_ws(s, i)
        if s[i] == '}':
            return {'array': array, 'hash': hashp}, i + 1
        if s[i] == '[':
            key, i = _parse_value(s, i + 1)
            i = _skip_ws(s, i)
            assert s[i] == ']'
            i = _skip_ws(s, i + 1)
            assert s[i] == '='
            value, i = _parse_value(s, i + 1)
            hashp[key] = value
        else:
            m = re.match(r'([A-Za-z_][A-Za-z0-9_]*)\s*=(?!=)', s[i:])
            if m:
                value, i = _parse_value(s, i + m.end())
                hashp[m.group(1)] = value
            else:
                value, i = _parse_value(s, i)
                array.append(value)
                index += 1
        i = _skip_ws(s, i)
        if s[i] in ',;':
            i += 1


def section(text, name):
    m = re.search(r'^p\.' + name + r' = \{', text, re.M)
    if not m:
        return None
    value, _ = _parse_table(text, m.end() - 1)
    return value


def pairs(node):
    """Array-of-pairs like {{"Goldrune", 2000}, ...} -> [(name, weight)]."""
    out = []
    for entry in node['array']:
        cells = entry['array']
        out.append((cells[0], cells[1] if len(cells) > 1 else ''))
    return out


def main():
    src, outdir = sys.argv[1], sys.argv[2]
    text = open(src, encoding='utf-8').read()
    os.makedirs(outdir, exist_ok=True)

    hotspots = section(text, 'hotspots')['hash']
    with open(os.path.join(outdir, 'archaeology-wiki-hotspots.tsv'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('name\tlevel\tsuccessxp\tfailxp\tartefactxp\thitpoints\tsoil\tmaterials\tartefacts\n')
        for name in sorted(hotspots):
            h = hotspots[name]['hash']
            mats = ';'.join('%s:%s' % (n, w) for n, w in pairs(h['materials'])) if 'materials' in h else ''
            arts = ';'.join('%s:%s' % (n, w) for n, w in pairs(h['artefacts'])) if 'artefacts' in h else ''
            f.write('\t'.join(str(x) for x in [
                name, h.get('level', ''), h.get('successxp', ''), h.get('failxp', ''),
                h.get('artefactxp', ''), h.get('hitpoints', ''), h.get('soil', '') or '',
                mats, arts]) + '\n')

    artefacts = section(text, 'artefacts')['hash']
    with open(os.path.join(outdir, 'archaeology-wiki-artefacts.tsv'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('name\tlevel\txp\tchronotes\tdigsite\talignment\tmats\n')
        for name in sorted(artefacts):
            a = artefacts[name]['hash']
            mats = a.get('mats')
            cells = ';'.join('%s:%s' % (k, v) for k, v in sorted(mats['hash'].items())) if mats else ''
            f.write('\t'.join(str(x) for x in [
                name, a.get('level', ''), a.get('xp', ''), a.get('chronotes', ''),
                a.get('digsite', '') or '', a.get('alignment', '') or '', cells]) + '\n')

    mattocks = section(text, 'mattocks')['hash']
    with open(os.path.join(outdir, 'archaeology-wiki-mattocks.tsv'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('name\tlevel\tprecision\tfocus\taugmentable\n')
        for name in sorted(mattocks, key=lambda n: (mattocks[n]['hash']['Level'], mattocks[n]['hash']['Precision'])):
            m = mattocks[name]['hash']
            f.write('%s\t%s\t%s\t%s\t%s\n' % (name, m['Level'], m['Precision'], m.get('Focus', 0), m.get('Augmentable', 0)))

    collections = section(text, 'collections')
    if collections:
        with open(os.path.join(outdir, 'archaeology-wiki-collections.tsv'), 'w', encoding='utf-8', newline='\n') as f:
            f.write('collection\tfield\tvalue\n')
            for name in sorted(collections['hash']):
                node = collections['hash'][name]
                if not isinstance(node, dict):
                    f.write('%s\tvalue\t%s\n' % (name, node))
                    continue
                for key, value in sorted(node['hash'].items()):
                    if isinstance(value, dict):
                        flat = ';'.join(str(v['array'][0]) if isinstance(v, dict) and v['array'] else str(v)
                                        for v in value['array'])
                        if not flat:
                            flat = ';'.join('%s=%s' % (k, v) for k, v in sorted(value['hash'].items())
                                            if not isinstance(v, dict))
                        f.write('%s\t%s\t%s\n' % (name, key, flat))
                    else:
                        f.write('%s\t%s\t%s\n' % (name, key, value))

    constants = {}
    for key in ['tick', 'successprobability', 'soilprobability', 'basespritebuff',
                'advancedspritebuff', 'advancedspriteprecision', 'tea', 'monocle', 'masteroutfitbuff']:
        m = re.search(r'^p\.' + key + r' = ([0-9.]+)', text, re.M)
        if m:
            constants[key] = m.group(1)
    print('hotspots=%d artefacts=%d mattocks=%d collections=%d' %
          (len(hotspots), len(artefacts), len(mattocks), len(collections['hash']) if collections else 0))
    print('constants: ' + ', '.join('%s=%s' % kv for kv in sorted(constants.items())))


if __name__ == '__main__':
    main()
