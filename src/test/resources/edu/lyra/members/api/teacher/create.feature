Feature: Teachers' creation

    In order to let teachers use our service
    As Lyra
    I want to provide creation services for teachers

    Background:
        Given I am authenticated with "teachers.create" scope

    Scenario: Create teacher account
        Given the teacher's name is "Marta"
        And the teacher's surname is "Ibáñez"
        And the teacher's e-mail address is "marta.ibanez@example.com"
        When I click on "Create teacher account"
        Then I receive a confirmation that the teacher account has been successfully created

    Scenario Outline: Cannot create teacher account when the <field> is too long
        Given the teacher's name is <name>
        And the teacher's surname is <surname>
        And the teacher's e-mail address is "marta.ibanez@example.com"
        When I click on "Create teacher account"
        Then I receive an error stating that "<field>" field is incorrect because "length must be between 0 and 100"

        Examples:
            | field   | name                       | surname                    |
            | name    | longer than 100 characters | "Ibáñez"                   |
            | surname | "Marta"                    | longer than 100 characters |

    Scenario: Cannot create teacher account when the e-mail address is longer than 200 characters
        Given the teacher's name is "Marta"
        And the teacher's surname is "Ibáñez"
        And the teacher's e-mail address is longer than 200 characters
        When I click on "Create teacher account"
        Then I receive an error stating that "mail" field is incorrect because "length must be between 0 and 200"

    Scenario: Cannot create teacher account when the e-mail address format is invalid
        Given the teacher's name is "Marta"
        And the teacher's surname is "Ibáñez"
        And the teacher's e-mail address is "not-an-email"
        When I click on "Create teacher account"
        Then I receive an error stating that "mail" field is incorrect because "must be a well-formed email address"

    Scenario Outline: Cannot create teacher account when the name <condition>
        Given the teacher's name <condition>
        And the teacher's surname is "Ibáñez"
        And the teacher's e-mail address is "marta.ibanez@example.com"
        When I click on "Create teacher account"
        Then I receive an error stating that "name" field is incorrect because "<reason>"

        Examples:
            | condition                | reason                                       |
            | is not provided          | must not be null                             |
            | contains only whitespace | must not be blank or have control characters |

    Scenario Outline: Cannot create teacher account when the surname <condition>
        Given the teacher's name is "Marta"
        And the teacher's surname <condition>
        And the teacher's e-mail address is "marta.ibanez@example.com"
        When I click on "Create teacher account"
        Then I receive an error stating that "surname" field is incorrect because "<reason>"

        Examples:
            | condition                | reason                                       |
            | is not provided          | must not be null                             |
            | contains only whitespace | must not be blank or have control characters |

    Scenario Outline: Cannot create teacher account when the e-mail address <condition>
        Given the teacher's name is "Marta"
        And the teacher's surname is "Ibáñez"
        And the teacher's e-mail address <condition>
        When I click on "Create teacher account"
        Then I receive an error stating that "mail" field is incorrect because "<reason>"

        Examples:
            | condition                | reason                                       |
            | is not provided          | must not be null                             |
            | contains only whitespace | must be a well-formed email address          |

    Scenario: Create duplicated teacher account
        Given the teacher's name is "José"
        And the teacher's surname is "García"
        And the teacher's e-mail address is "jose.garcia@example.com"
        And the teacher is already registered
        When I click on "Create teacher account"
        Then I receive an error because the account already exists
