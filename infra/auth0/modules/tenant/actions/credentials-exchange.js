// @ts-check
// Tells the Members API which school an application reads: the only one. The name is namespaced, as Auth0 requires.
const NAMESPACE = "https://lyra.edu/";

/**
 * @param {any} event
 * @param {any} api
 */
exports.onExecuteCredentialsExchange = async (event, api) => {
  // Set by Terraform on each consumer (consumers.tf). Other applications of the tenant have none, and get no claim.
  const school = event.client.metadata?.school;
  if (school) {
    api.accessToken.setCustomClaim(`${NAMESPACE}school`, school);
  }
};
