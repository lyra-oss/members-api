Feature: An application that calls on its own behalf
  It is nobody: not an administrator, not a parent and not a teacher. It reads the directory of its own school, and
  nothing about families, and it changes nothing, whatever its token holds.

  Background:
    Given a school named "Lyra" exists
    And a teacher named "Marta" "Ibáñez" exists at school "Lyra" with e-mail "marta.ibanez@example.com"
    And a classroom for course 1 group "A" exists at school "Lyra"
    And "Marta" "Ibáñez" has been made a parent
    And the following kids exist:
      | name | surname | birthdate  | parent       |
      | Leo  | Ibáñez  | 2020-01-01 | Marta Ibáñez |
    And kid "Leo" "Ibáñez" is enrolled in classroom for course 1 group "A"
    And teacher "Marta Ibáñez" has been added to the classroom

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

  Scenario Outline: An application reads no teacher's e-mail address
    When an application holding a consumer's permissions asks for "<path>"
    Then the answer holds no e-mail address

    Examples:
      | path                             |
      | /teachers                        |
      | /teachers/{teacher}              |
      | /schools/{school}/teachers       |
      | /classrooms/{classroom}/teachers |

  Scenario Outline: Another school does not exist for an application
    Given a school named "Cervantes" exists
    And a teacher named "Lucas" "Moreno" exists at school "Cervantes" with e-mail "lucas.moreno@example.com"
    And a classroom for course 2 group "B" exists at school "Cervantes"
    When an application holding a consumer's permissions asks for "<path>"
    Then I receive a not found error

    Examples:
      | path                                |
      | /schools/{otherSchool}              |
      | /schools/{otherSchool}/teachers     |
      | /schools/{otherSchool}/classrooms   |
      | /classrooms/{otherClassroom}        |
      | /classrooms/{otherClassroom}/school |
      | /classrooms/{otherClassroom}/teachers |
      | /teachers/{otherTeacher}            |
      | /teachers/{otherTeacher}/school     |

  Scenario Outline: A list holds what is of the application's school, and no more
    Given a school named "Cervantes" exists
    And a teacher named "Lucas" "Moreno" exists at school "Cervantes" with e-mail "lucas.moreno@example.com"
    And a classroom for course 2 group "B" exists at school "Cervantes"
    When an application holding a consumer's permissions asks for "/<collection>"
    Then page 0 holds 1 of the 1 <collection>
    When an application of no school asks for "/<collection>"
    Then page 0 holds 0 of the 0 <collection>

    Examples:
      | collection |
      | schools    |
      | classrooms |
      | teachers   |

  Scenario Outline: An application is refused families and changes, even holding every permission
    When an application holding every permission sends <method> "<path>"
    Then I receive a forbidden error

    Examples:
      | method | path                                          |
      | GET    | /kids                                         |
      | GET    | /kids/{kid}                                   |
      | GET    | /adults                                       |
      | GET    | /adults/{adult}                               |
      | GET    | /parents                                      |
      | GET    | /parents/{parent}                             |
      | GET    | /parents/{parent}/kids                        |
      | GET    | /schools/{school}/classrooms/{classroom}/kids |
      | PUT    | /adults/{adult}/parent                        |
      | PUT    | /adults/{adult}/teacher                       |
      | DELETE | /adults/{adult}/parent                        |
      | DELETE | /adults/{adult}/teacher                       |
      | POST   | /parents                                      |
      | PATCH  | /parents/{parent}                             |
      | DELETE | /parents/{parent}                             |
      | PUT    | /parents/{parent}/kids/{kid}                  |
      | POST   | /teachers                                     |
      | PATCH  | /teachers/{teacher}                           |
      | DELETE | /teachers/{teacher}                           |
      | POST   | /kids                                         |
      | PATCH  | /kids/{kid}                                   |
      | DELETE | /kids/{kid}                                   |
      | POST   | /classrooms                                   |
      | PATCH  | /classrooms/{classroom}                       |
      | DELETE | /classrooms/{classroom}                       |
      | PUT    | /classrooms/{classroom}/kids/{kid}            |
      | DELETE | /classrooms/{classroom}/kids/{kid}            |
      | PUT    | /classrooms/{classroom}/teachers/{teacher}    |
      | DELETE | /classrooms/{classroom}/teachers/{teacher}    |
      | PUT    | /classrooms/{classroom}/tutor/{teacher}       |
      | DELETE | /classrooms/{classroom}/tutor                 |
      | POST   | /schools                                      |
      | PATCH  | /schools/{school}                             |
      | DELETE | /schools/{school}                             |
      | PUT    | /schools/{school}/teachers/{teacher}          |
      | DELETE | /schools/{school}/teachers/{teacher}          |
      | PUT    | /schools/{school}/director/{teacher}          |
      | DELETE | /schools/{school}/director                    |
