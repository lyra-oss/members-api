#!/usr/bin/env bash
# Downloads actionlint at the version below for the machine's OS and CPU architecture, verifies it against the SHA-256
# checksums published with that release, and prints the path of the executable. (A "go install" would build whatever
# the module proxy serves for the tag, and the scan of the workflows rightly asks for dependencies to be verified.)
#
# Usage: scripts/install-actionlint.sh [destination directory]      (default: a new temporary directory)
set -euo pipefail

version=1.7.12
case "$(uname -s)-$(uname -m)" in
  Linux-x86_64) platform=linux_amd64 ;;
  Linux-aarch64 | Linux-arm64) platform=linux_arm64 ;;
  Darwin-x86_64) platform=darwin_amd64 ;;
  Darwin-arm64) platform=darwin_arm64 ;;
  *) echo "Unsupported platform: $(uname -s)-$(uname -m)" >&2; exit 1 ;;
esac

dest="${1:-$(mktemp -d)}"
base="https://github.com/rhysd/actionlint/releases/download/v$version"
archive="actionlint_${version}_$platform.tar.gz"
mkdir -p "$dest"
curl -fsSL --proto '=https' --tlsv1.2 --retry 3 -o "$dest/$archive" "$base/$archive"
curl -fsSL --proto '=https' --tlsv1.2 --retry 3 -o "$dest/checksums.txt" "$base/actionlint_${version}_checksums.txt"
(cd "$dest" && grep -F " $archive" checksums.txt | shasum -a 256 -c - >&2)
tar -xzf "$dest/$archive" -C "$dest" actionlint
echo "$dest/actionlint"
