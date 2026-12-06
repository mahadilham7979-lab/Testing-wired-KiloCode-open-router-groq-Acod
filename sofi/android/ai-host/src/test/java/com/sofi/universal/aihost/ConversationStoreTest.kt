package com.sofi.universal.aihost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for [ConversationStore]. Pure logic, no Android Context.
 */
class ConversationStoreTest {

    @Test
    fun append_withinLimits_succeeds() {
        val store = ConversationStore()
        assertTrue(store.append("c1", ChatMessage("user", "hello")))
        assertEquals(1, store.messages("c1").size)
        assertEquals("hello", store.messages("c1")[0].content)
    }

    @Test
    fun append_oversizedMessage_rejected() {
        val store = ConversationStore(maxMessageBytes = 5)
        assertFalse(store.append("c1", ChatMessage("user", "123456"))) // 6 bytes
        assertTrue(store.messages("c1").isEmpty())
    }

    @Test
    fun append_tooManyMessages_rejected() {
        val store = ConversationStore(maxMessagesPerConversation = 2)
        assertTrue(store.append("c1", ChatMessage("user", "a")))
        assertTrue(store.append("c1", ChatMessage("assistant", "b")))
        assertFalse(store.append("c1", ChatMessage("user", "c")))
        assertEquals(2, store.messages("c1").size)
    }

    @Test
    fun append_totalTextCap_rejected() {
        val store = ConversationStore(maxTotalBytesPerConversation = 10)
        assertTrue(store.append("c1", ChatMessage("user", "12345"))) // 5
        assertTrue(store.append("c1", ChatMessage("assistant", "67890"))) // 5 -> 10
        assertFalse(store.append("c1", ChatMessage("user", "x"))) // 11 > 10
        assertEquals(2, store.messages("c1").size)
    }

    @Test
    fun append_exceedsMaxConversations_evictsOldest() {
        val store = ConversationStore(maxConversations = 2)
        store.append("c1", ChatMessage("user", "a"))
        store.append("c2", ChatMessage("user", "b"))
        store.append("c3", ChatMessage("user", "c")) // evicts c1
        assertEquals(2, store.size())
        assertEquals(listOf("c2", "c3"), store.conversationIds())
        assertTrue(store.messages("c1").isEmpty())
    }

    @Test
    fun clear_removesOneConversation() {
        val store = ConversationStore()
        store.append("c1", ChatMessage("user", "a"))
        store.append("c2", ChatMessage("user", "b"))
        store.clear("c1")
        assertEquals(1, store.size())
        assertTrue(store.messages("c1").isEmpty())
        assertEquals(1, store.messages("c2").size)
    }

    @Test
    fun clearAll_removesEverything() {
        val store = ConversationStore()
        store.append("c1", ChatMessage("user", "a"))
        store.append("c2", ChatMessage("user", "b"))
        store.clearAll()
        assertEquals(0, store.size())
        assertTrue(store.conversationIds().isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidRole_throws() {
        ChatMessage("bogus", "x")
    }
}