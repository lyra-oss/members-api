package edu.lyra.members.api.config.security;

import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Supplier;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static java.util.Objects.requireNonNull;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
abstract class SecurityRequirementManagerFixture {

    @Mock
    RequestMappingHandlerMapping handlerMapping;

    SecurityRequirementAuthorizationManager manager;
    MockHttpServletRequest                  request;
    RequestAuthorizationContext context;

    @BeforeEach
    void setUp() {
        this.manager = new SecurityRequirementAuthorizationManager(this.handlerMapping);
        this.request = new MockHttpServletRequest();
        this.context = new RequestAuthorizationContext(this.request);
    }

    boolean isGranted(final Supplier<Authentication> authentication) {
        return requireNonNull(this.manager.authorize(authentication, this.context)).isGranted();
    }

    AuthorizationDecision decide(final Supplier<Authentication> authentication, final String methodName)
            throws Exception {
        final HandlerExecutionChain chain = new HandlerExecutionChain(handlerMethodFor(methodName));
        when(this.handlerMapping.getHandler(this.request)).thenReturn(chain);
        return this.manager.authorize(authentication, this.context);
    }

    Authentication authenticatedWithNoAuthorities() {
        return new TestingAuthenticationToken("user", "n/a", List.of());
    }

    static HandlerMethod handlerMethodFor(final String methodName) {
        final Fixture fixture = new Fixture();
        try {
            final Method method = Fixture.class.getDeclaredMethod(methodName);
            return new HandlerMethod(fixture, method);
        } catch(final NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unused")
    static final class Fixture {

        @SecurityRequirement(name = "oauth2")
        void openMethod() {
            // never invoked - only a reflection target carrying this annotation, via handlerMethodFor
        }

        void unannotatedMethod() {
            // never invoked - only a reflection target carrying this annotation, via handlerMethodFor
        }

        @SecurityRequirement(name = "oauth2", scopes = "kids.read")
        void scopedMethod() {
            // never invoked - only a reflection target carrying this annotation, via handlerMethodFor
        }

        @SecurityRequirement(name = "oauth2", scopes = { "kids.read", "classrooms.read" })
        void multiScopeMethod() {
            // never invoked - only a reflection target carrying this annotation, via handlerMethodFor
        }

        @SecurityRequirement(name = "oauth2", scopes = { "parents.create", "role:admin" })
        void scopedAndRoledMethod() {
            // never invoked - only a reflection target carrying this annotation, via handlerMethodFor
        }

        @SecurityRequirement(name = "oauth2", scopes = { "role:admin", "role:teacher" })
        void multiRoleMethod() {
            // never invoked - only a reflection target carrying this annotation, via handlerMethodFor
        }

    }

}
