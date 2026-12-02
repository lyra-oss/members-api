// Fetches (and caches until shortly before they expire) one access token per persona, from the identity provider
// described by the environment's variables - nothing here is specific to one provider, so moving to another is a
// matter of changing those variables (tokenUrl, grantType, clientId, ...), not this script or any request.
/* global pm */
const personas = ['admin', 'parent', 'teacher'];
const tokenUrl = pm.variables.get('tokenUrl');
if (tokenUrl) {
  const grantType = pm.variables.get('grantType') || 'password';
  for (const persona of personas) {
    const username = pm.variables.get(persona + 'Username');
    const clientId = pm.variables.get(persona + 'ClientId') || pm.variables.get('clientId');
    if (!clientId) { continue; }
    const key = 'token_' + persona;
    const expiresAt = Number(pm.collectionVariables.get(key + '_expiresAt') || 0);
    if (pm.collectionVariables.get(key) && Date.now() < expiresAt - 30000) { continue; }
    const form = [{ key: 'grant_type', value: grantType }, { key: 'client_id', value: clientId }];
    const secret = pm.variables.get(persona + 'ClientSecret') || pm.variables.get('clientSecret');
    if (secret) { form.push({ key: 'client_secret', value: secret }); }
    if (grantType.includes('password')) {
      form.push({ key: 'username', value: username }, { key: 'password', value: pm.variables.get(persona + 'Password') });
    }
    const scope = pm.variables.get(persona + 'Scope') || pm.variables.get('scope');
    if (scope) { form.push({ key: 'scope', value: scope }); }
    const audience = pm.variables.get('audience');
    if (audience) { form.push({ key: 'audience', value: audience }); }
    pm.sendRequest({ url: tokenUrl, method: 'POST', header: { 'Content-Type': 'application/x-www-form-urlencoded' },
                     body: { mode: 'urlencoded', urlencoded: form } }, (error, response) => {
      if (error || response.code !== 200) {
        throw new Error('Could not get a token for ' + persona + ': ' + (error || response.text()));
      }
      const token = response.json();
      pm.collectionVariables.set(key, token.access_token);
      pm.collectionVariables.set(key + '_expiresAt', String(Date.now() + (token.expires_in || 300) * 1000));
    });
  }
}
