package edu.lyra.members.api.config.security;

import lombok.RequiredArgsConstructor;

/**
 * The permissions the API knows, named {@code <resource>.<action>}. An access token carries those of its holder, and
 * each use case asks for the ones it takes with {@link AuthenticatedPrincipal#requirePermission(Permission...)}.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@RequiredArgsConstructor
public enum Permission {

    ADULTS_READ("adults.read"),
    ADULTS_UPDATE("adults.update"),
    CLASSROOMS_CREATE("classrooms.create"),
    CLASSROOMS_DELETE("classrooms.delete"),
    CLASSROOMS_READ("classrooms.read"),
    CLASSROOMS_UPDATE("classrooms.update"),
    KIDS_CREATE("kids.create"),
    KIDS_DELETE("kids.delete"),
    KIDS_READ("kids.read"),
    KIDS_UPDATE("kids.update"),
    PARENTS_CREATE("parents.create"),
    PARENTS_DELETE("parents.delete"),
    PARENTS_READ("parents.read"),
    PARENTS_UPDATE("parents.update"),
    SCHOOLS_CREATE("schools.create"),
    SCHOOLS_DELETE("schools.delete"),
    SCHOOLS_READ("schools.read"),
    SCHOOLS_UPDATE("schools.update"),
    TEACHERS_CREATE("teachers.create"),
    TEACHERS_DELETE("teachers.delete"),
    TEACHERS_READ("teachers.read"),
    TEACHERS_UPDATE("teachers.update");

    private final String scope;

    /**
     * @return the permission's name, as the OpenAPI description and the access token write it
     */
    public String scope() {
        return this.scope;
    }

    /**
     * @return the name of the authority that a token carrying this permission grants
     */
    public String authority() {
        return "SCOPE_" + this.scope;
    }

}
