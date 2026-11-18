package com.example.apptcc.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.ComicNeeFontFamily
import com.example.apptcc.ui.theme.GameColors

@Composable
fun CindyCompanionCard(
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activity: CindyActivity = CindyActivity.IDLE
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = GameColors.Lilac,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CindyAvatar(
                    emotion = CindyEmotion.HAPPY,
                    activity = activity,
                    size = 64.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Cindy",
                        color = GameColors.PurpleDepth,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "Sua amiga de aventuras",
                        color = GameColors.Muted,
                        fontFamily = ComicNeeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Text(
                text = "Quer uma dica para aprender brincando? A Cindy pensa junto com você!",
                color = GameColors.Ink,
                fontFamily = ComicNeeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 20.sp
            )

            Button(
                onClick = onAsk,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameColors.Purple,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Pedir uma dica",
                    modifier = Modifier.padding(start = 8.dp),
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        }
    }
}
