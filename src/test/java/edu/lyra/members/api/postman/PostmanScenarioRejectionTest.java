package edu.lyra.members.api.postman;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostmanScenarioRejectionTest
        extends PostmanGeneratorFixture {

    @Test
    void anUnknownOperationIsRejected() {
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: nope
                """));
        assertEquals("scenarios.yaml: unknown operationId \"nope\"", error.getMessage());
    }

    @Test
    void anUnknownPersonaIsRejected() {
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolGet
                        as: stranger
                """));
        assertEquals("scenarios.yaml: unknown persona \"stranger\"", error.getMessage());
    }

    @Test
    void twoStepsWithTheSameNameAreRejected() {
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolCreate
                      - op: schoolCreate
                """));
        assertEquals("scenarios.yaml: \"S\" has two steps named \"Create a school\": give one a label",
                     error.getMessage());
    }

    @Test
    void everyOperationNeedsAStepExpectingItsSuccessStatus() {
        // schoolDelete only appears expecting a 409, so it still counts as uncovered, as do the unmentioned ones.
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> generate("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolCreate
                      - op: schoolGet
                      - op: schoolDelete
                        expect: 409
                """));
        assertEquals("scenarios.yaml has no successful step for: schoolDelete, kidCreate", error.getMessage());
    }

    @Test
    void aMisspelledStepOptionIsRejectedInsteadOfIgnored() {
        assertThrows(RuntimeException.class, () -> Scenarios.parse("""
                scenarios:
                  - name: S
                    description: d
                    steps:
                      - op: schoolGet
                        exepct: 404
                """));
    }

}
