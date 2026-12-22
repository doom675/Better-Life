package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.prefs.ThemeMode
import com.example.ui.BetterLifeRoot
import com.example.ui.MainViewModel
import com.example.ui.screens.fitness.FitnessViewModel
import com.example.ui.screens.life.LifeViewModel
import com.example.ui.screens.planner.PlannerViewModel
import com.example.ui.screens.study.StudyViewModel
import com.example.ui.theme.BetterLifeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as BetterLifeApp

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(
                    repository = app.repository,
                    preferencesRepository = app.preferencesRepository,
                    plannerRepository = app.plannerRepository,
                    studyRepository = app.studyRepository,
                    lifeRepository = app.lifeRepository,
                )
            )
            val studyViewModel: StudyViewModel = viewModel(
                factory = StudyViewModel.Factory(
                    studyRepository = app.studyRepository,
                    preferencesRepository = app.preferencesRepository,
                )
            )
            val fitnessViewModel: FitnessViewModel = viewModel(
                factory = FitnessViewModel.Factory(
                    fitnessRepository = app.fitnessRepository,
                )
            )
            val plannerViewModel: PlannerViewModel = viewModel(
                factory = PlannerViewModel.Factory(
                    plannerRepository = app.plannerRepository,
                )
            )
            val lifeViewModel: LifeViewModel = viewModel(
                factory = LifeViewModel.Factory(
                    lifeRepository = app.lifeRepository,
                    preferencesRepository = app.preferencesRepository,
                )
            )
            val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
            val isDark = preferences.themeMode == ThemeMode.DARK

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }

            BetterLifeTheme(darkTheme = isDark) {
                BetterLifeRoot(
                    viewModel = mainViewModel,
                    studyViewModel = studyViewModel,
                    fitnessViewModel = fitnessViewModel,
                    plannerViewModel = plannerViewModel,
                    lifeViewModel = lifeViewModel,
                )
            }
        }
    }
}
