"""Reapply the repair from original smali, with the previous iteration preserved."""
from pathlib import Path
import re, difflib, shutil
root = Path('decoded/smali')
baseline = Path('patches/original')
previous = Path('patches/previous')
diffs = []

def replace(s, old, new):
    assert old in s, old
    return s.replace(old, new)

def method(s, name, transform):
    start = s.index('.method public static final ' + name + '(')
    end = s.index('.end method', start)
    return s[:start] + transform(s[start:end]) + s[end:]

def edit(name, transform):
    path = root / name
    old, saved = baseline / name, previous / name
    for dest in [saved, old]:
        if not dest.exists():
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, dest)
    before = old.read_text(encoding='utf-8')
    after = transform(before)
    path.write_text(after, encoding='utf-8')
    diffs.extend(difflib.unified_diff(before.splitlines(True), after.splitlines(True),
        fromfile='original/' + name, tofile='repaired/' + name))

def prose_style(s):
    # Restore shared registers after producing sp values, preserving later callbacks.
    for old, new in [('0x11', '0xd'), ('0x1a', '0x12')]:
        pattern = (r'const/16 (v\d+), ' + old + r'(\s*(?:\.line \d+\s*)*'
                   r'invoke-static \{\1\}, Lyy4;->C\(I\)J\s*(?:\.line \d+\s*)*'
                   r'move-result-wide v\d+)')
        s = re.sub(pattern, lambda m: 'const/16 ' + m[1] + ', ' + new + m[2]
                   + '\n    const/16 ' + m[1] + ', ' + old, s)
    return s

def top(s):
    for name, reg in [('h', 'v10'), ('k', 'v6')]:
        def update(m):
            m = replace(m, '0x42500000    # 52.0f', '0x42200000    # 40.0f')
            match = re.search(r'    invoke-static/range \{v\d+ \.\. v\d+\}, Lhp;->a', m)
            assert match
            return m[:match.start()] + f'    invoke-static {{{reg}}}, LWatchModifiers;->top(Law5;)Law5;\n    move-result-object {reg}\n\n' + m[match.start():]
        s = method(s, name, update)
    return s
edit('ux1.smali', top)
edit('yca.smali', lambda s: method(s, 'h', lambda m: replace(m, '0x42300000    # 44.0f', '0x42200000    # 40.0f')))
edit('c9.smali', lambda s: replace(s, '0x41c00000    # 24.0f', '0x00000000    # 0.0f'))
edit('hp.smali', lambda s: method(s, 'a', lambda m: replace(m,
    'invoke-static {v3, v15}, Ln29;->a(ILeo3;)Lgs8;',
    'invoke-static {v15}, Ley9;->c0(Leo3;)Lgs8;')))

def input_layout(s):
    for name in ['M', 'S']:
        s = method(s, name, lambda m: replace(m, '0x42480000    # 50.0f', '0x41f00000    # 30.0f'))
    s = method(s, 'W', lambda m: replace(m, 'const/16 v16, 0x6', 'const/16 v16, 0x1'))
    s = method(s, 'z0', lambda m: replace(replace(m, 'const/16 v0, 0x11', 'const/16 v0, 0xd'), 'const/16 v0, 0x1a', 'const/16 v0, 0x12'))
    return s
edit('xd6.smali', input_layout)

def composer_spacing(s):
    s = replace(s, 'invoke-direct {v8, v4, v3, v6, v3}, Ldi6;-><init>(FFFF)V',
        'const/high16 v9, 0x40000000    # 2.0f\n    invoke-direct {v8, v5, v9, v5, v9}, Ldi6;-><init>(FFFF)V')
    s = replace(s, 'invoke-static {v7, v1, v7, v1, v11}, Lhf4;->i(FFFFI)Ldi6;',
        'invoke-static {v5, v1, v5, v1, v11}, Lhf4;->i(FFFFI)Ldi6;')
    s = replace(s, 'invoke-static {v1, v1, v6, v1, v3}, Lhf4;->i(FFFFI)Ldi6;',
        'invoke-static {v1, v1, v5, v1, v3}, Lhf4;->i(FFFFI)Ldi6;')
    return s
edit('b81.smali', composer_spacing)

