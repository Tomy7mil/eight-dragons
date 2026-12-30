#!/usr/bin/env python3
"""Codemod for the Minecraft 26.4 GUI API.

26.4 removed the mouse position and partial tick parameters from the GUI extract methods;
they are read from the GuiGraphicsExtractor instead (mouseX(), mouseY(), partialTicks()).

  void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) { ... }
    -> void extractRenderState(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float pt = g.partialTicks(); ... }
  extractContent(g, int mx, int my, boolean hovered, float pt) -> extractContent(g, boolean hovered)
  calls  x.extractRenderState(g, a, b, c)  ->  x.extractRenderState(g)

Usage: gui_extract_codemod.py FILE...
"""
import re, sys

NAMES = r'(?:extractRenderState|extractBackground|extractWidgetRenderState|extractContent|extractListItems|extractItem)'
ANN = r'(?:@[\w.]+\s+)*'
DECL = re.compile(
    r'(?P<head>\b' + NAMES + r'\s*\(\s*(?:final\s+)?' + ANN + r'GuiGraphicsExtractor\s+(?P<g>\w+))\s*,\s*'
    r'(?:final\s+)?int\s+(?P<mx>\w+)\s*,\s*(?:final\s+)?int\s+(?P<my>\w+)\s*,\s*'
    r'(?:(?P<hovtype>(?:final\s+)?boolean\s+(?P<hov>\w+))\s*,\s*)?'
    r'(?:final\s+)?float\s+(?P<pt>\w+)\s*\)(?P<rest>[^{;]*)\{')
CALL = re.compile(r'(\b' + NAMES + r'\s*\(\s*)(\w+)\s*,\s*([^,()]+(?:\([^()]*\))?)\s*,\s*([^,()]+(?:\([^()]*\))?)\s*,\s*(?:(\w+)\s*,\s*)?([^,()]+(?:\([^()]*\))?)\s*\)')

def fix(src):
    def decl(m):
        g = m['g']
        params = m['head'] + (', ' + m['hovtype'] if m['hov'] else '') + ')' + m['rest'] + '{'
        line_start = src.rfind('\n', 0, m.start()) + 1
        indent = re.match(r'\s*', src[line_start:]).group(0) + '    '
        locs = f"\n{indent}int {m['mx']} = {g}.mouseX();\n{indent}int {m['my']} = {g}.mouseY();\n{indent}float {m['pt']} = {g}.partialTicks();"
        return params + locs
    src = DECL.sub(decl, src)
    def call(m):
        hov = m.group(5)
        # keep a hovered boolean argument (extractContent) only when it is a plain identifier/literal
        return m.group(1) + m.group(2) + (', ' + hov if hov else '') + ')'
    src = CALL.sub(call, src)
    return src

for p in sys.argv[1:]:
    s = open(p).read()
    n = fix(s)
    if n != s:
        open(p, 'w').write(n)
        print('fixed', p)
