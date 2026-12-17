package com.hridoy.presence.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hridoy.presence.data.local.GameEntity
import com.hridoy.presence.data.local.HistoryEntity
import com.hridoy.presence.data.local.PresenceDatabase
import com.hridoy.presence.data.local.PresetEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PresenceDaoTest {
    private lateinit var database: PresenceDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PresenceDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun savesAndListsPresetHistoryAndGameRows() = runBlocking {
        val dao = database.presenceDao()
        dao.savePreset(
            PresetEntity(
                id = "preset-1", name = "Exploration", details = "Deep space", state = "Sector 7",
                largeImage = "", smallImage = "", largeImageText = "", smallImageText = "",
                buttonOneLabel = "", buttonOneUrl = "", buttonTwoLabel = "", buttonTwoUrl = "",
                startedAtEpochMillis = null, endsAtEpochMillis = null, activityType = "Playing",
                updatedAt = 1L
            )
        )
        dao.addHistory(HistoryEntity(name = "Exploration", details = "", state = "", occurredAt = 2L))
        dao.saveGame(GameEntity("com.example.game", "Game", "Android", 3L))

        assertEquals("Exploration", dao.observePresets().first().single().name)
        assertEquals(2L, dao.observeHistory().first().single().occurredAt)
        assertEquals("com.example.game", dao.observeGames().first().single().packageName)
    }
}
