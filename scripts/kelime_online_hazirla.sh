#!/usr/bin/env bash
set -euo pipefail
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
curl -fLsS --retry 3 --max-time 1200 'https://huggingface.co/datasets/quranhive/quran_word_by_word_audio/resolve/8577ea2/qh-quran-word-audio-files.zip' -o "$work/source.zip"
curl -fLsS --retry 3 --max-time 120 'https://huggingface.co/datasets/quranhive/quran_word_by_word_audio_mapping/resolve/c0aac9f/qh_wbw_audio_mapping.txt' -o "$work/mapping.tsv"
mkdir "$work/fixes"
for id in 002_281_008 003_152_032 003_161_014 019_077_006 019_097_004 055_014_005; do
  curl -fLsS --retry 3 --max-time 120 "https://huggingface.co/datasets/quranhive/quran_word_by_word_audio/resolve/8577ea2/fixes/$id.mp3" -o "$work/fixes/$id.mp3"
done
(cd scripts && python3 -m unittest test_kelime_ses_paketi.py)
python3 scripts/kelime_esleme_raporu.py --xml app/src/main/assets/content/quran/quran-uthmani.xml --mapping "$work/mapping.tsv" --output kelime-esleme-analizi.json
python3 scripts/kelime_online_index.py --xml app/src/main/assets/content/quran/quran-uthmani.xml --mapping "$work/mapping.tsv" --audio "$work/source.zip" --fixes "$work/fixes" --output app/src/main/assets/ses/kelime/online-index.json --smoke
