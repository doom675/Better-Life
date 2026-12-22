package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.BetterLifeRepository
import com.example.data.repository.FitnessRepository
import com.example.data.repository.LifeRepository
import com.example.data.repository.PlannerRepository
import com.example.data.repository.StudyRepository
import com.example.notifications.NotificationChannels

class BetterLifeApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var repository: BetterLifeRepository
        private set
    lateinit var studyRepository: StudyRepository
        private set
    lateinit var fitnessRepository: FitnessRepository
        private set
    lateinit var plannerRepository: PlannerRepository
        private set
    lateinit var lifeRepository: LifeRepository
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        database = AppDatabase.getInstance(this)
        repository = BetterLifeRepository(database)
        studyRepository = StudyRepository(database.studyDao())
        fitnessRepository = FitnessRepository(database.fitnessDao())
        plannerRepository = PlannerRepository(database.plannerDao())
        lifeRepository = LifeRepository(database.lifeDao())
        preferencesRepository = UserPreferencesRepository(this)
    }
}
