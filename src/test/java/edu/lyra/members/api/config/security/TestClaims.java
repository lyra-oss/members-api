package edu.lyra.members.api.config.security;

import lombok.experimental.UtilityClass;

/** The claim names, for the tests of other packages: in production only this package reads them. */
@UtilityClass
public class TestClaims {

    public static final String ID               = TokenClaims.ID;
    public static final String ROLES            = TokenClaims.ROLES;
    static final String EMAIL            = TokenClaims.EMAIL;
    static final String NAME             = TokenClaims.NAME;
    public static final String SCHOOL           = TokenClaims.SCHOOL;
    public static final String PERMISSIONS      = TokenClaims.PERMISSIONS;
    public static final String CLIENT_ID        = TokenClaims.CLIENT_ID;
    static final String AUTHORIZED_PARTY = TokenClaims.AUTHORIZED_PARTY;

}
