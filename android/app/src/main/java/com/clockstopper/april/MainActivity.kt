package com.clockstopper.april

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Void = Color(0xFF080706)
private val Ember = Color(0xFFFF5A00)
private val Flame = Color(0xFFFF8A24)
private val Smoke = Color(0xFF17110E)
private val Ash = Color(0xFFB7A69B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AprilHome() }
    }
}

@Composable
private fun AprilHome() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Void) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1B0B04), Void, Color(0xFF050505))
                        )
                    )
                    .padding(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("APRIL", color = Flame, fontSize = 25.sp, fontWeight = FontWeight.Black)
                        Text("PRIVATE WORKSHOP", color = Ash, fontSize = 10.sp, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WE DO NOT FORGIVE.", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("WE DO NOT FORGET.", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("EXPECT US.", color = Ember, fontSize = 25.sp, fontWeight = FontWeight.Black)
                        Text("Your ideas. Your tools. Your territory.", color = Ash, fontSize = 13.sp)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Smoke, RoundedCornerShape(18.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("WORKSPACE", color = Flame, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Your next build starts here.", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("Create a project, open your files, or continue where you left off.", color = Ash, fontSize = 13.sp)
                        Button(
                            onClick = { },
                            colors = ButtonDefaults.buttonColors(containerColor = Ember),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("OPEN WORKSPACE", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("BUILD", color = Flame, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    listOf("Apps & APKs", "Websites", "Python projects", "AI assistants", "3D studio").forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Smoke, RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item, color = Color.White, fontSize = 15.sp)
                            Spacer(Modifier.weight(1f))
                            Text("›", color = Ember, fontSize = 24.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("APRIL // OWNER-CONTROLLED", color = Ash, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
            }
        }
    }
}
