package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CsvSummary
import com.example.core.GolaModule
import com.example.core.MathAndCsvEngine
import com.example.core.StatsReport
import com.example.ui.ImageGenState
import com.example.ui.components.GolaGlassCard
import com.example.ui.components.GolaVerticalScrollbar
import com.example.ui.components.decodeSampledBitmap
import com.example.ui.components.golaMouseWheelScroll
import com.example.ui.components.readTextFromUri
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.IceSilver
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarningAmber

@Composable
fun StudioScreen(
    imageGenState: ImageGenState,
    onGenerateImage: (String, Bitmap?) -> Unit,
    onResetImageGen: () -> Unit,
    onOpenModuleInChat: (GolaModule, String?) -> Unit
) {
    val context = LocalContext.current

    // Math & CSV local state
    var numbersInput by remember { mutableStateOf("") }
    var statsResult by remember { mutableStateOf<StatsReport?>(null) }
    var combN by remember { mutableStateOf("10") }
    var combK by remember { mutableStateOf("3") }
    var combSummary by remember { mutableStateOf<String?>(null) }
    var csvSummary by remember { mutableStateOf<CsvSummary?>(null) }

    // Multimedia Image Gen state
    var imgPrompt by remember { mutableStateOf("") }
    var refBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val refImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            refBitmap = decodeSampledBitmap(context, uri, maxDim = 768)
        }
    }

    val csvPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = readTextFromUri(context, uri, maxBytes = 120_000)
            if (!content.isNullOrBlank()) {
                csvSummary = MathAndCsvEngine.parseCsv(content)
            }
        }
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 10.dp, end = 26.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .golaMouseWheelScroll(listState, coroutineScope)
        ) {
            item {
                Column {
                    Text(
                        text = "Estúdio Especializado",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite
                    )
                    Text(
                        text = "Ferramentas reais de imagem, matemática verificável, CSV, negócios, pesquisa e programação.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceSilver
                    )
                }
            }

            // Quick specialized modes grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioQuickTile(
                        icon = Icons.Outlined.TravelExplore,
                        title = "Pesquisa",
                        subtitle = "Relatórios comparativos",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModuleInChat(GolaModule.RESEARCH, null) }
                    )
                    StudioQuickTile(
                        icon = Icons.Outlined.BusinessCenter,
                        title = "Empresarial",
                        subtitle = "Estratégia e finanças",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModuleInChat(GolaModule.BUSINESS, null) }
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioQuickTile(
                        icon = Icons.Outlined.Code,
                        title = "Programação",
                        subtitle = "Código, APIs e bugs",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModuleInChat(GolaModule.CODING, null) }
                    )
                    StudioQuickTile(
                        icon = Icons.Outlined.Description,
                        title = "Roteiros & Docs",
                        subtitle = "Copy, slides e PDF",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModuleInChat(GolaModule.MULTIMEDIA, null) }
                    )
                }
            }

            // REAL IMAGE GENERATION (Nano Banana 2.1)
            item {
                GolaGlassCard(
                    borderColor = ElectricBlue.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, tint = CyberCyan)
                            Column {
                                Text("Criação de Imagens (Nano Banana 2.1)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("Geração real via Firebase AI Logic (requer plano Firebase Blaze)", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                            }
                        }
                        OutlinedTextField(
                            value = imgPrompt,
                            onValueChange = { imgPrompt = it },
                            label = { Text("Descreva a imagem ou edição desejada") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("image_gen_prompt_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    refImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (refBitmap == null) "Imagem base" else "Base carregada")
                            }
                            Button(
                                onClick = { onGenerateImage(imgPrompt, refBitmap) },
                                enabled = imageGenState !is ImageGenState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("generate_image_button")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gerar imagem")
                            }
                        }

                        when (imageGenState) {
                            is ImageGenState.Idle -> {}
                            is ImageGenState.Loading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CyberCyan, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Sintetizando imagem (30–60s)...", style = MaterialTheme.typography.bodySmall, color = IceSilver)
                                }
                            }
                            is ImageGenState.Success -> {
                                Image(
                                    bitmap = imageGenState.bitmap.asImageBitmap(),
                                    contentDescription = "Imagem gerada pela IA",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ObsidianVoid)
                                )
                                OutlinedButton(onClick = onResetImageGen) {
                                    Text("Limpar prévia")
                                }
                            }
                            is ImageGenState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianVoid,
                                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = imageGenState.message,
                                        color = ErrorCoral,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // VERIFIABLE MATH, PROBABILITY & CSV ENGINE
            item {
                GolaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Calculate, contentDescription = null, tint = ElectricBlue)
                            Column {
                                Text("Matemática, Estatística & CSV", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("Cálculo local verificável · Probabilidade não é previsão garantida", style = MaterialTheme.typography.labelSmall, color = IceSilver)
                            }
                        }

                        OutlinedTextField(
                            value = numbersInput,
                            onValueChange = { numbersInput = it },
                            label = { Text("Conjunto numérico (separado por vírgula ou espaço)") },
                            placeholder = { Text("Ex: 120, 145, 130, 180, 160") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("math_numbers_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val values = MathAndCsvEngine.parseNumbers(numbersInput)
                                    statsResult = MathAndCsvEngine.computeStats(values)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calculate_stats_button")
                            ) {
                                Text("Calcular estatística")
                            }
                            OutlinedButton(
                                onClick = { csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Abrir CSV")
                            }
                        }

                        statsResult?.let { s ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val reportText = buildString {
                                        appendLine("Amostra (n): ${s.count}")
                                        appendLine("Soma: ${MathAndCsvEngine.formatPt(s.sum)}")
                                        appendLine("Média: ${MathAndCsvEngine.formatPt(s.mean)} | Mediana: ${MathAndCsvEngine.formatPt(s.median)}")
                                        appendLine("Desvio padrão: ${MathAndCsvEngine.formatPt(s.stdDev)} | Variância: ${MathAndCsvEngine.formatPt(s.variance)}")
                                        append("Mín: ${MathAndCsvEngine.formatPt(s.min)} | Máx: ${MathAndCsvEngine.formatPt(s.max)} | Amplitude: ${MathAndCsvEngine.formatPt(s.range)}")
                                    }
                                    Text(
                                        text = reportText,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyberCyan
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                onOpenModuleInChat(
                                                    GolaModule.MATH,
                                                    "Interprete estas estatísticas exatas calculadas localmente e aponte insights e limites:\n$reportText"
                                                )
                                            }
                                        ) {
                                            Text("Interpretar com GOLA")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "Relatório GOLA.IA\n\n$reportText")
                                                }
                                                context.startActivity(Intent.createChooser(send, "Exportar relatório"))
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Combinatorics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = combN,
                                onValueChange = { combN = it.filter(Char::isDigit).take(3) },
                                label = { Text("n") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = combK,
                                onValueChange = { combK = it.filter(Char::isDigit).take(3) },
                                label = { Text("k") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val n = combN.toIntOrNull() ?: 0
                                    val k = combK.toIntOrNull() ?: 0
                                    val c = MathAndCsvEngine.combinations(n, k)
                                    val p = MathAndCsvEngine.permutations(n, k)
                                    combSummary = if (c != null && p != null) {
                                        "C($n,$k) = $c\nP($n,$k) = $p"
                                    } else {
                                        "Informe valores válidos (0 ≤ k ≤ n)."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianGlass)
                            ) {
                                Text("C(n,k)", color = CyberCyan)
                            }
                        }
                        combSummary?.let {
                            Text(
                                text = it,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite
                            )
                        }

                        csvSummary?.let { csv ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "CSV carregado: ${csv.rowCount} linhas · ${csv.columns.size} colunas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CyberCyan
                                    )
                                    csv.numericSummaries.entries.take(4).forEach { (col, st) ->
                                        Text(
                                            text = "$col → média ${MathAndCsvEngine.formatPt(st.mean)} | mín ${MathAndCsvEngine.formatPt(st.min)} | máx ${MathAndCsvEngine.formatPt(st.max)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IceSilver
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onOpenModuleInChat(
                                                GolaModule.MATH,
                                                "Analise este resumo de CSV (${csv.rowCount} linhas, colunas: ${csv.columns.joinToString(", ")}):\n${csv.rawPreview}"
                                            )
                                        }
                                    ) {
                                        Text("Gerar relatório estratégico com GOLA")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        GolaVerticalScrollbar(
            listState = listState,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun StudioQuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GolaGlassCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = IceSilver)
        }
    }
}
