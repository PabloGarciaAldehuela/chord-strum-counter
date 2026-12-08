package dev.pablocoding.contadorderasgueosdeacordes.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetChordLibraryUseCaseTest {

    private lateinit var useCase: GetChordLibraryUseCase

    @Before
    fun setUp() {
        useCase = GetChordLibraryUseCase()
    }

    @Test
    fun `invoke returns non-empty list of guitar chords`() {
        val chords = useCase()
        assertTrue(chords.isNotEmpty())
        assertTrue(chords.any { it.name == "A" })
        assertTrue(chords.any { it.name == "D" })
        assertTrue(chords.any { it.name == "Em" })
        assertTrue(chords.any { it.name == "Big G" })
        assertTrue(chords.any { it.name == "Cadd9" })
        assertTrue(chords.any { it.name == "Dadd11/F#" })
        assertTrue(chords.any { it.name == "Fmaj7" })
        assertTrue(chords.any { it.name == "Fmaj7/C" })
        assertTrue(chords.any { it.name == "Mini F" })
        assertTrue(chords.any { it.name == "Bm" })
        assertTrue(chords.any { it.name == "Bm7" })
        assertTrue(chords.any { it.name == "Bm7 (Barre)" })
    }

    @Test
    fun `getChord returns chord when found case-insensitively`() {
        val chord = useCase.getChord("am")
        assertNotNull(chord)
        assertEquals("Am", chord?.name)
        assertEquals("A Minor", chord?.fullName)

        val cadd9 = useCase.getChord("cadd9")
        assertNotNull(cadd9)
        assertEquals("Cadd9", cadd9?.name)
        assertEquals("C Added 9th", cadd9?.fullName)

        val fmaj7 = useCase.getChord("fmaj7")
        assertNotNull(fmaj7)
        assertEquals("Fmaj7", fmaj7?.name)
        assertEquals("F Major 7", fmaj7?.fullName)

        val fmaj7OverC = useCase.getChord("fmaj7/c")
        assertNotNull(fmaj7OverC)
        assertEquals("Fmaj7/C", fmaj7OverC?.name)
        assertEquals("F Major 7 over C", fmaj7OverC?.fullName)

        val miniF = useCase.getChord("mini f")
        assertNotNull(miniF)
        assertEquals("Mini F", miniF?.name)
        assertEquals("F Major (The Mini F Chord)", miniF?.fullName)

        val bm = useCase.getChord("bminor")
        assertNotNull(bm)
        assertEquals("Bm", bm?.name)

        val bm7 = useCase.getChord("bmin7")
        assertNotNull(bm7)
        assertEquals("Bm7", bm7?.name)
        assertEquals("B Minor 7th (Open)", bm7?.fullName)

        val bm7Barre = useCase.getChord("bmin7 (barre)")
        assertNotNull(bm7Barre)
        assertEquals("Bm7 (Barre)", bm7Barre?.name)
        assertEquals("B Minor 7th (Barre)", bm7Barre?.fullName)
    }

    @Test
    fun `getChord returns null when chord name does not exist`() {
        val chord = useCase.getChord("Hmaj7_invalid")
        assertNull(chord)
    }
}
