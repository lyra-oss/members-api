#!/usr/bin/env python3
"""PreToolUse hook: rejects edits to files that scripts/generate-api-artifacts.sh generates."""
import json
import os
import sys

GENERATED = ("postman/collections/", "postman/specs/", "postman/mocks/", "src/test/k6/generated/")


def main():
    event = json.load(sys.stdin)
    path = event.get("tool_input", {}).get("file_path")
    if not path:
        return 0
    root = os.environ.get("CLAUDE_PROJECT_DIR") or event.get("cwd") or os.getcwd()
    relative = os.path.relpath(os.path.realpath(os.path.join(root, path)), os.path.realpath(root))
    if relative.startswith(GENERATED):
        print(f"{relative} is generated, don't edit it. Change the OpenAPI annotations or "
              "src/test/resources/postman/scenarios.yaml and run ./scripts/generate-api-artifacts.sh "
              "(see the api-artifacts skill).", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