def composer(s):
    def update(m):
        # Safe-area padding belongs to the whole input card, not its footer.
        m = replace(m, '0x41400000    # 12.0f', '0x00000000    # 0.0f')
        m = replace(m,
            '    invoke-static {v10, v8, v13, v12}, Lwh7;->a(Lsx;Li9;Leo3;I)Lxh7;',
            '    sget-object v10, Lnp9;->c:Lsca;\n'
            '    sget-object v8, Ll9a;->p:Lzf0;\n'
            '    invoke-static {v10, v8, v13, v12}, Lqw1;->a(Lvx;Lzf0;Leo3;I)Lrw1;')
        m = replace(m, '    invoke-static {v10, v5, v13, v7}, Lwh7;->a(Lsx;Li9;Leo3;I)Lxh7;',
            '    sget-object v10, Lnp9;->a:Ll9a;\n'
            '    invoke-static {v10, v5, v13, v7}, Lwh7;->a(Lsx;Li9;Leo3;I)Lxh7;')
        m = replace(m, '    .line 650\n', '    invoke-static {v13}, LWatchComposer;->startActions(Leo3;)V\n    .line 650\n')
        m = replace(m, '    .line 917\n', '    invoke-static {v13}, LWatchComposer;->endActions(Leo3;)V\n    .line 917\n')
        return m
    return method(s, 'b', update)
edit('tz0.smali', composer)
edit('h60.smali', lambda s: re.sub(
    r'    invoke-interface \{v0, v3, v5\}, Lyh7;->a\(Law5;Z\)Law5;\s*(?:\.line \d+\s*)*move-result-object v25',
    '    move-object/from16 v25, v3', s))
def main_composer(s):
    def update(m):
        m = replace(m,
    '    invoke-static {v11, v4, v12, v9}, Lww9;->q(Law5;Lsj0;Lqx7;I)Law5;',
    '    invoke-static {v11}, LWatchModifiers;->composer(Law5;)Law5;\n    move-result-object v11\n'
    '    invoke-static {v11, v4, v12, v9}, Lww9;->q(Law5;Lsj0;Lqx7;I)Law5;')
        m = replace(m, '    invoke-virtual {v8, v0}, Leo3;->i0(I)Leo3;', '''    invoke-virtual {v8, v0}, Leo3;->i0(I)Leo3;
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v0
    if-eqz v0, :watch_expanded
    invoke-static {}, LWatchComposer;->collapsed()Z
    move-result v0
    if-eqz v0, :watch_expanded
    const v0, 0x61772001
    invoke-virtual {v8, v0}, Leo3;->g0(I)V
    move-object/from16 v5, p4
    move-object/from16 v6, p5
    move-object/from16 v7, p6
    goto/16 :goto_40
    :watch_expanded
    const v0, 0x61772002
    invoke-virtual {v8, v0}, Leo3;->g0(I)V
''')
        return replace(m, '    :goto_40\n', '''    :goto_40
    const/4 v0, 0x0
    invoke-virtual {v8, v0}, Leo3;->q(Z)V
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v0
    if-eqz v0, :watch_no_toggle
    invoke-static {v8}, LWatchComposer;->button(Leo3;)V
    :watch_no_toggle
''')
    return method(s, 'f', update)
edit('ei0.smali', main_composer)
def text_styles(s):
    s = method(s, 'c0', lambda m: replace(replace(m,
        'const/16 v1, 0x11', 'const/16 v1, 0xd'), 'const/16 v1, 0x1a', 'const/16 v1, 0x12'))
    for renderer in ['h', 'i']:
        s = method(s, renderer, lambda m: re.sub(r'(    \.locals \d+\n)',
            r'\1    invoke-static/range {p2 .. p2}, LWatchText;->fit(Lgs8;)Lgs8;\n    move-result-object p2\n', m, count=1))
    return s
edit('ey9.smali', text_styles)
for prose_class in ['e20.smali', 'm30.smali']:
    edit(prose_class, prose_style)
edit('vn9.smali', lambda s: method(method(s, 'a', prose_style), 'f', prose_style))
edit('b31.smali', lambda s: replace(s, '0x42880000    # 68.0f', '0x42200000    # 40.0f'))
edit('v48.smali', lambda s: method(s, 'c', lambda m: replace(m,
    '0x42800000    # 64.0f', '0x42200000    # 40.0f')))
edit('m21.smali', lambda s: replace(s,
    '    invoke-interface {v15, v14}, Law5;->s(Law5;)Law5;',
    '    invoke-interface {v15, v14}, Law5;->s(Law5;)Law5;') .replace(
    '    move-result-object v2\n\n    .line 745',
    '    move-result-object v2\n    const/high16 v3, 0x42400000\n'
    '    invoke-static {v2, v3}, Lv58;->l(Law5;F)Law5;\n'
    '    move-result-object v2\n\n    .line 745', 1))
edit('kv8.smali', lambda s: replace(replace(replace(s, '0x42000000    # 32.0f', '0x42200000    # 40.0f'), '0x41400000    # 12.0f', '0x40800000    # 4.0f'), 'const/16 v2, 0xe', 'const/16 v2, 0xb'))

