package com.tasky.app.di

import com.tasky.app.data.repo.TaskRepository
import com.tasky.app.data.repo.TaskRepositoryImpl
import com.tasky.app.reminder.AlarmReminderScheduler
import com.tasky.app.reminder.ReminderScheduler
import com.tasky.app.widget.GlanceWidgetUpdater
import com.tasky.app.widget.WidgetUpdater
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindWidgetUpdater(impl: GlanceWidgetUpdater): WidgetUpdater
}
