#!/usr/bin/env bash
# Fails while SonarCloud has an open issue on a pull request. Its quality gate lets some through (a rating of A allows
# code smells), and every one is corrected before merging. One marked in SonarCloud as accepted or as a false positive
# is resolved, so it does not count: mark it there only with the reason.
#
# It reads the analysis that has just finished (ci.yml waits for it). The project is public, so no token is sent.
#
# Usage: SONAR_HOST_URL=https://sonarcloud.io scripts/check-sonar-issues.sh <pull request number>
set -euo pipefail

pull_request=${1:?the number of the pull request}
search="${SONAR_HOST_URL:?}/api/issues/search?componentKeys=lyra-oss_members-api&resolved=false&ps=100"
response=$(curl --fail --silent --show-error --retry 3 "$search&pullRequest=$pull_request")
# "-e": an answer without a total is not an answer with no issue.
total=$(jq -er .total <<< "$response")

if [[ $total -eq 0 ]]; then
  echo "SonarCloud has no open issue."
  exit 0
fi
# As annotations, which GitHub shows on the lines of the pull request. "%" starts an escape there.
jq -r '.issues[] | "::error file=\(.component | sub("^[^:]*:"; "")),line=\(.line // 1)::"
       + ("\(.rule) \(.message)" | gsub("%"; "%25"))' <<< "$response"
echo "SonarCloud has $total open issues on this pull request: correct them all." >&2
exit 1
