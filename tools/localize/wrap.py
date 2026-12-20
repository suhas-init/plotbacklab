#!/usr/bin/env python3
"""One-off helper: wrap user-visible English literals in tx(...) and print the keys.
Usage: wrap.py FILE [START-END ...]   (1-based inclusive line ranges; default whole file)
Merges `"a" +\n "b"` literals, turns ${expr}/$id into %s arguments. Prints keys as JSON lines."""
import sys, re, json

def parse_string(s, i):
    """s[i]=='"'. Return (end_index_exclusive, parts) parts: ('t',text)|('e',expr)."""
    assert s[i] == '"'
    j = i + 1; parts = []; buf = []
    while j < len(s):
        c = s[j]
        if c == '\\':
            buf.append(s[j:j+2]); j += 2; continue
        if c == '"':
            if buf: parts.append(('t', ''.join(buf)))
            return j + 1, parts
        if c == '$' and j + 1 < len(s) and s[j+1] == '{':
            if buf: parts.append(('t', ''.join(buf))); buf = []
            depth = 1; k = j + 2
            while depth:
                ch = s[k]
                if ch == '"':
                    k, _ = parse_string(s, k); continue
                if ch == '{': depth += 1
                elif ch == '}': depth -= 1
                k += 1
            parts.append(('e', s[j+2:k-1])); j = k; continue
        if c == '$' and j + 1 < len(s) and (s[j+1].isalpha() or s[j+1] == '_'):
            m = re.match(r'[A-Za-z_]\w*', s[j+1:])
            if buf: parts.append(('t', ''.join(buf))); buf = []
            parts.append(('e', m.group(0))); j += 1 + len(m.group(0)); continue
        buf.append(c); j += 1
    raise ValueError('unterminated')

def convert(path, ranges):
    src = open(path, encoding='utf-8').read()
    starts = [0]
    for m in re.finditer('\n', src): starts.append(m.end())
    def line_of(pos):
        import bisect; return bisect.bisect_right(starts, pos)
    def in_range(pos):
        if not ranges: return True
        l = line_of(pos); return any(a <= l <= b for a, b in ranges)
    out = []; i = 0; keys = []
    while i < len(src):
        c = src[i]
        if src.startswith('//', i):
            j = src.find('\n', i); j = len(src) if j < 0 else j; out.append(src[i:j]); i = j; continue
        if src.startswith('/*', i):
            j = src.find('*/', i) + 2; out.append(src[i:j]); i = j; continue
        if src.startswith('"""', i):
            j = src.find('"""', i + 3) + 3; out.append(src[i:j]); i = j; continue
        if c == "'":
            j = i + 1
            while src[j] != "'":
                j += 2 if src[j] == '\\' else 1
            out.append(src[i:j+1]); i = j + 1; continue
        if c == '"':
            start = i
            end, parts = parse_string(src, i)
            # merge "a" +\n "b"
            while True:
                m = re.match(r'\s*\+\s*"', src[end:])
                if not m: break
                e2, p2 = parse_string(src, end + m.end() - 1)
                parts += p2; end = e2
            text_only = ''.join(p[1] for p in parts if p[0] == 't')
            before = src[max(0, start-40):start]
            has_expr = any(p[0] == 'e' for p in parts)
            skip = (not in_range(start)) or bool(re.search(r'\btx\($', before)) \
                or not re.search(r'[A-Za-z]{2}', text_only) \
                or bool(re.search(r'(R\.string\.\w+, *|require\(|error\(|Log\.\w\(|check\()$', before)) \
                or (not has_expr and len(text_only.split()) < 2)
            if skip:
                out.append(src[start:end]); i = end; continue
            args = [p[1] for p in parts if p[0] == 'e']
            fmt = ''.join((p[1].replace('%', '%%') if (p[0]=='t' and args) else ('%s' if p[0]=='e' else p[1])) for p in parts)
            keys.append(fmt)
            call = 'tx("' + fmt + '"' + ''.join(', ' + a for a in args) + ')'
            out.append(call); i = end; continue
        out.append(c); i += 1
    open(path, 'w', encoding='utf-8').write(''.join(out))
    return keys

if __name__ == '__main__':
    path = sys.argv[1]
    ranges = [tuple(map(int, a.split('-'))) for a in sys.argv[2:]]
    for k in convert(path, ranges): print(json.dumps(k, ensure_ascii=False))
