#!/usr/bin/env python3
"""Print "x y" (the centre) of the N-th history entry in a uiautomator dump, top to bottom."""
import re, sys, xml.etree.ElementTree as ET
path = sys.argv[1]
idx = int(sys.argv[2]) if len(sys.argv) > 2 else 0
root = ET.parse(path).getroot()
hits = []
for n in root.iter('node'):
    t = n.get('text') or ''
    m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds') or '')
    if not m or '=' not in t:
        continue
    x1, y1, x2, y2 = map(int, m.groups())
    if y2 - y1 < 20 or x2 - x1 < 40:
        continue
    hits.append((y1, (x1 + x2) // 2, (y1 + y2) // 2))
hits.sort()
if len(hits) <= idx:
    print('0 0')
    sys.exit(1)
print(hits[idx][1], hits[idx][2])
