#!/usr/bin/env python3
"""Print "x y" (the centre) of the N-th node whose text is exactly ARG2 in a uiautomator dump (N defaults to 0)."""
import re, sys, xml.etree.ElementTree as ET
path, want = sys.argv[1], sys.argv[2]
idx = int(sys.argv[3]) if len(sys.argv) > 3 else 0
hits = []
for n in ET.parse(path).getroot().iter('node'):
    if (n.get('text') or '') != want:
        continue
    m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds') or '')
    if m:
        x1, y1, x2, y2 = map(int, m.groups())
        hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
if len(hits) <= idx:
    print('0 0')
    sys.exit(1)
print(hits[idx][0], hits[idx][1])
