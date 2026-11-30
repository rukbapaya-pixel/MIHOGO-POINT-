package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountStatus
import com.example.data.local.StaffRole
import com.example.data.repository.ActiveUserSession
import com.example.ui.theme.CustomerCreamBackground
import com.example.ui.theme.CustomerGoldenAmber
import com.example.ui.theme.CustomerPrimaryOrange
import com.example.ui.theme.MihogoCustomerTheme
import com.example.ui.theme.MihogoOperationsTheme
import com.example.ui.theme.OpsExpenseRed
import com.example.ui.theme.OpsPendingAmber
import com.example.ui.theme.OpsSlateNavy

@Composable
fun SplashScreen() {
    MihogoCustomerTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CustomerPrimaryOrange, CustomerGoldenAmber, CustomerCreamBackground)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mihogo_launcher_icon),
                    contentDescription = "Mihogo Point Logo",
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(28.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Mihogo Point",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Crispy Fried Cassava • Fresh Kachumbari • Avocado Juice",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(28.dp))
                CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
            }
        }
    }
}

private enum class AuthPortal { CUSTOMER, OPERATIONS }
private enum class AuthMode { LOGIN, REGISTER }

@Composable
fun AuthGatewayScreen(
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onLogin: (phone: String, password: String) -> Unit,
    onRegisterCustomer: (name: String, phone: String, address: String, directions: String, password: String) -> Unit,
    onRegisterStaff: (name: String, phone: String, staffRole: StaffRole, password: String) -> Unit
) {
    var portal by remember { mutableStateOf(AuthPortal.CUSTOMER) }
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }

    val content: @Composable () -> Unit = {
        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(feedbackMessage) {
            if (feedbackMessage != null) {
                snackbarHostState.showSnackbar(feedbackMessage)
                onClearFeedback()
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                    // Portal Switcher
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = portal == AuthPortal.CUSTOMER,
                            onClick = { portal = AuthPortal.CUSTOMER },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            icon = { Icon(Icons.Filled.Fastfood, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("portal_customer_tab")
                        ) {
                            Text("Order Food")
                        }
                        SegmentedButton(
                            selected = portal == AuthPortal.OPERATIONS,
                            onClick = { portal = AuthPortal.OPERATIONS },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("portal_operations_tab")
                        ) {
                            Text("Staff & Admin")
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (portal == AuthPortal.CUSTOMER) {
                        CustomerAuthHeader()
                    } else {
                        OperationsAuthHeader()
                    }

                    Spacer(Modifier.height(16.dp))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        mode == AuthMode.LOGIN && portal == AuthPortal.CUSTOMER -> "Customer Sign In"
                                        mode == AuthMode.REGISTER && portal == AuthPortal.CUSTOMER -> "Create Customer Account"
                                        mode == AuthMode.LOGIN -> "Operations Sign In"
                                        else -> "Staff Registration"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = {
                                        mode = if (mode == AuthMode.LOGIN) AuthMode.REGISTER else AuthMode.LOGIN
                                    },
                                    modifier = Modifier.testTag("toggle_auth_mode_button")
                                ) {
                                    Text(if (mode == AuthMode.LOGIN) "Register" else "Sign In")
                                }
                            }

                            var phone by remember { mutableStateOf("") }
                            var password by remember { mutableStateOf("") }
                            var passwordVisible by remember { mutableStateOf(false) }
                            var fullName by remember { mutableStateOf("") }
                            var address by remember { mutableStateOf("") }
                            var directions by remember { mutableStateOf("") }
                            var selectedStaffRole by remember { mutableStateOf(StaffRole.RIDER_DELIVERY) }

                            if (mode == AuthMode.REGISTER) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("register_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone Number (+2557... or 07...)") },
                                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_phone_input")
                            )

                            if (mode == AuthMode.REGISTER && portal == AuthPortal.CUSTOMER) {
                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = { Text("Delivery Address (e.g. Sinza Mori, Dar)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("register_address_input")
                                )
                                OutlinedTextField(
                                    value = directions,
                                    onValueChange = { directions = it },
                                    label = { Text("Landmark / Directions (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (mode == AuthMode.REGISTER && portal == AuthPortal.OPERATIONS) {
                                Text(
                                    text = "Select Staff Role",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StaffRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = selectedStaffRole == role,
                                            onClick = { selectedStaffRole = role },
                                            label = { Text(role.label) },
                                            leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            modifier = Modifier.testTag("staff_role_chip_${role.name}")
                                        )
                                    }
                                }
                                Text(
                                    text = "Note: New staff accounts require Admin Payar's approval before accessing operations.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OpsPendingAmber
                                )
                            }

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = {
                                    Text(
                                        if (mode == AuthMode.REGISTER) "Create Password (8+ chars, letter & number)"
                                        else "Password"
                                    )
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                            )

                            Spacer(Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    when {
                                        mode == AuthMode.LOGIN -> onLogin(phone, password)
                                        portal == AuthPortal.CUSTOMER -> onRegisterCustomer(fullName, phone, address, directions, password)
                                        else -> onRegisterStaff(fullName, phone, selectedStaffRole, password)
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auth_submit_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        when {
                                            mode == AuthMode.LOGIN -> "Sign In"
                                            portal == AuthPortal.CUSTOMER -> "Create Account & Order"
                                            else -> "Submit Staff Application"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (portal == AuthPortal.CUSTOMER) {
                            "Supports Tanzanian phone formats: +2557XXXXXXXX or 07XXXXXXXX"
                        } else {
                            "Admin Payar & approved Staff/Riders log in here using their registered phone number."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (portal == AuthPortal.CUSTOMER) {
        MihogoCustomerTheme(content = content)
    } else {
        MihogoOperationsTheme(content = content)
    }
}

@Composable
private fun CustomerAuthHeader() {
    Card(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.height(150.dp).fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_mihogo),
                contentDescription = "Mihogo Point fresh fried cassava",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Mihogo Point",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Crispy fried cassava & fresh avocado juice delivered hot",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun OperationsAuthHeader() {
    Surface(
        color = OpsSlateNavy,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = "Mihogo Point Operations",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Admin Control • Kitchen • Rider Dispatch • Ledger",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
fun PendingOrBlockedStaffScreen(
    session: ActiveUserSession,
    onLogout: () -> Unit
) {
    MihogoOperationsTheme {
        val status = session.user.accountStatus
        val accent = if (status == AccountStatus.PENDING) OpsPendingAmber else OpsExpenseRed
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HourglassTop,
                            contentDescription = "Account Status",
                            tint = accent,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = when (status) {
                                AccountStatus.PENDING -> "Approval Pending"
                                AccountStatus.SUSPENDED -> "Account Suspended"
                                AccountStatus.REJECTED -> "Application Declined"
                                AccountStatus.ACTIVE -> "Active"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hello ${session.user.fullName} (${session.staffProfile?.staffRole?.label ?: "Staff"}).\n" +
                                when (status) {
                                    AccountStatus.PENDING -> "Your staff account (${session.user.phoneNormalized}) is waiting for Payar (Admin) to approve your access. Operational screens and financial data are locked until approved."
                                    AccountStatus.SUSPENDED -> "Your access has been temporarily suspended by Admin Payar. Please contact management."
                                    else -> "Your staff application was not approved."
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pending_staff_logout_button")
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }
}
