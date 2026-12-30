"""Reads the list of relics out of the Java class, so that nothing has to be written twice."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / 'relics'
SOURCE = (ROOT / 'src/main/java/dragonrelics/Relic.java').read_text()


class Relic:
    def __init__(self, id, slot, tier, rest):
        self.id, self.slot, self.tier = id, slot.lower(), tier.lower()
        m = re.search(r'\.of\(DragonElement\.(\w+)\)', rest)
        self.element = m.group(1).lower() if m else None
        self.active = '.active(' in rest
        self.a, self.b, self.cooldown = bool(re.search(r'\.[pn]?a\(', rest)), bool(re.search(r'\.[pn]?b\(', rest)), '.active(' in rest or '.cooldown(' in rest


RELICS = {m[1]: Relic(m[1], m[2], m[3], m[4]) for m in re.finditer(r'relic\("(\w+)", (\w+), (\w+)\)(.*)', SOURCE)}
ELEMENTS = ['fire', 'ice', 'lightning', 'water', 'plant', 'earth', 'wind']
TIERS = ['common', 'rare', 'epic', 'legendary']
