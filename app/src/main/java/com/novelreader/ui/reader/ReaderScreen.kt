package com.novelreader.ui.reader

import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelreader.parser.Chapter
import com.novelreader.ui.theme.DarkBackground
import com.novelreader.ui.theme.LightBackground
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    val backgroundColor = if (uiState.isDarkReader) DarkBackground else LightBackground
    val textColor = if (uiState.isDarkReader) Color(0xFFE0E0E0) else Color(0xFF212121)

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
                    textColor = textColor,
                    backgroundColor = backgroundColor
                )
            } else {
                TextReaderContent(
                    viewModel = vm,
                    uiState = uiState,
                    onBack = onBack,
                    textColor = textColor,
                    backgroundColor = backgroundColor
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
    textColor: Color,
    backgroundColor: Color
) {
    val state = uiState.state as ReaderState.Ready
    val chapters = state.parsed.chapters
    val currentChapter = chapters[uiState.currentChapterIndex]
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showToc by remember { mutableStateOf(false) }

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

    fun handleTap(offset: Offset, width: Int) {
        when {
            offset.x < width / 3f -> goBack()
            offset.x > width * 2f / 3f -> goForward()
            else -> viewModel.toggleControls()
        }
    }

    LaunchedEffect(uiState.currentChapterIndex, uiState.currentParagraphIndex) {
        listState.scrollToItem(uiState.currentParagraphIndex)
    }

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
            if (uiState.showControls) {
                ReaderBottomBar(
                    uiState = uiState,
                    onPrev = { viewModel.prevChapter() },
                    onNext = { viewModel.nextChapter() },
                    onFontSizeChange = { viewModel.updateFontSize(it) },
                    onLineSpacingChange = { viewModel.updateLineSpacing(it) },
                    onToggleDark = { viewModel.toggleDarkReader() },
                    onOpenToc = { showToc = true },
                    onSave = { viewModel.saveProgress() }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { offset -> handleTap(offset, size.width) })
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfReaderContent(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    filePath: String,
    pageCount: Int,
    onBack: () -> Unit,
    textColor: Color,
    backgroundColor: Color
) {
    var showToc by remember { mutableStateOf(false) }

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
            if (uiState.showControls) {
                ReaderBottomBar(
                    uiState = uiState,
                    onPrev = { viewModel.prevChapter() },
                    onNext = { viewModel.nextChapter() },
                    onFontSizeChange = { viewModel.updateFontSize(it) },
                    onLineSpacingChange = { viewModel.updateLineSpacing(it) },
                    onToggleDark = { viewModel.toggleDarkReader() },
                    onOpenToc = { showToc = true },
                    onSave = { viewModel.saveProgress() }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            PdfPageView(
                filePath = filePath,
                pageIndex = uiState.currentPage,
                modifier = Modifier.fillMaxSize()
            )
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable {
                            viewModel.prevChapter()
                            viewModel.setShowControls(true)
                        }
                )
                Spacer(modifier = Modifier.width(1.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable {
                            viewModel.nextChapter()
                            viewModel.setShowControls(true)
                        }
                )
            }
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
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onToggleDark: () -> Unit,
    onOpenToc: () -> Unit,
    onSave: () -> Unit
) {
    val surfaceColor = if (uiState.isDarkReader) Color(0xFF2D2D2D) else Color.White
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
                    tint = if (uiState.isDarkReader) Color.White else Color.Black
                )
            }
            IconButton(onClick = onToggleDark) {
                Icon(
                    Icons.Filled.BrightnessHigh,
                    contentDescription = "切换亮暗",
                    tint = if (uiState.isDarkReader) Color.White else Color.Black
                )
            }
            IconButton(onClick = onOpenToc) {
                Icon(
                    Icons.AutoMirrored.Filled.List,
                    contentDescription = "目录",
                    tint = if (uiState.isDarkReader) Color.White else Color.Black
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "下一章/页",
                    tint = if (uiState.isDarkReader) Color.White else Color.Black
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.FormatSize,
                contentDescription = "字号",
                tint = if (uiState.isDarkReader) Color.White else Color.Black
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
                color = if (uiState.isDarkReader) Color.White else Color.Black,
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
