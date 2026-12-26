Feature: Classrooms and what depends on them

    In order to keep classrooms consistent with schools, teachers and kids
    As Lyra
    I want changes to any of them to respect the others

    Background:
        Given a school named "Gloria Fuertes" exists
        And a school named "Montessori Norte" exists
        And a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"
        And a teacher named "Pablo" "Ruiz" exists at school "Gloria Fuertes" with e-mail "pablo.ruiz@example.com"
        And the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
        And the following kids exist:
            | name   | surname   | birthdate  | parent            |
            | Alicia | Cristóbal | 2019-12-12 | Esteban Cristóbal |
        And a classroom for course 1 group "A" exists at school "Gloria Fuertes"

    Scenario: A classroom with kids cannot be deleted
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 1 group "A"
        And I am authenticated as an admin with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a conflict error
        And the problem is "classroom-has-kids"

    Scenario: A classroom can be deleted once its kids are gone
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 1 group "A"
        And kid "Alicia" "Cristóbal" has been deleted
        And I am authenticated as an admin with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a confirmation that the classroom has been successfully deleted

    Scenario: A classroom can be deleted once its kids have moved to another one
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 1 group "A"
        And a classroom for course 2 group "A" exists at school "Gloria Fuertes"
        And kid "Alicia" "Cristóbal" is enrolled in classroom for course 2 group "A"
        And I am authenticated as an admin with "classrooms.delete" scope
        When I delete classroom for course 1 group "A"
        Then I receive a confirmation that the classroom has been successfully deleted

    Scenario: A replaced tutor can leave the school
        Given teacher "Marta Ibáñez" has been set as the classroom's tutor
        And teacher "Pablo Ruiz" has been set as the classroom's tutor
        And I am authenticated as an admin with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated

    Scenario: A replaced tutor who still teaches in the classroom cannot leave the school
        Given teacher "Marta Ibáñez" has been added to the classroom
        And teacher "Marta Ibáñez" has been set as the classroom's tutor
        And teacher "Pablo Ruiz" has been set as the classroom's tutor
        And I am authenticated as an admin with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a conflict error
        And the problem is "teacher-assigned-to-classroom"

    Scenario: A teacher who changes schools can only teach at the new one
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been assigned to school "Montessori Norte"
        And I am authenticated as an admin with "classrooms.update" scope
        When I add teacher "Marta Ibáñez" to the classroom
        Then I receive an error because the teacher does not belong to the classroom's school

    Scenario: A teacher without a school cannot join a classroom
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "classrooms.update" scope
        When I add teacher "Marta Ibáñez" to the classroom
        Then I receive an error because the teacher does not belong to the classroom's school

    Scenario: A classroom cannot be created with a tutor who is no longer a teacher
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.delete" scope
        And I delete teacher "Marta" "Ibáñez"
        And I am authenticated as an admin with "classrooms.create" scope
        When I create a classroom for course 4 group "B" at school "Gloria Fuertes" with tutor "Marta Ibáñez"
        Then I receive an unprocessable content error

    Scenario: A teacher who leaves a school is no longer listed among its teachers
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated with "schools.read,teachers.read" scope
        When I request the teachers of school "Gloria Fuertes"
        Then the listing includes "Pablo Ruiz"
        And the listing does not include "Marta Ibáñez"

    Scenario: A teacher taken out of a classroom can no longer list its kids
        Given teacher "Marta Ibáñez" has been added to the classroom
        And I am authenticated as an admin with "classrooms.update" scope
        And I remove teacher "Marta Ibáñez" from the classroom
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.read,kids.read" scope
        When I request the kids of classroom 1 "A" at school "Gloria Fuertes"
        Then I receive a forbidden error

    Scenario: A school with classrooms cannot be deleted even without staff
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And "Pablo" "Ruiz" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "schools.delete" scope
        When I delete school "Gloria Fuertes"
        Then I receive a conflict error
        And the problem is "school-has-references"
        Given the classroom has been deleted
        When I delete school "Gloria Fuertes"
        Then I receive a confirmation that the school has been successfully deleted

    Scenario: A teacher is released from a classroom step by step before leaving the school
        Given teacher "Marta Ibáñez" has been added to the classroom
        And teacher "Marta Ibáñez" has been set as the classroom's tutor
        And I am authenticated as an admin with "classrooms.update" scope
        When I remove the tutor of the classroom
        Then I receive a confirmation that the roster has been successfully updated
        Given I am authenticated as an admin with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a conflict error
        Given I am authenticated as an admin with "classrooms.update" scope
        When I remove teacher "Marta Ibáñez" from the classroom
        Then I receive a confirmation that the roster has been successfully updated
        Given I am authenticated as an admin with "teachers.update" scope
        When I remove "Marta" "Ibáñez" from school "Gloria Fuertes"
        Then I receive a confirmation that the staff has been successfully updated

    Scenario: A classroom can be deleted once its kids are taken out of it
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 1 group "A"
        And I am authenticated as an admin with "classrooms.update" scope
        When I take kid "Alicia" "Cristóbal" out of the classroom
        Then I receive a confirmation that the roster has been successfully updated
        Given I am authenticated as an admin with "classrooms.delete" scope
        When I delete the classroom
        Then I receive a confirmation that the classroom has been successfully deleted

    Scenario: A teacher who is not the tutor cannot change the roster
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 1 group "A"
        And teacher "Marta Ibáñez" has been set as the classroom's tutor
        And teacher "Pablo Ruiz" has been added to the classroom
        And I am authenticated as teacher "Pablo Ruiz" with "classrooms.update" scope
        When I take kid "Alicia" "Cristóbal" out of the classroom
        Then I receive a forbidden error
        When I remove the tutor of the classroom
        Then I receive a forbidden error
        When I remove teacher "Pablo Ruiz" from the classroom
        Then I receive a forbidden error

    Scenario: A tutor manages their own roster, and loses that right once they step down
        Given kid "Alicia" "Cristóbal" is enrolled in classroom for course 1 group "A"
        And teacher "Pablo Ruiz" has been added to the classroom
        And teacher "Marta Ibáñez" has been set as the classroom's tutor
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.update" scope
        When I remove teacher "Pablo Ruiz" from the classroom
        Then I receive a confirmation that the roster has been successfully updated
        When I remove the tutor of the classroom
        Then I receive a confirmation that the roster has been successfully updated
        When I take kid "Alicia" "Cristóbal" out of the classroom
        Then I receive a forbidden error

    Scenario: A classroom without a tutor stays without one
        Given I am authenticated as an admin with "classrooms.update" scope
        When I remove the tutor of the classroom
        Then I receive a confirmation that the roster has been successfully updated

    Scenario: Cannot remove what is not there
        Given I am authenticated as an admin with "classrooms.update" scope
        When I remove teacher "Marta Ibáñez" from the classroom
        Then I receive a not found error
        When I take kid "Alicia" "Cristóbal" out of the classroom
        Then I receive a not found error
