# The live versions of an environment that stay: those that run none of the releases to remove ($releases).
[$releases[].release] as $gone | with_entries(select(.value.release as $release | $gone | index($release) | not))
