package com.example.tudastar.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.painterResource
import com.example.tudastar.resources.Res
import com.example.tudastar.resources.splash_logo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A nyitókép színátmenete, az ikon menta és lila színeiből. */
private val SplashGradient = Brush.linearGradient(listOf(Color(0xFF91E4D0), Color(0xFFA48BE6), Color(0xFFB656DB)))

/** Nyitóképernyő: az alkalmazás képe enyhe felnagyítással, alatta a név és egy töltésjelző. */
@Composable
fun SplashContent() {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(if (appeared) 1f else 0.85f, tween(600), label = "splashScale")
    val alpha by animateFloatAsState(if (appeared) 1f else 0f, tween(500), label = "splashAlpha")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashGradient),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(alpha)) {
            Image(
                painter = painterResource(Res.drawable.splash_logo),
                contentDescription = "Tudástár v2",
                modifier = Modifier
                    .size(240.dp)
                    .scale(scale)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text("Tudástár v2", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text("Tanulj játékosan!", color = Color.White.copy(alpha = 0.9f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        }
    }
}
