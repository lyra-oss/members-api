package edu.lyra.members.api.config.security;

/**
 * The names of the access token claims the application reads. The namespaced ones are added by the identity provider's
 * post-login Action ({@code infra/auth0/modules/tenant/actions/post-login.js}), which must use the same names.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public final class TokenClaims {

    /** The application's own id of the person, a UUID: what {@code sub} identifies is the provider's business. */
    public static final String ID = "https://lyra.edu/id";

    /** The person's roles. */
    public static final String ROLES = "https://lyra.edu/roles";

    /** The person's e-mail address. */
    public static final String EMAIL = "https://lyra.edu/email";

    /** The person's full name. */
    public static final String NAME = "https://lyra.edu/name";

    /** The permissions the person's roles grant on this API. */
    public static final String PERMISSIONS = "permissions";

    private TokenClaims() {}

}
