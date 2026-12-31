Feature: The rules of the service layer
  REST refuses a wrong request at its own door. Another protocol, or a message consumer, calls the same services, so
  each rule must hold there too. These scenarios call the services directly, as such an entry point would.

  Scenario: A caller without the permission gets no teachers
    Given a school named "Lyra" exists
    Given a teacher named "Marta" "Ibáñez" exists at school "Lyra" with e-mail "marta.ibanez@example.com"
    When a caller who holds no permission asks the service for the teachers
    Then the service refuses the caller for lack of "teachers.read"

  Scenario: A school cannot be saved with a blank name
    When an administrator asks the service to create a school named "   "
    Then the service refuses the input "name"
    And there are no schools

  Scenario Outline: A list is limited whatever asks for it
    When an administrator asks the service for <size> adults sorted by "<field>"
    Then the service refuses the list because "<reason>"

    Examples:
      | size    | field   | reason                             |
      | 1000000 | name    | A page holds 2000 elements at most |
      | 20      | version | The list cannot be sorted by version |
