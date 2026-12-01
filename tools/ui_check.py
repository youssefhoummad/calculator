#!/usr/bin/env python3
"""Check a uiautomator dump: no Arabic when lang=en, Arabic present when lang=ar, nothing past screen width,
and (optionally) that the first tab sits left of the second in en and right of it in ar."""
import re, sys, xml.etree.ElementTree as ET
xml_path, lang, width = sys.argv[1], sys.argv[2], int(sys.argv[3])
root = ET.parse(xml_path).getroot()
texts, bad = [], []
pkgs = set()
for n in root.iter('node'):
    pkgs.add(n.get('package'))
    t = n.get('text') or ''
    m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n.get('bounds') or '')
    if t: texts.append((t, tuple(map(int, m.groups())) if m else None))
    if m and int(m.group(3)) > width + 2: bad.append((t, n.get('bounds')))
ar = [t for t, _ in texts if re.search('[\u0600-\u06FF]', t)]
errs = []
expect = sys.argv[4] if len(sys.argv) > 4 else 'any'
if 'com.temzit.calculator' not in pkgs: errs.append('app not on screen (crash or wrong screen): %r' % sorted(p for p in pkgs if p))
WEL = ['A simple, fast calculator', 'A complete converter', 'Floating mini calculator', 'حاسبة بسيطة وسريعة', 'محول شامل', 'حاسبة عائمة']
all_text = ' '.join(t for t, _ in texts)
shown = any(w in all_text for w in WEL)
if expect == 'welcome' and not shown: errs.append('welcome screen not shown')
if expect == 'nowelcome' and shown: errs.append('welcome shown again')
if lang == 'en' and ar: errs.append('Arabic text in English mode: %r' % ar[:5])
if lang == 'ar' and not ar: errs.append('no Arabic text in Arabic mode')
if bad: errs.append('views beyond screen width: %r' % bad[:5])
def x(label):
    for t, b in texts:
        if t == label and b: return b[0]
tabs = ('Calculator', 'Converter') if lang == 'en' else ('الحاسبة', 'المحول')
a, b = x(tabs[0]), x(tabs[1])
if a is not None and b is not None:
    if lang == 'en' and not a < b: errs.append('tab order not LTR')
    if lang == 'ar' and not a > b: errs.append('tab order not RTL')
print('texts=%d' % len(texts), 'ERRORS: ' + '; '.join(errs) if errs else 'OK')
sys.exit(1 if errs else 0)
