package be.vinci.pfe.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import be.vinci.pfe.R
import be.vinci.pfe.model.states.LoginState
import be.vinci.pfe.ui.components.NoInternetAndNoUserCard
import androidx.compose.ui.platform.LocalContext
import be.vinci.pfe.worker.EmployeeLeavesPollingScheduler
import androidx.compose.ui.platform.LocalContext
import be.vinci.pfe.ui.components.NoInternetAndNoUserCard
import be.vinci.pfe.worker.ManagerRequestsPollingScheduler

// Palette locale
private val PrimaryRed = Color(0xFFC9372E)
private val LightCream = Color(0xFFFDFAF3)

private val TextDark = Color(0xFF111827)
private val TextLight = Color(0xFF9CA3AF)
private val BorderGray = Color(0xFFE5E7EB)

@Composable
fun LoginScreen(
    state: LoginState,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onLoginClicked: () -> Unit,
    navController: NavHostController
) {
    val context = LocalContext.current

    LaunchedEffect(state.hasActiveSession) {
        if (state.hasActiveSession) navController.navigate("home")
    }
    // Juste pour l’affichage (toggle oeil), pas dans le state global
    var passwordVisible by remember { mutableStateOf(false) }
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { contentVisible = true }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) {

            // demarre le polling toute les 10 secondes
            EmployeeLeavesPollingScheduler.scheduleNext(context, delaySeconds = 10L)

            if (state.isManager) {
                ManagerRequestsPollingScheduler.scheduleNext(context, delaySeconds = 10L)
            }

            // navigue vers Home
            navController.navigate("home") {
                popUpTo("login") { inclusive = true }
            }
        }
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (state.isLoading) 0.96f else 1f,
        animationSpec = tween(150),
        label = "buttonScale"
    )

    val buttonAlpha by animateFloatAsState(
        targetValue = if (state.isLoading) 0.7f else 1f,
        animationSpec = tween(150),
        label = "buttonAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        PrimaryRed,
                        PrimaryRed.copy(alpha = 0.9f),
                        LightCream
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // ------------------- LOGO + TITRES -------------------
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "LOGO",
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 13.sp
                    )
                }

                Text(
                    text = "Gestion de Congés",
                    fontSize = 22.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Connectez-vous à votre compte",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Si user n'a pas internet et n'a pas de user dans les prefs
            if(!state.hasActiveSession && !state.isOnline) {
                NoInternetAndNoUserCard()
                Box(
                    modifier = Modifier.fillMaxHeight(0.6f)
                )
                return
            }

            // ---------- CARTE FORMULAIRE ----------
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(400)) +
                        slideInVertically(
                            initialOffsetY = { it / 6 },
                            animationSpec = tween(400)
                        )
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {

                        // ------------------- Email -------------------
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Email",
                                fontSize = 16.sp,
                                color = TextDark
                            )

                            OutlinedTextField(
                                value = state.email,
                                onValueChange = onEmailChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                placeholder = {
                                    Text(
                                        "your.email@entreprise.com",
                                        fontSize = 14.sp,
                                        color = TextLight
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Email,
                                        contentDescription = "Icône email",
                                        tint = TextLight
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = TextDark,
                                    unfocusedTextColor = TextDark,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedIndicatorColor = PrimaryRed,
                                    unfocusedIndicatorColor = BorderGray,
                                    cursorColor = PrimaryRed
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        // ------------------- Mot de passe -------------------
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Password",
                                fontSize = 16.sp,
                                color = TextDark
                            )

                            OutlinedTextField(
                                value = state.password,
                                onValueChange = onPasswordChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                placeholder = {
                                    Text(
                                        "••••••••",
                                        fontSize = 14.sp,
                                        color = TextLight
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = "Icône cadenas",
                                        tint = TextLight
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Show / hide password",
                                        tint = TextLight,
                                        modifier = Modifier.clickable {
                                            passwordVisible = !passwordVisible
                                        }
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = TextDark,
                                    unfocusedTextColor = TextDark,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedIndicatorColor = PrimaryRed,
                                    unfocusedIndicatorColor = BorderGray,
                                    cursorColor = PrimaryRed
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        // ------------------- Message d’erreur -------------------
                        state.errorMessage?.let {
                            Text(
                                text = it,
                                color = PrimaryRed,
                                fontSize = 13.sp
                            )
                        }

                        // ------------------- BOUTON -------------------
                        Button(
                            onClick = onLoginClicked,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .graphicsLayer {
                                    scaleX = buttonScale
                                    scaleY = buttonScale
                                    alpha = buttonAlpha
                                },
                            enabled = !state.isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryRed,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(8.dp)
                        ) {
                            if (state.isLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Text("Connecting...", fontSize = 16.sp)
                                }
                            } else {
                                Text("Sign in", fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ---------- Footer ----------
            Text(
                text = "© 2025 Leave Management. All rights reserved.",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
