Feature: Kids and their parents

    In order to never leave a kid without a parent
    As Lyra
    I want changes to parents to respect the kids that depend on them

    Background:
        Given the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
            | Marta   | Ibáñez    | marta.ibanez@example.com      |
        And the following kids exist:
            | name   | surname   | birthdate  | parent            |
            | Alicia | Cristóbal | 2019-12-12 | Esteban Cristóbal |

    Scenario: A parent can be deleted once their kids are gone
        Given kid "Alicia" "Cristóbal" has been deleted
        And I am authenticated as an admin with "parents.delete" scope
        When I delete parent "Esteban" "Cristóbal"
        Then I receive a confirmation that the parent account has been successfully deleted
        And "Esteban" "Cristóbal" does not hold the parent role
        And the account of "Esteban" "Cristóbal" still exists

    Scenario: A parent can be deleted once their kids have another parent
        Given kid "Alicia" "Cristóbal" has been handed over to parent "Marta Ibáñez"
        And I am authenticated as an admin with "parents.delete" scope
        When I delete parent "Esteban" "Cristóbal"
        Then I receive a confirmation that the parent account has been successfully deleted
        And "Marta" "Ibáñez" still has 1 kid

    Scenario: A former parent cannot register kids
        Given I am authenticated as an admin with "parents.delete" scope
        And I delete parent "Marta" "Ibáñez"
        And I am authenticated as "marta.ibanez@example.com" with "kids.create" scope
        And the kid name is "Bruno"
        And the kid surname is "Ibáñez"
        And the kid birth date is "2020-01-01"
        When I add the kid to my account
        Then I receive a forbidden error

    Scenario: A kid cannot be bound to a former parent
        Given I am authenticated as an admin with "parents.delete" scope
        And I delete parent "Marta" "Ibáñez"
        And I am authenticated as an admin with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Marta Ibáñez"
        Then I receive a not found error

    Scenario: A kid cannot be moved to a former parent
        Given I am authenticated as an admin with "parents.delete" scope
        And I delete parent "Marta" "Ibáñez"
        And I am authenticated as an admin with "kids.update" scope
        When I update kid "Alicia" "Cristóbal"'s parent to "Marta Ibáñez"
        Then I receive an unprocessable content error
