package dev.pablocoding.contadorderasgueosdeacordes.presentation.clock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.pablocoding.contadorderasgueosdeacordes.data.datasource.PreferencesDataSource
import dev.pablocoding.contadorderasgueosdeacordes.domain.audio.PitchMath
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.ChromaticNote
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.ChromaticWheelData
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.GuitarFretPosition
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.NoteNotationMode
import dev.pablocoding.contadorderasgueosdeacordes.domain.model.theory.OpenPositionNote
import dev.pablocoding.contadorderasgueosdeacordes.domain.usecase.PlayTunerSoundUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChromaticClockUiState(
    val selectedPitchClass: Int = 0, // C by default
    val notationMode: NoteNotationMode = NoteNotationMode.DUAL,
    val selectedTab: Int = 0, // 0 = Fretboard, 1 = Open Notes, 2 = Intervals, 3 = Theory Rules
    val walkStringIndex: Int = 0, // 0 = 6th string (Low E)
    val walkFret: Int = 0,
    val calcRootPitchClass: Int = 0, // C
    val calcTargetPitchClass: Int = 7, // G (5th)
    val isAudioEnabled: Boolean = true,
    val selectedOpenPosition: OpenPositionNote? = null
) {
    val selectedNote: ChromaticNote
        get() = ChromaticWheelData.NOTES[selectedPitchClass.coerceIn(0, 11)]

    val fretPositions: List<GuitarFretPosition>
        get() = ChromaticWheelData.fretPositionsFor(selectedPitchClass)

    val openPositionMatches: List<OpenPositionNote>
        get() = ChromaticWheelData.openPositionNotesFor(selectedPitchClass)

    val semitoneDistance: Int
        get() = ChromaticWheelData.semitonesBetween(calcRootPitchClass, calcTargetPitchClass)

    val intervalInfo: Pair<String, String>
        get() = ChromaticWheelData.intervalName(semitoneDistance)
}

@HiltViewModel
class ChromaticClockViewModel @Inject constructor(
    private val preferencesDataSource: PreferencesDataSource,
    private val playTunerSoundUseCase: PlayTunerSoundUseCase
) : ViewModel() {

    companion object {
        const val TAB_FRETBOARD = 0
        const val TAB_OPEN_NOTES = 1
        const val TAB_INTERVALS = 2
        const val TAB_THEORY = 3
        private const val TAB_COUNT = 4
    }

    private val _uiState = MutableStateFlow(ChromaticClockUiState())
    val uiState: StateFlow<ChromaticClockUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedMode = preferencesDataSource.getNoteClockNotation()
            _uiState.update { it.copy(notationMode = savedMode) }
        }
    }

    fun selectPitchClass(pitchClass: Int, playAudio: Boolean = true) {
        val normalized = Math.floorMod(pitchClass, 12)
        _uiState.update { state ->
            val keptOpenPosition = state.selectedOpenPosition?.takeIf {
                it.note.pitchClass == normalized
            }
            state.copy(
                selectedPitchClass = normalized,
                selectedOpenPosition = keptOpenPosition
            )
        }
        if (playAudio && _uiState.value.isAudioEnabled) {
            playToneForPitchClass(normalized)
        }
    }

    fun selectOpenPositionNote(openNote: OpenPositionNote) {
        _uiState.update {
            it.copy(
                selectedPitchClass = openNote.note.pitchClass,
                selectedOpenPosition = openNote
            )
        }
        if (_uiState.value.isAudioEnabled) {
            playMidiTone(openNote.midiNote)
        }
    }

    fun setNotationMode(mode: NoteNotationMode) {
        _uiState.update { it.copy(notationMode = mode) }
        viewModelScope.launch {
            preferencesDataSource.saveNoteClockNotation(mode)
        }
    }

    fun setSelectedTab(tabIndex: Int) {
        _uiState.update { it.copy(selectedTab = tabIndex.coerceIn(0, TAB_COUNT - 1)) }
    }

    fun setWalkString(stringIndex: Int) {
        val safeString = stringIndex.coerceIn(0, 5)
        val currentFret = _uiState.value.walkFret
        val pitchClass = ChromaticWheelData.pitchClassAt(safeString, currentFret)
        _uiState.update {
            it.copy(
                walkStringIndex = safeString,
                selectedPitchClass = pitchClass,
                selectedOpenPosition = null
            )
        }
        if (_uiState.value.isAudioEnabled) {
            playToneForPitchClass(pitchClass)
        }
    }

    fun setWalkFret(fret: Int) {
        val safeFret = fret.coerceIn(0, 12)
        val currentString = _uiState.value.walkStringIndex
        val pitchClass = ChromaticWheelData.pitchClassAt(currentString, safeFret)
        _uiState.update {
            it.copy(
                walkFret = safeFret,
                selectedPitchClass = pitchClass,
                selectedOpenPosition = null
            )
        }
        if (_uiState.value.isAudioEnabled) {
            playToneForPitchClass(pitchClass)
        }
    }

    fun setCalcRoot(pitchClass: Int) {
        _uiState.update { it.copy(calcRootPitchClass = Math.floorMod(pitchClass, 12)) }
    }

    fun setCalcTarget(pitchClass: Int) {
        _uiState.update { it.copy(calcTargetPitchClass = Math.floorMod(pitchClass, 12)) }
    }

    fun toggleAudio() {
        val nextEnabled = !_uiState.value.isAudioEnabled
        _uiState.update { it.copy(isAudioEnabled = nextEnabled) }
        if (!nextEnabled) {
            playTunerSoundUseCase.stop()
        }
    }

    fun playCurrentNote() {
        if (_uiState.value.isAudioEnabled) {
            playToneForPitchClass(_uiState.value.selectedPitchClass)
        }
    }

    fun playPitch(pitchClass: Int) {
        if (_uiState.value.isAudioEnabled) {
            playToneForPitchClass(pitchClass)
        }
    }

    private fun playToneForPitchClass(pitchClass: Int) {
        val note = ChromaticWheelData.NOTES[pitchClass.coerceIn(0, 11)]
        playMidiTone(note.baseMidi)
    }

    private fun playMidiTone(midiNote: Int) {
        viewModelScope.launch {
            val frequencyHz = PitchMath.midiToFrequency(midiNote)
            playTunerSoundUseCase.referenceTone(frequencyHz)
        }
    }

    override fun onCleared() {
        super.onCleared()
        playTunerSoundUseCase.stop()
    }
}
