Feature: Schools directory

    In order to look up registered schools
    As Lyra
    I want to list and retrieve school records

    Background:
        Given the following schools exist:
            | name             |
            | Gloria Fuertes   |
            | Montessori Norte |
            | San Ignacio      |
            | Santa Cecilia    |
            | El Pilar         |
        And I am authenticated with "schools.read" scope

    Scenario: List schools
        When I request the list of schools
        Then the list of schools contains exactly the following schools:
            | name             |
            | Gloria Fuertes   |
            | Montessori Norte |
            | San Ignacio      |
            | Santa Cecilia    |
            | El Pilar         |

    Scenario Outline: List schools with pagination, page <page>
        When I request the list of schools with page size 2 and page number <page>
        Then page <page> holds <size> of the 5 schools

        Examples:
            | page | size |
            | 0    | 2    |
            | 1    | 2    |
            | 2    | 1    |

    Scenario: Get a school
        When I request school "Gloria Fuertes"
        Then I receive the details of school "Gloria Fuertes"

    Scenario: Cannot get a school that does not exist
        When I request a school that does not exist
        Then I receive a not found error
