package com.example.logingithub.stats

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.logingithub.GitHubStats
import kotlinx.coroutines.delay

@Composable
fun StatsScreen(
    stats: GitHubStats?,
    isLoading: Boolean,
    errorMessage: String?,
    secondsRemaining: Int,
    onExit: () -> Unit
) {
    val azul = Color(0xFF355CE7)
    val fondo = Color(0xFFF3F6FC)
    val texto = Color(0xFF152443)

    // Cuenta regresiva formateada mm:ss
    val minutes = secondsRemaining / 60
    val seconds = secondsRemaining % 60
    val timeText = "%02d:%02d".format(minutes, seconds)

    Scaffold(containerColor = fondo) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))

            // Barra superior: cuenta regresiva + botón salir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⏱ $timeText",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = azul
                )
                TextButton(onClick = onExit) {
                    Text("Salir", color = Color(0xFFC03945))
                }
            }

            Spacer(Modifier.height(16.dp))

            when {
                isLoading -> {
                    CircularProgressIndicator(color = azul)
                    Spacer(Modifier.height(12.dp))
                    Text("Cargando estadísticas…", color = Color.Gray)
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFC03945),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onExit,
                        colors = ButtonDefaults.buttonColors(containerColor = azul)
                    ) {
                        Text("Volver al menú")
                    }
                }

                stats != null -> {
                    // Tarjeta de perfil
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (stats.avatarUrl != null) {
                                AsyncImage(
                                    model = stats.avatarUrl,
                                    contentDescription = "Avatar de ${stats.login}",
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.height(14.dp))
                            }

                            Text(
                                text = stats.name ?: stats.login,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = texto
                            )

                            Text(
                                text = "@${stats.login}",
                                fontSize = 14.sp,
                                color = azul
                            )

                            if (stats.bio != null) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stats.bio,
                                    fontSize = 14.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Tres tarjetas de estadísticas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = stats.publicRepos.toString(),
                            label = "Repositorios"
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = stats.followers.toString(),
                            label = "Seguidores"
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = stats.following.toString(),
                            label = "Siguiendo"
                        )
                    }

                    Spacer(Modifier.height(30.dp))

                    Text(
                        text = "El acceso se bloqueará automáticamente al terminar el tiempo.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF355CE7)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}