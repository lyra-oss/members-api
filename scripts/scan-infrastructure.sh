#!/usr/bin/env bash
# Looks for insecure settings in infra/ with Checkov (https://www.checkov.io), and fails on any that infra/.checkov.yaml
# does not leave out. Needs Docker. The results also go to target/checkov/results_sarif.sarif, for GitHub's code
# scanning.
#
# Usage: scripts/scan-infrastructure.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

# By digest: a tag can be moved. It is that of 3.4.17, for both architectures.
image=bridgecrew/checkov:3.4.17@sha256:e6693189bfe0a4ca39886193f7161f25a9cf20c11e23774452bbf7e5d8597f24

mkdir -p target/checkov
docker run --rm --user "$(id -u):$(id -g)" --volume "$PWD:/repository" --workdir /repository "$image" \
  --config-file infra/.checkov.yaml \
  --output cli --output sarif --output-file-path console,target/checkov/results_sarif.sarif
