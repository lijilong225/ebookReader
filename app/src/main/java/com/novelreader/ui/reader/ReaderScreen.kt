package com.novelreader.ui.reader

import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelreader.data.TapGridAction
import com.novelreader.data.TapGridConfig
import com.novelreader.parser.Chapter
import com.novelreader.ui.theme.PresetBackgrounds
import com.novelreader.ui.theme.ReaderBackground
import com.novelreader.ui.theme.ReaderBackgroundScheme
import com.novelreader.ui.theme.deriveTextColor
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TapAction { PREV_PAGE, NEXT_PAGE, TOGGLE_CONTROLS }

fun tapAction(config: TapGridConfig, x: Float, y: Float, width: Float, height: Float): TapAction {
    if (width <= 0f || height <= 0f) return TapAction.TOGGLE_CONTROLS
    val row = (y / height * 3f).toInt().coerceIn(0, 2)
    val col = (x / width * 3f).toInt().coerceIn(0, 2)
    return when (config.actionAt(row, col)) {
        TapGridAction.PREV_PAGE -> TapAction.PREV_PAGE
        TapGridAction.NEXT_PAGE -> TapAction.NEXT_PAGE
        TapGridAction.TOGGLE_CONTROLS -> TapAction.TOGGLE_CONTROLS
    }
}

data class ReadingProgressUi(val percent: Float, val label: String)

fun computeTxtProgress(
    currentChapter: Int,
    totalChapters: Int,
    currentParagraph: Int,
    chapterParagraphs: Int
): ReadingProgressUi {
    if (totalChapters <= 0) return ReadingProgressUi(0f, "第 0 / 共 0 章")
    val chapterFraction = if (chapterParagraphs > 0) {
        currentParagraph.toFloat() / chapterParagraphs
    } else {
        0f
    }
    val percent = ((currentChapter + chapterFraction) / totalChapters).coerceIn(0f, 1f)
    return ReadingProgressUi(percent, "第 ${currentChapter + 1} / 共 $totalChapters 章")
}

fun computePdfProgress(currentPage: Int, pageCount: Int): ReadingProgressUi {
    if (pageCount <= 0) return ReadingProgressUi(0f, "第 0 / 总 0 页")
    val percent = ((currentPage + 1).toFloat() / pageCount).coerceIn(0f, 1f)
    return ReadingProgressUi(percent, "第 ${currentPage + 1} / 总 $pageCount 页")
}