def think(s):
    s = replace(s, '0x42300000    # 44.0f', '0x41800000    # 16.0f')
    s = replace(s, '0x41c00000    # 24.0f', '0x41000000    # 8.0f')
    s = replace(s, '0x42880000    # 68.0f', '0x42200000    # 40.0f')
    needle = '    invoke-static/range {v13 .. v20}, Lsr8;->a'
    start = s.index(needle)
    return s[:start] + '    invoke-static {v14}, Lcom/deepseek/chat/watch/CircleSafeArea;->thinkLabel(Ljava/lang/String;)Ljava/lang/String;\n    move-result-object v14\n\n' + s[start:]
edit('a31.smali', think)
edit('lea.smali', lambda s: method(s, 'n', lambda m:
    replace(replace(replace(m, 'const/16 v14, 0x14', 'const/16 v14, 0xd'),
    'const/16 v14, 0x1c', 'const/16 v14, 0x10'), '0x41a00000    # 20.0f', '0x40800000    # 4.0f')))
edit('sc.smali', lambda s: replace(s, 'const v7, 0x3f4ccccd    # 0.8f', 'const v7, 0x3f333333    # 0.7f'))

# Login keeps its real callbacks and authentication state; only layout changes.
def login_page(s):
    needle = '    invoke-static {v3, v10}, Lhf4;->B(Law5;Lyh6;)Law5;'
    at = s.index('    move-result-object v3', s.index(needle)) + len('    move-result-object v3')
    s = s[:at] + '\n    invoke-static {v3}, LWatchModifiers;->login(Law5;)Law5;\n    move-result-object v3\n' + s[at:]
    for old, new in [('0x43480000    # 200.0f','0x41e00000    # 28.0f'),
                     ('0x42000000    # 32.0f','0x00000000    # 0.0f'),
                     ('0x41400000    # 12.0f','0x40800000    # 4.0f'),
                     ('0x41c00000    # 24.0f','0x40800000    # 4.0f'),
                     ('0x41000000    # 8.0f','0x00000000    # 0.0f')]:
        s = replace(s, old, new)
    return s
edit('i60.smali', login_page)
edit('q60.smali', lambda s: method(s, 'c', lambda m: replace(m, '0x41400000    # 12.0f', '0x40800000    # 4.0f')))
def login_buttons(s):
    s = replace(s, '0x41600000    # 14.0f', '0x40c00000    # 6.0f')
    def text_style(m):
        # v13 is shared by the text line height and callback discriminator.
        m = m.replace('const/16 v13, 0x11', 'const/16 v13, 0xc', 1)
        m = m.replace('const/16 v13, 0x18', 'const/16 v13, 0x10', 1)
        return replace(m, '    new-instance v1, Ltv1;', '    const/16 v13, 0x18\n    new-instance v1, Ltv1;')
    s = method(s, 'b', text_style)
    return method(s, 'a', lambda m: replace(m,
        '    invoke-static {v13, v14}, Lhf4;->B(Law5;Lyh6;)Law5;',
        '    invoke-static {v13}, LWatchModifiers;->authButton(Law5;)Law5;\n    move-result-object v13\n    invoke-static {v13, v14}, Lhf4;->B(Law5;Lyh6;)Law5;'))
edit('db5.smali', login_buttons)
edit('d66.smali', lambda s: method(method(s, 'b', lambda m: replace(replace(m, 'const/16 v1, 0xd', 'const/16 v1, 0xb'), 'const/16 v18, 0x14', 'const/16 v18, 0xe')), 'n', prose_style))
def logo(s):
    return method(s, 'i', lambda m: m.replace('    .locals ', '    .locals ', 1).replace(
        '    invoke-static', '    invoke-static {p0}, LWatchModifiers;->logo(Law5;)Law5;\n    move-result-object p0\n\n    invoke-static', 1))
edit('o05.smali', logo)

def web_factory(s):
    needle = '    new-instance v0, Landroid/webkit/WebView;'
    return replace(s, needle, '''    invoke-static {p1}, Lcom/deepseek/chat/watch/WebFallback;->supported(Landroid/content/Context;)Z
    move-result v0
    if-nez v0, :webview_supported
    new-instance v0, Lcom/deepseek/chat/watch/WebFallback;
    invoke-direct {v0, p1}, Lcom/deepseek/chat/watch/WebFallback;-><init>(Landroid/content/Context;)V
    return-object v0
    :webview_supported
''' + needle)
edit('wi9.smali', web_factory)
edit('gu.smali', lambda s: replace(s, 'check-cast p1, Landroid/webkit/WebView;', 'check-cast p1, Landroid/view/View;'))
edit('nq7.smali', lambda s: replace(s, 'check-cast p1, Landroid/webkit/WebView;', 'check-cast p1, Landroid/view/View;'))

