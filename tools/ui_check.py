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
LBL = {'copy': 'Copy', 'note': 'Add a note', 'del': 'Delete', 'sel': 'selected'}
if lang == 'ar':
    LBL = {'copy': '\u0646\u0633\u062e', 'note': '\u0625\u0636\u0627\u0641\u0629 \u0645\u0644\u0627\u062d\u0638\u0629',
           'del': '\u062d\u0630\u0641', 'sel': '\u0645\u062d\u062f\u0651\u062f'}
if expect == 'histmenu':
    for k in ('copy', 'del'):
        if LBL[k] not in all_text:
            errs.append('history menu action missing: %s' % LBL[k])
if expect == 'histselect' and LBL['sel'] not in all_text:
    errs.append('selection bar not shown')
if expect == 'histselect2' and ('2 ' + LBL['sel']) not in all_text:
    errs.append('second entry not added to the selection')
AR = lang == 'ar'
NEED = {
    'bills': ['\u0631\u062d\u0644\u0629'] if AR else ['Trip'],
    'bill': ['\u0627\u0644\u0645\u0634\u0627\u0631\u0643\u0648\u0646', '\u0627\u0644\u062a\u0627\u0631\u064a\u062e'] if AR else ['Participants', 'Date'],
    'report': ['\u0627\u0644\u062a\u0642\u0631\u064a\u0631'] if AR else ['Report'],
    'settings': ['\u0627\u0644\u0645\u0638\u0647\u0631'] if AR else ['Appearance'],
    'person': ['\u0627\u0644\u0633\u0644\u0639\u0629', '\u0627\u0644\u062f\u0641\u0639'] if AR else ['Item', 'Payment'],
    'menu': ['\u0642\u0633\u0645 \u0627\u0644\u0641\u0627\u062a\u0648\u0631\u0629', '\u0627\u0644\u0625\u0639\u062f\u0627\u062f\u0627\u062a'] if AR else ['Bill split', 'Settings'],
    'billmenu': ['\u0623\u0631\u0634\u0641\u0629', '\u0625\u0639\u0627\u062f\u0629 \u0627\u0644\u062a\u0633\u0645\u064a\u0629', '\u062d\u0630\u0641'] if AR else ['Archive', 'Rename', 'Delete'],
    'billbottom': ['\u0627\u0644\u062a\u0633\u0648\u064a\u0629', '\u0627\u0644\u062a\u0642\u0631\u064a\u0631'] if AR else ['Settlement', 'Report'],
    'archived': ['\u0627\u0644\u0645\u0624\u0631\u0634\u0641\u0629', '\u0627\u0633\u062a\u0639\u0627\u062f\u0629'] if AR else ['Archived', 'Restore'],
    'billsel2': ['\u0623\u0631\u0634\u0641\u0629', '\u062d\u0630\u0641'] if AR else ['Archive', 'Delete'],
    'billpaid': ['\u0627\u0644\u0645\u0634\u0627\u0631\u0643\u0648\u0646', '14.00'] if AR else ['Participants', '14.00'],
    'billpaidbottom': ['\u0627\u0644\u062a\u0633\u0648\u064a\u0629', '834.00'] if AR else ['Settlement', '834.00'],
}
if expect == 'bill':
    zero = r'\u062d\u0635\u062a\u0647\s*0\.00' if AR else r'share\s*0\.00'
    if re.search(zero, all_text):
        errs.append('a share is zero on the bill screen (the shares were not stored)')
if expect == 'report':
    settled = '\u0627\u0644\u062d\u0633\u0627\u0628 \u0645\u062a\u0648\u0627\u0632\u0646' if AR else 'All settled'
    pays = '\u064a\u062f\u0641\u0639 \u0644\u0640' if AR else 'pays'
    if pays not in all_text and settled not in all_text:
        errs.append('the report has no settlement rows')
# the amounts a participant typed into الدفع must reach the expenses and the total
EMPTY = '\u0644\u0627 \u062a\u0648\u062c\u062f \u0645\u0635\u0627\u0631\u064a\u0641' if AR else 'No expenses yet'
if expect in ('billpaid', 'billpaidbottom') and EMPTY in all_text:
    errs.append('the expenses section is still empty although participants carry amounts')
if expect == 'billsel2':
    ren = '\u0625\u0639\u0627\u062f\u0629 \u0627\u0644\u062a\u0633\u0645\u064a\u0629' if AR else 'Rename'
    if ren in all_text:
        errs.append('rename is still offered with more than one bill picked')
for want in NEED.get(expect, []):
    if want not in all_text:
        errs.append('missing text on the %s screen: %s' % (expect, want))
print('texts=%d' % len(texts), 'ERRORS: ' + '; '.join(errs) if errs else 'OK')
sys.exit(1 if errs else 0)
