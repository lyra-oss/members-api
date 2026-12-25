# The images to delete in ECR: those of the releases to remove that are among the tags it has ($present).
[.[] | "sha-\(.commit)" | select(. as $tag | $present | index($tag)) | {imageTag: .}]
