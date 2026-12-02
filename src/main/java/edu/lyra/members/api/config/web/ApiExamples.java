package edu.lyra.members.api.config.web;

import lombok.experimental.UtilityClass;

/**
 * The example ids the OpenAPI description (and therefore the generated Postman collection and its saved responses)
 * uses throughout: one fixed id per entity, so an example request's references line up with the examples of the
 * resources it points at (e.g. a classroom example's school is the school example).
 *
 * @author Esteban Cristóbal Rodríguez
 */
@UtilityClass
public class ApiExamples {

    public static final String SCHOOL_ID    = "3f6c1a52-8a0e-4d0b-9c1e-5b7a2f4d6e10";
    public static final String TEACHER_ID   = "9d2b7e44-1c3f-4a58-b6a1-0e8f5c2d7a31";
    public static final String PARENT_ID    = "c4a81f07-6e2d-4b93-8d15-7a3e9b0c1f62";
    public static final String KID_ID       = "e7105b3a-2f94-4c6d-a8b0-1d5e3c9f7a24";
    public static final String CLASSROOM_ID = "5a9e2d18-0b7c-4f31-9e64-8c1a3d7b5f90";

}
