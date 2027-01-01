package com.example.core

import com.example.data.local.NoteEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import java.util.Calendar

/**
 * Generates an honest, strictly local Smart Daily Brief from the user's real saved data.
 * Never fabricates tasks, reminders, or weather/calendar info.
 */
object SmartDailyBrief {
    data class BriefSummary(
        val greeting: String,
        val headline: String,
        val pendingTasksCount: Int,
        val highPriorityCount: Int,
        val dueTodayCount: Int,
        val activeStudyCount: Int,
        val pinnedNotesCount: Int,
        val highlights: List<String>
    )

    fun build(
        userName: String,
        tasks: List<TaskEntity>,
        notes: List<NoteEntity>,
        studySessions: List<StudySessionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): BriefSummary {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val greetingBase = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Working late"
        }
        val greeting = if (userName.isNotBlank()) "$greetingBase, $userName" else greetingBase

        val endOfToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis

        val pending = tasks.filter { !it.isCompleted }
        val highPrio = pending.count { TaskPriority.fromRaw(it.priority) == TaskPriority.HIGH }
        val dueToday = pending.count { it.dueAtMillis != null && it.dueAtMillis <= endOfToday }
        val pendingStudy = studySessions.filter { !it.isCompleted }
        val pinnedNotes = notes.filter { it.isPinned }

        val highlights = mutableListOf<String>()
        if (pending.isNotEmpty()) {
            val highTag = if (highPrio > 0) " ($highPrio high priority)" else ""
            highlights.add("${pending.size} pending task${if (pending.size == 1) "" else "s"}$highTag")
        }
        if (dueToday > 0) {
            highlights.add("$dueToday task${if (dueToday == 1) "" else "s"} due today")
        }
        if (pendingStudy.isNotEmpty()) {
            val mins = pendingStudy.sumOf { it.durationMinutes }
            highlights.add("${pendingStudy.size} study session${if (pendingStudy.size == 1) "" else "s"} planned (${mins} min)")
        }
        if (pinnedNotes.isNotEmpty()) {
            highlights.add("${pinnedNotes.size} pinned note${if (pinnedNotes.size == 1) "" else "s"} ready offline")
        }

        val headline = when {
            highlights.isEmpty() -> "Your schedule is wide open. Plan a task, study goal, or start a chat!"
            highPrio > 0 -> "Focus on $highPrio high-priority item${if (highPrio == 1) "" else "s"} first today."
            pendingStudy.isNotEmpty() -> "Next study target: ${pendingStudy.first().subject} — ${pendingStudy.first().topic}."
            dueToday > 0 -> "You have $dueToday item${if (dueToday == 1) "" else "s"} lined up before end of day."
            else -> "Everything saved locally and ready when you are."
        }

        return BriefSummary(
            greeting = greeting,
            headline = headline,
            pendingTasksCount = pending.size,
            highPriorityCount = highPrio,
            dueTodayCount = dueToday,
            activeStudyCount = pendingStudy.size,
            pinnedNotesCount = pinnedNotes.size,
            highlights = highlights
        )
    }
}
