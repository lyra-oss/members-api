# No default on purpose: a run that does not say which commit to release must stop, not release something.
variable "commit" {
  description = "Full hash of the commit to release. Its image has to be in the registry."
  type        = string
}
