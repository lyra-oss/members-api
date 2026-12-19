#!/usr/bin/env bash
# What CI needs around the Snyk CLI, in one place.
#
#   scripts/snyk-scan.sh run <snyk arguments>   runs the CLI (SNYK_TOKEN in the environment). Its exit code 1 only means
#                                               "vulnerabilities found": the report still has to be uploaded, and the
#                                               pull request ruleset (code scanning) decides what blocks a merge, so
#                                               it is tolerated; 2 or more is a real failure (a bad token, no network)
#                                               and fails. A SARIF file written with --sarif-file-output is sanitized.
#   scripts/snyk-scan.sh sanitize <sarif file>  does only that last part, for what snyk-maven-plugin wrote.
#
# The CLI is the one SNYK_EXECUTABLE points to, or, if that is not set, a fresh install (scripts/install-snyk-cli.sh).
set -euo pipefail

# Snyk emits a null "security-severity" for some findings (licence issues, for example), which GitHub code scanning
# rejects ("invalid security severity value, is not a number: null"), failing the whole upload.
sanitize() {
  local file="$1"
  [[ -f $file ]] || return 0
  jq 'del(.runs[].tool.driver.rules[]?.properties["security-severity"]? | select(. == null or . == "null"))' \
    "$file" > "$file.sanitized"
  mv "$file.sanitized" "$file"
}

run() {
  local snyk="${SNYK_EXECUTABLE:-}" status=0 argument
  [[ -n $snyk ]] || snyk=$("$(dirname "$0")/install-snyk-cli.sh")
  "$snyk" "$@" || status=$?
  if [[ $status -gt 1 ]]; then
    echo "The Snyk CLI failed with exit code $status" >&2
    exit "$status"
  fi
  for argument in "$@"; do
    case "$argument" in
      --sarif-file-output=*) sanitize "${argument#--sarif-file-output=}" ;;
      *) ;;
    esac
  done
}

case "${1:-}" in
  run) shift; run "$@" ;;
  sanitize) sanitize "${2:?Usage: $0 sanitize <sarif file>}" ;;
  *) echo "Usage: $0 run <snyk arguments> | sanitize <sarif file>" >&2; exit 2 ;;
esac
