package com.sofi.universal.aihost

/**
 * Bounded, in-memory conversation transcript storage.
 *
 * Design (P9-A):
 * - No persistent storage: transcripts live only for the app process lifetime.
 *   This avoids silently persisting private conversations before retention and
 *   encryption requirements are settled.
 * - Per conversation: max [maxMessagesPerConversation] messages, each message
 *   at most [maxMessageBytes] UTF-8 bytes, and at most
 *   [maxTotalBytesPerConversation] UTF-8 bytes of content in total.
 * - At most [maxConversations] conversation IDs; the oldest (by creation order)
 *   is evicted first when a new conversation would exceed the cap.
 * - Explicit deletion: [clear] (one) and [clearAll] (everything).
 *
 * Content is never logged or placed in exception messages.
 */
class ConversationStore(
    private val maxConversations: Int = 10,
    private val maxMessagesPerConversation: Int = 40,
    private val maxMessageBytes: Int = 8 * 1024,
    private val maxTotalBytesPerConversation: Int = 64 * 1024,
) {

    // Insertion-ordered: first key is the oldest conversation.
    private val conversations = LinkedHashMap<String, MutableList<ChatMessage>>()
    private val totalBytes = HashMap<String, Int>()

    /**
     * Append a message. Returns false when a bound would be exceeded (message
     * too large, too many messages, or total text cap). Throws on invalid role
     * (via [ChatMessage] construction, done by the caller).
     */
    @Synchronized
    fun append(conversationId: String, message: ChatMessage): Boolean {
        val msgBytes = message.content.toByteArray(Charsets.UTF_8).size
        if (msgBytes > maxMessageBytes) return false

        val list = conversations[conversationId] ?: run {
            if (conversations.size >= maxConversations) evictOldest()
            val created = ArrayList<ChatMessage>()
            conversations[conversationId] = created
            totalBytes[conversationId] = 0
            created
        }

        if (list.size >= maxMessagesPerConversation) return false
        val current = totalBytes[conversationId] ?: 0
        if (current + msgBytes > maxTotalBytesPerConversation) return false

        list.add(message)
        totalBytes[conversationId] = current + msgBytes
        return true
    }

    /** Ordered snapshot of a conversation's messages (empty if unknown). */
    @Synchronized
    fun messages(conversationId: String): List<ChatMessage> =
        conversations[conversationId]?.toList() ?: emptyList()

    /** Delete one conversation and its transcript. */
    @Synchronized
    fun clear(conversationId: String) {
        conversations.remove(conversationId)
        totalBytes.remove(conversationId)
    }

    /** Delete every conversation and transcript. */
    @Synchronized
    fun clearAll() {
        conversations.clear()
        totalBytes.clear()
    }

    /** Current conversation IDs in creation order. */
    @Synchronized
    fun conversationIds(): List<String> = conversations.keys.toList()

    /** Current number of stored conversations. */
    @Synchronized
    fun size(): Int = conversations.size

    private fun evictOldest() {
        val oldest = conversations.keys.firstOrNull() ?: return
        conversations.remove(oldest)
        totalBytes.remove(oldest)
    }
}