# BitCollectorServer security review

## Addressed in the current pull request

- Database URL, username and password are read from runtime environment variables rather than source code.
- JWT signing key is read from a required environment variable and must be at least 32 characters.
- Registration forces the `user` role and hashes passwords with BCrypt.
- Login verifies the supplied password against the stored BCrypt hash.
- User-management routes require a JWT with the `admin` role.
- User lookup/update endpoints are admin-only, password updates are hashed, and user responses omit password hashes.
- The repository-to-model mapping preserves the stored role and registration timestamp.

## High-priority open items

- `/positions` and `/positionDetails` require a valid JWT, but handlers trust caller-supplied user/position/detail IDs and do not verify that the authenticated identity owns the records. A valid user token may therefore access or mutate another user's records.
- The JWT currently carries email and role but no stable user ID. Add a user ID claim and compare it with the owner of every requested resource.
- The Android client must attach the bearer token and must not treat a caller-supplied user ID as authorization.
- Add integration tests for unauthenticated denial, owner isolation, cross-user access denial and admin-only user operations.

## Required operational follow-up

The previous database credential and JWT signing key were committed to repository history. Rotate the database password with the database provider and rotate the JWT signing key. Removing the values from the current branch does not erase historical copies. No hosted credentials were changed by this review.

Do not expose the API publicly or treat it as production-ready until the ownership checks and client integration are complete and tested.
