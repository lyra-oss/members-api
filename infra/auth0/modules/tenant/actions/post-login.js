// @ts-check
// Adds to the access token the claims the Members API reads. The names are namespaced, as Auth0 requires.
const { randomUUID } = require("node:crypto");

const NAMESPACE = "https://lyra.edu/";

/**
 * @param {any} event
 * @param {any} api
 */
exports.onExecutePostLogin = async (event, api) => {
  // The application's own id for the person: a UUID that survives a change of identity provider. It is assigned on
  // the first login; two first logins racing each other could each see a different one, once.
  let id = event.user.app_metadata?.lyra_id;
  if (!id) {
    id = randomUUID();
    api.user.setAppMetadata("lyra_id", id);
  }
  api.accessToken.setCustomClaim(`${NAMESPACE}id`, id);
  api.accessToken.setCustomClaim(`${NAMESPACE}roles`, event.authorization?.roles ?? []);
  api.accessToken.setCustomClaim(`${NAMESPACE}email`, event.user.email);
  api.accessToken.setCustomClaim(`${NAMESPACE}name`, event.user.name);
};
