# Scenarios for the sign-up work, written ahead of it. @planned marks a scenario whose steps are not implemented yet:
# the build leaves them out (src/test/resources/junit-platform.properties) so that a failure there never hides a
# regression. Run them to see what is left with
#
#   ./mvnw test -Dtest=RunCucumberTests -Dcucumber.filter.tags=@planned -Dmaven.build.cache.enabled=false
#
# and drop the tag from the feature, or move a scenario out of it, as soon as its steps pass.
#
# Decisions behind them:
#   * The service is the only writer of a person's Auth0 user (its roles and its lyra_id) and of the adult row, so it
#     keeps both in step. Nothing else synchronizes them.
#   * The Auth0 roles still carry the permissions; the adult row's parent and teacher flags are what the policies
#     read. The policies read only the admin role from the token.
#   * The two systems cannot commit together, so each operation has an order and undoes its first half when the
#     second fails.
@planned
Feature: Signing up and keeping Auth0 and the database in step

    In order to let people use Lyra without an administrator creating their accounts by hand
    As Lyra
    I want to create the Auth0 user and the adult in one operation, and keep their roles together afterwards

    Scenario: A person signs up as a parent
        Given nobody is registered with the e-mail "pablo.ruiz@example.com"
        When "Pablo" "Ruiz" signs up as a parent with that e-mail
        Then I receive a confirmation that the account has been created
        And Auth0 has a user with that e-mail holding the "parent" role
        And "Pablo" "Ruiz" holds the parent role in the database
        And the "lyra_id" of the Auth0 user is the id of the adult

    Scenario: The Auth0 user is created before the adult, and removed if the adult cannot be saved
        Given nobody is registered with the e-mail "pablo.ruiz@example.com"
        And the database refuses to save the adult
        When "Pablo" "Ruiz" signs up as a parent with that e-mail
        Then I receive a server error
        And Auth0 has no user with that e-mail
        And there is no adult with that e-mail

    Scenario: A sign-up whose Auth0 user cannot be removed afterwards is reported, not hidden
        Given nobody is registered with the e-mail "pablo.ruiz@example.com"
        And the database refuses to save the adult
        And Auth0 refuses to delete users
        When "Pablo" "Ruiz" signs up as a parent with that e-mail
        Then I receive a server error
        And the orphaned Auth0 user is logged with its id so that it can be cleaned up

    Scenario: Auth0 refusing the user leaves nothing behind
        Given nobody is registered with the e-mail "pablo.ruiz@example.com"
        And Auth0 refuses to create users
        When "Pablo" "Ruiz" signs up as a parent with that e-mail
        Then I receive a server error
        And there is no adult with that e-mail

    Scenario: An e-mail that is already registered cannot sign up again
        Given an adult named "Pablo" "Ruiz" exists with e-mail "pablo.ruiz@example.com"
        When "Pablo" "Ruiz" signs up as a parent with that e-mail
        Then I receive a conflict error
        And Auth0 still has a single user with that e-mail

    Scenario: A person who signs up cannot choose to be an administrator
        When "Pablo" "Ruiz" signs up asking for the "admin" role
        Then I receive a bad request error
        And Auth0 has no user with that e-mail

    Scenario: A person who signs up cannot choose their own id
        When "Pablo" "Ruiz" signs up with an id of their own choosing
        Then the adult is created with an id the service generated

    Scenario: A new account can log in and use what its role allows
        Given "Pablo" "Ruiz" signed up as a parent
        When "Pablo" "Ruiz" logs in
        Then the access token carries the permissions of the parent role
        And the access token carries no role but the ones the person holds as admin
        And "Pablo" "Ruiz" can add a kid

    Scenario: An admin grants a role in Auth0 and in the database
        Given an adult named "Marta" "Ibáñez" exists with e-mail "marta.ibanez@example.com"
        And I am authenticated as an admin with "adults.update" scope
        When I make "Marta" "Ibáñez" a teacher
        Then I receive a confirmation that the role has been successfully granted
        And Auth0 gives "Marta" "Ibáñez" the "teacher" role
        And "Marta" "Ibáñez" holds the teacher role in the database

    Scenario: A grant that Auth0 refuses changes nothing in the database
        Given an adult named "Marta" "Ibáñez" exists with e-mail "marta.ibanez@example.com"
        And I am authenticated as an admin with "adults.update" scope
        And Auth0 refuses to change roles
        When I make "Marta" "Ibáñez" a teacher
        Then I receive a server error
        And "Marta" "Ibáñez" does not hold the teacher role in the database

    Scenario: An admin revokes a parent in Auth0 and in the database
        Given a parent named "Pablo" "Ruiz" without kids exists
        And I am authenticated as an admin with "adults.update" scope
        When I remove the parent role from "Pablo" "Ruiz"
        Then I receive a confirmation that the role has been successfully revoked
        And Auth0 no longer gives "Pablo" "Ruiz" the "parent" role
        And "Pablo" "Ruiz" does not hold the parent role in the database

    Scenario: A revocation needs both changes to succeed
        Given a parent named "Pablo" "Ruiz" without kids exists
        And I am authenticated as an admin with "adults.update" scope
        And Auth0 refuses to change roles
        When I remove the parent role from "Pablo" "Ruiz"
        Then I receive a server error
        And "Pablo" "Ruiz" still holds the parent role in the database

    Scenario: A revocation the database cannot save restores the Auth0 role
        Given a parent named "Pablo" "Ruiz" without kids exists
        And I am authenticated as an admin with "adults.update" scope
        And the database refuses to save the adult
        When I remove the parent role from "Pablo" "Ruiz"
        Then I receive a server error
        And Auth0 still gives "Pablo" "Ruiz" the "parent" role

    Scenario: A parent with kids keeps the role in both places
        Given a parent named "Pablo" "Ruiz" with a kid exists
        And I am authenticated as an admin with "adults.update" scope
        When I remove the parent role from "Pablo" "Ruiz"
        Then I receive a conflict error
        And Auth0 still gives "Pablo" "Ruiz" the "parent" role
        And "Pablo" "Ruiz" still holds the parent role in the database

    Scenario: A teacher in charge of a classroom keeps the role in both places
        Given a teacher named "Marta" "Ibáñez" tutoring a classroom exists
        And I am authenticated as an admin with "adults.update" scope
        When I remove the teacher role from "Marta" "Ibáñez"
        Then I receive a conflict error
        And Auth0 still gives "Marta" "Ibáñez" the "teacher" role
        And "Marta" "Ibáñez" still holds the teacher role in the database

    Scenario: Revoking one role leaves the other in both places
        Given an adult named "José" "García" holds the parent and teacher roles
        And I am authenticated as an admin with "adults.update" scope
        When I remove the parent role from "José" "García"
        Then Auth0 still gives "José" "García" the "teacher" role
        And "José" "García" holds the teacher role in the database

    Scenario: Someone whose Auth0 role is missing cannot use the endpoints of that role
        Given an adult named "Pablo" "Ruiz" holds the parent role in the database only
        And I am authenticated as "pablo.ruiz@example.com" without the permissions of any role
        When I add a kid to my account
        Then I receive a forbidden error

    Scenario: Someone whose Auth0 role remains after the database revoked it cannot act as that role
        Given an adult named "Pablo" "Ruiz" holds the parent role in Auth0 only
        And I am authenticated as "pablo.ruiz@example.com" with "kids.create" scope
        When I add a kid to my account
        Then I receive a forbidden error

    Scenario: The service never lets the two roles drift apart silently
        Given an adult named "Pablo" "Ruiz" holds the parent role in the database only
        When the roles of Auth0 and the database are compared
        Then the difference is reported for "Pablo" "Ruiz"
