package edu.lyra.members.api.config.security;

import edu.lyra.members.api.exceptions.HandlerLookupException;
import org.junit.jupiter.api.Test;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.HandlerExecutionChain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class SecurityRequirementManagerLookupTest
        extends SecurityRequirementManagerFixture {

    @Test
    void grantsWhenTheRequestIsNotServedByAControllerMethod()
            throws Exception {
        when(this.handlerMapping.getHandler(this.request)).thenReturn(new HandlerExecutionChain(new Object()));
        assertTrue(this.isGranted(this::authenticatedWithNoAuthorities));
    }

    @Test
    void grantsWhenNoHandlerMatchesTheRequest()
            throws Exception {
        when(this.handlerMapping.getHandler(this.request)).thenReturn(null);
        assertTrue(this.isGranted(this::authenticatedWithNoAuthorities));
    }

    @Test
    void grantsWhenThePathMatchesOnlyUnderAnotherHttpMethod()
            throws Exception {
        when(this.handlerMapping.getHandler(this.request)).thenThrow(new HttpRequestMethodNotSupportedException("PUT"));
        assertTrue(this.isGranted(this::authenticatedWithNoAuthorities));
    }

    @Test
    void propagatesAnUnexpectedHandlerLookupFailure()
            throws Exception {
        final HttpMediaTypeNotAcceptableException cause = new HttpMediaTypeNotAcceptableException("no match");
        when(this.handlerMapping.getHandler(this.request)).thenThrow(cause);
        //@formatter:off
        final HandlerLookupException thrown = assertThrows(HandlerLookupException.class,
                () -> this.manager.authorize(this::authenticatedWithNoAuthorities, this.context));
        //@formatter:on
        assertEquals(cause, thrown.getCause());
    }

    @Test
    void grantsWhenTheMatchedMethodCarriesNoSecurityRequirement()
            throws Exception {
        assertTrue(this.decide(this::authenticatedWithNoAuthorities, "unannotatedMethod").isGranted());
    }

}
