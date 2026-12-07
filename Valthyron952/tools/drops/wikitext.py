"""Minimal brace-aware wikitext helpers: template calls, parameters, sections."""
import re

def find_templates(text):
    """Yield (start, end, raw) for every TOP-LEVEL {{...}} in text (nested braces handled)."""
    i = 0; n = len(text)
    while i < n:
        j = text.find('{{', i)
        if j < 0: return
        depth = 0; k = j
        while k < n:
            if text.startswith('{{{', k) and not text.startswith('{{{{', k):
                # template parameter reference {{{x}}}: skip as a unit
                e = text.find('}}}', k + 3)
                if e < 0: k = n; break
                k = e + 3; continue
            if text.startswith('{{', k): depth += 1; k += 2; continue
            if text.startswith('}}', k):
                depth -= 1; k += 2
                if depth == 0: break
                continue
            k += 1
        if depth != 0:
            return
        yield (j, k, text[j:k])
        i = k

def split_top(body):
    """Split a template body on top-level '|' (ignoring nested {{ }}, [[ ]], {{{ }}})."""
    parts = []; depth_t = 0; depth_l = 0; cur = []; i = 0; n = len(body)
    while i < n:
        if body.startswith('{{', i): depth_t += 1; cur.append('{{'); i += 2; continue
        if body.startswith('}}', i) and depth_t > 0: depth_t -= 1; cur.append('}}'); i += 2; continue
        if body.startswith('[[', i): depth_l += 1; cur.append('[['); i += 2; continue
        if body.startswith(']]', i) and depth_l > 0: depth_l -= 1; cur.append(']]'); i += 2; continue
        c = body[i]
        if c == '|' and depth_t == 0 and depth_l == 0:
            parts.append(''.join(cur)); cur = []
        else:
            cur.append(c)
        i += 1
    parts.append(''.join(cur))
    return parts

def parse_template(raw):
    """'{{Name|a|k=v}}' -> (name, {'1':'a','k':'v'})."""
    body = raw[2:-2]
    parts = split_top(body)
    name = parts[0].strip().replace('_', ' ')
    if name: name = name[0].upper() + name[1:]
    params = {}; pos = 1
    for p in parts[1:]:
        m = re.match(r'^\s*([^=]+?)\s*=(.*)$', p, re.S)
        if m and '{{' not in m.group(1) and '[[' not in m.group(1):
            params[m.group(1).strip()] = m.group(2).strip()
        else:
            params[str(pos)] = p.strip(); pos += 1
    return name, params

HEADING = re.compile(r'^(={2,6})\s*(.*?)\s*\1\s*$', re.M)

def sections(text):
    """Return list of (level, title, start, end) for headings; body is text[start:end]."""
    heads = [(len(m.group(1)), m.group(2), m.start(), m.end()) for m in HEADING.finditer(text)]
    out = []
    for idx, (lvl, title, s, e) in enumerate(heads):
        end = len(text)
        for lvl2, _, s2, _ in heads[idx + 1:]:
            if lvl2 <= lvl: end = s2; break
        out.append((lvl, title, e, end))
    return out

def strip_comments(text):
    return re.sub(r'<!--.*?-->', '', text, flags=re.S)
