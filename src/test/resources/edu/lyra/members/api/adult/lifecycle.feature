Feature: Roles across the whole application

    In order to keep schools, classrooms and kids consistent
    As Lyra
    I want each adult to have one account whatever their roles, and to keep a role while anything depends on it

    Background:
        Given a school named "Gloria Fuertes" exists
        And a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"

    Scenario: A teacher still assigned to a school cannot be deleted
        Given I am authenticated as an admin with "teachers.delete" scope
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a conflict error
        And the problem is "teacher-assigned-to-school"
        And "Marta" "Ibáñez" holds the teacher role

    Scenario: A teacher can be deleted once removed from their school
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.delete" scope
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a confirmation that the teacher has been successfully deleted
        And "Marta" "Ibáñez" does not hold the teacher role
        And the account of "Marta" "Ibáñez" still exists

    Scenario: The teacher role cannot be revoked from someone still assigned to a school
        Given I am authenticated as an admin with "adults.update" scope
        When I revoke "Marta" "Ibáñez"'s teacher role
        Then I receive a conflict error
        And the problem is "teacher-assigned-to-school"
        And "Marta" "Ibáñez" holds the teacher role

    Scenario: A tutor is released step by step before being deleted
        Given a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And teacher "Marta Ibáñez" has been set as the classroom's tutor
        And I am authenticated as an admin with "teachers.delete" scope
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a conflict error
        And the problem is "teacher-assigned-to-classroom"
        Given the classroom has been deleted
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a conflict error
        And the problem is "teacher-assigned-to-school"
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a confirmation that the teacher has been successfully deleted

    Scenario: Deleting a teacher who is also a parent only removes the teacher role
        Given "Marta" "Ibáñez" has been made a parent
        And "Marta" "Ibáñez" has a kid named "Alicia" "Ibáñez" born on "2019-12-12"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.delete" scope
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a confirmation that the teacher has been successfully deleted
        And "Marta" "Ibáñez" does not hold the teacher role
        And "Marta" "Ibáñez" holds the parent role
        And the account of "Marta" "Ibáñez" still exists
        And "Marta" "Ibáñez" still has 1 kid

    Scenario: Deleting a parent who is also a teacher only removes the parent role
        Given "Marta" "Ibáñez" has been made a parent
        And I am authenticated as an admin with "parents.delete" scope
        When I delete parent "Marta" "Ibáñez"
        Then I receive a confirmation that the parent has been successfully deleted
        And "Marta" "Ibáñez" does not hold the parent role
        And "Marta" "Ibáñez" holds the teacher role
        And "Marta" "Ibáñez" works at school "Gloria Fuertes"

    Scenario: A former teacher cannot tutor a classroom
        Given a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And "Marta" "Ibáñez" is no longer a teacher
        And I am authenticated as an admin with "classrooms.update" scope
        When I set teacher "Marta Ibáñez" as the classroom's tutor
        Then I receive a not found error

    Scenario: A teacher without a school cannot tutor a classroom
        Given a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "classrooms.update" scope
        When I set teacher "Marta Ibáñez" as the classroom's tutor
        Then I receive an error because the teacher does not belong to the classroom's school

    Scenario: A teacher who is also a parent cannot lose the parent role while they have kids
        Given "Marta" "Ibáñez" has been made a parent
        And "Marta" "Ibáñez" has a kid named "Alicia" "Ibáñez" born on "2019-12-12"
        And I am authenticated as an admin with "parents.delete" scope
        When I delete parent "Marta" "Ibáñez"
        Then I receive a conflict error
        And the problem is "parent-has-kids"
        And "Marta" "Ibáñez" holds the parent role
        And "Marta" "Ibáñez" holds the teacher role

    Scenario: A teacher whose role an admin removed gets it back from an admin alone
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And "Marta" "Ibáñez" is no longer a teacher
        And I am authenticated as "marta.ibanez@example.com" with "teachers.create" scope
        And the teacher's name is "Marta"
        And the teacher's surname is "Ibáñez"
        And the teacher's e-mail address is "marta.ibanez@example.com"
        When I register as a teacher
        Then I receive a forbidden error
        And "Marta" "Ibáñez" does not hold the teacher role
        Given I am authenticated as an admin with "adults.update" scope
        When I make "Marta" "Ibáñez" a teacher
        Then "Marta" "Ibáñez" holds the teacher role

    Scenario: An adult who gives up every role keeps their account and can register again
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as "marta.ibanez@example.com" with "teachers.create,teachers.delete" scope
        When I delete teacher "Marta" "Ibáñez"
        Then "Marta" "Ibáñez" does not hold the teacher role
        Given the teacher's name is "Someone"
        And the teacher's surname is "Else"
        And the teacher's e-mail address is "someone.else@example.com"
        When I register as a teacher
        Then I receive a confirmation that I have been successfully registered
        And "Marta" "Ibáñez" holds the teacher role
        And "Marta" "Ibáñez" does not work at any school
        And the account of "Marta" "Ibáñez" keeps that name

    Scenario: A parent who registers as a teacher still has a single account
        Given the following parents exist:
            | name  | surname | mail                   |
            | Pablo | Ruiz    | pablo.ruiz@example.com |
        And I am authenticated as "pablo.ruiz@example.com" with "teachers.create" scope
        And the teacher's name is "Pablo"
        And the teacher's surname is "Ruiz"
        And the teacher's e-mail address is "pablo.ruiz@example.com"
        When I register as a teacher
        Then I receive a confirmation that I have been successfully registered
        And "Pablo" "Ruiz" holds the parent role
        And "Pablo" "Ruiz" holds the teacher role

    Scenario: Nobody else can register with an e-mail address already in use, whatever the role
        Given the following parents exist:
            | name  | surname | mail                   |
            | Pablo | Ruiz    | pablo.ruiz@example.com |
        And I am authenticated with "teachers.create" scope
        And the teacher's name is "Pablo"
        And the teacher's surname is "Ruiz"
        And the teacher's e-mail address is "pablo.ruiz@example.com"
        When I register as a teacher
        Then I receive an error because the e-mail address is already in use

    Scenario: A change made as a teacher shows as a parent too
        Given "Marta" "Ibáñez" has been made a parent
        And I am authenticated as an admin with "teachers.update" scope
        When I update teacher "Marta" "Ibáñez"'s surname to "Ibáñez Soler"
        Then I receive a confirmation that the teacher account has been successfully updated
        Given I am authenticated as an admin with "parents.read,adults.read" scope
        When I request the list of parents
        Then the listing includes "Marta Ibáñez Soler"
