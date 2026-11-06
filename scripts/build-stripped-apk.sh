#!/usr/bin/env bash
set -euo pipefail

if [[ $# != 3 ]]; then
    echo "Usage: bash scripts/build-stripped-apk.sh PATCHED_BUWIN.apk OUTPUT_UNSIGNED.apk ZIPALIGN" >&2
    exit 2
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
morphe="$script_dir/../../tools/morphe-cli.jar"
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT

python3 "$script_dir/strip_feature_hbc.py" "$1" "$work/hermes.apk"
javac -cp "$morphe" -d "$work" "$script_dir/StripFeatureDex.java" \
    "$script_dir/../src/patch/vn/honor/patches/CompactPayloads.java"
java -Xmx4g -cp "$work:$morphe" StripFeatureDex "$work/hermes.apk" "$work/stripped.apk"
"$3" -P 16 4 "$work/stripped.apk" "$2"
"$3" -c -P 16 4 "$2"
