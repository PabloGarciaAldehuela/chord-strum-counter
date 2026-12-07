package dev.pablocoding.contadorderasgueosdeacordes.presentation.clock

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.ChromaticNote
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.ChromaticWheelData
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.NoteNotationMode
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.OpenPositionNote
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.AmberGold
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.AmberLight
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.ChordCounterTheme
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.EbonyDark
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.IvoryBone
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.PhosphorBronze
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.SpruceCream
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.StringSilver
import dev.pablocoding.contadorderasgueosdeacordes.ui.theme.SurfaceDark

private val DarkNoteTextColor = Color(0xFF221100).toArgb()

private data class OpenFretboardGeometry(
    val leftPad: Float,
    val topPad: Float,
    val gridWidth: Float,
    val gridHeight: Float,
    val stringSpacing: Float,
    val fretSpacing: Float,
    val openNoteY: Float,
    val circleRadius: Float
) {
    fun stringX(stringIndex: Int): Float = leftPad + stringIndex * stringSpacing

    fun fretCenterY(fret: Int): Float =
        if (fret == 0) openNoteY else topPad + (fret - 0.5f) * fretSpacing

    fun noteCenter(note: OpenPositionNote): Offset =
        Offset(stringX(note.stringIndex), fretCenterY(note.fret))
}

private fun computeOpenFretboardGeometry(
    width: Float,
    height: Float,
    density: Density
): OpenFretboardGeometry = with(density) {
    val leftPad = 34.dp.toPx()
    val rightPad = 26.dp.toPx()
    val topPad = 54.dp.toPx()
    val bottomPad = 24.dp.toPx()

    val gridWidth = (width - leftPad - rightPad).coerceAtLeast(1f)
    val gridHeight = (height - topPad - bottomPad).coerceAtLeast(1f)
    val stringSpacing = gridWidth / 5f
    val fretSpacing = gridHeight / ChromaticWheelData.OPEN_POSITION_DISPLAY_FRETS
    val circleRadius = (stringSpacing * 0.39f).coerceIn(13.dp.toPx(), 20.dp.toPx())
    val openNoteY = topPad - circleRadius - 8.dp.toPx()

    OpenFretboardGeometry(
        leftPad = leftPad,
        topPad = topPad,
        gridWidth = gridWidth,
        gridHeight = gridHeight,
        stringSpacing = stringSpacing,
        fretSpacing = fretSpacing,
        openNoteY = openNoteY,
        circleRadius = circleRadius
    )
}

