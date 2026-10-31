"""Build the offline index so Android never scans/normalizes 50,000 corpus tokens."""
import unicodedata
from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = root / 'resources/viettype/vi-frequency.txt'
target = root / 'resources/viettype/vi-prefix.tsv'
prefixes = {}
for line in source.read_text(encoding='utf-8').splitlines():
    word = line.split()[0]
    if not word.isalpha() or len(word) > 24: continue
    folded = ''.join(c for c in unicodedata.normalize('NFD', word.lower().replace('đ', 'd')) if not unicodedata.combining(c))
    for n in range(1, min(len(folded), 12) + 1):
        items = prefixes.setdefault(folded[:n], [])
        if len(items) < 12 and word not in items: items.append(word)
target.write_text('# VietType prefix index v1\n' + ''.join(key + '\t' + '\t'.join(words) + '\n' for key, words in sorted(prefixes.items())), encoding='utf-8')
print(f'Prepared {len(prefixes)} prefix rows from {len(source.read_text(encoding="utf-8").splitlines())} source tokens.')
