package edu.lyra.members.api.config.security;

import java.util.function.Consumer;

import org.junit.jupiter.params.provider.Arguments;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

/** The use cases of a permission test: each calls its fixture, F, and needs some permissions. */
public final class UseCases<F> {

    public Arguments useCase(final String method, final Consumer<F> call, final Permission... required) {
        return argumentSet(method, call, required);
    }

}
