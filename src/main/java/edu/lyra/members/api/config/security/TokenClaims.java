package edu.lyra.members.api.config.security;

import lombok.experimental.UtilityClass;

/**
 * The names of the access token claims the application reads. The namespaced ones are added by the identity provider's
 * Actions ({@code infra/auth0/modules/tenant/actions}), which must use the same names: the post-login one for a
 * person, the credentials-exchange one for an application.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
class TokenClaims {

    /** The application's own id of the person, a UUID: what {@code sub} identifies is the provider's business. */
    static final String ID = "https://lyra.edu/id";

    /** The person's roles. */
    static final String ROLES = "https://lyra.edu/roles";

    /** The person's e-mail address. */
    static final String EMAIL = "https://lyra.edu/email";

    /** The person's full name. */
    static final String NAME = "https://lyra.edu/name";

    /** The school of an application: the only one whose directory it reads. */
    static final String SCHOOL = "https://lyra.edu/school";

    /** The permissions the caller holds on this API: those of a person's roles, or those an application was granted. */
    static final String PERMISSIONS = "permissions";

    /** The application the token was issued to (RFC 9068). */
    static final String CLIENT_ID = "client_id";

    /** The application the token was issued to, as OpenID Connect names it. */
    static final String AUTHORIZED_PARTY = "azp";

}