@Composable
fun OpenPositionFretboardCard(
    selectedNote: ChromaticNote,
    selectedOpenPosition: OpenPositionNote?,
    matchingNotes: List<OpenPositionNote>,
    notationMode: NoteNotationMode,
    isAudioEnabled: Boolean,
    onNoteTapped: (OpenPositionNote) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "🎵 Open Position Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "All natural notes on frets 0–3 (Standard tuning E A D G B E). Tap any note to hear it and highlight its octaves.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EbonyDark, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                OpenPositionFretboardCanvas(
                    notes = ChromaticWheelData.OPEN_POSITION_NATURAL_NOTES,
                    selectedPitchClass = selectedNote.pitchClass,
                    selectedOpenPosition = selectedOpenPosition,
                    notationMode = notationMode,
                    onNoteTapped = onNoteTapped,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .height(336.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OpenPositionDetailBanner(
                selectedNote = selectedNote,
                selectedOpenPosition = selectedOpenPosition,
                matchingNotes = matchingNotes,
                notationMode = notationMode,
                isAudioEnabled = isAudioEnabled,
                onNoteTapped = onNoteTapped
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "💡 E–F and B–C sit 1 fret apart; all other natural notes skip 1 fret.",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenPositionDetailBanner(
    selectedNote: ChromaticNote,
    selectedOpenPosition: OpenPositionNote?,
    matchingNotes: List<OpenPositionNote>,
    notationMode: NoteNotationMode,
    isAudioEnabled: Boolean,
    onNoteTapped: (OpenPositionNote) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (matchingNotes.isNotEmpty()) AmberGold.copy(alpha = 0.4f) else PhosphorBronze.copy(alpha = 0.25f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selectedOpenPosition != null) {
                    Modifier.clickable { onNoteTapped(selectedOpenPosition) }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (selectedNote.isNatural) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val badgeRaw = when (notationMode) {
                            NoteNotationMode.SOLFEGE -> selectedNote.nameSolfege
                            NoteNotationMode.LETTERS, NoteNotationMode.DUAL -> selectedNote.nameLetters
                        }
                        val badgeText = if (selectedNote.isNatural) {
                            badgeRaw
                        } else {
                            badgeRaw.replace(" / ", "\n")
                        }
                        Text(
                            text = badgeText,
                            fontSize = if (selectedNote.isNatural) 14.sp else 9.5.sp,
                            lineHeight = 11.sp,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedNote.isNatural) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    when {
                        selectedOpenPosition != null -> {
                            val fretLabel = if (selectedOpenPosition.fret == 0) {
                                "Open (Fret 0)"
                            } else {
                                "Fret ${selectedOpenPosition.fret}"
                            }
                            Text(
                                text = "${selectedOpenPosition.stringLabel} · $fretLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pitch: ${selectedOpenPosition.note.displayWithOctave(selectedOpenPosition.octave, notationMode)} · Tap to replay",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        matchingNotes.isNotEmpty() -> {
                            val spotWord = if (matchingNotes.size == 1) "spot" else "spots"
                            Text(
                                text = "${selectedNote.singleLineName(notationMode)} in Open Position (${matchingNotes.size} $spotWord)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap a position below or on the diagram to hear its octave:",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            Text(
                                text = "${selectedNote.singleLineName(notationMode)} — Accidental",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Open position highlights natural notes (frets 0–3). Check Fretboard for all notes.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (selectedOpenPosition != null) {
                    Icon(
                        imageVector = if (isAudioEnabled) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeMute
                        },
                        contentDescription = if (isAudioEnabled) "Replay pitch" else "Audio muted",
                        tint = if (isAudioEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (matchingNotes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingNotes.forEach { pos ->
                        val isActive = selectedOpenPosition != null &&
                            selectedOpenPosition.stringIndex == pos.stringIndex &&
                            selectedOpenPosition.fret == pos.fret
                        val fretShort = if (pos.fret == 0) "Open" else "Fr ${pos.fret}"
                        val stringShort = pos.stringLabel.substringBefore(" ")
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isActive) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { onNoteTapped(pos) }
                        ) {
                            Text(
                                text = "$stringShort · $fretShort (${pos.note.displayWithOctave(pos.octave, notationMode)})",
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenPositionFretboardCanvas(
    notes: List<OpenPositionNote>,
    selectedPitchClass: Int,
    selectedOpenPosition: OpenPositionNote?,
    notationMode: NoteNotationMode,
    onNoteTapped: (OpenPositionNote) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnNoteTapped by rememberUpdatedState(onNoteTapped)
    val density = LocalDensity.current

    val paintNoteMain = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val paintNoteSub = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }
    val paintFretLabel = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = SpruceCream.copy(alpha = 0.7f).toArgb()
        }
    }
    val paintStringLabel = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = SpruceCream.copy(alpha = 0.75f).toArgb()
        }
    }

    val strokeDefault = remember(density) { with(density) { Stroke(width = 1.5.dp.toPx()) } }
    val strokeMatch = remember(density) { with(density) { Stroke(width = 2.dp.toPx()) } }
    val strokeExact = remember(density) { with(density) { Stroke(width = 2.5.dp.toPx()) } }

    val selectedNote = ChromaticWheelData.NOTES[selectedPitchClass.coerceIn(0, 11)]

    Canvas(
        modifier = modifier
            .semantics {
                contentDescription =
                    "Open Position Notes diagram across frets 0 to 3. Highlighted note: ${selectedNote.compactDualName()}. Tap any natural note circle to hear its pitch."
            }
            .pointerInput(notes) {
                detectTapGestures { tapOffset ->
                    val geometry = computeOpenFretboardGeometry(
                        width = size.width.toFloat(),
                        height = size.height.toFloat(),
                        density = this
                    )
                    val hitRadiusSq = (geometry.circleRadius + 8.dp.toPx()).let { it * it }
                    var closest: OpenPositionNote? = null
                    var closestDistSq = Float.MAX_VALUE
                    for (openNote in notes) {
                        val center = geometry.noteCenter(openNote)
                        val dx = tapOffset.x - center.x
                        val dy = tapOffset.y - center.y
                        val distSq = dx * dx + dy * dy
                        if (distSq <= hitRadiusSq && distSq < closestDistSq) {
                            closestDistSq = distSq
                            closest = openNote
                        }
                    }
                    closest?.let { currentOnNoteTapped(it) }
                }
            }
    ) {
        val geometry = computeOpenFretboardGeometry(
            width = size.width,
            height = size.height,
            density = this
        )

        // Fingerboard tonewood backdrop
        drawRect(
            color = SurfaceDark,
            topLeft = Offset(geometry.leftPad, geometry.topPad),
            size = Size(geometry.gridWidth, geometry.gridHeight)
        )

        // Inlay marker dots at Fret 3 and Fret 5
        val centerX = geometry.leftPad + geometry.gridWidth / 2f
        val inlayColor = IvoryBone.copy(alpha = 0.16f)
        val inlayRadius = 4.5.dp.toPx()
        drawCircle(inlayColor, radius = inlayRadius, center = Offset(centerX, geometry.fretCenterY(3)))
        drawCircle(inlayColor, radius = inlayRadius, center = Offset(centerX, geometry.fretCenterY(5)))

        // Fret wires (1 to 5)
        for (f in 1..ChromaticWheelData.OPEN_POSITION_DISPLAY_FRETS) {
            val fy = geometry.topPad + f * geometry.fretSpacing
            drawLine(
                color = PhosphorBronze.copy(alpha = if (f == 3 || f == 5) 0.6f else 0.4f),
                start = Offset(geometry.leftPad, fy),
                end = Offset(geometry.leftPad + geometry.gridWidth, fy),
                strokeWidth = 1.6.dp.toPx()
            )
        }

        // Strings (6th Low E on left .. 1st High E on right)
        for (s in 0 until 6) {
            val sx = geometry.stringX(s)
            val gauge = (1.0f + (5 - s) * 0.42f).dp.toPx()
            val stringColor = if (s < 3) {
                PhosphorBronze.copy(alpha = 0.85f)
            } else {
                StringSilver.copy(alpha = 0.78f)
            }
            drawLine(
                color = stringColor,
                start = Offset(sx, geometry.topPad),
                end = Offset(sx, geometry.topPad + geometry.gridHeight),
                strokeWidth = gauge
            )
        }

        // Thick bone nut at top of fretboard
        val nutOverhang = 3.dp.toPx()
        drawLine(
            color = IvoryBone,
            start = Offset(geometry.leftPad - nutOverhang, geometry.topPad),
            end = Offset(geometry.leftPad + geometry.gridWidth + nutOverhang, geometry.topPad),
            strokeWidth = 5.dp.toPx()
        )

        // Fret numbers on left margin (1..5)
        paintFretLabel.textSize = 11.sp.toPx()
        val fretLabelX = geometry.leftPad - geometry.circleRadius - 8.dp.toPx()
        val fretTextOffset = (paintFretLabel.descent() + paintFretLabel.ascent()) / 2f
        for (f in 1..ChromaticWheelData.OPEN_POSITION_DISPLAY_FRETS) {
            drawContext.canvas.nativeCanvas.drawText(
                "$f",
                fretLabelX,
                geometry.fretCenterY(f) - fretTextOffset,
                paintFretLabel
            )
        }

        // String number labels along bottom (6..1)
        paintStringLabel.textSize = 11.sp.toPx()
        val stringLabelY = geometry.topPad + geometry.gridHeight + 17.dp.toPx()
        for (s in 0 until 6) {
            drawContext.canvas.nativeCanvas.drawText(
                "${6 - s}",
                geometry.stringX(s),
                stringLabelY,
                paintStringLabel
            )
        }

        // Draw all 17 open-position natural note markers
        val rRatio = geometry.circleRadius / 18.dp.toPx()
        val ivoryArgb = IvoryBone.toArgb()

        for (openNote in notes) {
            val center = geometry.noteCenter(openNote)
            val isExact = selectedOpenPosition != null &&
                selectedOpenPosition.stringIndex == openNote.stringIndex &&
                selectedOpenPosition.fret == openNote.fret
            val isMatch = openNote.note.pitchClass == selectedPitchClass

            if (isExact) {
                drawCircle(
                    color = AmberGold.copy(alpha = 0.3f),
                    radius = geometry.circleRadius + 4.dp.toPx(),
                    center = center
                )
            }

            val fillColor = when {
                isExact -> AmberLight
                isMatch -> AmberGold
                else -> EbonyDark
            }
            val borderColor = when {
                isExact || isMatch -> IvoryBone
                else -> PhosphorBronze.copy(alpha = 0.75f)
            }
            val borderStroke = when {
                isExact -> strokeExact
                isMatch -> strokeMatch
                else -> strokeDefault
            }

            drawCircle(
                color = fillColor,
                radius = geometry.circleRadius,
                center = center
            )
            drawCircle(
                color = borderColor,
                radius = geometry.circleRadius,
                center = center,
                style = borderStroke
            )

            drawOpenNoteLabel(
                note = openNote.note,
                mode = notationMode,
                center = center,
                textColorArgb = if (isExact || isMatch) DarkNoteTextColor else ivoryArgb,
                rRatio = rRatio,
                paintMain = paintNoteMain,
                paintSub = paintNoteSub
            )
        }
    }
}

private fun DrawScope.drawOpenNoteLabel(
    note: ChromaticNote,
    mode: NoteNotationMode,
    center: Offset,
    textColorArgb: Int,
    rRatio: Float,
    paintMain: Paint,
    paintSub: Paint
) {
    val canvas = drawContext.canvas.nativeCanvas
    paintMain.color = textColorArgb
    paintSub.color = textColorArgb
    paintSub.alpha = 215

    when (mode) {
        NoteNotationMode.LETTERS -> {
            paintMain.textSize = 14.5f.sp.toPx() * rRatio
            val yOffset = (paintMain.descent() + paintMain.ascent()) / 2f
            canvas.drawText(note.nameLetters, center.x, center.y - yOffset, paintMain)
        }
        NoteNotationMode.SOLFEGE -> {
            paintMain.textSize = 11.5f.sp.toPx() * rRatio
            val yOffset = (paintMain.descent() + paintMain.ascent()) / 2f
            canvas.drawText(note.nameSolfege, center.x, center.y - yOffset, paintMain)
        }
        NoteNotationMode.DUAL -> {
            paintMain.textSize = 11.5f.sp.toPx() * rRatio
            paintSub.textSize = 8.8f.sp.toPx() * rRatio
            canvas.drawText(note.nameLetters, center.x, center.y - 1.5f.dp.toPx() * rRatio, paintMain)
            canvas.drawText(note.nameSolfege, center.x, center.y + 10.dp.toPx() * rRatio, paintSub)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120E0D)
@Composable
private fun OpenPositionFretboardCardDualPreview() {
    val defaultPos = ChromaticWheelData.openPositionNotesFor(0).first()
    ChordCounterTheme(darkTheme = true) {
        OpenPositionFretboardCard(
            selectedNote = ChromaticWheelData.NOTES[0],
            selectedOpenPosition = defaultPos,
            matchingNotes = ChromaticWheelData.openPositionNotesFor(0),
            notationMode = NoteNotationMode.DUAL,
            isAudioEnabled = true,
            onNoteTapped = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8F0)
@Composable
private fun OpenPositionFretboardCardLightPreview() {
    ChordCounterTheme(darkTheme = false) {
        OpenPositionFretboardCard(
            selectedNote = ChromaticWheelData.NOTES[1], // C# / Db accidental
            selectedOpenPosition = null,
            matchingNotes = emptyList(),
            notationMode = NoteNotationMode.SOLFEGE,
            isAudioEnabled = true,
            onNoteTapped = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF120E0D)
@Composable
private fun OpenPositionFretboardCardLettersPreview() {
    ChordCounterTheme(darkTheme = true) {
        OpenPositionFretboardCard(
            selectedNote = ChromaticWheelData.NOTES[5], // F
            selectedOpenPosition = null,
            matchingNotes = ChromaticWheelData.openPositionNotesFor(5),
            notationMode = NoteNotationMode.LETTERS,
            isAudioEnabled = true,
            onNoteTapped = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
