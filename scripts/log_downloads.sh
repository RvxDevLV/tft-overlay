#!/usr/bin/env bash
# Append one row per release file (date, name, download count) to downloads.csv on the
# `stats` branch. GitHub deletes a file's count when the file is replaced, so this runs
# daily and right before each release overwrites the APK. Needs GH_TOKEN and GITHUB_REPOSITORY.
set -euo pipefail

rows=$(gh release view latest --repo "$GITHUB_REPOSITORY" --json assets \
        -q '.assets[] | [.name, .downloadCount] | @csv')
[ -n "$rows" ] || { echo "no release assets, nothing to log"; exit 0; }

work=$(mktemp -d)
url="https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
for attempt in 1 2 3; do
  rm -rf "$work/r"
  if git clone -q --branch stats --single-branch "$url" "$work/r" 2>/dev/null; then :
  else git init -q "$work/r"; git -C "$work/r" checkout -q --orphan stats; fi
  cd "$work/r"
  [ -f downloads.csv ] || echo "date,file,downloads" > downloads.csv
  now=$(date -u +%Y-%m-%dT%H:%MZ)
  while IFS= read -r line; do echo "$now,$line" >> downloads.csv; done <<< "$rows"
  git add downloads.csv
  git -c user.name="github-actions[bot]" -c user.email="github-actions[bot]@users.noreply.github.com" \
      commit -q -m "downloads $now"
  if git push -q "$url" HEAD:stats; then echo "logged:"; echo "$rows"; exit 0; fi
  echo "push raced, retry $attempt"; cd /; sleep 3
done
echo "could not push stats"; exit 1
