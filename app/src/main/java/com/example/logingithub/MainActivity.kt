package com.example.logingithub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.logingithub.ads.RewardedInterstitialManager
import com.example.logingithub.stats.StatsScreen
import com.example.logingithub.ui.theme.LoginGitHubTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Azul = Color(0xFF355CE7)
private val Fondo = Color(0xFFF3F6FC)
private val Texto = Color(0xFF152443)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LoginGitHubTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val repository = remember { GitHubOAuthRepository() }

                var showSplash by remember { mutableStateOf(true) }
                var authenticatedUser by remember { mutableStateOf<GitHubUser?>(null) }
                var accessToken by remember { mutableStateOf<String?>(null) }
                var isLoading by remember { mutableStateOf(false) }
                var message by remember { mutableStateOf("") }
                var deviceCodeObj by remember { mutableStateOf<GitHubDeviceCode?>(null) }

                // ===== Estados del panel de estadísticas =====
                var showStatsIntro by remember { mutableStateOf(false) }
                var showStatsScreen by remember { mutableStateOf(false) }
                var statsData by remember { mutableStateOf<GitHubStats?>(null) }
                var statsLoading by remember { mutableStateOf(false) }
                var statsError by remember { mutableStateOf<String?>(null) }
                var statsSecondsLeft by remember { mutableStateOf(0) }
                var adLoading by remember { mutableStateOf(false) }

                val adManager = remember { RewardedInterstitialManager(context) }

                // Inicializar AdMob una sola vez
                LaunchedEffect(Unit) {
                    adManager.initialize()
                }

                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 500),
                    label = "SplashTransition",
                ) { isShowingSplash ->
                    if (isShowingSplash) {
                        SplashScreen(
                            onSplashFinished = {
                                showSplash = false
                            }
                        )
                    } else if (authenticatedUser == null) {
                        LoginScreen(
                            isLoading = isLoading,
                            message = message,
                            userCode = deviceCodeObj?.userCode,
                            onGitHubClick = {
                                if (!isLoading) {
                                    scope.launch {
                                        isLoading = true
                                        message = "Solicitando código de autorización..."

                                        try {
                                            val device = repository.requestDeviceCode()
                                            deviceCodeObj = device

                                            val clipboard = context.getSystemService(
                                                ClipboardManager::class.java
                                            )
                                            clipboard?.setPrimaryClip(
                                                ClipData.newPlainText(
                                                    "Código de autorización de GitHub",
                                                    device.userCode
                                                )
                                            )

                                            message = "Código ${device.userCode} copiado. Abriendo GitHub..."

                                            val urlConCodigo = "https://github.com/login/device?user_code=${device.userCode}"

                                            val customTabsIntent = CustomTabsIntent.Builder().build()
                                            customTabsIntent.launchUrl(context, Uri.parse(urlConCodigo))

                                            val token = repository.pollForAccessToken(device)
                                            val user = repository.getAuthenticatedUser(token)

                                            accessToken = token
                                            authenticatedUser = user
                                            message = ""
                                            deviceCodeObj = null

                                        } catch (e: kotlinx.coroutines.CancellationException) {
                                            // Cancelación limpia
                                        } catch (e: Exception) {
                                            var causa: Throwable? = e
                                            var falloDns = false
                                            while (causa != null) {
                                                if (causa is java.net.UnknownHostException) {
                                                    falloDns = true
                                                    break
                                                }
                                                causa = causa.cause
                                            }
                                            message = if (falloDns) {
                                                "Error: Android no puede encontrar github.com. Verifica que el teléfono o emulador tenga Internet; si la red sí funciona, desactiva temporalmente el DNS privado/VPN y vuelve a intentar."
                                            } else {
                                                "Error: " + (e.message ?: "Ocurrió un problema de conexión.")
                                            }
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }
                            },
                            onOpenVerification = {
                                deviceCodeObj?.let { device ->
                                    val urlConCodigo = "https://github.com/login/device?user_code=${device.userCode}"
                                    val customTabsIntent = CustomTabsIntent.Builder().build()
                                    customTabsIntent.launchUrl(context, Uri.parse(urlConCodigo))
                                }
                            }
                        )
                    } else {
                        MenuPrincipal(
                            nombreUsuario = authenticatedUser?.name
                                ?.takeIf { it.isNotBlank() }
                                ?: authenticatedUser?.login
                                ?: "usuario",
                            abrirAcercaDe = {
                                startActivity(Intent(this@MainActivity, AcercaDeActivity::class.java))
                            },
                            cerrarSesion = {
                                accessToken = null
                                authenticatedUser = null
                                deviceCodeObj = null
                                message = ""
                                showStatsScreen = false
                                statsData = null
                                adManager.clear()
                            },
                            onUnlockStats = {
                                showStatsIntro = true
                            }
                        )
                    }
                }

                // ===== Diálogo de introducción al anuncio =====
                if (showStatsIntro) {
                    AlertDialog(
                        onDismissRequest = { showStatsIntro = false },
                        title = { Text("Estadísticas de GitHub") },
                        text = {
                            Text(
                                "Puedes consultar las estadísticas de tu cuenta " +
                                        "de GitHub durante 5 minutos viendo un video " +
                                        "publicitario. ¿Deseas ver el anuncio ahora?"
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showStatsIntro = false
                                    scope.launch {
                                        adLoading = true
                                        val loaded = adManager.loadAd()
                                        adLoading = false

                                        if (loaded) {
                                            val activity = context as? android.app.Activity
                                            if (activity != null) {
                                                val shown = adManager.showAd(
                                                    activity = activity,
                                                    onRewardEarned = {
                                                        // ⚠️ IMPORTANTE: AQUÍ PONEMOS LOS 10 SEGUNDOS
                                                        statsSecondsLeft = 10
                                                        showStatsScreen = true
                                                        statsLoading = true
                                                        statsError = null
                                                        statsData = null

                                                        scope.launch {
                                                            val token = accessToken
                                                            if (token == null) {
                                                                statsError = "Sesión no válida. Vuelve a iniciar sesión."
                                                                statsLoading = false
                                                                return@launch
                                                            }
                                                            try {
                                                                statsData = repository.getGitHubStats(token)
                                                                statsLoading = false
                                                            } catch (e: Exception) {
                                                                statsError = e.message
                                                                    ?: "No se pudieron cargar las estadísticas."
                                                                statsLoading = false
                                                            }
                                                        }
                                                    },
                                                    onDismissed = { }
                                                )
                                                if (!shown) {
                                                    message = "No se pudo mostrar el anuncio. Intenta de nuevo."
                                                }
                                            }
                                        } else {
                                            message = "No hay anuncios disponibles ahora. Intenta más tarde."
                                        }
                                    }
                                }
                            ) {
                                Text("Ver anuncio")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showStatsIntro = false }) {
                                Text("Omitir")
                            }
                        }
                    )
                }
                // ===== Pantalla de estadísticas con cuenta regresiva =====
                if (showStatsScreen) {

                    // UN SOLO efecto que corre de principio a fin sin reiniciarse.
                    // La key es `showStatsScreen`, que no cambia mientras está abierta.
                    LaunchedEffect(showStatsScreen) {
                        // Bucle: espera 1 seg, decrementa. Sale cuando llega a 0.
                        while (statsSecondsLeft > 0) {
                            delay(1000L)
                            statsSecondsLeft -= 1
                        }
                        // Al salir del while, statsSecondsLeft == 0
                        // Cerramos la pantalla automáticamente
                        showStatsScreen = false
                        statsData = null
                        statsError = null
                        statsLoading = false
                        statsSecondsLeft = 0
                        // Precargar siguiente anuncio
                        adManager.loadAd()
                    }

                    StatsScreen(
                        stats = statsData,
                        isLoading = statsLoading,
                        errorMessage = statsError,
                        secondsRemaining = statsSecondsLeft,
                        onExit = {
                            showStatsScreen = false
                            statsSecondsLeft = 0
                            statsData = null
                            statsError = null
                            statsLoading = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MenuPrincipal(
    nombreUsuario: String,
    abrirAcercaDe: () -> Unit,
    cerrarSesion: () -> Unit,
    onUnlockStats: () -> Unit
) {
    var mostrarDialogo by remember {
        mutableStateOf(false)
    }

    Scaffold(
        containerColor = Fondo
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "LoginGitHub",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = Texto
            )

            Spacer(modifier = Modifier.height(55.dp))

            Text(
                text = "MENÚ PRINCIPAL",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Azul
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "¡Bienvenido!",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Texto
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = nombreUsuario,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Azul,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Nos alegra tenerte aquí. Explora las opciones disponibles.",
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = Color(0xFF71809B)
            )

            Spacer(modifier = Modifier.height(30.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Azul
                )
            ) {
                Column(
                    modifier = Modifier.padding(25.dp)
                ) {
                    Text(
                        text = "✦",
                        fontSize = 30.sp,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Todo listo para comenzar",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Accede a las funciones y conoce más sobre nuestra aplicación.",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = Color(0xFFE1E8FF)
                    )
                }
            }

            Spacer(modifier = Modifier.height(35.dp))

            Text(
                text = "Opciones",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Texto
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ⭐ Nueva opción: desbloquear estadísticas con anuncio
            OpcionMenu(
                titulo = "Desbloquear estadísticas",
                descripcion = "Ve un anuncio y accede 5 minutos",
                simbolo = "📊",
                colorFondo = Color.White,
                colorTexto = Texto,
                alPresionar = onUnlockStats
            )

            Spacer(modifier = Modifier.height(14.dp))

            OpcionMenu(
                titulo = "Acerca de",
                descripcion = "Información de la aplicación",
                simbolo = "ⓘ",
                colorFondo = Color.White,
                colorTexto = Texto,
                alPresionar = abrirAcercaDe
            )

            Spacer(modifier = Modifier.height(14.dp))

            OpcionMenu(
                titulo = "Cerrar sesión",
                descripcion = "Salir de tu cuenta",
                simbolo = "↪",
                colorFondo = Color(0xFFFFEEEE),
                colorTexto = Color(0xFFC03945),
                alPresionar = {
                    mostrarDialogo = true
                }
            )

            Spacer(modifier = Modifier.height(55.dp))

            Text(
                text = "LoginGitHub · Versión 1.0",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = {
                mostrarDialogo = false
            },
            title = {
                Text("Cerrar sesión")
            },
            text = {
                Text(
                    "¿Estás seguro de que deseas salir de tu cuenta?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarDialogo = false
                        cerrarSesion()
                    }
                ) {
                    Text(
                        text = "Cerrar sesión",
                        color = Color(0xFFC03945)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarDialogo = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun OpcionMenu(
    titulo: String,
    descripcion: String,
    simbolo: String,
    colorFondo: Color,
    colorTexto: Color,
    alPresionar: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { alPresionar() },
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorFondo
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(19.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = simbolo,
                fontSize = 27.sp,
                color = colorTexto
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = titulo,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorTexto
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = descripcion,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Text(
                text = "›",
                fontSize = 27.sp,
                color = colorTexto
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MenuPreview() {
    LoginGitHubTheme {
        MenuPrincipal(
            nombreUsuario = "Usuario",
            abrirAcercaDe = {},
            cerrarSesion = {},
            onUnlockStats = {}
        )
    }
}