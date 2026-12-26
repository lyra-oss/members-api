Feature: Classroom deletion

    In order to keep classroom records accurate
    As a school director or Lyra administrator
    I want to delete a classroom

    Background:
        Given a school named "Gloria Fuertes" exists
        And a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"

    Scenario: An admin can delete a classroom without kids
        Given I am authenticated as an admin with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a confirmation that the classroom has been successfully deleted

    Scenario: The school's director can delete a classroom
        Given "Marta" "Ibáñez" has been appointed director of school "Gloria Fuertes"
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a confirmation that the classroom has been successfully deleted

    Scenario: A classroom's tutor cannot delete it
        Given teacher "Marta Ibáñez" has been set as the classroom's tutor
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a forbidden error

    Scenario: A parent cannot delete a classroom
        Given the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
        And I am authenticated as "esteban.cristobal@example.com" with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a forbidden error

    Scenario: Cannot delete a classroom that does not exist
        Given I am authenticated as an admin with "classrooms.delete" scope
        When I delete a classroom that does not exist
        Then I receive a not found error

    Scenario: A classroom with teachers but no kids can be deleted
        Given teacher "Marta Ibáñez" has been added to the classroom
        And I am authenticated as an admin with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a confirmation that the classroom has been successfully deleted
