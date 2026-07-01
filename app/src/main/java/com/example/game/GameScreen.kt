package com.example.game

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val discoveredSymbols by viewModel.discoveredSymbols.collectAsState()
    val workspaceCards by viewModel.workspaceCards.collectAsState()
    val particles by viewModel.particles.collectAsState()
    val rings by viewModel.rings.collectAsState()
    val notification by viewModel.notification.collectAsState()
    val isFullscreen by viewModel.isFullscreen.collectAsState()

    val density = LocalDensity.current

    // Animations ticker: runs approximately every 16ms (60 FPS)
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.tickAnimations()
            delay(16)
        }
    }

    // Theme Colors
    val workspaceBg = Color(15, 20, 35)      // #0F1423
    val sidebarBg = Color(22, 30, 50)        // #161E32
    val borderColor = Color(60, 80, 120)     // #3C5078
    val textPrimary = Color(220, 230, 255)   // #DCE6FF
    val textSecondary = Color(140, 160, 200) // #8CA0C8
    val buttonColor = Color(50, 80, 160)     // #3250A0

    // Drag from sidebar state
    var draggedSidebarElement by remember { mutableStateOf<Element?>(null) }
    var draggedSidebarOffset by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(workspaceBg)
    ) {
        // ================== HEADER BAR ==================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(sidebarBg)
                .border(width = 1.dp, color = borderColor)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "⚗",
                    color = textPrimary,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "KİMYACRAFT",
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // FPS Display box
                Box(
                    modifier = Modifier
                        .background(workspaceBg, RoundedCornerShape(4.dp))
                        .border(1.dp, borderColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "FPS: 60",
                        color = Color(100, 220, 150),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Immersive toggle
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(buttonColor)
                        .clickable { viewModel.toggleFullscreen() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "F",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ================== MAIN GAME CONTENT AREA ==================
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val totalWidthDp = maxWidth
            val totalHeightDp = maxHeight

            val sidebarWidthDp = if (isLandscape) 220.dp else 145.dp
            val workspaceWidthDp = totalWidthDp - sidebarWidthDp

            // Notify ViewModel of the workspace bounds so elements are clamped properly
            LaunchedEffect(workspaceWidthDp, totalHeightDp) {
                viewModel.updateWorkspaceSize(workspaceWidthDp.value, totalHeightDp.value)
            }

            Row(modifier = Modifier.fillMaxSize()) {
                // ================== SOL KENAR ÇUBUĞU (SIDEBAR) ==================
                Column(
                    modifier = Modifier
                        .width(sidebarWidthDp)
                        .fillMaxHeight()
                        .background(sidebarBg)
                        .border(
                            width = 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp)
                        )
                        .padding(8.dp)
                ) {
                    Text(
                        text = "KƏŞF EDİLƏNLƏR",
                        color = textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )

                    val discoveredList = ElementRegistry.allElements.filter {
                        discoveredSymbols.contains(it.symbol)
                    }

                    Text(
                        text = "${discoveredList.size} / ${ElementRegistry.allElements.size}",
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Scrollable Discovered List
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(discoveredList, key = { it.symbol }) { element ->
                                val cardBgColor = Color(element.r, element.g, element.b)
                                val elementTextColor = if (element.isLightText) Color.White else Color(30, 30, 30)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cardBgColor)
                                        .shadow(2.dp)
                                        .clickable {
                                            // Tap to spawn helper
                                            viewModel.addCardToWorkspace(
                                                element,
                                                workspaceWidthDp.value / 2f - 40f,
                                                totalHeightDp.value / 2f - 40f
                                            )
                                        }
                                        .pointerInput(element) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { offset ->
                                                    draggedSidebarElement = element
                                                    // Initialize floating offset relative to the absolute screen
                                                    val startX = with(density) { sidebarWidthDp.toPx() / 2f }
                                                    draggedSidebarOffset = Offset(startX, offset.y)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    draggedSidebarOffset += dragAmount
                                                },
                                                onDragEnd = {
                                                    // Convert drag end offset to workspace relative offset
                                                    val sidebarWidthPx = with(density) { sidebarWidthDp.toPx() }
                                                    if (draggedSidebarOffset.x > sidebarWidthPx) {
                                                        val localXDp = (draggedSidebarOffset.x - sidebarWidthPx) / density.density
                                                        val localYDp = draggedSidebarOffset.y / density.density
                                                        viewModel.addCardToWorkspace(
                                                            element,
                                                            localXDp - 40f, // Center Card (80dp size)
                                                            localYDp - 40f
                                                        )
                                                    }
                                                    draggedSidebarElement = null
                                                },
                                                onDragCancel = {
                                                    draggedSidebarElement = null
                                                }
                                            )
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        // Chemical Symbol
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = element.symbol,
                                                color = elementTextColor,
                                                fontSize = if (element.symbol.length > 3) 12.sp else 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Full Name
                                        Text(
                                            text = element.name,
                                            color = elementTextColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Bottom Clear Button with Technical red color
                    Button(
                        onClick = { viewModel.clearWorkspace() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(220, 80, 80), // #DC5050
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Təmizlə",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Təmizlə", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tips Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "💡 Elementləri bura sürükləyib birləşdirin",
                            color = textSecondary,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                        Text(
                            text = "💡 İpucu: Eyni elementi dəfələrlə istifadə edə bilərsiz",
                            color = textSecondary,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                        Text(
                            text = "💡 Uzun klik: elementi sil",
                            color = textSecondary,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                    }
                }

                // ================== SAĞ İŞ SAHƏSİ (WORKSPACE) ==================
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(workspaceBg)
                        .onGloballyPositioned { coordinates ->
                            val w = with(density) { coordinates.size.width.toDp().value }
                            val h = with(density) { coordinates.size.height.toDp().value }
                            viewModel.updateWorkspaceSize(w, h)
                        }
                ) {
                    // Background watermark
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Text(
                            text = "KIMYACRAFT",
                            color = Color.White.copy(alpha = 0.03f),
                            fontSize = 72.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // FX Canvas (Technical Grid, Rings, Particles)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw Background Grid
                        val gridSpacingPx = 20.dp.toPx()
                        val gridColor = Color(60, 80, 120) // #3C5078
                        val rows = (size.height / gridSpacingPx).toInt()
                        val cols = (size.width / gridSpacingPx).toInt()

                        for (r in 0..rows) {
                            for (c in 0..cols) {
                                drawCircle(
                                    color = gridColor,
                                    radius = 1.dp.toPx(),
                                    center = Offset(c * gridSpacingPx, r * gridSpacingPx),
                                    alpha = 0.15f
                                )
                            }
                        }

                        // Draw Rings
                        rings.forEach { ring ->
                            val alpha = (ring.life.toFloat() / ring.maxLife).coerceIn(0f, 1f)
                            drawCircle(
                                color = ring.color.copy(alpha = alpha),
                                radius = ring.radius.dp.toPx(),
                                center = Offset(ring.x.dp.toPx(), ring.y.dp.toPx()),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }

                        // Draw Particles
                        particles.forEach { particle ->
                            val alpha = (particle.life.toFloat() / particle.maxLife).coerceIn(0f, 1f)
                            drawCircle(
                                color = particle.color.copy(alpha = alpha),
                                radius = particle.size.dp.toPx() / 2f,
                                center = Offset(particle.x.dp.toPx(), particle.y.dp.toPx())
                            )
                        }
                    }

                    // Workspace Cards (Floating Elements)
                    workspaceCards.forEach { card ->
                        val cardBgColor = Color(card.element.r, card.element.g, card.element.b)
                        val elementTextColor = if (card.element.isLightText) Color.White else Color(30, 30, 30)

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        card.x.dp.roundToPx(),
                                        card.y.dp.roundToPx()
                                    )
                                }
                                .size(80.dp)
                                .scale(card.scale)
                                .shadow(if (card.isDragging) 8.dp else 4.dp, RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .background(cardBgColor)
                                .border(
                                    width = if (card.isDragging) 2.dp else 1.dp,
                                    color = if (card.isDragging) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .combinedClickable(
                                    onLongClick = { viewModel.removeCard(card.id) },
                                    onClick = { /* dragging handled by pointerInput */ }
                                )
                                .pointerInput(card.id) {
                                    detectDragGestures(
                                        onDragStart = {
                                            viewModel.startDragging(card.id)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            // Convert pixel offsets to DP for ViewModel logic
                                            val dxDp = dragAmount.x / density.density
                                            val dyDp = dragAmount.y / density.density
                                            viewModel.updateCardPosition(card.id, dxDp, dyDp)
                                        },
                                        onDragEnd = {
                                            viewModel.endDragging(card.id)
                                        },
                                        onDragCancel = {
                                            viewModel.endDragging(card.id)
                                        }
                                    )
                                }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = card.element.symbol,
                                    color = elementTextColor,
                                    fontSize = if (card.element.symbol.length > 3) 15.sp else 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = card.element.name,
                                    color = elementTextColor.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Notification overlay at the top of the workspace
                    androidx.compose.animation.AnimatedVisibility(
                        visible = notification != null,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    ) {
                        notification?.let { notif ->
                            val glowBg = if (notif.isNewDiscovery) Color(100, 220, 150) else Color(50, 80, 160)
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = sidebarBg
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .border(1.5.dp, glowBg, RoundedCornerShape(12.dp))
                                    .shadow(8.dp, RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = glowBg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = notif.text,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ================== BOTTOM STATUS BAR ==================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(sidebarBg)
                .border(width = 1.dp, color = borderColor)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "LABORATORİYA REJİMİ",
                color = textSecondary,
                fontSize = 8.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "v1.2.0-STABLE",
                color = Color(100, 220, 150), // Green #64DC96
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // Sidebar Floating Drag Shadow
    draggedSidebarElement?.let { element ->
        val cardBgColor = Color(element.r, element.g, element.b)
        val elementTextColor = if (element.isLightText) Color.White else Color(30, 30, 30)

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        draggedSidebarOffset.x.roundToInt() - 100, // half width of drag
                        draggedSidebarOffset.y.roundToInt() - 29  // half height of drag
                    )
                }
                .size(width = 200.dp, height = 58.dp)
                .shadow(12.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(cardBgColor)
                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = element.symbol,
                        color = elementTextColor,
                        fontSize = if (element.symbol.length > 3) 12.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = element.name,
                    color = elementTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
