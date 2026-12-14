package com.notora.app.data

object SampleData {
    /**
     * Clean, completely empty workspace with zero pre-filled sample items.
     */
    fun createInitialWorkspace(darkTheme: Boolean = true): WorkspaceData {
        return WorkspaceData(
            userName = "",
            darkTheme = darkTheme,
            showWeekendInUniversity = false,
            todoLists = listOf("Genel", "Üniversite", "Kişisel"),
            notes = emptyList(),
            todos = emptyList(),
            studyBlocks = emptyList(),
            courses = emptyList(),
            quitTrackers = emptyList(),
            dailyHabits = emptyList(),
            exams = emptyList(),
            checkIns = emptyList(),
            focusLogs = emptyList(),
            fitnessProfile = FitnessProfile(),
            workouts = emptyList(),
            weightLogs = emptyList(),
            monthlyBudgetLimit = 10000.0,
            transactions = emptyList(),
            subscriptions = emptyList(),
            stickyNotes = emptyList()
        )
    }
}
