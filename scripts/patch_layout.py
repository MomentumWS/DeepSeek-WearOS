from pathlib import Path
import difflib
import re

root = Path('decoded/smali')
original = Path('patches/original')
original.mkdir(parents=True, exist_ok=True)
diffs = []

def edit(name, transform):
    path = root / name
    baseline = original / name
    baseline.parent.mkdir(parents=True, exist_ok=True)
    if not baseline.exists():
        baseline.write_bytes(path.read_bytes())
    before = baseline.read_text(encoding='utf-8')
    after = transform(before)
    assert before != after, name
    path.write_text(after, encoding='utf-8')
    diffs.extend(difflib.unified_diff(before.splitlines(True), after.splitlines(True),
                 fromfile='original/' + name, tofile='modified/' + name))

def method(s, signature, transform):
    start = s.index(signature)
    end = s.index('.end method', start)
    old = s[start:end]
    new = transform(old)
    assert old != new, signature
    return s[:start] + new + s[end:]

def replace(s, old, new):
    assert old in s, old
    return s.replace(old, new)

edit('com/deepseek/chat/MainActivity.smali', lambda s: method(s,
     '.method public final onCreate(', lambda m: replace(m, '    return-void',
     '    invoke-static {p0}, Lcom/deepseek/chat/watch/CircleSafeArea;->install(Landroid/app/Activity;)V\n\n    return-void')))

def compact_top(s):
    for name in ('h', 'k'):
        s = method(s, '.method public static final ' + name + '(',
                   lambda m: replace(m, '0x42500000    # 52.0f', '0x42200000    # 40.0f'))
    return s
edit('ux1.smali', compact_top)

def top_buttons(s):
    for name in ('h',):
        s = method(s, '.method public static final ' + name + '(',
                   lambda m: replace(m, '0x42300000    # 44.0f', '0x42200000    # 40.0f'))
    return s
edit('yca.smali', top_buttons)

def input_layout(s):
    for name in ('M', 'S'):
        s = method(s, '.method public static final ' + name + '(',
                   lambda m: replace(m, '0x42480000    # 50.0f', '0x42100000    # 36.0f'))
    s = method(s, '.method public static final W(', lambda m:
               replace(m, 'const/16 v16, 0x6', 'const/16 v16, 0x1'))
    s = method(s, '.method public static final z0(', lambda m:
               replace(replace(m, 'const/16 v0, 0x11', 'const/16 v0, 0xd'),
                       'const/16 v0, 0x1a', 'const/16 v0, 0x12'))
    return s
edit('xd6.smali', input_layout)

def composer_padding(s):
    s = replace(s, 'invoke-direct {v8, v4, v3, v6, v3}, Ldi6;-><init>(FFFF)V',
                'const/high16 v9, 0x40000000    # 2.0f\n\n    invoke-direct {v8, v5, v9, v5, v9}, Ldi6;-><init>(FFFF)V')
    s = replace(s, 'invoke-static {v7, v1, v7, v1, v11}, Lhf4;->i(FFFFI)Ldi6;',
                'invoke-static {v5, v1, v5, v1, v11}, Lhf4;->i(FFFFI)Ldi6;')
    s = replace(s, 'invoke-static {v1, v1, v6, v1, v3}, Lhf4;->i(FFFFI)Ldi6;',
                'invoke-static {v1, v1, v5, v1, v3}, Lhf4;->i(FFFFI)Ldi6;')
    return s
edit('b81.smali', composer_padding)

# Drawer fraction is relative to the newly constrained Compose viewport.
edit('sc.smali', lambda s: replace(s, 'const v7, 0x3f4ccccd    # 0.8f',
                                'const v7, 0x3f333333    # 0.7f'))
edit('lea.smali', lambda s: method(s, '.method public static final n(', lambda m:
     replace(replace(m, 'const/16 v14, 0x14', 'const/16 v14, 0xd'),
             'const/16 v14, 0x1c', 'const/16 v14, 0x10')))
Path('patches/layout.diff').write_text(''.join(diffs), encoding='utf-8')
print('Patched', len(list(original.rglob('*.smali'))), 'classes; diff: patches/layout.diff')
