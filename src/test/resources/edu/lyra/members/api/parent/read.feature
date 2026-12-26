Feature: Parents directory

    In order to look up registered parents
    As a parent or Lyra administrator
    I want to list and retrieve the parent records I am entitled to see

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

    Scenario Outline: List parents with pagination, page <page>
        When I request the list of parents with page size 2 and page number <page>
        Then page <page> holds <size> of the 5 parents

        Examples:
            | page | size |
            | 0    | 2    |
            | 1    | 2    |
            | 2    | 1    |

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
