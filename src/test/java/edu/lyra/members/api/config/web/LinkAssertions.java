package edu.lyra.members.api.config.web;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.RepresentationModel;

import static org.assertj.core.api.Assertions.assertThat;

public final class LinkAssertions {

    private LinkAssertions() {}

    // A link is part of the contract, and its model's description is the only place a client can learn it exists.
    public static void assertRelationsAreDocumented(final RepresentationModel<?> model) {
        final Schema schema = model.getClass().getAnnotation(Schema.class);
        assertThat(schema).as("description of %s", model.getClass().getSimpleName()).isNotNull();
        assertThat(model.getLinks().stream().map(Link::getRel)
                        .filter(rel -> ! IanaLinkRelations.SELF.isSameAs(rel)))
                .isNotEmpty()
                .allSatisfy(rel -> assertThat(schema.description()).contains("`" + rel.value() + "`"));
    }

}
