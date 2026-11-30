package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun ScreenColorPickerModal(onDismiss: () -> Unit) {
    var red by remember { mutableStateOf(54f) }
    var green by remember { mutableStateOf(125f) }
    var blue by remember { mutableStateOf(215f) }

    val currentColor = Color(red.toInt(), green.toInt(), blue.toInt())
    val hexCode = String.format("#%02X%02X%02X", red.toInt(), green.toInt(), blue.toInt())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.color_picker))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(currentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = hexCode,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (red * 0.299 + green * 0.587 + blue * 0.114 > 150) Color.Black else Color.White
                    )
                }

                Text(appStringFormat(R.string.color_red_fmt, red.toInt()))
                Slider(value = red, onValueChange = { red = it }, valueRange = 0f..255f)

                Text(appStringFormat(R.string.color_green_fmt, green.toInt()))
                Slider(value = green, onValueChange = { green = it }, valueRange = 0f..255f)

                Text(appStringFormat(R.string.color_blue_fmt, blue.toInt()))
                Slider(value = blue, onValueChange = { blue = it }, valueRange = 0f..255f)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.copy_and_close))
            }
        }
    )
}
