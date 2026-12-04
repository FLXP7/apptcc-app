package com.example.apptcc

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.Black
import com.example.apptcc.ui.theme.Gray
import com.example.apptcc.ui.theme.Green
import com.example.apptcc.ui.theme.LudikoDisabledSurface
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoGreenSoft
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoLilacPrimary
import com.example.apptcc.ui.theme.Red
import com.example.apptcc.ui.theme.RoxoPrincipal
import com.example.apptcc.ui.theme.White
import com.example.apptcc.ui.theme.lightGray
import kotlinx.coroutines.delay
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigAScreen(
    onBackClick: () -> Unit,
    onNavigateToAvatar: () -> Unit,
    onNavigateToParentAccount: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    var userName by remember { mutableStateOf("Valentina Mendes") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var isEditingName by remember { mutableStateOf(false) }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showParentAccountSafetyDialog by remember { mutableStateOf(false) }
    var showDeleteSafetyDialog by remember { mutableStateOf(false) }
    var showDeleteSuccessMessage by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imageUri = uri
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(text = "Sair da conta", fontFamily = Baloo2FontFamily, fontWeight = FontWeight.Bold) },
            text = { Text(text = "Tem certeza de que deseja sair da sua conta?", fontFamily = Baloo2FontFamily) },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onLogoutClick() }) {
                    Text(text = "Sair", fontFamily = Baloo2FontFamily, color = Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = "Cancelar", fontFamily = Baloo2FontFamily, color = lightGray)
                }
            }
        )
    }

    if (showParentAccountSafetyDialog) {
        ParentSafetyDialog(
            userImageUri = imageUri,
            onDismiss = { showParentAccountSafetyDialog = false },
            onSuccess = {
                showParentAccountSafetyDialog = false
                onNavigateToParentAccount()
            }
        )
    }

    if (showDeleteSafetyDialog) {
        ParentSafetyDialog(
            userImageUri = imageUri,
            onDismiss = { showDeleteSafetyDialog = false },
            onSuccess = {
                showDeleteSafetyDialog = false
                showDeleteSuccessMessage = true
            }
        )
    }

    if (showDeleteSuccessMessage) {
        LaunchedEffect(Unit) {
            delay(2000)
            onDeleteAccountClick()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.fundo2),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Scaffold(
            topBar = {
                IconButton(onClick = onBackClick, modifier = Modifier.padding(8.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Gray
                    )
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1f))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .border(1.5.dp, Gray, CircleShape)
                            .clip(CircleShape)
                            .background(White)
                            .clickable { imagePickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageUri != null) {
                            Image(
                                painter = rememberAsyncImagePainter(model = imageUri),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(60.dp),
                                tint = lightGray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isEditingName) {
                        OutlinedTextField(
                            value = userName,
                            onValueChange = { userName = it },
                            singleLine = true,
                            trailingIcon = {
                                Text(
                                    text = "OK",
                                    fontFamily = Baloo2FontFamily,
                                    modifier = Modifier
                                        .clickable { isEditingName = false }
                                        .padding(8.dp),
                                    fontWeight = FontWeight.Bold,
                                    color = LudikoLilacPrimary
                                )
                            },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        )
                    } else {
                        Text(
                            text = userName.ifEmpty { "Definir nome" },
                            fontFamily = Baloo2FontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Black,
                            modifier = Modifier
                                .clickable { isEditingName = true }
                                .padding(4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = RoxoPrincipal.copy(alpha = 0.9f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onNavigateToAvatar,
                            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(text = "Avatar", fontFamily = Baloo2FontFamily, color = Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showParentAccountSafetyDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(text = "Ir para conta dos pais", fontFamily = Baloo2FontFamily, color = Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.7f))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { showLogoutDialog = true }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Gray
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Sair da conta", fontFamily = Baloo2FontFamily, color = Gray, fontSize = 18.sp)
                    }
                    Row(
                        modifier = Modifier
                            .clickable { showDeleteSafetyDialog = true }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Red
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Excluir conta",
                            fontFamily = Baloo2FontFamily,
                            color = Red,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(48.dp))
            }
        }

        AnimatedVisibility(
            visible = showDeleteSuccessMessage,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = LudikoInkPrimary.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Conta excluída com sucesso!",
                    fontFamily = Baloo2FontFamily,
                    color = White,
                    modifier = Modifier.padding(24.dp),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }
    }
}

@Composable
fun ParentSafetyDialog(userImageUri: Uri?, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    val numberWords = listOf("ZERO", "UM", "DOIS", "TRÊS", "QUATRO", "CINCO", "SEIS", "SETE", "OITO", "NOVE")
    val targetNumbers = remember { List(3) { Random.nextInt(0, 10) } }
    val targetText = remember { targetNumbers.joinToString(" ") { numberWords[it] } }
    var currentInput by remember { mutableStateOf("") }
    var isCorrect by remember { mutableStateOf(false) }

    if (isCorrect) {
        LaunchedEffect(Unit) {
            delay(600)
            onSuccess()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp)),
            color = White
        ) {
            Box(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "✕",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clickable { onDismiss() }
                        .padding(4.dp),
                    fontSize = 20.sp,
                    color = lightGray
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Insira os números:",
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Gray
                    )
                    Text(
                        text = targetText,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LudikoLilacPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(4.dp)
                    )
                    Text(text = "Somente os pais", fontFamily = Baloo2FontFamily, fontSize = 14.sp, color = Gray)
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.Transparent)
                            ) {
                                if (userImageUri != null) {
                                    Image(
                                        painter = rememberAsyncImagePainter(userImageUri),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.icon_p),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1.2f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val buttons = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("0", "⌫")
                            )
                            buttons.forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    row.forEach { digit ->
                                        val isDelete = digit == "⌫"
                                        Button(
                                            onClick = {
                                                if (!isCorrect) {
                                                    if (isDelete) {
                                                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                                                    } else if (currentInput.length < 3) {
                                                        currentInput += digit
                                                        if (currentInput.length == 3 && currentInput == targetNumbers.joinToString("")) {
                                                            isCorrect = true
                                                        } else if (currentInput.length == 3) {
                                                            currentInput = ""
                                                        }
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = RoxoPrincipal, contentColor = Black),
                                            modifier = Modifier
                                                .weight(if (isDelete) 2f else 1f)
                                                .height(46.dp),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text(
                                                text = digit,
                                                fontFamily = Baloo2FontFamily,
                                                color = Black,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(3) { i ->
                            val char = currentInput.getOrNull(i)?.toString() ?: "_"
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCorrect) LudikoGreenSoft else LudikoDisabledSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = char,
                                    fontFamily = Baloo2FontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCorrect) LudikoGreenDeep else Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
