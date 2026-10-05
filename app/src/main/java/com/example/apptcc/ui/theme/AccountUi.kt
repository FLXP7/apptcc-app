package com.example.apptcc.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.example.apptcc.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val AccountColors = lightColorScheme(
    primary = Color(0xFF527786), onPrimary = Color.White,
    primaryContainer = AzulSecundario, onPrimaryContainer = Gray,
    secondary = Color(0xFF79608B), secondaryContainer = RoxoPrincipal,
    background = White, surface = White,
    onSurface = Color(0xFF2D3748), onSurfaceVariant = Gray,
    outline = AzulTexto, outlineVariant = AzulSecundario, error = Color(0xFFAC3434)
)

@Composable
fun AccountLayout(title: String, subtitle: String, onBack: (() -> Unit)?, step: Int? = null,
                  busy: Boolean = false, compactHeader: Boolean = false, banner: Int? = null,
                  panelColor: Color = Color.White, headerColor: Color = Color.White,
                  content: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(colorScheme = AccountColors) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(Modifier.fillMaxWidth().background(headerColor, RoundedCornerShape(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) IconButton(onClick = onBack, enabled = !busy) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
                if (compactHeader) {
                    Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    if (onBack != null) Spacer(Modifier.width(48.dp))
                } else {
                    Image(painterResource(R.drawable.titulo), "Ludiko", Modifier.weight(1f).height(90.dp), contentScale = ContentScale.Fit)
                    if (onBack != null) Spacer(Modifier.width(48.dp))
                }
            }
            if (step != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Seus dados", "Sua senha", "A criança").forEachIndexed { index, label ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth().height(4.dp).background(
                            if (index < step) MaterialTheme.colorScheme.primary else Color(0xFFE0E5E3), RoundedCornerShape(2.dp)))
                        Text(label, fontSize = 11.sp, fontWeight = if (index + 1 == step) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            if (banner != null) Image(painterResource(banner), null, Modifier.fillMaxWidth().heightIn(max = 140.dp).clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.FillWidth)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!compactHeader) Text(title, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            Surface(shape = RoundedCornerShape(if (panelColor == Color.White) 0.dp else 24.dp), color = panelColor) {
                Column(Modifier.fillMaxWidth().padding(if (panelColor == Color.White) 4.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
            }
            Text("Uma conta do responsável. Um espaço para cada criança.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
        }
    }
}

@Composable
fun AccountField(value: String, onChange: (String) -> Unit, label: String, error: String? = null,
                 hint: String? = null, type: KeyboardType = KeyboardType.Text, password: Boolean = false,
                 enabled: Boolean = true, last: Boolean = false,
                 transformation: VisualTransformation = VisualTransformation.None, onDone: () -> Unit = {}) {
    var visible by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = enabled,
        shape = RoundedCornerShape(12.dp), isError = error != null,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = AzulSecundario, focusedBorderColor = AzulTexto),
        supportingText = if (error != null || hint != null) {{ Text(error ?: hint.orEmpty()) }} else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else type,
            imeAction = if (last) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }, onDone = { focus.clearFocus(); onDone() }),
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else transformation,
        trailingIcon = if (password) {{ IconButton(onClick = { visible = !visible }) {
            Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (visible) "Ocultar senha" else "Mostrar senha")
        } }} else null)
}

@Composable
fun AccountAction(label: String, busy: Boolean = false, onClick: () -> Unit) {
    val focus = LocalFocusManager.current
    Button(onClick = { focus.clearFocus(); onClick() }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AzulSecundario, contentColor = Gray),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
        else Text(label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun RoundedActionButton(onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth(),
                        enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RoxoPrincipal.copy(alpha = .65f), contentColor = Gray),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp), content = content)
}

@Composable
fun AccountError(message: String?) {
    if (message != null) Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
        Text(message, modifier = Modifier.fillMaxWidth().padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

fun validCpf(cpf: String): Boolean {
    if (!cpf.matches(Regex("[0-9]{11}")) || cpf.toSet().size == 1) return false
    return (9..10).all { size ->
        val remainder = (0 until size).sumOf { cpf[it].digitToInt() * (size + 1 - it) } % 11
        cpf[size].digitToInt() == if (remainder < 2) 0 else 11 - remainder
    }
}

fun validPassword(password: String) = password.length >= 8 && password.isNotBlank() && password.toByteArray(Charsets.UTF_8).size <= 72
