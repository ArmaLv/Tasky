package com.tasky.app.data.local

import androidx.room.withTransaction
import javax.inject.Inject

/** Runs a block inside a single database transaction. Abstracted so repositories stay unit-testable. */
interface Transactor {
    suspend operator fun <R> invoke(block: suspend () -> R): R
}

/** Production [Transactor] backed by Room's [withTransaction]. */
class RoomTransactor @Inject constructor(
    private val db: TaskyDatabase,
) : Transactor {
    override suspend operator fun <R> invoke(block: suspend () -> R): R =
        db.withTransaction { block() }
}
