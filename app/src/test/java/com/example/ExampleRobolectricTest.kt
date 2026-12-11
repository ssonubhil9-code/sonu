package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MessageEntity
import com.example.data.PulseChatDatabase
import com.example.data.PulseChatRepository
import kotlinx.coroutines.flow.first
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

    private lateinit var db: PulseChatDatabase
    private lateinit var repository: PulseChatRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PulseChatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PulseChatRepository(db.pulseChatDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PulseChat", appName)
    }

    @Test
    fun `seed and send message updates conversation preview`() = runTest {
        repository.ensureSeeded()
        val conversations = repository.conversations.first()
        assertTrue(conversations.isNotEmpty())

        val targetId = conversations.first().id
        val messageId = repository.sendMessage(targetId, "Testing local Room messaging!")
        val messages = repository.observeMessages(targetId).first()
        assertTrue(messages.any { it.id == messageId && it.body == "Testing local Room messaging!" })

        repository.updateOutgoingStatus(targetId, messageId, MessageEntity.STATUS_READ)
        val updated = repository.observeConversation(targetId).first()
        assertEquals("Testing local Room messaging!", updated?.lastMessageText)
        assertEquals(MessageEntity.STATUS_READ, updated?.lastMessageStatus)
    }
}
