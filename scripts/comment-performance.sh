#!/usr/bin/env bash
# Comments the result of the k6 performance smoke test on a pull request.
#
# It reads target/k6/smoke-summary.json, the full k6 summary object that handleSummary.ts (src/test/k6) wrote and that
# K6PerformanceSupport copied out of the k6 container, rather than parsing console text back out of a log.
#
# Usage: scripts/comment-performance.sh <pull request number> <workflow run URL>      (GH_TOKEN in the environment)
set -euo pipefail

pull_request="${1:?Usage: $0 <pull request number> <workflow run URL>}"
run_url="${2:?Usage: $0 <pull request number> <workflow run URL>}"
summary=target/k6/smoke-summary.json

status="✅ Passed"
if [[ ! -s $summary ]] || ! jq -e '[.metrics[].thresholds[]?.ok] | all' "$summary" > /dev/null 2>&1; then
  status="❌ Failed"
fi

total=$(jq -r '.metrics.http_reqs.values.count // "N/A"' "$summary" 2> /dev/null || echo N/A)
ok=$(jq -r '.metrics.checks.values.passes // "N/A"' "$summary" 2> /dev/null || echo N/A)
ko=$(jq -r '.metrics.checks.values.fails // "N/A"' "$summary" 2> /dev/null || echo N/A)

# $1: the http_req_duration trend stat to read (e.g. "med" for p50, "p(95)" for p95); $2: its threshold, purely for
# display. Prints "<value> ms *(< <threshold> ms)*", falling back to N/A if the summary is missing or malformed (e.g.
# the script errored before k6 ever ran handleSummary.ts).
response_time_cell() {
  local key="$1" threshold="$2"
  jq -r --arg key "$key" --arg threshold "$threshold" '
    .metrics.http_req_duration.values[$key] as $v |
    if $v == null then "N/A ms *(< \($threshold) ms)*" else "\($v | round) ms *(< \($threshold) ms)*" end
  ' "$summary" 2> /dev/null || echo "N/A ms *(< $threshold ms)*"
}

comment=$(mktemp)
{
  echo "### Performance smoke test — $status"
  echo
  echo "| Metric | Value |"
  echo "| --- | --- |"
  echo "| Requests | ${total:-N/A} total · ${ok:-N/A} OK · ${ko:-N/A} KO |"
  echo "| p50 response time | $(response_time_cell med 2000) |"
  echo "| p95 response time | $(response_time_cell 'p(95)' 3000) |"
  echo "| Max response time | $(response_time_cell max 5000) |"
  echo
  echo "[View workflow run]($run_url)"
} > "$comment"
gh pr comment "$pull_request" --body-file "$comment"
