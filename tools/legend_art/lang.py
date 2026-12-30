"""Texts of the great fights, in English and Spanish."""
import json
from sculpt import LEGENDS
T = {
    'entity.dragon_legends.eclipse_shard': ('Eclipse Crystal', 'Cristal del eclipse'),
    'fight.dragon_legends.eclipse': ('The eclipse! Break the four crystals before it bursts', '¡El eclipse! Romped los cuatro cristales antes de que estalle'),
    'fight.dragon_legends.fallen': ('It has fallen! Now is the time', '¡Ha caído! Ahora es el momento'),
}


def main():
    for code, i in (('en_us', 0), ('es_es', 1), ('es_mx', 1)):
        p = LEGENDS / f'lang/{code}.json'; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps({k: v[i] for k, v in sorted(T.items())}, ensure_ascii=False, indent=2) + '\n')


if __name__ == '__main__': main(); print(len(T), 'texts')
