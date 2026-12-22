package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PrayerLogEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.SleepLogEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TestEntity
import com.example.data.local.entity.TimetableEntryEntity
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.WaterLogEntity
import com.example.data.local.entity.WorkoutPlanEntity
import com.example.data.local.entity.WorkoutPlanExerciseEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.local.entity.WorkoutSetLogEntity
import com.example.data.local.entity.WorkoutWeekdayAssignmentEntity
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val (json, totalRecords) = buildExportPayload(db, prefsRepo)
            val output = context.contentResolver.openOutputStream(uri)
                ?: error("Could not open backup destination")
            output.bufferedWriter().use { it.write(json) }
            totalRecords
        }
    }

    suspend fun exportToJson(
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        runCatching { buildExportPayload(db, prefsRepo) }
    }

    private suspend fun buildExportPayload(
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Pair<String, Int> {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

            val prefs = prefsRepo.userPreferences.first()
            root.put(
                "preferences",
                JSONObject().apply {
                    put("userName", prefs.userName)
                    put("themeMode", prefs.themeMode.name)
                    put("waterTargetMl", prefs.waterTargetMl)
                    put("pomodoroFocusMinutes", prefs.pomodoroFocusMinutes)
                    put("pomodoroShortBreakMinutes", prefs.pomodoroShortBreakMinutes)
                    put("pomodoroLongBreakMinutes", prefs.pomodoroLongBreakMinutes)
                    put("notificationsEnabled", prefs.notificationsEnabled)
                    put("prayerNotificationsEnabled", prefs.prayerNotificationsEnabled)
                    put("prayerMethod", prefs.prayerMethod)
                    put("prayerMadhab", prefs.prayerMadhab)
                    put("prayerUseGps", prefs.prayerUseGps)
                    put("prayerCityName", prefs.prayerCityName)
                    put("prayerLatitude", prefs.prayerLatitude)
                    put("prayerLongitude", prefs.prayerLongitude)
                }
            )

            var totalRecords = 0

            val subjects = db.studyDao().observeSubjects().first()
            totalRecords += subjects.size
            root.put("subjects", JSONArray().apply {
                subjects.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("name", s.name); put("teacher", s.teacher)
                        put("colorHex", s.colorHex); put("notes", s.notes); put("createdAt", s.createdAt)
                    })
                }
            })

            val topics = db.studyDao().observeAllTopics().first()
            totalRecords += topics.size
            root.put("topics", JSONArray().apply {
                topics.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("subjectId", t.subjectId); put("title", t.title)
                        put("status", t.status); put("notes", t.notes)
                        put("lastRevisedAt", t.lastRevisedAt ?: JSONObject.NULL)
                        put("nextRevisionAt", t.nextRevisionAt ?: JSONObject.NULL)
                        put("revisionStage", t.revisionStage); put("sortOrder", t.sortOrder)
                    })
                }
            })

            val studySessions = db.studyDao().observeStudySessions().first()
            totalRecords += studySessions.size
            root.put("studySessions", JSONArray().apply {
                studySessions.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("subjectId", s.subjectId ?: JSONObject.NULL)
                        put("subjectNameSnapshot", s.subjectNameSnapshot); put("mode", s.mode)
                        put("durationSeconds", s.durationSeconds); put("startedAt", s.startedAt)
                        put("endedAt", s.endedAt); put("dateKey", s.dateKey)
                    })
                }
            })

            val tests = db.studyDao().observeTests().first()
            totalRecords += tests.size
            root.put("tests", JSONArray().apply {
                tests.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("subjectId", t.subjectId ?: JSONObject.NULL)
                        put("subjectNameSnapshot", t.subjectNameSnapshot); put("title", t.title)
                        put("dateEpochDay", t.dateEpochDay); put("timeMinutes", t.timeMinutes)
                        put("syllabus", t.syllabus); put("reminderEnabled", t.reminderEnabled)
                        put("reminderLeadMinutes", t.reminderLeadMinutes)
                        put("totalMarks", t.totalMarks ?: JSONObject.NULL)
                        put("obtainedMarks", t.obtainedMarks ?: JSONObject.NULL)
                        put("notes", t.notes)
                    })
                }
            })

            val exercises = db.fitnessDao().observeExercises().first()
            totalRecords += exercises.size
            root.put("exercises", JSONArray().apply {
                exercises.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id); put("name", e.name); put("muscleGroup", e.muscleGroup)
                        put("notes", e.notes); put("trackingType", e.trackingType); put("createdAt", e.createdAt)
                    })
                }
            })

            val plans = db.fitnessDao().observeWorkoutPlans().first()
            totalRecords += plans.size
            root.put("workoutPlans", JSONArray().apply {
                plans.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("name", p.name); put("description", p.description); put("sortOrder", p.sortOrder)
                    })
                }
            })

            val planExercises = db.fitnessDao().observeAllPlanExercises().first()
            totalRecords += planExercises.size
            root.put("workoutPlanExercises", JSONArray().apply {
                planExercises.forEach { pe ->
                    put(JSONObject().apply {
                        put("id", pe.id); put("planId", pe.planId); put("exerciseId", pe.exerciseId)
                        put("targetSets", pe.targetSets); put("targetRepsOrSeconds", pe.targetRepsOrSeconds)
                        put("restSeconds", pe.restSeconds); put("sortOrder", pe.sortOrder)
                    })
                }
            })

            val assignments = db.fitnessDao().observeWeekdayAssignments().first()
            totalRecords += assignments.size
            root.put("workoutWeekdayAssignments", JSONArray().apply {
                assignments.forEach { a ->
                    put(JSONObject().apply { put("dayOfWeek", a.dayOfWeek); put("planId", a.planId) })
                }
            })

            val workoutSessions = db.fitnessDao().observeWorkoutSessions().first()
            totalRecords += workoutSessions.size
            root.put("workoutSessions", JSONArray().apply {
                workoutSessions.forEach { ws ->
                    put(JSONObject().apply {
                        put("id", ws.id); put("planId", ws.planId ?: JSONObject.NULL)
                        put("planName", ws.planName); put("startedAt", ws.startedAt)
                        put("endedAt", ws.endedAt); put("dateKey", ws.dateKey); put("notes", ws.notes)
                    })
                }
            })

            val setLogs = db.fitnessDao().observeAllSetLogs().first()
            totalRecords += setLogs.size
            root.put("workoutSetLogs", JSONArray().apply {
                setLogs.forEach { sl ->
                    put(JSONObject().apply {
                        put("id", sl.id); put("sessionId", sl.sessionId)
                        put("exerciseId", sl.exerciseId ?: JSONObject.NULL)
                        put("exerciseName", sl.exerciseName); put("setNumber", sl.setNumber)
                        put("repsOrSeconds", sl.repsOrSeconds)
                        put("weightKg", sl.weightKg ?: JSONObject.NULL)
                        put("completed", sl.completed); put("completedAt", sl.completedAt)
                    })
                }
            })

            val timetable = db.plannerDao().observeTimetable().first()
            totalRecords += timetable.size
            root.put("timetable", JSONArray().apply {
                timetable.forEach { tt ->
                    put(JSONObject().apply {
                        put("id", tt.id); put("dayOfWeek", tt.dayOfWeek); put("subject", tt.subject)
                        put("room", tt.room); put("teacher", tt.teacher)
                        put("startMinutes", tt.startMinutes); put("endMinutes", tt.endMinutes); put("colorHex", tt.colorHex)
                    })
                }
            })

            val tasks = db.plannerDao().observeTasks().first()
            totalRecords += tasks.size
            root.put("tasks", JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("title", t.title)
                        put("dueDateEpochDay", t.dueDateEpochDay ?: JSONObject.NULL)
                        put("priority", t.priority); put("category", t.category)
                        put("subtasksJson", t.subtasksJson); put("repeatRule", t.repeatRule)
                        put("isCompleted", t.isCompleted); put("completedAt", t.completedAt ?: JSONObject.NULL)
                        put("createdAt", t.createdAt)
                    })
                }
            })

            val reminders = db.plannerDao().observeReminders().first()
            totalRecords += reminders.size
            root.put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id); put("title", r.title); put("notes", r.notes)
                        put("triggerAtMillis", r.triggerAtMillis); put("repeatRule", r.repeatRule)
                        put("isEnabled", r.isEnabled); put("createdAt", r.createdAt)
                    })
                }
            })

            val goals = db.lifeDao().observeGoals().first()
            totalRecords += goals.size
            root.put("goals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id); put("title", g.title); put("description", g.description)
                        put("term", g.term); put("deadlineEpochDay", g.deadlineEpochDay ?: JSONObject.NULL)
                        put("milestonesJson", g.milestonesJson); put("createdAt", g.createdAt)
                    })
                }
            })

            val habits = db.lifeDao().observeHabits().first()
            totalRecords += habits.size
            root.put("habits", JSONArray().apply {
                habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id); put("name", h.name); put("colorHex", h.colorHex); put("createdAt", h.createdAt)
                    })
                }
            })

            val habitLogs = db.lifeDao().observeHabitLogs().first()
            totalRecords += habitLogs.size
            root.put("habitLogs", JSONArray().apply {
                habitLogs.forEach { hl ->
                    put(JSONObject().apply {
                        put("habitId", hl.habitId); put("dateKey", hl.dateKey); put("completedAt", hl.completedAt)
                    })
                }
            })

            val sleepLogs = db.lifeDao().observeSleepLogs().first()
            totalRecords += sleepLogs.size
            root.put("sleepLogs", JSONArray().apply {
                sleepLogs.forEach { sl ->
                    put(JSONObject().apply {
                        put("dateKey", sl.dateKey); put("bedtimeMinutes", sl.bedtimeMinutes)
                        put("wakeMinutes", sl.wakeMinutes); put("durationMinutes", sl.durationMinutes); put("notes", sl.notes)
                    })
                }
            })

            val waterLogs = db.lifeDao().observeAllWaterLogs().first()
            totalRecords += waterLogs.size
            root.put("waterLogs", JSONArray().apply {
                waterLogs.forEach { wl ->
                    put(JSONObject().apply {
                        put("id", wl.id); put("dateKey", wl.dateKey); put("amountMl", wl.amountMl); put("timestamp", wl.timestamp)
                    })
                }
            })

            val prayerLogs = db.lifeDao().observePrayerLogs().first()
            totalRecords += prayerLogs.size
            root.put("prayerLogs", JSONArray().apply {
                prayerLogs.forEach { pl ->
                    put(JSONObject().apply {
                        put("dateKey", pl.dateKey); put("prayerName", pl.prayerName); put("completedAt", pl.completedAt)
                    })
                }
            })

        return root.toString(2) to totalRecords
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Could not open backup file")
            val jsonText = input.bufferedReader().use { it.readText() }
            importFromJson(jsonText, db, prefsRepo)
        }
    }

    suspend fun restoreFromJson(
        jsonText: String,
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { importFromJson(jsonText, db, prefsRepo) }
    }

    private suspend fun importFromJson(
        jsonText: String,
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository,
    ): Int {
        if (jsonText.isBlank()) error("Backup file is empty")
        val root = JSONObject(jsonText)
        val version = root.optInt("version", -1)
        if (version < 1) error("Invalid Better Life backup file")

        // Parse and validate every table BEFORE touching the database
        val subjects = buildList {
            root.optJSONArray("subjects")?.forEachObj { o ->
                add(
                    SubjectEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        teacher = o.optString("teacher"),
                        colorHex = o.optString("colorHex", "#15803D"),
                        notes = o.optString("notes"),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        val topics = buildList {
            root.optJSONArray("topics")?.forEachObj { o ->
                add(
                    TopicEntity(
                        id = o.getLong("id"),
                        subjectId = o.getLong("subjectId"),
                        title = o.getString("title"),
                        status = o.optString("status", "NOT_STARTED"),
                        notes = o.optString("notes"),
                        lastRevisedAt = o.optNullableLong("lastRevisedAt"),
                        nextRevisionAt = o.optNullableLong("nextRevisionAt"),
                        revisionStage = o.optInt("revisionStage"),
                        sortOrder = o.optInt("sortOrder"),
                    )
                )
            }
        }
        val studySessions = buildList {
            root.optJSONArray("studySessions")?.forEachObj { o ->
                add(
                    StudySessionEntity(
                        id = o.getLong("id"),
                        subjectId = o.optNullableLong("subjectId"),
                        subjectNameSnapshot = o.optString("subjectNameSnapshot", "General"),
                        mode = o.optString("mode", "POMODORO"),
                        durationSeconds = o.getInt("durationSeconds"),
                        startedAt = o.getLong("startedAt"),
                        endedAt = o.getLong("endedAt"),
                        dateKey = o.getString("dateKey"),
                    )
                )
            }
        }
        val tests = buildList {
            root.optJSONArray("tests")?.forEachObj { o ->
                add(
                    TestEntity(
                        id = o.getLong("id"),
                        subjectId = o.optNullableLong("subjectId"),
                        subjectNameSnapshot = o.optString("subjectNameSnapshot"),
                        title = o.getString("title"),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        timeMinutes = o.optInt("timeMinutes", 540),
                        syllabus = o.optString("syllabus"),
                        reminderEnabled = o.optBoolean("reminderEnabled"),
                        reminderLeadMinutes = o.optInt("reminderLeadMinutes", 60),
                        totalMarks = o.optNullableDouble("totalMarks"),
                        obtainedMarks = o.optNullableDouble("obtainedMarks"),
                        notes = o.optString("notes"),
                    )
                )
            }
        }
        val exercises = buildList {
            root.optJSONArray("exercises")?.forEachObj { o ->
                add(
                    ExerciseEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        muscleGroup = o.getString("muscleGroup"),
                        notes = o.optString("notes"),
                        trackingType = o.optString("trackingType", "REPS"),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        val plans = buildList {
            root.optJSONArray("workoutPlans")?.forEachObj { o ->
                add(
                    WorkoutPlanEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        description = o.optString("description"),
                        sortOrder = o.optInt("sortOrder"),
                    )
                )
            }
        }
        val planExercises = buildList {
            root.optJSONArray("workoutPlanExercises")?.forEachObj { o ->
                add(
                    WorkoutPlanExerciseEntity(
                        id = o.getLong("id"),
                        planId = o.getLong("planId"),
                        exerciseId = o.getLong("exerciseId"),
                        targetSets = o.optInt("targetSets", 3),
                        targetRepsOrSeconds = o.optInt("targetRepsOrSeconds", 10),
                        restSeconds = o.optInt("restSeconds", 60),
                        sortOrder = o.optInt("sortOrder"),
                    )
                )
            }
        }
        val assignments = buildList {
            root.optJSONArray("workoutWeekdayAssignments")?.forEachObj { o ->
                add(
                    WorkoutWeekdayAssignmentEntity(
                        dayOfWeek = o.getInt("dayOfWeek"),
                        planId = o.getLong("planId"),
                    )
                )
            }
        }
        val workoutSessions = buildList {
            root.optJSONArray("workoutSessions")?.forEachObj { o ->
                add(
                    WorkoutSessionEntity(
                        id = o.getLong("id"),
                        planId = o.optNullableLong("planId"),
                        planName = o.getString("planName"),
                        startedAt = o.getLong("startedAt"),
                        endedAt = o.getLong("endedAt"),
                        dateKey = o.getString("dateKey"),
                        notes = o.optString("notes"),
                    )
                )
            }
        }
        val workoutSetLogs = buildList {
            root.optJSONArray("workoutSetLogs")?.forEachObj { o ->
                add(
                    WorkoutSetLogEntity(
                        id = o.getLong("id"),
                        sessionId = o.getLong("sessionId"),
                        exerciseId = o.optNullableLong("exerciseId"),
                        exerciseName = o.getString("exerciseName"),
                        setNumber = o.getInt("setNumber"),
                        repsOrSeconds = o.getInt("repsOrSeconds"),
                        weightKg = o.optNullableDouble("weightKg"),
                        completed = o.optBoolean("completed", true),
                        completedAt = o.optLong("completedAt"),
                    )
                )
            }
        }
        val timetable = buildList {
            root.optJSONArray("timetable")?.forEachObj { o ->
                add(
                    TimetableEntryEntity(
                        id = o.getLong("id"),
                        dayOfWeek = o.getInt("dayOfWeek"),
                        subject = o.getString("subject"),
                        room = o.optString("room"),
                        teacher = o.optString("teacher"),
                        startMinutes = o.getInt("startMinutes"),
                        endMinutes = o.getInt("endMinutes"),
                        colorHex = o.optString("colorHex", "#15803D"),
                    )
                )
            }
        }
        val tasks = buildList {
            root.optJSONArray("tasks")?.forEachObj { o ->
                add(
                    TaskEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        dueDateEpochDay = o.optNullableLong("dueDateEpochDay"),
                        priority = o.optString("priority", "MEDIUM"),
                        category = o.optString("category", "General"),
                        subtasksJson = o.optString("subtasksJson", "[]"),
                        repeatRule = o.optString("repeatRule", "NONE"),
                        isCompleted = o.optBoolean("isCompleted"),
                        completedAt = o.optNullableLong("completedAt"),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        val reminders = buildList {
            root.optJSONArray("reminders")?.forEachObj { o ->
                add(
                    ReminderEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        notes = o.optString("notes"),
                        triggerAtMillis = o.getLong("triggerAtMillis"),
                        repeatRule = o.optString("repeatRule", "NONE"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        val goals = buildList {
            root.optJSONArray("goals")?.forEachObj { o ->
                add(
                    GoalEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        description = o.optString("description"),
                        term = o.optString("term", "SHORT"),
                        deadlineEpochDay = o.optNullableLong("deadlineEpochDay"),
                        milestonesJson = o.optString("milestonesJson", "[]"),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        val habits = buildList {
            root.optJSONArray("habits")?.forEachObj { o ->
                add(
                    HabitEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        colorHex = o.optString("colorHex", "#15803D"),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        val habitLogs = buildList {
            root.optJSONArray("habitLogs")?.forEachObj { o ->
                add(
                    HabitLogEntity(
                        habitId = o.getLong("habitId"),
                        dateKey = o.getString("dateKey"),
                        completedAt = o.optLong("completedAt"),
                    )
                )
            }
        }
        val sleepLogs = buildList {
            root.optJSONArray("sleepLogs")?.forEachObj { o ->
                add(
                    SleepLogEntity(
                        dateKey = o.getString("dateKey"),
                        bedtimeMinutes = o.getInt("bedtimeMinutes"),
                        wakeMinutes = o.getInt("wakeMinutes"),
                        durationMinutes = o.getInt("durationMinutes"),
                        notes = o.optString("notes"),
                    )
                )
            }
        }
        val waterLogs = buildList {
            root.optJSONArray("waterLogs")?.forEachObj { o ->
                add(
                    WaterLogEntity(
                        id = o.getLong("id"),
                        dateKey = o.getString("dateKey"),
                        amountMl = o.getInt("amountMl"),
                        timestamp = o.optLong("timestamp"),
                    )
                )
            }
        }
        val prayerLogs = buildList {
            root.optJSONArray("prayerLogs")?.forEachObj { o ->
                add(
                    PrayerLogEntity(
                        dateKey = o.getString("dateKey"),
                        prayerName = o.getString("prayerName"),
                        completedAt = o.optLong("completedAt"),
                    )
                )
            }
        }
        val prefsObj = root.optJSONObject("preferences")

        // Apply atomically inside a Room transaction so partial failures roll back cleanly
        db.withTransaction {
            db.clearAllTables()
            subjects.forEach { db.studyDao().insertSubject(it) }
            topics.forEach { db.studyDao().insertTopic(it) }
            studySessions.forEach { db.studyDao().insertStudySession(it) }
            tests.forEach { db.studyDao().insertTest(it) }

            exercises.forEach { db.fitnessDao().insertExercise(it) }
            plans.forEach { db.fitnessDao().insertWorkoutPlan(it) }
            planExercises.forEach { db.fitnessDao().insertPlanExercise(it) }
            assignments.forEach { db.fitnessDao().assignPlanToWeekday(it) }
            workoutSessions.forEach { db.fitnessDao().insertWorkoutSession(it) }
            if (workoutSetLogs.isNotEmpty()) db.fitnessDao().insertSetLogs(workoutSetLogs)

            timetable.forEach { db.plannerDao().insertTimetableEntry(it) }
            tasks.forEach { db.plannerDao().insertTask(it) }
            reminders.forEach { db.plannerDao().insertReminder(it) }

            goals.forEach { db.lifeDao().insertGoal(it) }
            habits.forEach { db.lifeDao().insertHabit(it) }
            habitLogs.forEach { db.lifeDao().insertHabitLog(it) }
            sleepLogs.forEach { db.lifeDao().upsertSleepLog(it) }
            waterLogs.forEach { db.lifeDao().insertWaterLog(it) }
            prayerLogs.forEach { db.lifeDao().insertPrayerLog(it) }
        }

        // Update preferences only after database restore succeeded
        prefsObj?.let { p ->
            prefsRepo.setUserName(p.optString("userName", ""))
            prefsRepo.setThemeMode(
                runCatching { ThemeMode.valueOf(p.optString("themeMode", "LIGHT")) }.getOrDefault(ThemeMode.LIGHT)
            )
            prefsRepo.setWaterTargetMl(p.optInt("waterTargetMl", 2500))
            prefsRepo.setPomodoroDurations(
                p.optInt("pomodoroFocusMinutes", 25),
                p.optInt("pomodoroShortBreakMinutes", 5),
                p.optInt("pomodoroLongBreakMinutes", 15),
            )
            prefsRepo.setNotificationsEnabled(p.optBoolean("notificationsEnabled", true))
            prefsRepo.setPrayerNotificationsEnabled(p.optBoolean("prayerNotificationsEnabled", false))
            prefsRepo.setPrayerMethod(p.optString("prayerMethod", "KARACHI"))
            prefsRepo.setPrayerMadhab(p.optString("prayerMadhab", "HANAFI"))
            prefsRepo.setPrayerLocation(
                p.optBoolean("prayerUseGps", false),
                p.optString("prayerCityName", "Karachi, Pakistan"),
                p.optDouble("prayerLatitude", 24.8607),
                p.optDouble("prayerLongitude", 67.0011),
            )
        }

        return subjects.size + topics.size + studySessions.size + tests.size +
            exercises.size + plans.size + planExercises.size + assignments.size +
            workoutSessions.size + workoutSetLogs.size +
            timetable.size + tasks.size + reminders.size +
            goals.size + habits.size + habitLogs.size + sleepLogs.size + waterLogs.size + prayerLogs.size
    }

    private inline fun JSONArray.forEachObj(block: (JSONObject) -> Unit) {
        for (i in 0 until length()) {
            val obj = optJSONObject(i) ?: continue
            block(obj)
        }
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        return if (!has(key) || isNull(key)) null else optLong(key)
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        return if (!has(key) || isNull(key)) null else optDouble(key)
    }
}
