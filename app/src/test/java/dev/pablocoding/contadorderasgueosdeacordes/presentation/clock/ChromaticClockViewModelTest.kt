package dev.pablocoding.contadorderasgueosdeacordes.presentation.clock

import dev.pablocoding.contadorderasgueosdeacordes.data.datasource.PreferencesDataSource
import dev.pablocoding.contadorderasgueosdeacordes.domain.audio.PitchMath
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.ChromaticWheelData
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.NoteNotationMode
import dev.pablocoding.contadorderasgueosdeacordes.domain.usecase.PlayTunerSoundUseCase
import dev.pablocoding.contadorderasgueosdeacordes.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChromaticClockViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val preferencesDataSource: PreferencesDataSource = mockk(relaxed = true)
    private val playTunerSoundUseCase: PlayTunerSoundUseCase = mockk(relaxed = true)

    private lateinit var viewModel: ChromaticClockViewModel

    @Before
    fun setUp() {
        coEvery { preferencesDataSource.getNoteClockNotation() } returns NoteNotationMode.DUAL
        viewModel = ChromaticClockViewModel(preferencesDataSource, playTunerSoundUseCase)
    }

    @Test
    fun defaultStateLoadsCorrectly() = runTest {
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(0, state.selectedPitchClass) // C
        assertEquals("C", state.selectedNote.nameLetters)
        assertEquals("Do", state.selectedNote.nameSolfege)
        assertEquals(NoteNotationMode.DUAL, state.notationMode)
        assertTrue(state.isAudioEnabled)
        assertEquals(0, state.selectedTab)
    }

    @Test
    fun selectPitchClassUpdatesStateAndPlaysAudio() = runTest {
        advanceUntilIdle()

        // Select note 4 (E)
        viewModel.selectPitchClass(4, playAudio = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.selectedPitchClass)
        assertEquals("E", state.selectedNote.nameLetters)
        assertTrue(state.selectedNote.isGluedWithNext) // E is glued to F!

        coVerify { playTunerSoundUseCase.referenceTone(any()) }
    }

    @Test
    fun setNotationModeUpdatesStateAndSavesToPreferences() = runTest {
        advanceUntilIdle()

        viewModel.setNotationMode(NoteNotationMode.SOLFEGE)
        advanceUntilIdle()

        assertEquals(NoteNotationMode.SOLFEGE, viewModel.uiState.value.notationMode)
        coVerify { preferencesDataSource.saveNoteClockNotation(NoteNotationMode.SOLFEGE) }
    }

    @Test
    fun walkFretOnLowEUpdatesPitchClass() = runTest {
        advanceUntilIdle()

        // On 6th string (Low E, pitch 4): Fret 1 should be F (pitch 5)
        viewModel.setWalkString(0)
        viewModel.setWalkFret(1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.walkFret)
        assertEquals(5, state.selectedPitchClass)
        assertEquals("F", state.selectedNote.nameLetters)
    }

    @Test
    fun intervalCalculatorCalculatesSemitonesBetweenRootAndTarget() = runTest {
        advanceUntilIdle()

        // Root = C (0), Target = G (7)
        viewModel.setCalcRoot(0)
        viewModel.setCalcTarget(7)

        val state = viewModel.uiState.value
        assertEquals(7, state.semitoneDistance)
        assertEquals("Perfect 5th", state.intervalInfo.first)
    }

    @Test
    fun toggleAudioMutesTonePlayback() = runTest {
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isAudioEnabled)

        viewModel.toggleAudio()
        assertFalse(viewModel.uiState.value.isAudioEnabled)
        verify(exactly = 1) { playTunerSoundUseCase.stop() }

        // When muted, playCurrentNote should not trigger audio playback
        viewModel.playCurrentNote()
        advanceUntilIdle()
        coVerify(exactly = 0) { playTunerSoundUseCase.referenceTone(any()) }
    }

    @Test
    fun playCurrentNotePlaysToneWhenAudioIsEnabled() = runTest {
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isAudioEnabled)

        viewModel.playCurrentNote()
        advanceUntilIdle()
        coVerify(exactly = 1) { playTunerSoundUseCase.referenceTone(any()) }
    }

    @Test
    fun playPitchPlaysToneWhenAudioIsEnabled() = runTest {
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isAudioEnabled)

        viewModel.playPitch(7) // G
        advanceUntilIdle()
        coVerify(atLeast = 1) { playTunerSoundUseCase.referenceTone(any()) }

        viewModel.toggleAudio()
        viewModel.playPitch(7)
        advanceUntilIdle()
        // verify no additional invocations occurred while muted
        coVerify(exactly = 1) { playTunerSoundUseCase.referenceTone(any()) }
    }

    @Test
    fun setSelectedTabSupportsAllFourTabsAndClampsOutOfRange() = runTest {
        advanceUntilIdle()

        viewModel.setSelectedTab(ChromaticClockViewModel.TAB_OPEN_NOTES)
        assertEquals(1, viewModel.uiState.value.selectedTab)

        viewModel.setSelectedTab(ChromaticClockViewModel.TAB_THEORY)
        assertEquals(3, viewModel.uiState.value.selectedTab)

        viewModel.setSelectedTab(99)
        assertEquals(3, viewModel.uiState.value.selectedTab)

        viewModel.setSelectedTab(-5)
        assertEquals(0, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun selectOpenPositionNoteUpdatesWheelStateAndPlaysExactPhysicalPitch() = runTest {
        advanceUntilIdle()

        val highEOpen = ChromaticWheelData.OPEN_POSITION_NATURAL_NOTES.first {
            it.stringNumber == 1 && it.fret == 0
        }
        viewModel.selectOpenPositionNote(highEOpen)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.selectedPitchClass) // E
        assertEquals(highEOpen, state.selectedOpenPosition)
        assertEquals(3, state.openPositionMatches.size) // E2, E3, E4

        val expectedHz = PitchMath.midiToFrequency(64) // E4
        coVerify(exactly = 1) { playTunerSoundUseCase.referenceTone(match { kotlin.math.abs(it - expectedHz) < 0.01 }) }
    }

    @Test
    fun selectOpenPositionNoteRespectsAudioMute() = runTest {
        advanceUntilIdle()

        viewModel.toggleAudio()
        val f2 = ChromaticWheelData.OPEN_POSITION_NATURAL_NOTES.first {
            it.stringNumber == 6 && it.fret == 1
        }
        viewModel.selectOpenPositionNote(f2)
        advanceUntilIdle()

        assertEquals(5, viewModel.uiState.value.selectedPitchClass)
        assertEquals(f2, viewModel.uiState.value.selectedOpenPosition)
        coVerify(exactly = 0) { playTunerSoundUseCase.referenceTone(any()) }
    }

    @Test
    fun selectingDifferentPitchClassOrWalkingFretClearsSelectedOpenPosition() = runTest {
        advanceUntilIdle()

        val c3 = ChromaticWheelData.OPEN_POSITION_NATURAL_NOTES.first {
            it.stringNumber == 5 && it.fret == 3
        }
        viewModel.selectOpenPositionNote(c3)
        assertEquals(c3, viewModel.uiState.value.selectedOpenPosition)

        // Re-selecting same pitch class keeps selectedOpenPosition
        viewModel.selectPitchClass(0, playAudio = false)
        assertEquals(c3, viewModel.uiState.value.selectedOpenPosition)

        // Selecting G (7) clears selectedOpenPosition and updates openPositionMatches
        viewModel.selectPitchClass(7, playAudio = false)
        assertEquals(null, viewModel.uiState.value.selectedOpenPosition)
        assertEquals(3, viewModel.uiState.value.openPositionMatches.size)

        // Walking fret clears selectedOpenPosition as well
        viewModel.selectOpenPositionNote(c3)
        viewModel.setWalkFret(2)
        assertEquals(null, viewModel.uiState.value.selectedOpenPosition)
    }
}
