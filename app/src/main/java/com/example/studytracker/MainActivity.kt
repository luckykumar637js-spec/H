package com.example.studytracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studytracker.ui.StudyHomeScreen
import com.example.studytracker.ui.StudyViewModel
import com.example.studytracker.ui.theme.StudyTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyTrackerTheme {
                val studyViewModel: StudyViewModel = viewModel()
                val uiState by studyViewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { /* Graceful handling: reminders display when permitted */ },
                )

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            studyViewModel.onAppResumed()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                StudyHomeScreen(
                    state = uiState,
                    onOpenPwDialog = studyViewModel::openPwDialog,
                    onOpenAddTopicDialog = studyViewModel::openAddTopicDialog,
                    onToggleRevision = studyViewModel::toggleRevisionDone,
                    onStartTimer = studyViewModel::startTimer,
                    onDeleteTopic = studyViewModel::deleteTopic,
                    onDismissPwDialog = studyViewModel::dismissPwDialog,
                    onSavePwMinutes = studyViewModel::savePwMinutes,
                    onDismissAddTopicDialog = studyViewModel::dismissAddTopicDialog,
                    onAddTopic = studyViewModel::addTopic,
                    onStopTimer = studyViewModel::stopTimer,
                    onCompleteTimer = studyViewModel::completeTimer,
                )
            }
        }
    }
}
