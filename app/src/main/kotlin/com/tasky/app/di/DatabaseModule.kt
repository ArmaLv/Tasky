package com.tasky.app.di

import android.content.Context
import androidx.room.Room
import com.tasky.app.data.local.ListDao
import com.tasky.app.data.local.SubtaskDao
import com.tasky.app.data.local.TaskDao
import com.tasky.app.data.local.RoomTransactor
import com.tasky.app.data.local.TaskyDatabase
import com.tasky.app.data.local.TaskyMigrations
import com.tasky.app.data.local.Transactor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TaskyDatabase =
        Room.databaseBuilder(context, TaskyDatabase::class.java, TaskyDatabase.NAME)
            .addMigrations(*TaskyMigrations.ALL)
            .build()

    @Provides
    @Singleton
    fun provideTransactor(db: TaskyDatabase): Transactor = RoomTransactor(db)

    @Provides
    fun provideListDao(db: TaskyDatabase): ListDao = db.listDao()

    @Provides
    fun provideTaskDao(db: TaskyDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideSubtaskDao(db: TaskyDatabase): SubtaskDao = db.subtaskDao()
}
