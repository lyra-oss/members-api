Feature: Classrooms' creation

    In order to organize a school's kids
    As a school director or Lyra administrator
    I want to create classrooms

    Background:
        Given a school named "Gloria Fuertes" exists
        And I am authenticated as an admin with "classrooms.create" scope

    Scenario: Create classroom
        When I create a classroom for course 1 group "A" at school "Gloria Fuertes"
        Then I receive a confirmation that the classroom has been successfully created

    Scenario Outline: Cannot create classroom when the course is <course>
        When I create a classroom for course <course> group "A" at school "Gloria Fuertes"
        Then I receive an error stating that "course" field is incorrect because "must be greater than 0"

        Examples:
            | course |
            | 0      |
            | -1     |

    Scenario: Cannot create classroom when the course is greater than 6
        When I create a classroom for course 7 group "A" at school "Gloria Fuertes"
        Then I receive an error stating that "course" field is incorrect because "must be less than or equal to 6"

    Scenario Outline: Cannot create classroom when the group is <group>
        When I create a classroom for course 1 group "<group>" at school "Gloria Fuertes"
        Then I receive an error stating that "group" field is incorrect because "must match \"^[A-Z]$\""

        Examples:
            | group |
            | a     |
            | 1     |
            | AB    |

    Scenario: Cannot create a duplicated classroom
        Given a classroom for course 1 group "A" exists at school "Gloria Fuertes"
        When I create a classroom for course 1 group "A" at school "Gloria Fuertes"
        Then I receive an error because the classroom already exists

    Scenario: The school's director creates a classroom
        Given a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"
        And "Marta" "Ibáñez" has been appointed director of school "Gloria Fuertes"
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.create" scope
        When I create a classroom for course 1 group "A" at school "Gloria Fuertes"
        Then I receive a confirmation that the classroom has been successfully created

    Scenario: A teacher cannot create a classroom to tutor it and reach its kids
        Given a teacher named "Marta" "Ibáñez" exists at school "Gloria Fuertes" with e-mail "marta.ibanez@example.com"
        And I am authenticated as teacher "Marta Ibáñez" with "classrooms.create" scope
        When I create a classroom for course 1 group "A" at school "Gloria Fuertes" with tutor "Marta Ibáñez"
        Then I receive a forbidden error

    Scenario: The director of another school cannot create a classroom
        Given a school named "Montessori Norte" exists
        And a teacher named "Pablo" "Ruiz" exists at school "Montessori Norte" with e-mail "pablo.ruiz@example.com"
        And "Pablo" "Ruiz" has been appointed director of school "Montessori Norte"
        And I am authenticated as teacher "Pablo Ruiz" with "classrooms.create" scope
        When I create a classroom for course 1 group "A" at school "Gloria Fuertes"
        Then I receive a forbidden error
