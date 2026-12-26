Feature: Classroom kid enrollment

    In order to organize kids into classrooms
    As a tutor, school director or Lyra administrator
    I want to enroll a kid into a classroom

    Background:
        Given a school named "Gloria Fuertes" exists
        And a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"
        And the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
        And the following kids exist:
            | name   | surname   | birthdate  | parent            |
            | Alicia | Cristóbal | 2019-12-12 | Esteban Cristóbal |

    Scenario: An admin can enroll a kid into a classroom
        Given I am authenticated as an admin with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a confirmation that the kid has been successfully enrolled

    Scenario: A classroom's tutor can enroll a kid into their classroom
        Given teacher "Marta Ibáñez" has been set as the classroom's tutor
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a confirmation that the kid has been successfully enrolled

    Scenario: A teacher who is not the classroom's tutor cannot enroll a kid
        Given I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a forbidden error

    Scenario: A parent cannot enroll their kid into a classroom
        Given I am authenticated as "esteban.cristobal@example.com" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a forbidden error

    Scenario: A tutor cannot take over a kid from a classroom they have no rights over
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 3 group "A"
        And a classroom for course 4 group "B" exists at school "Gloria Fuertes"
        And teacher "Marta Ibáñez" has been set as the classroom's tutor
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a forbidden error

    Scenario: The director moves a kid between the school's classrooms
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 3 group "A"
        And a classroom for course 4 group "B" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been appointed director of school "Gloria Fuertes"
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a confirmation that the kid has been successfully enrolled

    Scenario: A director cannot take a kid from another school
        Given a school named "Montessori Norte" exists
        And a classroom for course 5 group "C" exists at school "Montessori Norte"
        And kid "Alicia" "Cristóbal" is enrolled in classroom for course 5 group "C"
        And a classroom for course 4 group "B" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been appointed director of school "Gloria Fuertes"
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I enroll kid "Alicia" "Cristóbal" in the classroom
        Then I receive a forbidden error
