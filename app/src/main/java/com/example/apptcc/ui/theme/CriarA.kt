package com.example.apptcc.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.apptcc.R
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CriarContaAlunoScreen(onSignUpClick: () -> Unit, onBack: () -> Unit) {

    // Estados dos campos de texto da tela
    var nomeAluno by remember { mutableStateOf("") }
    var cpfResponsavel by remember { mutableStateOf("") }
    var dataNascimento by remember { mutableStateOf("") }

    // Estados de controle do calendário e validação
    var mostrarCalendario by remember { mutableStateOf(false) }
    var mensagemErro by remember { mutableStateOf("") }

    val localeBr = remember { Locale.forLanguageTag("pt-BR") }

    // Verifica se a data digitada existe e não está no futuro
    fun dataEhValida(dataLimpa: String): Boolean {
        if (dataLimpa.length < 8) return false
        return try {
            val formato = SimpleDateFormat("ddMMyyyy", localeBr).apply { isLenient = false }
            val dataParseada = formato.parse(dataLimpa) ?: return false
            val hoje = Date()
            dataParseada.before(hoje) || formato.format(dataParseada) == formato.format(hoje)
        } catch (_: Exception) { false }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))
        Image(painter = painterResource(id = R.drawable.titulo), contentDescription = "Logo", modifier = Modifier.width(200.dp).height(70.dp))

        Spacer(modifier = Modifier.height(100.dp))

        // Campo para inserir o nome do aluno
        OutlinedTextField(
            value = nomeAluno, onValueChange = { nomeAluno = it },
            label = { Text("Nome do aluno(a)", color = lightGray) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoxoSecundario,
                unfocusedBorderColor = RoxoElementos,
                focusedLabelColor = RoxoSecundario,
                cursorColor = RoxoSecundario
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Campo para inserir o CPF com máscara automática
        OutlinedTextField(
            value = cpfResponsavel,
            onValueChange = { input ->
                val digitos = input.filter { it.isDigit() }
                if (digitos.length <= 11) cpfResponsavel = digitos
            },
            label = { Text("CPF do responsável", color = lightGray) },
            visualTransformation = CpfVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoxoSecundario,
                unfocusedBorderColor = RoxoElementos,
                focusedLabelColor = RoxoSecundario,
                cursorColor = RoxoSecundario
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Campo para inserir a data com botão para abrir o calendário
        OutlinedTextField(
            value = dataNascimento,
            onValueChange = { input ->
                val digitos = input.filter { it.isDigit() }
                if (digitos.length <= 8) dataNascimento = digitos
            },
            label = { Text("Data de nascimento", color = lightGray) },
            visualTransformation = DataVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = {
                IconButton(onClick = { mostrarCalendario = true }) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = RoxoElementos
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoxoSecundario,
                unfocusedBorderColor = RoxoElementos,
                focusedLabelColor = RoxoSecundario,
                cursorColor = RoxoSecundario
            )
        )

        Spacer(modifier = Modifier.height(5.dp))

        // Exibe o aviso de erro caso exista algum campo incorreto
        if (mensagemErro.isNotEmpty()) Text(mensagemErro, color = Red, fontSize = 14.sp)
        Spacer(modifier = Modifier.weight(1f))

        // Botão de envio que roda as validações de preenchimento
        Button(
            onClick = {
                if (nomeAluno.isBlank() || cpfResponsavel.length < 11 || dataNascimento.length < 8) {
                    mensagemErro = "Preencha todos os campos"
                } else if (!dataEhValida(dataNascimento)) {
                    mensagemErro = "Data inválida (não são permitidas datas futuras)"
                } else {
                    mensagemErro = ""
                    onSignUpClick()
                }
            },
            modifier = Modifier.width(220.dp).height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoxoPrincipal),
            shape = RoundedCornerShape(25.dp)
        ) {
            Text("Iniciar", color = Gray, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(50.dp))
    }

    // Exibição condicional da janela flutuante do calendário
    if (mostrarCalendario) {
        LudikoCalendar(
            locale = localeBr,
            onDismiss = { mostrarCalendario = false },
            onDateSelected = { dataSelecionada ->
                dataNascimento = dataSelecionada
                mostrarCalendario = false
            }
        )
    }
}

@Composable
fun LudikoCalendar(locale: Locale, onDismiss: () -> Unit, onDateSelected: () -> Unit) {
    TODO("Not yet implemented")
}

// Janela personalizada para seleção de datas
@Composable
fun LudikoCalendar(locale: Locale, onDismiss: () -> Unit, onDateSelected: (String) -> Unit) {
    val calendar = remember { Calendar.getInstance() }

    val anoMaximo = remember { calendar.get(Calendar.YEAR) }
    val mesMaximo = remember { calendar.get(Calendar.MONTH) }

    var currentMonth by remember { mutableIntStateOf(calendar.get(Calendar.MONTH)) }
    var currentYear by remember { mutableIntStateOf(calendar.get(Calendar.YEAR)) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White),
            modifier = Modifier.padding(16.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val mesNome = SimpleDateFormat("MMMM 'de' yyyy", locale)
                        .format(calendar.time).lowercase()

                    Text(text = mesNome, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RoxoElementos)

                    Row {
                        // Retroceder um mês no calendário
                        IconButton(onClick = {
                            calendar.add(Calendar.MONTH, -1)
                            currentMonth = calendar.get(Calendar.MONTH)
                            currentYear = calendar.get(Calendar.YEAR)
                        }) {
                            Icon(Icons.Default.ArrowBackIosNew, contentDescription = null, modifier = Modifier.size(20.dp))
                        }

                        // Avançar um mês (bloqueado se for o mês corrente atual)
                        if (currentYear < anoMaximo || (currentYear == anoMaximo && currentMonth < mesMaximo)) {
                            IconButton(onClick = {
                                calendar.add(Calendar.MONTH, 1)
                                currentMonth = calendar.get(Calendar.MONTH)
                                currentYear = calendar.get(Calendar.YEAR)
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Cabeçalho dos dias da semana
                val diasSemana = listOf("D", "S", "T", "Q", "Q", "S", "S")
                Row(modifier = Modifier.fillMaxWidth()) {
                    diasSemana.forEach { dia ->
                        Text(dia, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = RoxoElementos)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1

                // Grade com a distribuição dos dias do mês
                LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.height(240.dp)) {
                    items(firstDayOfWeek) { Box(Modifier.size(40.dp)) }
                    items(daysInMonth) { day ->
                        val dayNum = day + 1

                        val diaDoMesAtual = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                        val ehDiaFuturo = (currentYear == anoMaximo && currentMonth == mesMaximo && dayNum > diaDoMesAtual)

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !ehDiaFuturo) {
                                    val formattedDate = String.format(locale, "%02d%02d%04d", dayNum, currentMonth + 1, currentYear)
                                    onDateSelected(formattedDate)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                color = if (ehDiaFuturo) lightGray else Black
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancelar", color = lightGray) }
                }
            }
        }
    }
}

// Máscara de formatação visual para a data (DD/MM/AAAA)
class DataVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val input = text.text
        val out = buildString {
            for (i in input.indices) {
                append(input[i])
                if (i == 1 || i == 3) append("/")
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                if (offset <= 1) offset else if (offset <= 3) offset + 1 else if (offset <= 8) offset + 2 else out.length
            override fun transformedToOriginal(offset: Int): Int =
                if (offset <= 2) offset else if (offset <= 5) offset - 1 else if (offset <= 10) offset - 2 else input.length
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

// Máscara de formatação visual para o CPF (XXX.XXX.XXX-XX)
class CpfVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val input = text.text
        val out = buildString {
            for (i in input.indices) {
                append(input[i]); if (i == 2 || i == 5) append("."); if (i == 8) append("-")
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                if (offset <= 2) offset else if (offset <= 5) offset + 1 else if (offset <= 8) offset + 2 else if (offset <= 11) offset + 3 else out.length
            override fun transformedToOriginal(offset: Int): Int =
                if (offset <= 3) offset else if (offset <= 7) offset - 1 else if (offset <= 11) offset - 2 else if (offset <= 14) offset - 3 else input.length
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}