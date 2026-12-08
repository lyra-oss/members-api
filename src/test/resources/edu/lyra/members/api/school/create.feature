Feature: Schools' creation

    In order to register classrooms under a school
    As Lyra
    I want to provide creation services for schools

    Background:
        Given I am authenticated as an admin with "schools.create" scope

    Scenario: Create school
        Given the school name is "Gloria Fuertes"
        When I click on "Create school"
        Then I receive a confirmation that the school has been successfully created

    Scenario: Cannot create school when the name is longer than 100 characters
        Given the school name is longer than 100 characters
        When I click on "Create school"
        Then I receive an error stating that "name" field is incorrect because "size must be between 0 and 100"

    Scenario Outline: Cannot create school when the name <condition>
        Given the school name <condition>
        When I click on "Create school"
        Then I receive an error stating that "name" field is incorrect because "must not be blank"

        Examples:
            | condition                |
            | is not provided          |
            | is set to null           |
            | is left blank            |
            | contains only whitespace |

    Scenario: Only an admin creates a school
        Given I am authenticated with "schools.create" scope
        And the school name is "Gloria Fuertes"
        When I click on "Create school"
        Then I receive a forbidden error
