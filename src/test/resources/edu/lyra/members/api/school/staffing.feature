Feature: School staffing

    In order to know who works at each school
    As a teacher, school director or Lyra administrator
    I want to assign teachers to schools and remove them again

    Background:
        Given a school named "Gloria Fuertes" exists
        And a school named "Montessori Norte" exists
        And an adult named "Marta" "Ibáñez" exists with e-mail "marta.ibanez@example.com"
        And "Marta" "Ibáñez" has been made a teacher

    Scenario: A teacher without a school assigns themself to one
        Given I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I assign "Marta" "Ibáñez" to school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated
        And "Marta" "Ibáñez" works at school "Gloria Fuertes"

    Scenario: A teacher cannot move themself to another school
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I assign "Marta" "Ibáñez" to school "Montessori Norte"
        Then I receive a forbidden error
        And "Marta" "Ibáñez" works at school "Gloria Fuertes"

    Scenario: An admin moves a teacher who has no classroom to another school
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.update" scope
        When I assign "Marta" "Ibáñez" to school "Montessori Norte"
        Then I receive a confirmation that the staff has been successfully updated
        And "Marta" "Ibáñez" works at school "Montessori Norte"

    Scenario: A teacher cannot leave a school while they still tutor one of its classrooms
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And "Marta" "Ibáñez" tutors a classroom
        And I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a conflict error
        And the problem is "teacher-assigned-to-classroom"
        And "Marta" "Ibáñez" works at school "Gloria Fuertes"

    Scenario: A teacher cannot be moved away while they still tutor a classroom
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And "Marta" "Ibáñez" tutors a classroom
        And I am authenticated as an admin with "teachers.update" scope
        When I assign "Marta" "Ibáñez" to school "Montessori Norte"
        Then I receive a conflict error
        And "Marta" "Ibáñez" works at school "Gloria Fuertes"

    Scenario: A teacher leaves a school
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated
        And "Marta" "Ibáñez" does not work at any school
        And "Marta" "Ibáñez" holds the teacher role

    Scenario: Cannot remove a teacher from a school they do not work at
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Montessori Norte"
        Then I receive a not found error

    Scenario: An adult who is not a teacher cannot be assigned to a school
        Given an adult named "Pablo" "Ruiz" exists with e-mail "pablo.ruiz@example.com"
        And I am authenticated as an admin with "teachers.update" scope
        When I assign "Pablo" "Ruiz" to school "Gloria Fuertes"
        Then I receive a not found error

    Scenario: A school with staff cannot be deleted
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And I am authenticated as an admin with "schools.delete" scope
        When I delete school "Gloria Fuertes"
        Then I receive a conflict error

    Scenario: A school can be deleted once its staff has left
        Given "Marta" "Ibáñez" has been assigned to school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "schools.delete" scope
        When I delete school "Gloria Fuertes"
        Then I receive a confirmation that the school has been successfully deleted
