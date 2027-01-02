Feature: Teachers directory

    In order to look up registered teachers
    As Lyra
    I want to list and retrieve teacher records

    Background:
        Given a school named "Gloria Fuertes" exists
        And the following teachers exist at school "Gloria Fuertes":
            | name  | surname | mail                     |
            | Marta | Ibáñez  | marta.ibanez@example.com |
            | Pablo | Ruiz    | pablo.ruiz@example.com   |
            | José  | García  | jose.garcia@example.com  |
            | Lucía | Moreno  | lucia.moreno@example.com |
            | Diego | Torres  | diego.torres@example.com |
        And I am authenticated as teacher "Marta Ibáñez" with "teachers.read" scope

    Scenario: List teachers
        When I request the list of teachers
        Then the list of teachers contains exactly the following teachers:
            | name  | surname | mail                     |
            | Marta | Ibáñez  | marta.ibanez@example.com |
            | Pablo | Ruiz    | pablo.ruiz@example.com   |
            | José  | García  | jose.garcia@example.com  |
            | Lucía | Moreno  | lucia.moreno@example.com |
            | Diego | Torres  | diego.torres@example.com |

    Scenario Outline: List teachers with pagination, page <page>
        When I request the list of teachers with page size 2 and page number <page>
        Then page <page> holds <size> of the 5 teachers

        Examples:
            | page | size |
            | 0    | 2    |
            | 1    | 2    |
            | 2    | 1    |

    Scenario: Get a teacher
        When I request teacher "Marta" "Ibáñez"
        Then I receive the details of teacher "Marta" "Ibáñez"

    Scenario: Somebody who is no teacher reads no e-mail address
        Given I am authenticated with "teachers.read" scope
        When I request the list of teachers
        Then the answer holds no e-mail address

    Scenario: Cannot get a teacher that does not exist
        When I request a teacher that does not exist
        Then I receive a not found error
