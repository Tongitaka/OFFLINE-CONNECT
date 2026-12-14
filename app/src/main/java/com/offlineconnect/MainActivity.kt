package com.offlineconnect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkBlue = Color(0xFF101C35)
private val CardBlue = Color(0xFF1C2C4D)
private val Green = Color(0xFF20C997)
private val White = Color(0xFFFFFFFF)
private val Grey = Color(0xFFB8C4D9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                HomeScreen()
            }
        }
    }
}

@Composable
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBlue)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(35.dp))

        Text(
            text = "◎",
            fontSize = 65.sp,
            color = Green,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "OFFLINE CONNECT",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = White
        )

        Text(
            text = "Mifandray tsy mila Internet",
            fontSize = 14.sp,
            color = Grey
        )

        Spacer(modifier = Modifier.height(30.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardBlue
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("●", color = Green, fontSize = 20.sp)

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        "Connexion locale",
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Miandry fitaovana akaiky...",
                        color = Grey,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(25.dp))

        FeatureButton("💬", "CHAT", "Hafatra tsy mila Internet")
        FeatureButton("📞", "APPEL AUDIO", "Antso an-peo")
        FeatureButton("📹", "APPEL VIDÉO", "Antso an-tsary")
        FeatureButton("🌐", "MESH NETWORK", "Tambajotra mampifandray fitaovana")

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "OFFLINE CONNECT • VERSION 1.0.0",
            color = Grey,
            fontSize = 11.sp
        )
    }
}

@Composable
fun FeatureButton(
    emoji: String,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardBlue
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(emoji, fontSize = 27.sp)

            Spacer(modifier = Modifier.width(15.dp))

            Column {
                Text(
                    title,
                    color = White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    description,
                    color = Grey,
                    fontSize = 12.sp
                )
            }
        }
    }
}
