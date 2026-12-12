Feature: Roles across the whole application

    In order to keep schools, classrooms and kids consistent
    As Lyra
    I want removing a role to respect everything that still depends on it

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
        Then I receive a confirmation that the teacher account has been successfully deleted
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
        Then I receive a confirmation that the teacher account has been successfully deleted

    Scenario: Deleting a teacher who is also a parent only removes the teacher role
        Given "Marta" "Ibáñez" has been made a parent
        And "Marta" "Ibáñez" has a kid named "Alicia" "Ibáñez" born on "2019-12-12"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.delete" scope
        When I delete teacher "Marta" "Ibáñez"
        Then I receive a confirmation that the teacher account has been successfully deleted
        And "Marta" "Ibáñez" does not hold the teacher role
        And "Marta" "Ibáñez" holds the parent role
        And the account of "Marta" "Ibáñez" still exists
        And "Marta" "Ibáñez" still has 1 kid

    Scenario: Deleting a parent who is also a teacher only removes the parent role
        Given "Marta" "Ibáñez" has been made a parent
        And I am authenticated as an admin with "adults.update" scope
        When I revoke "Marta" "Ibáñez"'s parent role
        Then I receive a confirmation that the role has been successfully revoked
        And "Marta" "Ibáñez" does not hold the parent role
        And "Marta" "Ibáñez" holds the teacher role
        And "Marta" "Ibáñez" works at school "Gloria Fuertes"

    Scenario: A revoked teacher no longer takes part in classrooms
        Given a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "adults.update" scope
        When I revoke "Marta" "Ibáñez"'s teacher role
        Then I receive a confirmation that the role has been successfully revoked
        Given I am authenticated as an admin with "classrooms.update" scope
        When I set teacher "Marta Ibáñez" as the classroom's tutor
        Then I receive a not found error

    Scenario: A teacher without a school cannot tutor a classroom
        Given a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "classrooms.update" scope
        When I set teacher "Marta Ibáñez" as the classroom's tutor
        Then I receive an error because the teacher does not belong to the classroom's school

    Scenario: Having kids does not stop the teacher role being removed, only the parent role
        Given "Marta" "Ibáñez" has been made a parent
        And "Marta" "Ibáñez" has a kid named "Alicia" "Ibáñez" born on "2019-12-12"
        And I am authenticated as an admin with "parents.delete" scope
        When I delete parent "Marta" "Ibáñez"
        Then I receive a conflict error
        And the problem is "parent-has-kids"
        And "Marta" "Ibáñez" holds the parent role
        And "Marta" "Ibáñez" holds the teacher role

    Scenario: An adult who loses every role keeps their account and can register again
        Given "Marta" "Ibáñez" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.delete" scope
        And I delete teacher "Marta" "Ibáñez"
        And I am authenticated as teacher "Marta Ibáñez" with "teachers.create" scope
        And the teacher's name is "Someone"
        And the teacher's surname is "Else"
        And the teacher's e-mail address is "someone.else@example.com"
        When I click on "Create teacher account"
        Then I receive a confirmation that the teacher account has been successfully created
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
        When I click on "Create teacher account"
        Then I receive a confirmation that the teacher account has been successfully created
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
        When I click on "Create teacher account"
        Then I receive a conflict error

    Scenario: A change made to the teacher account shows in the parent account
        Given "Marta" "Ibáñez" has been made a parent
        And I am authenticated as an admin with "teachers.update" scope
        And I update teacher "Marta" "Ibáñez"'s surname to "Ibáñez Soler"
        And I am authenticated as an admin with "parents.read,adults.read" scope
        When I request the list of parents
        Then the listing includes "Marta Ibáñez Soler"
