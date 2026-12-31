package edu.lyra.members.api.config.security;

/** The claim names, for the tests of other packages: in production only this package reads them. */
public final class TestClaims {

    public static final String ID               = TokenClaims.ID;
    public static final String ROLES            = TokenClaims.ROLES;
    public static final String EMAIL            = TokenClaims.EMAIL;
    public static final String NAME             = TokenClaims.NAME;
    public static final String SCHOOL           = TokenClaims.SCHOOL;
    public static final String PERMISSIONS      = TokenClaims.PERMISSIONS;
    public static final String CLIENT_ID        = TokenClaims.CLIENT_ID;
    public static final String AUTHORIZED_PARTY = TokenClaims.AUTHORIZED_PARTY;

    private TestClaims() {
    }

}
