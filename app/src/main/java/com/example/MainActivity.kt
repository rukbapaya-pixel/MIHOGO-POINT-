package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.AdminAppShell
import com.example.ui.navigation.CustomerAppShell
import com.example.ui.navigation.StaffAppShell
import com.example.ui.screens.auth.AuthGatewayScreen
import com.example.ui.screens.auth.PendingOrBlockedStaffScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.viewmodel.SessionUiState
import com.example.ui.viewmodel.SessionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MihogoApplication).container

        setContent {
            val sessionVm: SessionViewModel = viewModel(
                factory = SessionViewModel.Factory(container.database, container.authRepository)
            )
            val sessionState by sessionVm.sessionState.collectAsStateWithLifecycle()
            val isBusy by sessionVm.isBusy.collectAsStateWithLifecycle()
            val feedback by sessionVm.feedbackMessage.collectAsStateWithLifecycle()

            when (val state = sessionState) {
                SessionUiState.SplashLoading -> SplashScreen()

                SessionUiState.Unauthenticated -> AuthGatewayScreen(
                    isBusy = isBusy,
                    feedbackMessage = feedback,
                    onClearFeedback = { sessionVm.clearFeedback() },
                    onLogin = { phone, password -> sessionVm.login(phone, password) },
                    onRegisterCustomer = { name, phone, addr, dir, pw ->
                        sessionVm.registerCustomer(name, phone, addr, dir, pw)
                    },
                    onRegisterStaff = { name, phone, role, pw ->
                        sessionVm.registerStaff(name, phone, role, pw)
                    }
                )

                is SessionUiState.PendingOrBlockedStaff -> PendingOrBlockedStaffScreen(
                    session = state.session,
                    onLogout = { sessionVm.logout(state.session.user.id) }
                )

                is SessionUiState.Customer -> CustomerAppShell(
                    session = state.session,
                    customerRepo = container.customerRepository,
                    sessionFeedback = feedback,
                    onClearSessionFeedback = { sessionVm.clearFeedback() },
                    onUpdateName = { sessionVm.updateProfileName(state.session.user.id, it) },
                    onChangePassword = { cur, next -> sessionVm.changePassword(state.session.user.id, cur, next) },
                    onLogout = { sessionVm.logout(state.session.user.id) }
                )

                is SessionUiState.StaffWorkspace -> StaffAppShell(
                    session = state.session,
                    opsRepo = container.operationsRepository,
                    customerRepo = container.customerRepository,
                    sessionFeedback = feedback,
                    onClearSessionFeedback = { sessionVm.clearFeedback() },
                    onChangePassword = { cur, next -> sessionVm.changePassword(state.session.user.id, cur, next) },
                    onLogout = { sessionVm.logout(state.session.user.id) }
                )

                is SessionUiState.Admin -> AdminAppShell(
                    session = state.session,
                    opsRepo = container.operationsRepository,
                    customerRepo = container.customerRepository,
                    sessionFeedback = feedback,
                    onClearSessionFeedback = { sessionVm.clearFeedback() },
                    onChangePassword = { cur, next -> sessionVm.changePassword(state.session.user.id, cur, next) },
                    onLogout = { sessionVm.logout(state.session.user.id) }
                )
            }
        }
    }
}
