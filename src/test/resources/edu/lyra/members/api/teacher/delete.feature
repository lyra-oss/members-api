Feature: Teacher deletion

    In order to keep the list of teachers accurate
    As a teacher or Lyra administrator
    I want to delete a teacher, who loses that role and keeps their account

    Background:
        Given a school named "Gloria Fuertes" exists
        And the following teachers exist at school "Gloria Fuertes":
            | name  | surname | mail                    |
            | Pablo | Ruiz    | pablo.ruiz@example.com  |
            | José  | García  | jose.garcia@example.com |

    Scenario: An admin can delete a teacher without a school
        Given "Pablo" "Ruiz" has been removed from school "Gloria Fuertes"
        And I am authenticated as an admin with "teachers.delete" scope
        When I delete teacher "Pablo" "Ruiz"
        Then I receive a confirmation that the teacher has been successfully deleted

    Scenario: A teacher without a school can delete themself
        Given "Pablo" "Ruiz" has been removed from school "Gloria Fuertes"
        And I am authenticated as teacher "Pablo Ruiz" with "teachers.delete" scope
        When I delete teacher "Pablo" "Ruiz"
        Then I receive a confirmation that the teacher has been successfully deleted

    Scenario: A teacher cannot delete another teacher
        Given I am authenticated as teacher "José García" with "teachers.delete" scope
        When I delete teacher "Pablo" "Ruiz"
        Then I receive a forbidden error

    Scenario: A parent cannot delete a teacher
        Given the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
        And I am authenticated as "esteban.cristobal@example.com" with "teachers.delete" scope
        When I delete teacher "Pablo" "Ruiz"
        Then I receive a forbidden error

    Scenario: Cannot delete a teacher that does not exist
        Given I am authenticated as an admin with "teachers.delete" scope
        When I delete a teacher that does not exist
        Then I receive a not found error

    Scenario: A teacher cannot delete themself while they still teach a classroom without tutoring it
        Given a classroom for course 3 group "A" exists at school "Gloria Fuertes"
        And teacher "Pablo Ruiz" has been added to the classroom
        And I am authenticated as teacher "Pablo Ruiz" with "teachers.delete" scope
        When I delete teacher "Pablo" "Ruiz"
        Then I receive a conflict error
