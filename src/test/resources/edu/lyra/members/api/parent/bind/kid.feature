Feature: Binding a kid to a parent

    In order to keep every kid with the right parent
    As a Lyra administrator
    I want to hand a kid over to another parent

    Background:
        Given the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
            | Marta   | Ibáñez    | marta.ibanez@example.com      |
        And the following kids exist:
            | name   | surname   | birthdate  | parent            |
            | Alicia | Cristóbal | 2019-12-12 | Esteban Cristóbal |

    Scenario: An admin can hand any kid over to another parent
        Given I am authenticated as an admin with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Marta Ibáñez"
        Then I receive a confirmation that the kid has been successfully bound to the parent
        And "Esteban" "Cristóbal" has 0 kids
        And "Marta" "Ibáñez" has 1 kid

    Scenario: A parent can bind to themselves a kid who is theirs already
        Given I am authenticated as "esteban.cristobal@example.com" with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Esteban Cristóbal"
        Then I receive a confirmation that the kid has been successfully bound to the parent

    Scenario: A parent cannot take another parent's kid
        Given I am authenticated as "marta.ibanez@example.com" with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Marta Ibáñez"
        Then I receive a forbidden error

    Scenario: A parent cannot hand their kid over to another parent
        Given I am authenticated as "esteban.cristobal@example.com" with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Marta Ibáñez"
        Then I receive a forbidden error

    Scenario: A parent cannot take back a kid who now has another parent
        Given kid "Alicia" "Cristóbal" has been handed over to parent "Marta Ibáñez"
        And I am authenticated as "esteban.cristobal@example.com" with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Esteban Cristóbal"
        Then I receive a forbidden error

    Scenario: A teacher cannot bind a kid to a parent
        Given a school named "Gloria Fuertes" exists
        And a teacher named "Pablo" "Ruiz" exists at school "Gloria Fuertes" with e-mail "pablo.ruiz@example.com"
        And I am authenticated as teacher "Pablo Ruiz" with "parents.update" scope
        When I bind kid "Alicia" "Cristóbal" to parent "Esteban Cristóbal"
        Then I receive a forbidden error
