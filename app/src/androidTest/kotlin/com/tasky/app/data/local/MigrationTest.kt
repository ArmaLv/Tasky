package com.tasky.app.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TaskyDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2_addsRecurrenceColumnsWithDefaults() {
        // Create the v1 database and seed a list + a task that predates the recurrence fields.
        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                "INSERT INTO lists (id, name, colorSeed, position, createdAt) " +
                    "VALUES (1, 'Groceries', 0, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO tasks (id, listId, title, notes, isDone, priority, dueAt, " +
                    "reminderAt, position, createdAt, completedAt) " +
                    "VALUES (1, 1, 'Buy milk', '', 0, 'NORMAL', NULL, NULL, 0, 0, NULL)",
            )
        }

        // Run the real migration and verify the schema matches the v2 entity definitions.
        helper.runMigrationsAndValidate(dbName, 2, true, TaskyMigrations.MIGRATION_1_2)

        // The pre-existing row must have the new columns backfilled with their defaults.
        helper.runMigrationsAndValidate(dbName, 2, true).query(
            "SELECT recurrence, recurrenceInterval FROM tasks WHERE id = 1",
        ).use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEqualTo("NONE")
            assertThat(cursor.getInt(1)).isEqualTo(1)
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate2To3_addsReminderLeadColumnWithDefault() {
        helper.createDatabase(dbName, 2).use { db ->
            db.execSQL(
                "INSERT INTO lists (id, name, colorSeed, position, createdAt) " +
                    "VALUES (1, 'Chores', 0, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO tasks (id, listId, title, notes, isDone, priority, dueAt, " +
                    "reminderAt, recurrence, recurrenceInterval, position, createdAt, completedAt) " +
                    "VALUES (1, 1, 'Vacuum', '', 0, 'NORMAL', 100, 100, 'WEEKLY', 1, 0, 0, NULL)",
            )
        }

        helper.runMigrationsAndValidate(dbName, 3, true, TaskyMigrations.MIGRATION_2_3)

        helper.runMigrationsAndValidate(dbName, 3, true).query(
            "SELECT reminderLeadMinutes FROM tasks WHERE id = 1",
        ).use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getInt(0)).isEqualTo(0)
        }
    }

    @Test
    fun migratedDatabase_opensThroughRoom() {
        helper.createDatabase(dbName, 1).close()

        val db = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TaskyDatabase::class.java,
            dbName,
        )
            .addMigrations(*TaskyMigrations.ALL)
            .build()

        // Opening forces Room to apply any pending migrations and validate the final schema.
        db.openHelper.writableDatabase
        db.close()
    }
}
