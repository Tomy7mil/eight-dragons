#!/usr/bin/env python3
"""Restore the original Ice and Fire (1.20.1, 2.1.13) item and block textures over the CE ones.

Usage: restore_original_textures.py ORIGINAL_ASSETS_DIR CE_ASSETS_DIR [--dry-run]
  ORIGINAL_ASSETS_DIR: assets/iceandfire extracted from the original mod jar
  CE_ASSETS_DIR:       iceandfire/src/main/resources/assets/iceandfire

1. Every textures/item/** and textures/block/** png present in both with different content is
   replaced by the original (its .mcmeta animation file is synced too).
2. For each item model in CE whose texture does not exist in the original under the same name,
   the original model of the same item id is used to find the texture it used.
"""
import hashlib, json, os, shutil, sys

orig, ce = sys.argv[1], sys.argv[2]
dry = '--dry-run' in sys.argv
md5 = lambda p: hashlib.md5(open(p, 'rb').read()).hexdigest()
done, unresolved = {}, []

def tex_path(root, ref):
    ns, _, path = ref.partition(':') if ':' in ref else ('minecraft', '', ref)
    return os.path.join(root, 'textures', path + '.png') if ns == 'iceandfire' else None

def restore(src_png, dst_png, reason):
    if dst_png in done or (os.path.exists(dst_png) and md5(src_png) == md5(dst_png)):
        return
    done[dst_png] = reason
    if dry: return
    shutil.copyfile(src_png, dst_png)
    s_meta, d_meta = src_png + '.mcmeta', dst_png + '.mcmeta'
    if os.path.exists(s_meta): shutil.copyfile(s_meta, d_meta)
    elif os.path.exists(d_meta): os.remove(d_meta)

# 1. same path, different content
for sub in ('item', 'block'):
    for r, _, fs in os.walk(os.path.join(orig, 'textures', sub)):
        for f in fs:
            if f.endswith('.png'):
                src = os.path.join(r, f)
                dst = os.path.join(ce, os.path.relpath(src, orig))
                if os.path.exists(dst): restore(src, dst, 'same name')

# 2. by item id, for textures renamed in CE
def textures(model_file):
    try: return [v for k, v in sorted(json.load(open(model_file)).get('textures', {}).items()) if k.startswith('layer')]
    except Exception: return []

for f in sorted(os.listdir(os.path.join(ce, 'models', 'item'))):
    ce_tex = textures(os.path.join(ce, 'models', 'item', f))
    for ref in ce_tex:
        dst = tex_path(ce, ref)
        if not dst or not os.path.exists(dst) or os.path.exists(tex_path(orig, ref)): continue
        o_tex = textures(os.path.join(orig, 'models', 'item', f))
        if not o_tex:  # CE fixed the original "amythest" typo in item ids
            o_tex = textures(os.path.join(orig, 'models', 'item', f.replace('amethyst', 'amythest')))
        if len(o_tex) == len(ce_tex) and tex_path(orig, o_tex[ce_tex.index(ref)]) and os.path.exists(tex_path(orig, o_tex[ce_tex.index(ref)])):
            restore(tex_path(orig, o_tex[ce_tex.index(ref)]), dst, 'by item id ' + f[:-5])
        else:
            unresolved.append(f[:-5])

print(('would restore ' if dry else 'restored ') + str(len(done)) + ' textures')
by = {}
for v in done.values(): by[v.split(' ')[0]] = by.get(v.split(' ')[0], 0) + 1
print(by)
print('items with no original texture (new in CE, kept):', len(set(unresolved)))
print(' '.join(sorted(set(unresolved))))