# Native auth EditTexts: expose Done and let TextView finish editing normally.
edit('h02.smali', lambda s: replace(replace(replace(s, '    :cond_1b\n    const/16 v2, 0x1a',
    '    :cond_1b\n    invoke-static {v6}, Lcom/deepseek/chat/watch/WatchKeyboard;->configure(Landroid/widget/TextView;)V\n    const/16 v2, 0x1a'),
    '    :goto_a\n    invoke-virtual {v6}, Landroid/widget/TextView;->getInputType()I',
    '    :goto_a\n    invoke-static {v8}, Lcom/deepseek/chat/watch/WatchKeyboard;->inputType(I)I\n    move-result v8\n    invoke-virtual {v6}, Landroid/widget/TextView;->getInputType()I'),
    '    invoke-direct {v1, v2}, Lcom/deepseek/chat/ui/components/textfield/CustomEditText;-><init>(Landroid/view/ContextThemeWrapper;)V',
    '    invoke-direct {v1, v2}, Lcom/deepseek/chat/ui/components/textfield/CustomEditText;-><init>(Landroid/view/ContextThemeWrapper;)V\n    invoke-static {v1}, Lcom/deepseek/chat/watch/WatchKeyboard;->prepare(Landroid/widget/TextView;)V'))
edit('yz1.smali', lambda s: replace(s, '    iget-object p0, p0, Lyz1;->a:Ls48;',
    '    invoke-static {p1, p2, p3}, Lcom/deepseek/chat/watch/WatchKeyboard;->finish(Landroid/widget/TextView;ILandroid/view/KeyEvent;)Z\n    move-result v0\n    if-eqz v0, :original_action\n    const/4 v0, 0x0\n    return v0\n    :original_action\n    iget-object p0, p0, Lyz1;->a:Ls48;'))
for keyboard_caller in ['g41.smali', 'n0.smali']:
    edit(keyboard_caller, lambda s: s)

# Follow the captcha SDK's existing initialization-failure cancellation path.
# Do not synthesize a token or invoke a verification-success callback.
edit('u67.smali', lambda s: replace(s,
    '    new-instance v10, Lcom/ishumei/sdk/captcha/SmCaptchaWebView;',
    '''    invoke-static {v1}, Lcom/deepseek/chat/watch/WebFallback;->supported(Landroid/content/Context;)Z
    move-result v10
    if-nez v10, :captcha_webview_supported
    invoke-static {v1}, Lcom/deepseek/chat/watch/WebFallback;->captchaUnsupported(Landroid/content/Context;)V
    invoke-interface/range {v17 .. v17}, La06;->getValue()Ljava/lang/Object;
    move-result-object v10
    check-cast v10, Lgl3;
    invoke-interface {v10}, Lgl3;->t()Ljava/lang/Object;
    new-instance v10, Landroid/view/View;
    invoke-direct {v10, v1}, Landroid/view/View;-><init>(Landroid/content/Context;)V
    return-object v10
    :captcha_webview_supported
    new-instance v10, Lcom/ishumei/sdk/captcha/SmCaptchaWebView;'''))

# Auth forms must reveal their explicit continue button when editing ends.
for auth_class, auth_method in [('zu4.smali', 'a'), ('zz4.smali', 'b')]:
    edit(auth_class, lambda s, name=auth_method: method(s, name, lambda m:
        replace(replace(m, '0x42100000    # 36.0f', '0x41200000    # 10.0f'),
                '0x41800000    # 16.0f', '0x41000000    # 8.0f')))
edit('k78.smali', lambda s: replace(replace(s,
    '0x42100000    # 36.0f', '0x41000000    # 8.0f'),
    '0x41c00000    # 24.0f', '0x41000000    # 8.0f'))
def auth_style(s):
    start = s.index('.method static constructor <clinit>')
    end = s.index('.end method', start)
    m = s[start:end].replace('0x41800000    # 16.0f', '0x41000000    # 8.0f')
    m = m.replace('0x42100000    # 36.0f', '0x41000000    # 8.0f')
    m = m.replace('0x41c00000    # 24.0f', '0x41000000    # 8.0f')
    s = s[:start] + m + s[end:]
    # These methods only produce text styles; no callback selector shares these values.
    for name, old_font, font, old_line, line in [('a', '0xe', '0xc', '0x14', '0x10'),
                                               ('b', '0x16', '0x10', '0x1f', '0x14')]:
        start = s.index('.method public static ' + name + '(')
        end = s.index('.end method', start)
        m = s[start:end].replace('const/16 v1, ' + old_font, 'const/16 v1, ' + font, 1)
        m = m.replace('const/16 v1, ' + old_line, 'const/16 v1, ' + line, 1)
        s = s[:start] + m + s[end:]
    return s
