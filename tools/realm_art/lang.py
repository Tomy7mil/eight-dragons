"""Joins the texts of every part (lang_*.py, TEXTS = {key: (english, spanish)}) into the lang files: python3 lang.py"""
import importlib, json, sys
from pathlib import Path
H = Path(__file__).resolve().parent
sys.path.insert(0, str(H))
out = H.parents[1] / 'realms/src/main/resources/assets/dragon_realms/lang'
out.mkdir(parents=True, exist_ok=True)
en, es = {}, {}
for f in sorted(H.glob('lang_*.py')):
    for k, (a, b) in importlib.import_module(f.stem).TEXTS.items(): en[k], es[k] = a, b
for n, t in (('en_us', en), ('es_es', es), ('es_mx', es)): (out / f'{n}.json').write_text(json.dumps(dict(sorted(t.items())), ensure_ascii=False, indent=2) + '\n')
print(len(en), 'texts')
