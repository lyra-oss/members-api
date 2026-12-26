Feature: School directors

    In order to run each school
    As Lyra
    I want a director who manages its staff and classrooms and can see its kids

    Background:
        Given a school named "Gloria Fuertes" exists
        And a school named "Montessori Norte" exists
        And a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"
        And a teacher named "Pablo" "Ruiz" exists at school "Gloria Fuertes" with e-mail "pablo.ruiz@example.com"
        And an adult named "José" "García" exists with e-mail "jose.garcia@example.com"
        And "José" "García" has been made a teacher
        And the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
        And the following kids exist:
            | name   | surname   | birthdate  | parent            |
            | Alicia | Cristóbal | 2019-12-12 | Esteban Cristóbal |
        And a classroom for course 1 group "A" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been appointed director of school "Gloria Fuertes"

    Scenario: A school links to its director
        Given I am authenticated with "schools.read" scope
        When I request school "Gloria Fuertes"
        Then the response links "director" to "teacher:Marta Ibáñez"

    Scenario: Only a member of the staff can be appointed director
        Given I am authenticated as an admin with "schools.update" scope
        When I appoint "José" "García" director of school "Gloria Fuertes"
        Then I receive an unprocessable content error
        And the problem is "director-not-on-staff"

    Scenario: Only an admin appoints a director
        Given I am authenticated as teacher "Marta Ibáñez" with "schools.update" scope
        When I appoint "Pablo" "Ruiz" director of school "Gloria Fuertes"
        Then I receive a forbidden error

    Scenario: The director takes in a teacher who has no school
        Given I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I assign "José" "García" to school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated

    Scenario: The director cannot take a teacher from another school
        Given "José" "García" has been assigned to school "Montessori Norte"
        And I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I assign "José" "García" to school "Gloria Fuertes"
        Then I receive a forbidden error

    Scenario: The director removes a teacher from the school
        Given I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I remove "Pablo" "Ruiz" from school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated

    Scenario: The director manages the school's classrooms
        Given I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I set teacher "Pablo Ruiz" as the classroom's tutor
        Then I receive a confirmation that the tutor has been successfully set

    Scenario: The director enrolls kids, sees them, and cannot edit them
        Given I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a confirmation that the kid has been successfully enrolled
        Given I am authenticated as teacher "Marta Ibáñez" with "classrooms.read,kids.read" scope
        When I request the kids of classroom 1 "A" at school "Gloria Fuertes"
        Then the listing includes "Alicia Cristóbal"
        Given I am authenticated as teacher "Marta Ibáñez" with "kids.update" scope
        When I update kid "Alicia" "Cristóbal"'s surname to "Cristóbal Ruiz"
        Then I receive a forbidden error

    Scenario: The director cannot be removed from the school while appointed
        Given I am authenticated as an admin with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a conflict error
        And the problem is "teacher-is-director"

    Scenario: A former director can leave and loses their rights
        Given I am authenticated as an admin with "schools.update" scope
        When I remove the director of school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated
        Given I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I set teacher "Pablo Ruiz" as the classroom's tutor
        Then I receive a forbidden error
        Given I am authenticated as teacher "Marta Ibáñez" with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated
