package com.tasky.app.data.model

/** Task priority. [sortWeight] is used so HIGH sorts before NORMAL before LOW. */
enum class Priority(val sortWeight: Int) {
    HIGH(0),
    NORMAL(1),
    LOW(2);

    companion object {
        val DEFAULT = NORMAL
    }
}
