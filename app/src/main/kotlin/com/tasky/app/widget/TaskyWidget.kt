package com.tasky.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.tasky.app.MainActivity
import com.tasky.app.data.local.TaskDao
import com.tasky.app.data.model.WidgetTask
import com.tasky.app.ui.util.DueDate
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** A home screen widget listing the next few incomplete tasks across all lists. */
class TaskyWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = EntryPointAccessors
            .fromApplication(context, WidgetEntryPoint::class.java)
            .taskDao()
        val tasks = dao.getUpcomingTasks(MAX_ITEMS)
        val openApp = actionStartActivity(Intent(context, MainActivity::class.java))

        provideContent {
            GlanceTheme {
                WidgetContent(tasks, openApp)
            }
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun taskDao(): TaskDao
    }

    companion object {
        const val MAX_ITEMS = 8
    }
}

@Composable
private fun WidgetContent(tasks: List<WidgetTask>, openApp: Action) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openApp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Tasky",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
        Spacer(GlanceModifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "All caught up",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 14.sp,
                ),
            )
        } else {
            LazyColumn {
                items(items = tasks, itemId = { it.id }) { task ->
                    TaskRowItem(task, openApp)
                }
            }
        }
    }
}

@Composable
private fun TaskRowItem(task: WidgetTask, openApp: Action) {
    val subtitle = buildString {
        append(task.listName)
        task.dueAt?.let {
            if (isNotEmpty()) append(" · ")
            append(DueDate.label(it))
        }
    }
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(openApp),
    ) {
        Text(
            text = task.title,
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 14.sp,
            ),
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
            )
        }
    }
}
