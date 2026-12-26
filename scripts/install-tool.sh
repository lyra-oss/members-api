#!/usr/bin/env bash
# Downloads one of the tools that CI checks with, at the version below, for the machine's OS and CPU architecture,
# verifies its SHA-256 checksum, and prints the path of the executable. (A "go install" would build whatever the module
# proxy serves for the tag, and the scan of the workflows rightly asks for dependencies to be verified.)
#
#   actionlint   checks the workflows and actions
#   grype        finds the known vulnerabilities of the libraries (scripts/scan-dependencies.sh)
#   oasdiff      finds changes of the API that break its clients (scripts/check-api-compatibility.sh)
#   osv-scanner  finds the known vulnerabilities of the image (scripts/scan-image.sh)
#   snyk         finds those that Grype does not know (scripts/find-vulnerabilities.sh)
#   squawk       finds migrations that stop a live version (scripts/lint-migrations.sh)
#
# Usage: scripts/install-tool.sh <tool> [destination directory]      (default: a new temporary directory)
set -euo pipefail

tool=${1:?Usage: $0 <actionlint|grype|oasdiff|osv-scanner|snyk|squawk> [destination directory]}
dest=${2:-$(mktemp -d)}
case "$(uname -s)-$(uname -m)" in
  Linux-x86_64) os=linux cpu=amd64 ;;
  Linux-aarch64 | Linux-arm64) os=linux cpu=arm64 ;;
  Darwin-x86_64) os=darwin cpu=amd64 ;;
  Darwin-arm64) os=darwin cpu=arm64 ;;
  *) echo "Unsupported platform: $(uname -s)-$(uname -m)" >&2; exit 1 ;;
esac

download() {
  local from=$1 name=$2
  curl -fsSL --proto '=https' --tlsv1.2 --retry 3 -o "$dest/$name" "https://github.com/$from/$name"
}

mkdir -p "$dest"
case "$tool" in
  actionlint)
    version=1.7.12
    release=rhysd/actionlint/releases/download/v$version
    file=actionlint_${version}_${os}_$cpu.tar.gz checksums=actionlint_${version}_checksums.txt ;;
  grype)
    version=0.124.0
    release=anchore/grype/releases/download/v$version
    file=grype_${version}_${os}_$cpu.tar.gz checksums=grype_${version}_checksums.txt ;;
  oasdiff)
    version=1.46.0
    release=oasdiff/oasdiff/releases/download/v$version
    if [[ $os == darwin ]]; then cpu=all; fi # One build is for both of Apple's architectures.
    file=oasdiff_${version}_${os}_$cpu.tar.gz checksums=checksums.txt ;;
  osv-scanner)
    version=2.8.1
    release=google/osv-scanner/releases/download/v$version
    file=osv-scanner_${os}_$cpu checksums=osv-scanner_SHA256SUMS ;;
  snyk)
    # The latest one, whatever it is: it has to match Snyk's service, which has no versions.
    release=snyk/cli/releases/latest/download
    file=snyk-${os/darwin/macos}
    if [[ $cpu == arm64 ]]; then file=$file-arm64; fi
    checksums=$file.sha256 ;;
  squawk)
    version=2.77.0
    release=sbdchd/squawk/releases/download/v$version
    file=squawk-$os-${cpu/amd64/x64} checksums="" ;;
  *) echo "Unknown tool: $tool" >&2; exit 2 ;;
esac

download "$release" "$file"
if [[ -n $checksums ]]; then
  download "$release" "$checksums"
else
  # Squawk's releases have no checksums: these are of the files that version 2.77.0 had on 2026-12-26.
  checksums=checksums.txt
  cat > "$dest/$checksums" <<'SUMS'
375bf3d208936ea3832a940fbf487f9651d66504b110a8b68cb9619af37d8d77  squawk-linux-x64
adca0189c5b9d3fc87bbfbe9016d9c9bdaef8feae6b7a79a1d357e1ee1c56ebd  squawk-linux-arm64
cb4db3085c04657a28fbc6e3b3208dfce3d40385349b8731fd3afd1f7b662864  squawk-darwin-x64
056e34f00423f8865a8f6620a926b21c99d90428e4dd39842fdb059b3a7e5af4  squawk-darwin-arm64
SUMS
fi
(cd "$dest" && grep -E " $file\$" "$checksums" | shasum -a 256 -c - >&2)
case "$file" in
  *.tar.gz) tar -xzf "$dest/$file" -C "$dest" "$tool" ;;
  *) mv "$dest/$file" "$dest/$tool" && chmod +x "$dest/$tool" ;;
esac
echo "$dest/$tool"
