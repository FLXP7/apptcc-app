package com.example.apptcc.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoCindyAccent
import com.example.apptcc.ui.theme.LudikoCindyBorder
import com.example.apptcc.ui.theme.LudikoCindyInk
import com.example.apptcc.ui.theme.LudikoCindySurface
import com.example.apptcc.ui.theme.LudikoCindySurfaceEnd
import com.example.apptcc.ui.theme.LudikoCindyTitle
import com.example.apptcc.ui.theme.LudikoDisabledSurface
import com.example.apptcc.ui.theme.LudikoElevation
import com.example.apptcc.ui.theme.LudikoInkSecondary
import com.example.apptcc.ui.theme.LudikoPlumMuted
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoSurface

@Composable
fun CindyCompanionCard(
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activity: CindyActivity = CindyActivity.IDLE
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = LudikoCindySurface,
        border = BorderStroke(LudikoBorders.Tactile, LudikoCindyBorder),
        shadowElevation = LudikoElevation.Card,
        shape = RoundedCornerShape(LudikoRadius.Hero)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(LudikoCindySurface, LudikoCindySurfaceEnd)))
                .padding(18.dp),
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
                        color = LudikoCindyTitle,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp
                    )
                    Text(
                        text = "Sua amiga de aventuras",
                        color = LudikoPlumMuted,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            Text(
                text = "Quer uma dica para aprender brincando? A Cindy pensa junto com você!",
                color = LudikoCindyInk,
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp
            )

            Button(
                onClick = onAsk,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(LudikoRadius.Input),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LudikoCindyAccent,
                    contentColor = LudikoSurface,
                    disabledContainerColor = LudikoDisabledSurface,
                    disabledContentColor = LudikoInkSecondary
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
