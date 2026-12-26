Feature: Parents' registration

    In order to let parents use our service
    As Lyra
    I want them to register themselves

    Background:
        Given I am authenticated with "parents.create" scope

    Scenario: Register as a parent
        Given my name is "Esteban"
        And my surname is "Cristóbal"
        And my e-mail address is "esteban.cristobal@example.com"
        When I register as a parent
        Then I receive a confirmation that I have been successfully registered

    Scenario Outline: Cannot register as a parent when the <field> is too long
        Given my name is <name>
        And my surname is <surname>
        And my e-mail address is "esteban.cristobal@example.com"
        When I register as a parent
        Then I receive an error stating that "<field>" field is incorrect because "length must be between 0 and 100"

        Examples:
            | field   | name                       | surname                    |
            | name    | longer than 100 characters | "Cristóbal"                |
            | surname | "Esteban"                  | longer than 100 characters |

    Scenario: Cannot register as a parent when the e-mail address is longer than 200 characters
        Given my name is "Esteban"
        And my surname is "Cristóbal"
        And my e-mail address is longer than 200 characters
        When I register as a parent
        Then I receive an error stating that "mail" field is incorrect because "length must be between 0 and 200"

    Scenario: Cannot register as a parent when the e-mail address format is invalid
        Given my name is "Esteban"
        And my surname is "Cristóbal"
        And my e-mail address is "not-an-email"
        When I register as a parent
        Then I receive an error stating that "mail" field is incorrect because "must be a well-formed email address"

    Scenario Outline: Cannot register as a parent when the name <condition>
        Given my name <condition>
        And my surname is "Cristóbal"
        And my e-mail address is "esteban.cristobal@example.com"
        When I register as a parent
        Then I receive an error stating that "name" field is incorrect because "<reason>"

        Examples:
            | condition                | reason                                       |
            | is not provided          | must not be null                             |
            | contains only whitespace | must not be blank or have control characters |

    Scenario Outline: Cannot register as a parent when the surname <condition>
        Given my name is "Esteban"
        And my surname <condition>
        And my e-mail address is "esteban.cristobal@example.com"
        When I register as a parent
        Then I receive an error stating that "surname" field is incorrect because "<reason>"

        Examples:
            | condition                | reason                                       |
            | is not provided          | must not be null                             |
            | contains only whitespace | must not be blank or have control characters |

    Scenario Outline: Cannot register as a parent when the e-mail address <condition>
        Given my name is "Esteban"
        And my surname is "Cristóbal"
        And my e-mail address <condition>
        When I register as a parent
        Then I receive an error stating that "mail" field is incorrect because "<reason>"

        Examples:
            | condition                | reason                                       |
            | is not provided          | must not be null                             |
            | contains only whitespace | must be a well-formed email address          |

    Scenario: Cannot register as a parent twice
        Given an adult named "José" "García" exists with e-mail "jose.garcia@example.com"
        And "José" "García" has been made a parent
        And I am authenticated as "jose.garcia@example.com" with "parents.create" scope
        And my name is "José"
        And my surname is "García"
        And my e-mail address is "jose.garcia@example.com"
        When I register as a parent
        Then I receive a conflict error
        And the problem is "already-registered"
