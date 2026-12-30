"""build.py <folder for the previews> [names]: writes the models that are named, or all."""
import sys
from creatures import ALL
import lesser, missiles, trials, monsters, gods, regalia  # noqa: F401  they fill the list

if __name__ == '__main__':
    out = sys.argv[1]
    for n in sys.argv[2:] or list(ALL):
        r = ALL[n if n in ALL else n + "_"](); r.save(); r.sheet(f'{out}/olympus_{r.name}.png'); print(r.name, r.tex, len(r.boxes), 'boxes', len(r.bones), 'bones', ' '.join(r.anims))
    regalia.wear(); regalia.petrify(['satyr', 'hoplite', 'harpy', 'shade', 'empusa', 'automaton', 'spiderling'])
