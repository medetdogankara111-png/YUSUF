package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.WordNoteDatabase
import com.example.data.repository.VocabularyRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: WordNoteDatabase
    private lateinit var repository: VocabularyRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WordNoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = VocabularyRepository(db.wordDao(), db.wordNoteDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches WORDNOTE`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("WORDNOTE", appName)
    }

    @Test
    fun `vocabulary CRUD persistence and JSON roundtrip`() = runTest {
        val addRes = repository.addWord(
            english = "Resilient",
            turkish = "Dayanıklı",
            exampleSentence = "Stay resilient.",
            category = "Akademik",
            noteColorIndex = 0
        )
        assertTrue(addRes.isSuccess)

        val words = repository.getAllWordsOnce()
        assertEquals(1, words.size)
        assertEquals("Resilient", words[0].english)

        val json = repository.exportToJson(words)
        repository.deleteAllVocabulary()
        assertEquals(0, repository.getAllWordsOnce().size)

        val imported = repository.importFromJson(json)
        assertTrue(imported.isSuccess)
        assertEquals(1, imported.getOrNull())
        assertEquals("Dayanıklı", repository.getAllWordsOnce().first().turkish)
    }
}
