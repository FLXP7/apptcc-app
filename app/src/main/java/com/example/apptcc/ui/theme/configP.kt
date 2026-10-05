package com.example.apptcc.ui.parents

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.AzulPricipal
import com.example.apptcc.ui.theme.AzulTexto
import com.example.apptcc.ui.theme.Black
import com.example.apptcc.ui.theme.Gray
import com.example.apptcc.ui.theme.Red
import com.example.apptcc.ui.theme.White
import com.example.apptcc.ui.theme.lightGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigPScreen(
    onBackClick: () -> Unit,
    onConfigureGamesClick: () -> Unit,
    onTimeLimitClick: () -> Unit,
    onChangeToChildAccountClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onContactUsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    // Controladores visuais para as caixas de diálogo de aviso
    var showChangeAccountDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Diálogo de confirmação para alternar de conta
    if (showChangeAccountDialog) {
        AlertDialog(
            onDismissRequest = { showChangeAccountDialog = false },
            title = { Text(text = "Mudar de conta", fontWeight = FontWeight.Bold) },
            text = { Text(text = "Tem certeza de que deseja alternar para o perfil de criança?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showChangeAccountDialog = false
                        onChangeToChildAccountClick()
                    }
                ) {
                    Text(text = "Confirmar", fontWeight = FontWeight.Bold, color = Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeAccountDialog = false }) {
                    Text(text = "Cancelar", color = lightGray)
                }
            }
        )
    }

    // Diálogo de confirmação para sair do perfil atual
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(text = "Sair da conta", fontWeight = FontWeight.Bold) },
            text = { Text(text = "Deseja realmente desconectar e sair da conta do responsável?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutClick()
                    }
                ) {
                    Text(text = "Sair", fontWeight = FontWeight.Bold, color = Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = "Cancelar", color = lightGray)
                }
            }
        )
    }

    // Diálogo crítico de aviso antes de apagar os dados do utilizador
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "Excluir conta", fontWeight = FontWeight.Bold) },
            text = { Text(text = "Esta ação é irreversível e removerá permanentemente todos os dados associados. Tem certeza?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccountClick()
                    }
                ) {
                    Text(text = "Excluir permanentemente", fontWeight = FontWeight.Bold, color = Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = "Cancelar", color = Gray)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Configurações",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Black
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = lightGray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Imagem ilustrativa de cabeçalho voltada para os responsáveis
            Image(
                painter = painterResource(id = com.example.apptcc.R.drawable.avisopais),
                contentDescription = "Aviso para os pais",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(24.dp))
            )

            Spacer(modifier = Modifier.weight(1f))

            // Painel central que agrupa a lista de opções de ajustes
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = AzulPricipal.copy(alpha = 0.85f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    ConfigItem(
                        icon = Icons.Default.Settings,
                        title = "Configurar",
                        subtitle = "Acesso aos jogos",
                        onClick = onConfigureGamesClick
                    )
                    ConfigItem(
                        icon = Icons.Default.AccessTime,
                        title = "Tempo-limite de atividades",
                        onClick = onTimeLimitClick
                    )
                    ConfigItem(
                        icon = Icons.Default.Refresh,
                        title = "Mudar para conta de criança",
                        onClick = { showChangeAccountDialog = true }
                    )
                    ConfigItem(
                        icon = Icons.Default.Lock,
                        title = "Alterar senha",
                        onClick = onChangePasswordClick
                    )
                    ConfigItem(
                        icon = Icons.Default.QuestionAnswer,
                        title = "Fale connosco", // Nota: mantido termo local "connosco" conforme solicitado nas regras de idioma
                        onClick = onContactUsClick,
                        showDivider = false
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1.3f))

            // Opções finais localizadas na parte inferior do ecrã
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 48.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Linha clicável para sair do sistema
                Row(
                    modifier = Modifier
                        .clickable { showLogoutDialog = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = lightGray,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Sair da conta",
                        color = lightGray,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Linha clicável para eliminar a conta
                Row(
                    modifier = Modifier
                        .clickable { showDeleteDialog = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color(0xFFE57373),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Excluir conta",
                        color = Color(0xFFE57373),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// Estrutura padrão para cada linha clicável do menu de configurações
@Composable
fun ConfigItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AzulTexto,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Gray
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = lightGray
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = AzulTexto
            )
        }
        // Aplica uma linha divisória discreta se solicitado
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = White.copy(alpha = 0.5f)
            )
        }
    }
}