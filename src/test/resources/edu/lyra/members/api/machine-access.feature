Feature: An application that calls on its own behalf
  It is nobody: not an administrator, not a parent and not a teacher. It reads the directory of schools, and nothing
  about families, and it changes nothing, whatever its token holds.

  Background:
    Given a school named "Lyra" exists
    And a teacher named "Marta" "Ibáñez" exists at school "Lyra" with e-mail "marta.ibanez@example.com"

  Scenario Outline: An application reads the directory with the permissions a consumer may hold
    When an application holding a consumer's permissions asks for "<path>"
    Then the application receives an answer

    Examples:
      | path                       |
      | /schools                   |
      | /schools/{school}          |
      | /schools/{school}/teachers |
      | /teachers/{teacher}        |
      | /classrooms                |

  Scenario Outline: An application is refused families and changes, even holding every permission
    When an application holding every permission sends <method> "<path>"
    Then I receive a forbidden error

    Examples:
      | method | path                                  |
      | GET    | /kids                                 |
      | GET    | /adults                               |
      | GET    | /parents                              |
      | POST   | /schools                              |
      | POST   | /parents                              |
      | POST   | /teachers                             |
      | PATCH  | /teachers/{teacher}                   |
      | DELETE | /teachers/{teacher}                   |
      | DELETE | /schools/{school}                     |
      | PUT    | /schools/{school}/director/{teacher}  |
