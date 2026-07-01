package com.example.game

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.database.ElementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class WorkspaceCard(
    val id: String = UUID.randomUUID().toString(),
    val element: Element,
    val x: Float, // relative to workspace, in dp
    val y: Float, // relative to workspace, in dp
    val scale: Float = 1f, // for the initial pop/pulse effect
    val isDragging: Boolean = false
)

data class Particle(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    val maxLife: Int,
    var life: Int = maxLife
)

data class MergeRing(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val color: Color,
    val maxRadius: Float = 120f,
    var radius: Float = 10f,
    val maxLife: Int = 30,
    var life: Int = maxLife
)

data class GameNotification(
    val text: String,
    val isNewDiscovery: Boolean,
    val totalFrames: Int,
    var framesLeft: Int
)

class GameViewModel(private val repository: ElementRepository) : ViewModel() {

    // Discovered elements
    val discoveredSymbols: StateFlow<Set<String>> = repository.discoveredSymbols
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ElementRegistry.startingElements.map { it.symbol }.toSet()
        )

    // Workspace cards
    private val _workspaceCards = MutableStateFlow<List<WorkspaceCard>>(emptyList())
    val workspaceCards: StateFlow<List<WorkspaceCard>> = _workspaceCards.asStateFlow()

    // Particles
    private val _particles = MutableStateFlow<List<Particle>>(emptyList())
    val particles: StateFlow<List<Particle>> = _particles.asStateFlow()

    // Rings
    private val _rings = MutableStateFlow<List<MergeRing>>(emptyList())
    val rings: StateFlow<List<MergeRing>> = _rings.asStateFlow()

    // Active notification message
    private val _notification = MutableStateFlow<GameNotification?>(null)
    val notification: StateFlow<GameNotification?> = _notification.asStateFlow()

    // Workspace size in dp, passed from UI
    private var workspaceWidthDp = 500f
    private var workspaceHeightDp = 500f
    private val cardSizeDp = 80f

    // Fullscreen state
    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    fun toggleFullscreen() {
        _isFullscreen.value = !_isFullscreen.value
    }

    fun updateWorkspaceSize(width: Float, height: Float) {
        workspaceWidthDp = width
        workspaceHeightDp = height
    }

    // Add card to workspace
    fun addCardToWorkspace(element: Element, x: Float, y: Float) {
        val clampedX = x.coerceIn(0f, (workspaceWidthDp - cardSizeDp).coerceAtLeast(0f))
        val clampedY = y.coerceIn(0f, (workspaceHeightDp - cardSizeDp).coerceAtLeast(0f))
        val newCard = WorkspaceCard(element = element, x = clampedX, y = clampedY, scale = 1.2f)
        _workspaceCards.value = _workspaceCards.value + newCard
    }

    // Start dragging
    fun startDragging(cardId: String) {
        _workspaceCards.value = _workspaceCards.value.map {
            if (it.id == cardId) it.copy(isDragging = true) else it
        }
    }

    // Update position during drag
    fun updateCardPosition(cardId: String, dx: Float, dy: Float) {
        _workspaceCards.value = _workspaceCards.value.map {
            if (it.id == cardId) {
                val newX = (it.x + dx).coerceIn(0f, (workspaceWidthDp - cardSizeDp).coerceAtLeast(0f))
                val newY = (it.y + dy).coerceIn(0f, (workspaceHeightDp - cardSizeDp).coerceAtLeast(0f))
                it.copy(x = newX, y = newY)
            } else {
                it
            }
        }
    }

    // End dragging and check for mergers
    fun endDragging(cardId: String) {
        var draggedCard: WorkspaceCard? = null
        _workspaceCards.value = _workspaceCards.value.map {
            if (it.id == cardId) {
                val updated = it.copy(isDragging = false)
                draggedCard = updated
                updated
            } else {
                it
            }
        }

        val card = draggedCard ?: return
        checkForMergers(card)
    }

    // Remove specific card (for right-click / long-press deletion)
    fun removeCard(cardId: String) {
        _workspaceCards.value = _workspaceCards.value.filter { it.id != cardId }
    }

    // Clear entire workspace
    fun clearWorkspace() {
        _workspaceCards.value = emptyList()
        showNotification("🧹 Laboratoriya təmizləndi.", isNewDiscovery = false, frames = 120)
    }

    // Check if the dragged card overlaps and reacts with any other card
    private fun checkForMergers(card: WorkspaceCard) {
        val currentCards = _workspaceCards.value
        val otherCards = currentCards.filter { it.id != card.id && !it.isDragging }

        var merged = false
        for (other in otherCards) {
            // Collision check: if centers are closer than 70dp
            val centerX1 = card.x + cardSizeDp / 2
            val centerY1 = card.y + cardSizeDp / 2
            val centerX2 = other.x + cardSizeDp / 2
            val centerY2 = other.y + cardSizeDp / 2

            val dx = centerX1 - centerX2
            val dy = centerY1 - centerY2
            val distance = kotlin.math.sqrt(dx * dx + dy * dy)

            if (distance < 70f) {
                // Potential reaction: order-independent
                val symbols = setOf(card.element.symbol, other.element.symbol)
                val resultSymbol = ElementRegistry.reactions[symbols]

                if (resultSymbol != null) {
                    val resultElement = ElementRegistry.getElement(resultSymbol)
                    if (resultElement != null) {
                        // Merge! Remove both, place new at midpoint
                        val midX = (card.x + other.x) / 2
                        val midY = (card.y + other.y) / 2

                        _workspaceCards.value = _workspaceCards.value.filter { it.id != card.id && it.id != other.id }
                        addCardToWorkspace(resultElement, midX, midY)

                        // Trigger effects
                        triggerEffects(midX + cardSizeDp / 2, midY + cardSizeDp / 2, resultElement)

                        // Play bip sound
                        playSynthesizedSound()

                        // Check discovery state
                        val alreadyDiscovered = discoveredSymbols.value.contains(resultSymbol)
                        viewModelScope.launch {
                            if (!alreadyDiscovered) {
                                repository.discover(resultSymbol)
                                showNotification(
                                    text = "🎉 Yeni kəşf: ${resultElement.name} (${resultElement.symbol})!",
                                    isNewDiscovery = true,
                                    frames = 220
                                )
                            } else {
                                showNotification(
                                    text = "✅ ${resultElement.name} (${resultElement.symbol}) yarandı!",
                                    isNewDiscovery = false,
                                    frames = 150
                                )
                            }
                        }

                        merged = true
                        break
                    }
                }
            }
        }
    }

    // Trigger visual particles and rings
    private fun triggerEffects(cx: Float, cy: Float, element: Element) {
        // Rings
        val color = Color(element.r, element.g, element.b)
        val ring = MergeRing(x = cx, y = cy, color = color)
        _rings.value = _rings.value + ring

        // Particles: 60 particles as requested
        val colors = listOf(
            Color(255, 220, 80),  // Yellow
            Color(100, 220, 255), // Blue
            Color(180, 255, 120), // Green
            Color(255, 150, 80)   // Orange
        )

        val newParticles = List(60) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val speed = 2f + Random.nextFloat() * 6f
            val vx = (cos(angle) * speed).toFloat()
            val vy = (sin(angle) * speed).toFloat()
            val particleColor = colors.random()
            Particle(
                x = cx,
                y = cy,
                vx = vx,
                vy = vy,
                color = particleColor,
                size = 4f + Random.nextFloat() * 6f,
                maxLife = 30 + Random.nextInt(20)
            )
        }
        _particles.value = _particles.value + newParticles
    }

    // Temporary notifications
    private fun showNotification(text: String, isNewDiscovery: Boolean, frames: Int) {
        _notification.value = GameNotification(text, isNewDiscovery, frames, frames)
    }

    // Game loops: updates positions, alpha, etc. called each frame (approx 60fps)
    fun tickAnimations() {
        // Update particles
        _particles.value = _particles.value.mapNotNull {
            if (it.life <= 1) null
            else it.copy(
                x = it.x + it.vx * 0.8f,
                y = it.y + it.vy * 0.8f,
                life = it.life - 1
            )
        }

        // Update rings
        _rings.value = _rings.value.mapNotNull {
            if (it.life <= 1) null
            else it.copy(
                radius = it.radius + (it.maxRadius - it.radius) * 0.15f,
                life = it.life - 1
            )
        }

        // Update cards scale back to 1.0f
        _workspaceCards.value = _workspaceCards.value.map {
            if (it.scale > 1f) {
                it.copy(scale = (it.scale - 0.02f).coerceAtLeast(1f))
            } else {
                it
            }
        }

        // Update notification
        _notification.value = _notification.value?.let {
            if (it.framesLeft <= 1) null
            else it.copy(framesLeft = it.framesLeft - 1)
        }
    }

    // Play real synthesis sound using AudioTrack
    private fun playSynthesizedSound() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 44100
                val durationS = 0.15f
                val numSamples = (durationS * sampleRate).toInt()
                val sample = DoubleArray(numSamples)
                val buffer = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    // Sine wave chime sliding from E5 (659.25 Hz) to A5 (880 Hz)
                    val freq = 659.25 + 220.75 * (t / durationS)
                    val envelope = Math.exp(-t * 22.0) // quick exponential decay
                    sample[i] = Math.sin(2.0 * Math.PI * freq * t) * envelope
                    buffer[i] = (sample[i] * 32767).toInt().toShort()
                }

                val audioTrack = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    buffer.size * 2,
                    AudioTrack.MODE_STATIC
                )
                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                // sleep to play the static buffer, then release
                Thread.sleep(180)
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

class GameViewModelFactory(private val repository: ElementRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GameViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