@Composable
fun ReaderRoute(
    bookId: Long,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val vm: ReaderViewModel = viewModel(
        factory = ReaderViewModel.factory(context.applicationContext as Application, bookId)
    )
    val uiState by vm.uiState.collectAsState()
    val saveEvents by vm.saveEvents.collectAsState()

    LaunchedEffect(saveEvents) {
        if (saveEvents) {
            snackbarHostState.showSnackbar("阅读进度已保存")
            vm.consumeSaveEvent()
        }
    }

    val scheme = remember(uiState.background, uiState.customBackgroundColor, uiState.customTextColor) {
        if (uiState.background == ReaderBackground.CUSTOM) {
            ReaderBackgroundScheme(
                name = "自定义",
                background = Color(uiState.customBackgroundColor),
                text = Color(uiState.customTextColor)
            )
        } else {
            PresetBackgrounds[uiState.background] ?: PresetBackgrounds.getValue(ReaderBackground.BEIGE)
        }
    }

    when (val state = uiState.state) {
        is ReaderState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is ReaderState.Error -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(state.message, style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
                    Text("返回书架")
                }
            }
        }
        is ReaderState.Ready -> {
            val content = state.parsed
            if (content.isPdf) {
                PdfReaderContent(
                    viewModel = vm,
                    uiState = uiState,
                    filePath = content.book.filePath,
                    pageCount = content.pageCount,
                    onBack = onBack,
                    scheme = scheme
                )
            } else {
                TextReaderContent(
                    viewModel = vm,
                    uiState = uiState,
                    onBack = onBack,
                    scheme = scheme
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun TextReaderContent(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    onBack: () -> Unit,
    scheme: ReaderBackgroundScheme
) {
    val textColor = scheme.text
    val backgroundColor = scheme.background
    val state = uiState.state as ReaderState.Ready
    val chapters = state.parsed.chapters
    val currentChapter = chapters[uiState.currentChapterIndex]
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showToc by remember { mutableStateOf(false) }
    var showBackground by remember { mutableStateOf(false) }
    var showTapLayout by remember { mutableStateOf(false) }

    fun goForward() {
        val viewportHeight = listState.layoutInfo.viewportSize.height
        if (viewportHeight > 0 && listState.canScrollForward) {
            scope.launch { listState.animateScrollBy(viewportHeight * 0.9f) }
        } else {
            viewModel.nextChapter()
        }
    }

    fun goBack() {
        val viewportHeight = listState.layoutInfo.viewportSize.height
        if (viewportHeight > 0 && listState.canScrollBackward) {
            scope.launch { listState.animateScrollBy(-viewportHeight * 0.9f) }
        } else {
            viewModel.prevChapter()
        }
    }

    fun handleTap(offset: Offset, width: Int, height: Int) {
        when (tapAction(uiState.tapGrid, offset.x, offset.y, width.toFloat(), height.toFloat())) {
            TapAction.PREV_PAGE -> goBack()
            TapAction.NEXT_PAGE -> goForward()
            TapAction.TOGGLE_CONTROLS -> viewModel.toggleControls()
        }
    }

    fun toggleDarkBackground() {
        if (uiState.background == ReaderBackground.NIGHT) {
            viewModel.setBackground(ReaderBackground.BEIGE)
        } else {
            viewModel.setBackground(ReaderBackground.NIGHT)
        }
    }

    LaunchedEffect(uiState.currentChapterIndex, uiState.currentParagraphIndex) {
        listState.scrollToItem(uiState.currentParagraphIndex)
    }

    val progress = computeTxtProgress(
        currentChapter = uiState.currentChapterIndex,
        totalChapters = chapters.size,
        currentParagraph = uiState.currentParagraphIndex,
        chapterParagraphs = currentChapter.paragraphs.size
    )

    Scaffold(
        containerColor = backgroundColor,
        topBar = {
            if (uiState.showControls) {
                TopAppBar(
                    title = { Text(currentChapter.title, color = textColor, maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = textColor
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
                )
            }
        },
        bottomBar = {
            Column {
                if (uiState.showControls) {
                    ReaderBottomBar(
                        uiState = uiState,
                        scheme = scheme,
                        onPrev = { viewModel.prevChapter() },
                        onNext = { viewModel.nextChapter() },
                        onFontSizeChange = { viewModel.updateFontSize(it) },
                        onLineSpacingChange = { viewModel.updateLineSpacing(it) },
                        onToggleDark = { toggleDarkBackground() },
                        onOpenToc = { showToc = true },
                        onOpenBackground = { showBackground = true },
                        onOpenTapLayout = { showTapLayout = true },
                        onSave = { viewModel.saveProgress() }
                    )
                }
                ReaderProgressBar(progress = progress, scheme = scheme)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                        detectTapGestures(onTap = { offset -> handleTap(offset, size.width, size.height) })
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp
                )
            ) {
                item(key = "chapter_title") {
                    Text(
                        text = currentChapter.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = textColor,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
                itemsIndexed(currentChapter.paragraphs, key = { index, _ -> "p_$index" }) { _, paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = uiState.fontSize.sp,
                        lineHeight = (uiState.fontSize * uiState.lineSpacing).sp,
                        color = textColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showToc) {
        TocSheet(
            chapters = chapters,
            currentIndex = uiState.currentChapterIndex,
            onSelect = { index ->
                showToc = false
                viewModel.goToChapter(index)
            },
            onDismiss = { showToc = false },
            textColor = textColor,
            backgroundColor = backgroundColor
        )
    }

    if (showBackground) {
        BackgroundSheet(
            uiState = uiState,
            onSelect = { bg, customBg, customText ->
                showBackground = false
                if (bg == ReaderBackground.CUSTOM) {
                    viewModel.setCustomColors(customBg, customText)
                }
                viewModel.setBackground(bg)
            },
            onDismiss = { showBackground = false },
            scheme = scheme
        )
    }

    if (showTapLayout) {
        TapGridSheet(
            config = uiState.tapGrid,
            onSelect = { config ->
                viewModel.setTapGrid(config)
            },
            onDismiss = { showTapLayout = false },
            scheme = scheme
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfReaderContent(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    filePath: String,
    pageCount: Int,
    onBack: () -> Unit,
    scheme: ReaderBackgroundScheme
) {
    val textColor = scheme.text
    val backgroundColor = scheme.background
    var showToc by remember { mutableStateOf(false) }
    var showBackground by remember { mutableStateOf(false) }
    var showTapLayout by remember { mutableStateOf(false) }

    fun handleTap(offset: Offset, width: Int, height: Int) {
        when (tapAction(uiState.tapGrid, offset.x, offset.y, width.toFloat(), height.toFloat())) {
            TapAction.PREV_PAGE -> viewModel.prevChapter()
            TapAction.NEXT_PAGE -> viewModel.nextChapter()
            TapAction.TOGGLE_CONTROLS -> viewModel.toggleControls()
        }
    }

    fun toggleDarkBackground() {
        if (uiState.background == ReaderBackground.NIGHT) {
            viewModel.setBackground(ReaderBackground.BEIGE)
        } else {
            viewModel.setBackground(ReaderBackground.NIGHT)
        }
    }

    val progress = computePdfProgress(uiState.currentPage, pageCount)

    Scaffold(
        containerColor = backgroundColor,
        topBar = {
            if (uiState.showControls) {
                TopAppBar(
                    title = {
                        Text(
                            "第 ${uiState.currentPage + 1}/$pageCount 页",
                            color = textColor
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = textColor
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
                )
            }
        },
        bottomBar = {
            Column {
                if (uiState.showControls) {
                    ReaderBottomBar(
                        uiState = uiState,
                        scheme = scheme,
                        onPrev = { viewModel.prevChapter() },
                        onNext = { viewModel.nextChapter() },
                        onFontSizeChange = { viewModel.updateFontSize(it) },
                        onLineSpacingChange = { viewModel.updateLineSpacing(it) },
                        onToggleDark = { toggleDarkBackground() },
                        onOpenToc = { showToc = true },
                        onOpenBackground = { showBackground = true },
                        onOpenTapLayout = { showTapLayout = true },
                        onSave = { viewModel.saveProgress() }
                    )
                }
                ReaderProgressBar(progress = progress, scheme = scheme)
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            PdfPageView(
                filePath = filePath,
                pageIndex = uiState.currentPage,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                    detectTapGestures(onTap = { offset -> handleTap(offset, size.width, size.height) })
                    }
            )
        }
    }

    if (showToc) {
        val state = uiState.state as ReaderState.Ready
        TocSheet(
            chapters = state.parsed.chapters,
            currentIndex = uiState.currentChapterIndex,
            onSelect = { index ->
                showToc = false
                viewModel.goToChapter(index)
            },
            onDismiss = { showToc = false },
            textColor = textColor,
            backgroundColor = backgroundColor
        )
    }

    if (showBackground) {
        BackgroundSheet(
            uiState = uiState,
            onSelect = { bg, customBg, customText ->
                showBackground = false
                if (bg == ReaderBackground.CUSTOM) {
                    viewModel.setCustomColors(customBg, customText)
                }
                viewModel.setBackground(bg)
            },
            onDismiss = { showBackground = false },
            scheme = scheme
        )
    }

    if (showTapLayout) {
        TapGridSheet(
            config = uiState.tapGrid,
            onSelect = { config ->
                viewModel.setTapGrid(config)
            },
            onDismiss = { showTapLayout = false },
            scheme = scheme
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TocSheet(
    chapters: List<Chapter>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    textColor: Color,
    backgroundColor: Color
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = backgroundColor
    ) {
        Text(
            text = "目录",
            style = MaterialTheme.typography.titleMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
        ) {
            itemsIndexed(chapters) { index, chapter ->
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (index == currentIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        textColor
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(index) }
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ReaderProgressBar(
    progress: ReadingProgressUi,
    scheme: ReaderBackgroundScheme
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.background)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        LinearProgressIndicator(
            progress = { progress.percent },
            color = scheme.text.copy(alpha = 0.7f),
            trackColor = scheme.text.copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = progress.label,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.text.copy(alpha = 0.8f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackgroundSheet(
    uiState: ReaderUiState,
    onSelect: (ReaderBackground, Long, Long) -> Unit,
    onDismiss: () -> Unit,
    scheme: ReaderBackgroundScheme
) {
    var showCustom by remember { mutableStateOf(false) }
    var hue by remember { mutableStateOf(0f) }
    var value by remember { mutableStateOf(0.92f) }
    val customBg = Color.hsv(hue, saturation = 0.35f, value = value)
    val customText = deriveTextColor(customBg)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = scheme.background) {
        Text(
            text = "阅读背景",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.text,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PresetBackgrounds.forEach { (bg, bgScheme) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        showCustom = false
                        onSelect(bg, 0L, 0L)
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(bgScheme.background, CircleShape)
                            .border(
                                width = if (uiState.background == bg && !showCustom) 3.dp else 1.dp,
                                color = if (uiState.background == bg && !showCustom) scheme.text else scheme.text.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = bgScheme.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.text.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showCustom = !showCustom }
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(if (uiState.background == ReaderBackground.CUSTOM) Color(uiState.customBackgroundColor) else customBg, CircleShape)
                    .border(1.dp, scheme.text.copy(alpha = 0.3f), CircleShape)
            )
            Text(
                text = "自定义背景色",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.text,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        if (showCustom) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "色调",
                        color = scheme.text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(40.dp)
                    )
                    Slider(
                        value = hue,
                        onValueChange = { hue = it },
                        valueRange = 0f..360f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "亮度",
                        color = scheme.text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(40.dp)
                    )
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0.15f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(customBg, CircleShape)
                            .border(1.dp, scheme.text.copy(alpha = 0.4f), CircleShape)
                    )
                    Text(
                        text = "文字色预览",
                        style = MaterialTheme.typography.labelSmall,
                        color = customText,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            onSelect(
                                ReaderBackground.CUSTOM,
                                customBg.toArgb().toLong() and 0xFFFFFFFF,
                                customText.toArgb().toLong() and 0xFFFFFFFF
                            )
                        }
                    ) {
                        Text("应用")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TapGridSheet(
    config: TapGridConfig,
    onSelect: (TapGridConfig) -> Unit,
    onDismiss: () -> Unit,
    scheme: ReaderBackgroundScheme
) {
    var selectedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = scheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "翻页触摸区域",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.text,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onSelect(TapGridConfig()) }) {
                    Text("还原默认", color = scheme.text)
                }
            }
            Text(
                text = "点击格子，再选择该区域的点击动作",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.text.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (row in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0..2) {
                            val action = config.actionAt(row, col)
                            val isSelected = selectedCell == (row to col)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        } else {
                                            scheme.background.copy(alpha = 0.5f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            scheme.text.copy(alpha = 0.3f)
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedCell = row to col },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = when (action) {
                                            TapGridAction.PREV_PAGE -> "向前"
                                            TapGridAction.NEXT_PAGE -> "向后"
                                            TapGridAction.TOGGLE_CONTROLS -> "菜单"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            scheme.text
                                        }
                                    )
                                    Text(
                                        text = "第 ${row + 1} 行 第 ${col + 1} 列",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.text.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val selected = selectedCell
            if (selected == null) {
                Text(
                    text = "请先点击上方格子",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.text.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TapGridAction.entries.forEach { action ->
                        Button(
                            onClick = {
                                onSelect(config.withAction(selected.first, selected.second, action))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(action.label)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PdfPageView(
    filePath: String,
    pageIndex: Int,
    modifier: Modifier = Modifier
) {
    val bitmapState = remember(filePath, pageIndex) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    var error by remember(filePath) { mutableStateOf(false) }

    LaunchedEffect(filePath, pageIndex) {
        bitmapState.value = null
        error = false
        runCatching {
            withContext(kotlinx.coroutines.Dispatchers.IO) {
                renderPdfPage(filePath, pageIndex)
            }
        }.onSuccess { bitmap ->
            bitmapState.value = bitmap
        }.onFailure {
            error = true
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        bitmapState.value?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "第 ${pageIndex + 1} 页",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } ?: run {
            if (error) {
                Text("页面渲染失败", color = MaterialTheme.colorScheme.error)
            } else {
                CircularProgressIndicator()
            }
        }
    }
}

private fun renderPdfPage(filePath: String, pageIndex: Int): android.graphics.Bitmap {
    val file = java.io.File(filePath)
    val pfd = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
    try {
        android.graphics.pdf.PdfRenderer(pfd).use { renderer ->
            if (pageIndex !in 0 until renderer.pageCount) {
                throw IllegalStateException("页码越界")
            }
            renderer.openPage(pageIndex).use { page ->
                val width = (page.width * 2f).toInt()
                val height = (page.height * 2f).toInt()
                val bitmap = android.graphics.Bitmap.createBitmap(
                    width,
                    height,
                    android.graphics.Bitmap.Config.ARGB_8888
                )
                page.render(
                    bitmap,
                    null,
                    null,
                    android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                )
                return bitmap
            }
        }
    } finally {
        pfd.close()
    }
}

@Composable
private fun ReaderBottomBar(
    uiState: ReaderUiState,
    scheme: ReaderBackgroundScheme,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onToggleDark: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenBackground: () -> Unit,
    onOpenTapLayout: () -> Unit,
    onSave: () -> Unit
) {
    val surfaceColor = scheme.background
    val iconTint = scheme.text
    Column(modifier = Modifier.background(surfaceColor).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrev) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "上一章/页",
                    tint = iconTint
                )
            }
            IconButton(onClick = onToggleDark) {
                Icon(
                    Icons.Filled.BrightnessHigh,
                    contentDescription = "切换亮暗",
                    tint = iconTint
                )
            }
            IconButton(onClick = onOpenBackground) {
                Icon(
                    Icons.Filled.ColorLens,
                    contentDescription = "阅读背景",
                    tint = iconTint
                )
            }
            IconButton(onClick = onOpenTapLayout) {
                Icon(
                    Icons.Filled.TouchApp,
                    contentDescription = "翻页触摸区域",
                    tint = iconTint
                )
            }
            IconButton(onClick = onOpenToc) {
                Icon(
                    Icons.AutoMirrored.Filled.List,
                    contentDescription = "目录",
                    tint = iconTint
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "下一章/页",
                    tint = iconTint
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.FormatSize,
                contentDescription = "字号",
                tint = iconTint
            )
            Slider(
                value = uiState.fontSize,
                onValueChange = onFontSizeChange,
                valueRange = 12f..28f,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "行距",
                color = iconTint,
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = uiState.lineSpacing,
                onValueChange = onLineSpacingChange,
                valueRange = 1.2f..2.2f,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            Button(onClick = onSave) { Text("保存") }
        }
    }
}
