package edu.lyra.members.api.postman;

final class PostmanTestSpec {

    static final String SCHOOL = "3f6c1a52-8a0e-4d0b-9c1e-5b7a2f4d6e10";

    // A small API with two resources: one with a body-carrying create, a read and a delete, and kids, whose create
    // needs a different caller than the admin.
    static final String SPEC = """
            {
              "info": {"title": "Test API", "description": "An API under test"},
              "tags": [{"name": "Schools", "description": "Schools"}, {"name": "Kids", "description": "Kids"}],
              "paths": {
                "/schools/{id}": {
                  "get": {"tags": ["Schools"], "summary": "Get a school", "description": "Returns one school.",
                          "operationId": "schoolGet",
                          "parameters": [{"name": "page", "in": "query", "description": "Page index",
                                          "schema": {"type": "integer", "default": 0}},
                                         {"name": "sort", "in": "query", "schema": {"type": "string"}}],
                          "responses": {"200": {"description": "OK", "content": {"*/*": {"schema":
                                          {"$ref": "#/components/schemas/SchoolModel"}}}},
                                        "404": {"description": "Not found"}},
                          "security": [{"oauth2": ["schools.read", "adults.read"]}]},
                  "delete": {"tags": ["Schools"], "summary": "Delete a school", "operationId": "schoolDelete",
                             "responses": {"204": {"description": "No Content"},
                                           "409": {"description": "Still referenced", "content":
                                             {"application/problem+json": {"schema": {"type": "object"}, "examples":
                                               {"problem": {"value": {"title": "Conflict"}}}}}}}}
                },
                "/schools": {
                  "post": {"tags": ["Schools"], "summary": "Create a school", "operationId": "schoolCreate",
                           "requestBody": {"content": {"application/json": {"schema":
                                            {"$ref": "#/components/schemas/SchoolRequest"}}}},
                           "responses": {"201": {"description": "Created", "headers": {"Location": {}},
                                           "content": {"*/*": {"schema": {"$ref": "#/components/schemas/SchoolModel"}}}}}}
                },
                "/kids": {
                  "post": {"tags": ["Kids"], "summary": "Register a kid", "operationId": "kidCreate",
                           "requestBody": {"content": {"application/json": {"schema":
                                            {"$ref": "#/components/schemas/KidRequest"}}}},
                           "responses": {"201": {"description": "Created"}}}
                }
              },
              "components": {
                "schemas": {
                  "KidRequest": {"type": "object", "example": {"name": "Pablo", "school": "%1$s"}},
                  "SchoolModel": {"type": "object", "example": {"id": "%1$s", "name": "Lyra"}},
                  "SchoolRequest": {"type": "object", "example": {"name": "Lyra", "tutor": "x", "school": "y"}}
                },
                "securitySchemes": {"oauth2": {"flows": {"password": {"scopes":
                                      {"schools.read": "Read schools", "adults.read": "Admin marker"}}}}}
              }
            }
            """.formatted(SCHOOL);

    static final String ALL_COVERED = """
            scenarios:
              - name: A school
                description: " Tells the school story. "
                steps:
                  - op: schoolCreate
                  - op: schoolGet
                  - op: schoolDelete
                    label: Delete a school in use
                    expect: 409
                  - op: schoolDelete
              - name: A kid
                as: parent
                description: A kid story
                steps:
                  - op: kidCreate
                    body: { name: Ana, school: null, extra: 1 }
                    save: kidRef
            """;

}
