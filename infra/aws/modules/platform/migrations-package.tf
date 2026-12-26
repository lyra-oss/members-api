# The first part of a build: it gets the migration package of the release and unpacks it only if the release job of this
# repository built it from the commit. Held here and not in the package, which it judges.
locals {
  fetch_migrations = <<-EOT
    [[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-RC[0-9]+)?$ ]]
    [[ "$COMMIT" =~ ^[0-9a-f]{40}$ ]]
    # "gh" checks the attestation. With "--bundle" it needs no login to GitHub.
    curl -fsSL -o /tmp/gh.tar.gz \
      https://github.com/cli/cli/releases/download/v2.108.0/gh_2.108.0_linux_amd64.tar.gz
    echo "09e70fd99387e52be0194131aafbac111d3404970ccc0a936f77654bba5f691e  /tmp/gh.tar.gz" | sha256sum --check
    tar -xzf /tmp/gh.tar.gz -C /tmp
    release="https://github.com/lyra-oss/members-api/releases/download/v$VERSION"
    curl -fsSL -o /tmp/migrations.tar.gz "$release/members-api-migrations-v$VERSION.tar.gz"
    curl -fsSL -o /tmp/migrations.sigstore.json "$release/members-api-migrations-v$VERSION.sigstore.json"
    /tmp/gh_2.108.0_linux_amd64/bin/gh attestation verify /tmp/migrations.tar.gz \
      --bundle /tmp/migrations.sigstore.json \
      --repo lyra-oss/members-api \
      --signer-workflow lyra-oss/members-api/.github/workflows/publish.yml \
      --source-ref "refs/tags/v$VERSION" \
      --source-digest "$COMMIT" \
      --deny-self-hosted-runners
    tar -xzf /tmp/migrations.tar.gz
  EOT
}