edit('a80.smali', auth_style)
edit('cj5.smali', lambda s: method(method(s, 'h', lambda m: replace(m,
    'const/high16 v7, 0x41400000    # 12.0f',
    'const/high16 v7, 0x40800000    # 4.0f')), 'n', lambda m: replace(m,
    '0x42800000    # 64.0f', '0x42200000    # 40.0f')))
def code_button_style(s):
    at = s.index('0x42f00000    # 120.0f')
    start = s.rfind('    :pswitch_', 0, at)
    end = s.index('    :pswitch_', at)
    m = s[start:end]
    m = m.replace('    invoke-static {v4}, Lyy4;->C(I)J',
                  '    const/16 v4, 0xb\n    invoke-static {v4}, Lyy4;->C(I)J', 1)
    m = m.replace('    invoke-static {v2}, Lyy4;->C(I)J',
                  '    const/16 v2, 0x10\n    invoke-static {v2}, Lyy4;->C(I)J', 1)
    # Restore the separate auto-size maximum after producing the text style.
    m = replace(m, '    move-result-object v45',
                  '    move-result-object v45\n    const/16 v4, 0x10')
    return s[:start] + m + s[end:]
edit('e71.smali', code_button_style)

# Compose bridge: each band's modifier receives dp padding, leaving the root full-screen.
smali = '.class public final LWatchModifiers;\n.super Ljava/lang/Object;\n'
for name, band in [('top', 0), ('composer', 1)]:
    vertical = ('    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->topPadding()F\n    move-result v2\n    const/4 v4, 0x0\n' if band == 0 else
        '    const/4 v2, 0x0\n    const/4 v4, 0x0\n')
    smali += f'''\n.method public static {name}(Law5;)Law5;
    .locals 6
    invoke-static {{}}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v0
    if-eqz v0, :unchanged
    const/4 v0, 0x{band:x}
    invoke-static {{v0}}, Lcom/deepseek/chat/watch/CircleSafeArea;->horizontalPadding(I)F
    move-result v1
{vertical}    move-object v0, p0
    move v3, v1
    const/4 v5, 0x0
    invoke-static/range {{v0 .. v5}}, Lhf4;->G(Law5;FFFFI)Law5;
    move-result-object p0
    :unchanged
    return-object p0
.end method
'''
smali += '''
.method public static authButton(Law5;)Law5;
    .locals 2
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v0
    if-eqz v0, :unchanged
    const/high16 v0, 0x42480000
    const/4 v1, 0x0
    invoke-static {p0, v0, v1}, Lhf4;->D(Law5;FF)Law5;
    move-result-object p0
    :unchanged
    return-object p0
.end method

.method public static logo(Law5;)Law5;
    .locals 1
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v0
    if-eqz v0, :unchanged
    const/high16 v0, 0x41e00000
    invoke-static {p0, v0}, Lv58;->e(Law5;F)Law5;
    move-result-object p0
    :unchanged
    return-object p0
.end method

.method public static login(Law5;)Law5;
    .locals 6
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->enabled()Z
    move-result v0
    if-eqz v0, :unchanged
    const/4 v0, 0x0
    invoke-static {v0}, Lcom/deepseek/chat/watch/CircleSafeArea;->horizontalPadding(I)F
    move-result v1
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->topPadding()F
    move-result v2
    invoke-static {}, Lcom/deepseek/chat/watch/CircleSafeArea;->bottomPadding()F
    move-result v4
    move-object v0, p0
    move v3, v1
    const/4 v5, 0x0
    invoke-static/range {v0 .. v5}, Lhf4;->G(Law5;FFFFI)Law5;
    move-result-object p0
    :unchanged
    return-object p0
.end method
'''
Path('patch-src/WatchModifiers.smali').write_text(smali, encoding='utf-8')
(root / 'WatchModifiers.smali').write_text(smali, encoding='utf-8')
shutil.copyfile('patch-src/WatchComposer.smali', root / 'WatchComposer.smali')
shutil.copyfile('patch-src/WatchText.smali', root / 'WatchText.smali')
Path('patches/repair.diff').write_text(''.join(diffs), encoding='utf-8')
print('Repair applied; full-screen root retained. Diff: patches/repair.diff')
