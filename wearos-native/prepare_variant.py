from pathlib import Path
import re

base = Path(__file__).resolve().parent
decoded = base / 'decoded'
main = decoded / 'smali/com/deepseek/chat/MainActivity.smali'
text = main.read_text(encoding='utf-8')
needle = '    invoke-static {p0}, Lcom/deepseek/chat/watch/CircleSafeArea;->install(Landroid/app/Activity;)V'
if 'WearBridge;->install' not in text:
    assert needle in text
    text = text.replace(needle, needle + '\n    invoke-static {p0}, Lcom/deepseek/chat/watch/WearBridge;->install(Landroid/app/Activity;)V', 1)
if 'WearBridge;->fontContext' not in text:
    text += """
.method protected attachBaseContext(Landroid/content/Context;)V
    .locals 1
    invoke-static {p1}, Lcom/deepseek/chat/watch/WearBridge;->fontContext(Landroid/content/Context;)Landroid/content/Context;
    move-result-object v0
    invoke-super {p0, v0}, Lrq;->attachBaseContext(Landroid/content/Context;)V
    return-void
.end method
"""
main.write_text(text, encoding='utf-8')
chat = decoded / 'smali/uu9.smali'
text = chat.read_text(encoding='utf-8')
pattern = r'(\.method public static final c\(Lmc1;La61;Lcd3;Ls79;Lw71;Law5;Leo3;I\)V\s+\.locals \d+)'
if 'WearBridge;->bind' not in text:
    text, n = re.subn(pattern, r'\1\n    invoke-static/range {p0 .. p1}, Lcom/deepseek/chat/watch/WearBridge;->bind(Ljava/lang/Object;Ljava/lang/Object;)V', text, count=1)
    assert n == 1
chat.write_text(text, encoding='utf-8')
manifest = decoded / 'AndroidManifest.xml'
text = manifest.read_text(encoding='utf-8')
text = text.replace('package="com.deepseek.chat"', 'package="com.deepseek.chat.wearnative"')
for attr in ['authorities', 'permission', 'taskAffinity', 'scheme']:
    text = re.sub(r'(android:' + attr + r'=")com\.deepseek\.chat([^"]*")', r'\1com.deepseek.chat.wearnative\2', text)
text = text.replace('android:name="com.deepseek.chat.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"', 'android:name="com.deepseek.chat.wearnative.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"')
text = text.replace('android:label="@string/app_name"', 'android:label="DeepSeek Wear Native"')
if 'android.hardware.type.watch' not in text:
    text = text.replace('<queries>', '<uses-feature android:name="android.hardware.type.watch" android:required="false"/>\n    <queries>', 1)
manifest.write_text(text, encoding='utf-8')
config = decoded / 'apktool.yml'
config.write_text(config.read_text(encoding='utf-8').replace('minSdkVersion: 23','minSdkVersion: 26'),encoding='utf-8')
print('Independent package: com.deepseek.chat.wearnative; stable APK/source unchanged.')

# Original UI owns its Compose Density and rewrites Resources via ef3.
# Scale that actual font input, preserving the existing density and app logic.
fonts=decoded / 'smali/ef3.smali'
text=fonts.read_text(encoding='utf-8')
if 'WearBridge;->fontScale' not in text:
    for needle,reg in [('invoke-direct {v3, v4, v1}, Ldn2;-><init>(FF)V','v1'),('invoke-direct {v1, v3, v0}, Ldn2;-><init>(FF)V','v0')]:
        assert needle in text
        text=text.replace(needle,'invoke-static {'+reg+'}, Lcom/deepseek/chat/watch/WearBridge;->fontScale(F)F\n    move-result '+reg+'\n    '+needle,1)
    needle='iget p0, p0, Lcf3;->a:F'
    assert needle in text
    text=text.replace(needle,needle+'\n    invoke-static {p0}, Lcom/deepseek/chat/watch/WearBridge;->fontScale(F)F\n    move-result p0',1)
fonts.write_text(text,encoding='utf-8')
