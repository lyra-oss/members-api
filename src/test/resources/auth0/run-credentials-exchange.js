#!/usr/bin/env node
// Runs the credentials-exchange Action as Auth0 does, for SchoolClaimActionTest, and prints the claims that it adds.
// Arguments: the Action's file, and the metadata of the application that asks for a token, as JSON.
const [action, metadata] = process.argv.slice(2);
const api = {accessToken: {setCustomClaim: (name, value) => process.stdout.write(`${name}=${value}`)}};
require(action).onExecuteCredentialsExchange({client: {metadata: JSON.parse(metadata)}}, api);
