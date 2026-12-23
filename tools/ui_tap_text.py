#!/usr/bin/env python3
"""Print "x y" (the centre) of the first node whose text is exactly ARG2 in a uiautomator dump."""
import re, sys, xml.etree.ElementTree as ET
path, want = sys.argv[1], sys.argv[2]
for n in ET.parse(path).getroot().iter('node'):
    if (n.get('text') or '') != want:
        continue
    m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds') or '')
    if not m:
        continue
    x1, y1, x2, y2 = map(int, m.groups())
    print((x1 + x2) // 2, (y1 + y2) // 2)
    sys.exit(0)
print('0 0')
sys.exit(1)
