Feature: Parents directory

    In order to look up registered parents
    As Lyra
    I want to list and retrieve parent records

    Background:
        Given the following parents exist:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
            | Marta   | Ibáñez    | marta.ibanez@example.com      |
            | Pablo   | Ruiz      | pablo.ruiz@example.com        |
            | Lucía   | Moreno    | lucia.moreno@example.com      |
            | Diego   | Torres    | diego.torres@example.com      |
        And I am authenticated as an admin with "parents.read,adults.read" scope

    Scenario: List parents
        When I request the list of parents
        Then the list of parents contains exactly the following parents:
            | name    | surname   | mail                          |
            | Esteban | Cristóbal | esteban.cristobal@example.com |
            | Marta   | Ibáñez    | marta.ibanez@example.com      |
            | Pablo   | Ruiz      | pablo.ruiz@example.com        |
            | Lucía   | Moreno    | lucia.moreno@example.com      |
            | Diego   | Torres    | diego.torres@example.com      |

    Scenario: List parents with pagination
        When I request the list of parents with page size 2 and page number 0
        Then I receive a page of 2 parents out of a total of 5

    Scenario: List parents with pagination, second page
        When I request the list of parents with page size 2 and page number 1
        Then I receive a page of 2 parents out of a total of 5

    Scenario: Get a parent
        When I request parent "Esteban" "Cristóbal"
        Then I receive the details of parent "Esteban" "Cristóbal"

    Scenario: Cannot get a parent that does not exist
        When I request a parent that does not exist
        Then I receive a not found error

    Scenario: A parent gets their own account
        Given I am authenticated as "esteban.cristobal@example.com" with "parents.read" scope
        When I request parent "Esteban" "Cristóbal"
        Then I receive the details of parent "Esteban" "Cristóbal"

    Scenario: A parent cannot get another parent's account
        Given I am authenticated as "marta.ibanez@example.com" with "parents.read" scope
        When I request parent "Esteban" "Cristóbal"
        Then I receive a forbidden error

    Scenario: Only an admin lists parents
        Given I am authenticated as "esteban.cristobal@example.com" with "parents.read" scope
        When I request the list of parents
        Then I receive a forbidden error
