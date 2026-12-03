# Database upgrade note — owner_id columns

This version adds required `owner_id` foreign keys to `motors`, `analyses` and `maintenance_tasks`. A legacy database with rows in these tables cannot safely infer which registered user owns the existing records.

## Fresh local development database

Use an empty `motorcare` database and start the application. Hibernate `ddl-auto=update` creates the current schema. This mode is convenient for local development only.

## Existing database

1. Stop the application and create a verified MySQL backup.
2. Decide which account should own each existing motor, analysis and maintenance task.
3. Create/confirm those users in `users`.
4. Write and review a migration that adds nullable owner columns, backfills each row with the correct user ID, then adds foreign keys and `NOT NULL` constraints.
5. Review the pre-existing global unique index on `motors.motor_code`. If motor codes should be unique per account, replace it with a composite unique index on `(owner_id, motor_code)`.
6. Test the migration against a restored copy before applying it to valuable data.

Do not delete the database or run an unreviewed migration on data you need to keep. A Flyway migration has not yet been added to this project.
