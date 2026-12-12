package com.example.hub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BonusGreenLeaf
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.PacYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class NativeAssetFile(
    val fileName: String,
    val languageLabel: String,
    val accent: Color,
    val gameTitle: String
)

private val nativeAssetFiles = listOf(
    NativeAssetFile("tictactoe.c", "C99", InkyCyan, "Tic-Tac-Toe"),
    NativeAssetFile("flappy_physics.c", "C99", BonusGreenLeaf, "Flappy Neon"),
    NativeAssetFile("runner_game.c", "C99", InkyCyan, "Neon Run"),
    NativeAssetFile("pacman_engine.cpp", "C++17", PacYellow, "Pac-Man"),
    NativeAssetFile("chess_ai.cpp", "C++17", PacYellow, "Chess"),
    NativeAssetFile("car_race.cpp", "C++17", PacYellow, "Turbo Race"),
    NativeAssetFile("arcade_native.h", "C/C++ Header", BonusGreenLeaf, "Shared Header")
)

@Composable
fun NativeCodeViewerScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedFile by remember { mutableStateOf(nativeAssetFiles.first()) }
    var codeLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var copiedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(selectedFile) {
        copiedNotice = false
        val text = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("native_code/${selectedFile.fileName}")
                    .bufferedReader()
                    .use { it.readText() }
            }.getOrElse { "// Unable to read asset: ${selectedFile.fileName}" }
        }
        codeLines = text.lines()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ArcadeBlack, ArcadeSurface, ArcadeBlack)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ArcadeSurface,
            border = BorderStroke(1.dp, ArcadeBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("code_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back_to_hub),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.code_viewer_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkyCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText(selectedFile.fileName, codeLines.joinToString("\n"))
                        )
                        copiedNotice = true
                    },
                    modifier = Modifier.testTag("code_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy_code),
                        tint = if (copiedNotice) BonusGreenLeaf else PacYellow
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(nativeAssetFiles, key = { it.fileName }) { asset ->
                val isSelected = asset == selectedFile
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFile = asset },
                    label = { Text(asset.fileName, fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = asset.accent,
                        selectedLabelColor = ArcadeBlack
                    ),
                    modifier = Modifier.testTag("code_chip_${asset.fileName}")
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = ArcadeSurfaceElevated,
            border = BorderStroke(1.dp, selectedFile.accent.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = selectedFile.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${selectedFile.gameTitle} • assets/native_code/${selectedFile.fileName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (copiedNotice) stringResource(R.string.code_copied) else selectedFile.languageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (copiedNotice) BonusGreenLeaf else selectedFile.accent
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ArcadeBlack,
            border = BorderStroke(1.5.dp, ArcadeBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(rememberScrollState())
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(codeLines) { idx, line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "${idx + 1}".padStart(3, ' '),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.width(34.dp)
                            )
                            Text(
                                text = line,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = when {
                                    line.trimStart().startsWith("#") -> BonusGreenLeaf
                                    line.trimStart().startsWith("//") || line.trimStart().startsWith("/*") ->
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
