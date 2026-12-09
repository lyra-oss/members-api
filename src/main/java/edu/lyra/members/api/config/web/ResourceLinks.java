package edu.lyra.members.api.config.web;

import java.util.UUID;

import lombok.experimental.UtilityClass;
import org.springframework.hateoas.Link;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Links to a resource by its path, for the cases where the controller serving it belongs to another module
 * and so cannot be referenced.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
public class ResourceLinks {

    /**
     * Builds the link to one resource.
     *
     * @param collection the collection's path segment, such as {@code parents}
     * @param id         the resource's id
     *
     * @return the link, with the {@code self} relation
     */
    public Link to(final String collection, final UUID id) {
        return Link.of(ServletUriComponentsBuilder.fromCurrentContextPath().path("/{collection}/{id}")
                                                  .buildAndExpand(collection, id).toUriString());
    }

}
