package com.example.tudastar.ui.screens

import com.example.tudastar.ui.theme.OnLightContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.example.tudastar.LocalAppSession
import com.example.tudastar.platform.rememberImageSharer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudastar.logic.CertificateData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificateScreen(
    certificate: CertificateData,
    onBack: () -> Unit
) {
    val platform = LocalAppSession.current.platform
    val shareImage = rememberImageSharer()
    val scope = rememberCoroutineScope()
    val certificateLayer = rememberGraphicsLayer()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📜 Dicsérő Oklevél", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // OKLEVÉL KÁRTYA (Arany keretes díszlap)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    // Az oklevél képét egy grafikus rétegbe is rögzítjük a megosztáshoz
                    .drawWithContent {
                        certificateLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(certificateLayer)
                    }
                    .border(4.dp, Color(0xFFD4AF37), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF8), contentColor = OnLightContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(certificate.badgeIcon, fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = certificate.title,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF8B6508),
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = certificate.subtitle,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Ezennel igazoljuk, hogy",
                            fontSize = 14.sp,
                            color = Color(0xFF555555)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = certificate.childName,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF5B3E96),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = certificate.achievementText,
                            fontSize = 13.sp,
                            color = Color(0xFF333333),
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    // Statisztikák doboza
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF9F5EB))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("⭐ Csillagok", fontSize = 11.sp, color = Color.Gray)
                            Text("${certificate.stars}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFFD4AF37))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📖 Kártyák", fontSize = 11.sp, color = Color.Gray)
                            Text("${certificate.cardsRead}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🎯 Kvízek", fontSize = 11.sp, color = Color.Gray)
                            Text("${certificate.quizzesCompleted}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    // Dátum és pecsét
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Kelt: ${certificate.dateString}",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Tudástár Mester", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B6508))
                            Text("Hivatalos Elismerés", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    scope.launch {
                        try {
                            val bitmap = certificateLayer.toImageBitmap()
                            shareImage(bitmap, "dicsero_oklevel.png", "Dicsérő oklevél – ${certificate.childName}")
                        } catch (e: Exception) {
                            platform.toast("Az oklevél megosztása nem sikerült.")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Oklevél megosztása vagy mentése", fontWeight = FontWeight.Bold)
            }
        }
    }
}
