"""Build exact-string lookup tables from reviewed translation inventories."""
import csv
import json
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
analysis = root.parent / 'analysis'
sources_android = json.loads((root / 'translations/android-source.json').read_text(encoding='utf-8'))
mapping = {}
for line in (root / 'translations/android-vi.tsv').read_text(encoding='utf-8').splitlines():
    if not line.strip() or line.startswith('#'): continue
    index, translated = line.split('\t', 1)
    source = sources_android[int(index)]
    translated = translated.replace('\\n', '\n')
    mapping[source] = translated
    # Apktool quotes significant whitespace in XML; runtime strings have no outer quotes.
    if source.startswith('"') and source.endswith('"'): mapping[source[1:-1]] = translated
for source, translated in list(mapping.items()):
    if '系统输入法' in source:
        mapping[source.replace('系统输入法', '微信输入法')] = translated
extra = root / 'translations/extra.json'
hermes_sources = root / 'translations/hermes-source.json'
if hermes_sources.exists():
    sources = json.loads(hermes_sources.read_text(encoding='utf-8'))
    for line in (root / 'translations/hermes-vi.tsv').read_text(encoding='utf-8').splitlines():
        if not line.strip() or line.startswith('#'): continue
        index, translated = line.split('\t', 1)
        mapping[sources[int(index)]] = translated.replace('\\n', '\n').replace('\\u0020', ' ')
if extra.exists(): mapping.update(json.loads(extra.read_text(encoding='utf-8')))
mapping.update({
    '系统输入法': 'BuWin Keyboard', '微信输入法': 'BuWin Keyboard',
    'WeType UI Enhanced': 'BuWin Keyboard', '键盘模块设置': 'BuWin Keyboard',
    '一': '—', '丨': '│', '丿': '╱', '丶': '•',
})
for source, translated in list(mapping.items()):
    mapping[source] = translated.replace('Bàn phím hệ thống', 'BuWin Keyboard').replace('Bàn phím kính lỏng', 'BuWin Keyboard')
output = root / 'resources/viettype/translations.json'
output.parent.mkdir(parents=True, exist_ok=True)
output.write_text(json.dumps(mapping, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print('Exact source/translation pairs:', len(mapping))
# Preserve printf substitutions and application-defined interpolation tokens.
placeholder = re.compile(r'%(?:\d+\$)?[-+0 #]*\d*(?:\.\d+)?[sdf]|\$\{[^}]+\}')
for source, translated in mapping.items():
    if sorted(placeholder.findall(source)) != sorted(placeholder.findall(translated)):
        raise ValueError(f'Formatting placeholders changed: {source!r}')
print('Formatting placeholders preserved.')
