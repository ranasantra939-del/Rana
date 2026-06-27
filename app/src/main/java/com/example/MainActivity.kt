package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CalculationEntity
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: CalculatorViewModel by viewModels()
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RanaCalculatorScreen(viewModel)
                }
            }
        }
    }
}

@Composable
fun RanaCalculatorScreen(viewModel: CalculatorViewModel) {
    val expression by viewModel.expression.collectAsStateWithLifecycle()
    val cursorPosition by viewModel.cursorPosition.collectAsStateWithLifecycle()
    val liveResult by viewModel.liveResult.collectAsStateWithLifecycle()
    val isRadians by viewModel.isRadians.collectAsStateWithLifecycle()
    val showScientific by viewModel.showScientific.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    var showHistoryPanel by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            // Tablet / Landscape Layout (Dual or Triple Columns)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Column 1: Calculation History (Left Sidebar)
                HistorySidebarSection(
                    history = history,
                    onSelect = { viewModel.selectHistoryItem(it) },
                    onDelete = { viewModel.deleteHistoryItem(it) },
                    onClearAll = { viewModel.clearHistory() },
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight()
                )

                // Column 2: Expression Display & Basic Keys
                Column(
                    modifier = Modifier
                        .weight(1.8f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Title and Mode Controls
                    HeaderSection(
                        isRadians = isRadians,
                        onToggleAngle = { viewModel.toggleAngleUnit() },
                        showHistoryToggle = false,
                        onHistoryToggle = {}
                    )

                    // Results Panel
                    DisplayPanel(
                        expression = expression,
                        cursorPosition = cursorPosition,
                        liveResult = liveResult,
                        onCursorChange = { viewModel.setCursorPosition(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    // Standard basic grid
                    BasicKeyboardGrid(
                        onInput = { viewModel.handleInput(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Column 3: Advanced Scientific Keys (Right Sidebar)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Scientific Tools",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    ScientificKeyboardSection(
                        onInput = { viewModel.handleInput(it) },
                        onCursorMove = { direction ->
                            val currentCursor = cursorPosition
                            if (direction == "LEFT") {
                                viewModel.setCursorPosition(maxOf(0, currentCursor - 1))
                            } else {
                                viewModel.setCursorPosition(minOf(expression.length, currentCursor + 1))
                            }
                        },
                        isRadians = isRadians,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            // Phone / Compact Portrait Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top header branding and settings
                HeaderSection(
                    isRadians = isRadians,
                    onToggleAngle = { viewModel.toggleAngleUnit() },
                    showHistoryToggle = true,
                    onHistoryToggle = { showHistoryPanel = !showHistoryPanel }
                )

                // Main expression and result viewer
                DisplayPanel(
                    expression = expression,
                    cursorPosition = cursorPosition,
                    liveResult = liveResult,
                    onCursorChange = { viewModel.setCursorPosition(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                // Quick Mini History Row (shows last calculations instantly at a glance!)
                if (history.isNotEmpty() && !showHistoryPanel) {
                    QuickHistoryRow(
                        history = history,
                        onSelect = { viewModel.selectHistoryItem(it) }
                    )
                }

                // Controls: Expand Scientific Tool panel & Cursor Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Scientific toggler
                    TextButton(
                        onClick = { viewModel.toggleScientific() },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (showScientific) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("scientific_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (showScientific) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                            contentDescription = "Toggle Scientific Panel",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showScientific) "Basic Mode" else "Scientific Mode",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Tactile D-pad style cursor controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.setCursorPosition(maxOf(0, cursorPosition - 1)) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Move Cursor Left",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setCursorPosition(minOf(expression.length, cursorPosition + 1)) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = "Move Cursor Right",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Animated slide-up panel for scientific calculations
                AnimatedVisibility(
                    visible = showScientific,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    ScientificKeyboardSection(
                        onInput = { viewModel.handleInput(it) },
                        onCursorMove = { direction ->
                            if (direction == "LEFT") {
                                viewModel.setCursorPosition(maxOf(0, cursorPosition - 1))
                            } else {
                                viewModel.setCursorPosition(minOf(expression.length, cursorPosition + 1))
                            }
                        },
                        isRadians = isRadians,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(8.dp)
                    )
                }

                // Standard Keyboard Grid
                BasicKeyboardGrid(
                    onInput = { viewModel.handleInput(it) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Overlay Sliding Bottom Sheet / Dialog for Full Calculation History on Mobile
        if (showHistoryPanel && !isWideScreen) {
            HistoryOverlaySheet(
                history = history,
                onSelect = {
                    viewModel.selectHistoryItem(it)
                    showHistoryPanel = false
                },
                onDelete = { viewModel.deleteHistoryItem(it) },
                onClearAll = { viewModel.clearHistory() },
                onDismiss = { showHistoryPanel = false }
            )
        }
    }
}

@Composable
fun HeaderSection(
    isRadians: Boolean,
    onToggleAngle: () -> Unit,
    showHistoryToggle: Boolean,
    onHistoryToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App title with lightning branding
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "⚡",
                fontSize = 24.sp,
                modifier = Modifier.padding(end = 6.dp)
            )
            Column {
                Text(
                    text = "Rana Calculator",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Lightning Fast & Advanced",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Configuration pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // DEG / RAD Toggle Button
            Button(
                onClick = onToggleAngle,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("angle_unit_toggle")
            ) {
                Text(
                    text = if (isRadians) "RAD" else "DEG",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // History toggle (compact view only)
            if (showHistoryToggle) {
                IconButton(
                    onClick = onHistoryToggle,
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .testTag("history_panel_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "View History",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DisplayPanel(
    expression: String,
    cursorPosition: Int,
    liveResult: String,
    onCursorChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    // Autoscroll to the far right on equation updates
    LaunchedEffect(expression, cursorPosition) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Card(
        modifier = modifier.testTag("display_panel_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Custom expression renderer with blinking high-contrast cursor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                val infiniteTransition = rememberInfiniteTransition(label = "cursor")
                val alpha by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 450, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "cursorAlpha"
                )

                val textBeforeCursor = if (cursorPosition in 0..expression.length) {
                    expression.substring(0, cursorPosition)
                } else expression

                val textAfterCursor = if (cursorPosition in 0 until expression.length) {
                    expression.substring(cursorPosition)
                } else ""

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onCursorChange(expression.length)
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expression.isEmpty()) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Light,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            )
                        )
                        // Vertical blinking bar
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(42.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                        )
                    } else {
                        Text(
                            text = textBeforeCursor,
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(42.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                        )
                        Text(
                            text = textAfterCursor,
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Running instant results preview row
            if (liveResult.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (liveResult == "Error") "" else "≈ ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                    )
                    Text(
                        text = liveResult,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (liveResult == "Error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("live_result_text")
                    )
                }
            }
        }
    }
}

@Composable
fun QuickHistoryRow(
    history: List<CalculationEntity>,
    onSelect: (CalculationEntity) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Last:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.padding(end = 4.dp)
        )

        // Show up to the last 3 items in a quick horizontal pill-list
        history.take(3).forEach { item ->
            SuggestionChip(
                onClick = { onSelect(item) },
                label = {
                    Text(
                        text = "${item.expression} = ${item.result}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = null,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
fun BasicKeyboardGrid(
    onInput: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keys = listOf(
        listOf("AC", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("+/-", "0", ".", "=")
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { char ->
                    val weight = 1f
                    val containerColor = when (char) {
                        "=" -> MaterialTheme.colorScheme.secondary
                        "AC", "⌫", "%" -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        "÷", "×", "-", "+" -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    }

                    val contentColor = when (char) {
                        "=" -> MaterialTheme.colorScheme.onSecondary
                        "AC", "⌫", "%" -> MaterialTheme.colorScheme.onTertiaryContainer
                        "÷", "×", "-", "+" -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    CalculatorButton(
                        text = char,
                        backgroundColor = containerColor,
                        contentColor = contentColor,
                        onClick = { onInput(char) },
                        modifier = Modifier.weight(weight)
                    )
                }
            }
        }
    }
}

@Composable
fun ScientificKeyboardSection(
    onInput: (String) -> Unit,
    onCursorMove: (String) -> Unit,
    isRadians: Boolean,
    modifier: Modifier = Modifier
) {
    val scientificKeys = listOf(
        listOf("sin", "cos", "tan", "^"),
        listOf("ln", "log", "sqrt", "!"),
        listOf("(", ")", "π", "e")
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        scientificKeys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    val displayLabel = when (key) {
                        "sqrt" -> "√"
                        else -> key
                    }

                    CalculatorButton(
                        text = displayLabel,
                        backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        onClick = { onInput(key) },
                        fontSize = 14.sp,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    contentColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit = 22.sp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp)
) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .aspectRatio(1.25f)
            .clip(shape)
            .background(backgroundColor)
            .clickable {
                // Tactile feedback on click for lightning speed calculation vibe
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } catch (e: Exception) {
                    // Safe fallback
                }
                onClick()
            }
            .testTag("btn_$text"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistorySidebarSection(
    history: List<CalculationEntity>,
    onSelect: (CalculationEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (history.isNotEmpty()) {
                    IconButton(
                        onClick = onClearAll,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear All History",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No calculations yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        HistoryCardItem(
                            item = item,
                            onSelect = onSelect,
                            onDelete = { onDelete(item.id) },
                            modifier = Modifier.animateItemPlacement()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryCardItem(
    item: CalculationEntity,
    onSelect: (CalculationEntity) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onSelect(item) },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.expression,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "= ${item.result}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Delete Item",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryOverlaySheet(
    history: List<CalculationEntity>,
    onSelect: (CalculationEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.6f)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calculation History",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Clear All", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "History is empty.\nPerform calculations to save them here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        HistoryCardItem(
                            item = item,
                            onSelect = onSelect,
                            onDelete = { onDelete(item.id) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
