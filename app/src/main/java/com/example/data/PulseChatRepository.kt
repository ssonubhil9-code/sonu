package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class PulseChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // --- Real-Time Observations ---

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeContacts(userId: String): Flow<List<ContactDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/contacts"
        emitAll(
            db.collection("users").document(userId).collection("contacts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContactDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observePresence(targetUid: String): Flow<PresenceDoc?> = flow {
        require(targetUid.isNotBlank()) { "Target UID must not be blank" }
        val path = "presence/$targetUid"
        emitAll(
            db.collection("presence").document(targetUid)
                .snapshots()
                .map { snap -> snap.toObject(PresenceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser != null && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    if (unwrapped is FirebaseFirestoreException) emit(null) else throw unwrapped
                }
        )
    }

    fun observeConversations(userId: String): Flow<List<ConversationDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ConversationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeChatPrefs(userId: String): Flow<List<ChatPrefDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/chat_prefs"
        emitAll(
            db.collection("users").document(userId).collection("chat_prefs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatPrefDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeConversation(conversationId: String): Flow<ConversationDoc?> = flow {
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank" }
        val path = "conversations/$conversationId"
        emitAll(
            db.collection("conversations").document(conversationId)
                .snapshots()
                .map { snap -> snap.toObject(ConversationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser != null && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<MessageDoc>> = flow {
        require(conversationId.isNotBlank() && userId.isNotBlank())
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeTyping(conversationId: String, userId: String): Flow<List<TypingDoc>> = flow {
        require(conversationId.isNotBlank() && userId.isNotBlank())
        val path = "conversations/$conversationId/typing"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("typing")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TypingDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    if (unwrapped is FirebaseFirestoreException) emit(emptyList()) else throw unwrapped
                }
        )
    }

    fun observeStatuses(userId: String): Flow<List<StatusDoc>> = flow {
        require(userId.isNotBlank())
        val path = "statuses"
        emitAll(
            db.collection("statuses")
                .whereArrayContains("visibleToUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StatusDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeCallLogs(userId: String): Flow<List<CallLogDoc>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/call_logs"
        emitAll(
            db.collection("users").document(userId).collection("call_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    fun observeStarredMessages(userId: String): Flow<List<StarredMessageDoc>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/starred_messages"
        emitAll(
            db.collection("users").document(userId).collection("starred_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StarredMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == userId && unwrapped is Exception) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw unwrapped
                }
        )
    }

    // --- Account & Presence Lifecycle ---

    suspend fun ensureSignedInUserInitialized(user: FirebaseUser, preferredLang: String): Result<Unit> {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val displayName = user.displayName?.trim()?.take(60)?.ifEmpty { null }
                ?: user.email?.substringBefore("@")?.take(60)
                ?: "PulseChat User"
            val email = user.email?.trim()?.take(120) ?: ""
            val rawHandle = email.ifBlank { "user_${uid.take(8)}" }.take(80)
            val handleKey = ModelUtils.normalizeHandleKey(rawHandle)
            val photoUrl = user.photoUrl?.toString()?.take(500)

            if (!snap.exists()) {
                val profilePayload = mapOf(
                    "uid" to uid,
                    "displayName" to displayName,
                    "about" to "Available",
                    "photoUrl" to photoUrl,
                    "handle" to rawHandle,
                    "themeMode" to UserProfileDoc.THEME_SYSTEM,
                    "languageCode" to preferredLang.ifBlank { UserProfileDoc.LANG_SYSTEM },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(profilePayload).await()

                val privatePayload = mapOf(
                    "uid" to uid,
                    "email" to email,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.collection("private").document("info").set(privatePayload).await()

                val directoryPayload = mapOf(
                    "uid" to uid,
                    "handle" to rawHandle,
                    "displayName" to displayName,
                    "about" to "Available",
                    "photoUrl" to photoUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                db.collection("directory_handles").document(handleKey).set(directoryPayload).await()
            }

            setPresenceOnline(
                uid = uid,
                online = true,
                displayName = snap.getString("displayName") ?: displayName,
                about = snap.getString("about") ?: "Available",
                photoUrl = snap.getString("photoUrl") ?: photoUrl
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun setPresenceOnline(
        uid: String,
        online: Boolean,
        displayName: String = "PulseChat User",
        about: String = "Available",
        photoUrl: String? = null
    ): Result<Unit> {
        val path = "presence/$uid"
        return try {
            val docRef = db.collection("presence").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val payload = mapOf(
                    "displayName" to displayName.trim().take(60).ifEmpty { "PulseChat User" },
                    "about" to about.trim().take(140),
                    "photoUrl" to photoUrl?.take(500),
                    "online" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(payload).await()
            } else {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to displayName.trim().take(60).ifEmpty { "PulseChat User" },
                    "about" to about.trim().take(140),
                    "photoUrl" to photoUrl?.take(500),
                    "online" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileAndPreferences(
        currentProfile: UserProfileDoc,
        displayName: String,
        about: String,
        themeMode: String,
        languageCode: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60).ifEmpty { "PulseChat User" }
            val cleanAbout = about.trim().take(140)
            val validTheme = if (themeMode in listOf(UserProfileDoc.THEME_SYSTEM, UserProfileDoc.THEME_LIGHT, UserProfileDoc.THEME_DARK)) {
                themeMode
            } else UserProfileDoc.THEME_SYSTEM
            val validLang = if (languageCode in listOf(UserProfileDoc.LANG_SYSTEM, UserProfileDoc.LANG_ENGLISH, UserProfileDoc.LANG_HINDI)) {
                languageCode
            } else UserProfileDoc.LANG_SYSTEM

            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "about" to cleanAbout,
                    "themeMode" to validTheme,
                    "languageCode" to validLang,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            setPresenceOnline(uid, true, cleanName, cleanAbout, currentProfile.photoUrl)

            if (currentProfile.handle.isNotBlank()) {
                val handleKey = ModelUtils.normalizeHandleKey(currentProfile.handle)
                val handleRef = db.collection("directory_handles").document(handleKey)
                val handleSnap = handleRef.get().await()
                if (handleSnap.exists()) {
                    handleRef.update(
                        mapOf(
                            "displayName" to cleanName,
                            "about" to cleanAbout,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Contacts & Directory Lookup ---

    suspend fun lookupContactByHandle(rawQuery: String): Result<DirectoryHandleDoc?> {
        val cleanQuery = rawQuery.trim()
        if (cleanQuery.length < 3) return Result.success(null)
        val key = ModelUtils.normalizeHandleKey(cleanQuery)
        val path = "directory_handles/$key"
        return try {
            requireUserId()
            val snap = db.collection("directory_handles").document(key).get().await()
            val doc = snap.toObject(DirectoryHandleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveContact(handleDoc: DirectoryHandleDoc): Result<Unit> {
        var path = "users/unauthenticated/contacts"
        return try {
            val uid = requireUserId()
            require(handleDoc.uid.isNotBlank() && handleDoc.uid != uid) {
                "Cannot add yourself or an invalid user as a contact"
            }
            path = "users/$uid/contacts/${handleDoc.uid}"
            val docRef = db.collection("users").document(uid).collection("contacts").document(handleDoc.uid)
            val existing = docRef.get().await()
            val colorHex = ModelUtils.pickAvatarColor(handleDoc.displayName)
            if (existing.exists()) {
                val updateMap = mapOf(
                    "displayName" to handleDoc.displayName.take(60),
                    "handle" to handleDoc.handle.take(80),
                    "about" to handleDoc.about.take(140),
                    "photoUrl" to handleDoc.photoUrl?.take(500),
                    "avatarColorHex" to colorHex,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "contactUid" to handleDoc.uid,
                    "displayName" to handleDoc.displayName.take(60),
                    "handle" to handleDoc.handle.take(80),
                    "about" to handleDoc.about.take(140),
                    "photoUrl" to handleDoc.photoUrl?.take(500),
                    "avatarColorHex" to colorHex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContact(contactUid: String): Result<Unit> {
        var path = "users/unauthenticated/contacts/$contactUid"
        return try {
            val uid = requireUserId()
            path = "users/$uid/contacts/$contactUid"
            db.collection("users").document(uid).collection("contacts").document(contactUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Group Management ---

    suspend fun startDirectChat(contact: ContactDoc, myName: String): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val cid = ModelUtils.directConversationId(uid, contact.contactUid)
            path = "conversations/$cid"
            val convoRef = db.collection("conversations").document(cid)
            val snap = convoRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "title" to contact.displayName.take(80),
                    "subtitle" to contact.about.take(140),
                    "avatarInitials" to ModelUtils.buildInitials(contact.displayName),
                    "avatarColorHex" to contact.avatarColorHex,
                    "group" to false,
                    "createdBy" to uid,
                    "memberUids" to listOf(uid, contact.contactUid).distinct(),
                    "adminUids" to listOf(uid),
                    "lastMessageText" to "",
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to myName.take(60).ifEmpty { "You" },
                    "lastMessageStatus" to MessageDoc.STATUS_READ,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                convoRef.set(payload).await()
            }
            ensureChatPrefExists(uid, cid)
            Result.success(cid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(
        title: String,
        members: List<ContactDoc>,
        myName: String
    ): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Group title must not be blank" }
            val memberUids = (listOf(uid) + members.map { it.contactUid }).distinct().take(25)
            val subtitle = (listOf(myName.ifBlank { "You" }) + members.map { it.displayName })
                .distinct()
                .joinToString(", ")
                .take(140)
            val convoRef = db.collection("conversations").document()
            path = convoRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "subtitle" to subtitle,
                "avatarInitials" to ModelUtils.buildInitials(cleanTitle),
                "avatarColorHex" to ModelUtils.pickAvatarColor(cleanTitle),
                "group" to true,
                "createdBy" to uid,
                "memberUids" to memberUids,
                "adminUids" to listOf(uid),
                "lastMessageText" to "Group created",
                "lastMessageSenderId" to uid,
                "lastMessageSenderName" to myName.take(60).ifEmpty { "You" },
                "lastMessageStatus" to MessageDoc.STATUS_READ,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            convoRef.set(payload).await()
            ensureChatPrefExists(uid, convoRef.id)
            Result.success(convoRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addGroupMembers(
        conversation: ConversationDoc,
        contactsToAdd: List<ContactDoc>
    ): Result<Unit> {
        var path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            require(conversation.group && uid in conversation.adminUids) {
                "Only group admins can add members"
            }
            val updatedMembers = (conversation.memberUids + contactsToAdd.map { it.contactUid }).distinct().take(25)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncMessageMemberUids(conversation.id, uid, updatedMembers)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGroupMember(
        conversation: ConversationDoc,
        targetUid: String
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            require(conversation.group && uid in conversation.adminUids) {
                "Only group admins can remove members"
            }
            require(targetUid != uid) { "Use Leave Group to exit yourself" }
            val updatedMembers = conversation.memberUids.filterNot { it == targetUid }
            require(updatedMembers.isNotEmpty()) { "Group must have at least one member" }
            val updatedAdmins = conversation.adminUids.filterNot { it == targetUid }
                .ifEmpty { listOf(updatedMembers.first()) }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "adminUids" to updatedAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncMessageMemberUids(conversation.id, uid, updatedMembers)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameGroup(conversation: ConversationDoc, newTitle: String): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            val clean = newTitle.trim().take(80)
            require(clean.isNotEmpty() && conversation.group && uid in conversation.adminUids)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "title" to clean,
                    "avatarInitials" to ModelUtils.buildInitials(clean),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(conversation: ConversationDoc): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            require(conversation.group && uid in conversation.memberUids)
            val remainingMembers = conversation.memberUids.filterNot { it == uid }
            if (remainingMembers.isEmpty()) {
                db.collection("conversations").document(conversation.id).delete().await()
            } else {
                val remainingAdmins = conversation.adminUids.filterNot { it == uid }
                    .ifEmpty { listOf(remainingMembers.first()) }
                db.collection("conversations").document(conversation.id).update(
                    mapOf(
                        "memberUids" to remainingMembers,
                        "adminUids" to remainingAdmins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncMessageMemberUids(conversationId: String, adminUid: String, memberUids: List<String>) {
        val msgRefs = db.collection("conversations").document(conversationId)
            .collection("messages")
            .whereArrayContains("memberUids", adminUid)
            .get()
            .await()
        val batches = msgRefs.documents.chunked(400)
        for (chunk in batches) {
            val batch = db.batch()
            chunk.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf("memberUids" to memberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val path = "conversations/$conversationId"
        return try {
            val uid = requireUserId()
            db.collection("conversations").document(conversationId).delete().await()
            db.collection("users").document(uid).collection("chat_prefs").document(conversationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Per-User Chat Preferences ---

    private suspend fun ensureChatPrefExists(uid: String, conversationId: String) {
        val prefRef = db.collection("users").document(uid).collection("chat_prefs").document(conversationId)
        val snap = prefRef.get().await()
        if (!snap.exists()) {
            prefRef.set(
                mapOf(
                    "conversationId" to conversationId,
                    "pinned" to false,
                    "muted" to false,
                    "archived" to false,
                    "unreadCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateChatPref(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        archived: Boolean? = null,
        unreadCount: Long? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/chat_prefs/$conversationId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/chat_prefs/$conversationId"
            val ref = db.collection("users").document(uid).collection("chat_prefs").document(conversationId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                pinned?.let { updates["pinned"] = it }
                muted?.let { updates["muted"] = it }
                archived?.let { updates["archived"] = it }
                unreadCount?.let { updates["unreadCount"] = it }
                ref.update(updates).await()
            } else {
                ref.set(
                    mapOf(
                        "conversationId" to conversationId,
                        "pinned" to (pinned ?: false),
                        "muted" to (muted ?: false),
                        "archived" to (archived ?: false),
                        "unreadCount" to (unreadCount ?: 0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Messaging, Reactions, Starred & Typing ---

    suspend fun sendMessage(
        conversation: ConversationDoc,
        myName: String,
        body: String,
        messageType: String = MessageDoc.TYPE_TEXT,
        mediaData: String? = null,
        voiceDurationSec: Int = 0,
        replyToSender: String? = null,
        replyToBody: String? = null
    ): Result<String> {
        var path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim().take(2000)
            val cleanSender = myName.trim().take(60).ifEmpty { "User" }
            val msgRef = db.collection("conversations").document(conversation.id)
                .collection("messages").document()
            path = msgRef.path

            val payload = mapOf(
                "conversationId" to conversation.id,
                "memberUids" to conversation.memberUids,
                "senderId" to uid,
                "senderName" to cleanSender,
                "body" to cleanBody,
                "messageType" to messageType,
                "mediaData" to mediaData?.take(250_000),
                "voiceDurationSec" to voiceDurationSec.coerceIn(0, 300).toLong(),
                "replyToSender" to replyToSender?.take(60),
                "replyToBody" to replyToBody?.take(300),
                "reactions" to emptyMap<String, String>(),
                "starredByUids" to emptyList<String>(),
                "status" to MessageDoc.STATUS_SENT,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            msgRef.set(payload).await()

            val preview = when (messageType) {
                MessageDoc.TYPE_IMAGE -> if (cleanBody.isNotBlank()) "📷 $cleanBody" else "📷 Photo"
                MessageDoc.TYPE_VOICE -> "🎤 0:${voiceDurationSec.toString().padStart(2, '0')}"
                else -> cleanBody
            }.take(500)

            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to cleanSender,
                    "lastMessageStatus" to MessageDoc.STATUS_SENT,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            setTyping(conversation, isTyping = false, myName = cleanSender)
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(conversation: ConversationDoc, message: MessageDoc): Result<Unit> {
        val path = "conversations/${conversation.id}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(message.id)
                .delete()
                .await()

            // Remove from starred if present
            db.collection("users").document(uid).collection("starred_messages")
                .document(message.id).delete().await()

            // Recalculate conversation lastMessage preview so deleted text never lingers
            val remaining = db.collection("conversations").document(conversation.id)
                .collection("messages")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .toObjects(MessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .firstOrNull()

            val nextPreview = when (remaining?.messageType) {
                MessageDoc.TYPE_IMAGE -> if (remaining.body.isNotBlank()) "📷 ${remaining.body}" else "📷 Photo"
                MessageDoc.TYPE_VOICE -> "🎤 0:${remaining.voiceDurationSec.toString().padStart(2, '0')}"
                else -> remaining?.body ?: ""
            }.take(500)

            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to nextPreview,
                    "lastMessageSenderId" to (remaining?.senderId ?: ""),
                    "lastMessageSenderName" to (remaining?.senderName ?: ""),
                    "lastMessageStatus" to (remaining?.status ?: MessageDoc.STATUS_READ),
                    "lastMessageAt" to (remaining?.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationMessagesRead(conversation: ConversationDoc, messages: List<MessageDoc>): Result<Unit> {
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val unreadIncoming = messages.filter { it.senderId != uid && it.status != MessageDoc.STATUS_READ }
            if (unreadIncoming.isNotEmpty()) {
                val batch = db.batch()
                unreadIncoming.take(400).forEach { msg ->
                    val ref = db.collection("conversations").document(conversation.id)
                        .collection("messages").document(msg.id)
                    batch.update(ref, mapOf("status" to MessageDoc.STATUS_READ, "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
                if (conversation.lastMessageSenderId != uid && conversation.lastMessageStatus != MessageDoc.STATUS_READ) {
                    db.collection("conversations").document(conversation.id).update(
                        mapOf(
                            "lastMessageStatus" to MessageDoc.STATUS_READ,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            updateChatPref(conversation.id, unreadCount = 0L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMessageReaction(conversationId: String, message: MessageDoc, emoji: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.reactions.toMutableMap()
            if (updated[uid] == emoji) {
                updated.remove(uid)
            } else {
                updated[uid] = emoji
            }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated.entries.take(25).associate { it.key to it.value },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStarMessage(conversation: ConversationDoc, message: MessageDoc): Result<Unit> {
        val path = "conversations/${conversation.id}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val alreadyStarred = uid in message.starredByUids
            val nextStarred = if (alreadyStarred) {
                message.starredByUids.filterNot { it == uid }
            } else {
                (message.starredByUids + uid).distinct().take(25)
            }
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "starredByUids" to nextStarred,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            val starRef = db.collection("users").document(uid)
                .collection("starred_messages").document(message.id)
            if (alreadyStarred) {
                starRef.delete().await()
            } else {
                starRef.set(
                    mapOf(
                        "messageId" to message.id,
                        "conversationId" to conversation.id,
                        "conversationTitle" to conversation.title.take(80),
                        "senderName" to message.senderName.take(60),
                        "fromMe" to (message.senderId == uid),
                        "body" to message.body.take(2000).ifBlank { "[Media]" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTyping(conversation: ConversationDoc, isTyping: Boolean, myName: String) {
        val uid = auth.currentUser?.uid ?: return
        val path = "conversations/${conversation.id}/typing/$uid"
        try {
            val ref = db.collection("conversations").document(conversation.id)
                .collection("typing").document(uid)
            val snap = ref.get().await()
            val cleanName = myName.trim().take(60).ifEmpty { "User" }
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to cleanName,
                        "memberUids" to conversation.memberUids,
                        "typing" to isTyping,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (isTyping) {
                ref.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to cleanName,
                        "memberUids" to conversation.memberUids,
                        "typing" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    // --- Status Updates ---

    suspend fun postStatusUpdate(
        caption: String,
        mediaData: String?,
        backgroundHex: Long,
        contactUids: List<String>,
        myName: String
    ): Result<Unit> {
        var path = "statuses"
        return try {
            val uid = requireUserId()
            val cleanName = myName.trim().take(60).ifEmpty { "Me" }
            val visibleTo = (listOf(uid) + contactUids).distinct().take(50)
            val docRef = db.collection("statuses").document()
            path = docRef.path
            val payload = mapOf(
                "authorUid" to uid,
                "authorName" to cleanName,
                "avatarInitials" to ModelUtils.buildInitials(cleanName),
                "avatarColorHex" to ModelUtils.pickAvatarColor(cleanName),
                "caption" to caption.trim().take(300),
                "mediaData" to mediaData?.take(250_000),
                "backgroundHex" to backgroundHex,
                "visibleToUids" to visibleTo,
                "seenByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStatusViewed(status: StatusDoc): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            if (uid in status.seenByUids) return Result.success(Unit)
            val nextSeen = (status.seenByUids + uid).distinct().take(50)
            db.collection("statuses").document(status.id).update(
                mapOf(
                    "seenByUids" to nextSeen,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Call Logs ---

    suspend fun logCall(
        contactUid: String,
        contactName: String,
        initials: String,
        colorHex: Long,
        conversationId: String,
        isVideo: Boolean,
        durationText: String
    ): Result<Unit> {
        var path = "users/unauthenticated/call_logs"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("call_logs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "contactUid" to contactUid.take(128),
                    "contactName" to contactName.trim().take(60).ifEmpty { "Contact" },
                    "avatarInitials" to initials.take(4).ifEmpty { "PC" },
                    "avatarColorHex" to colorHex,
                    "conversationId" to conversationId.take(128),
                    "video" to isVideo,
                    "direction" to CallLogDoc.DIRECTION_OUTGOING,
                    "durationText" to durationText.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCallLog(callId: String): Result<Unit> {
        var path = "users/unauthenticated/call_logs/$callId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/call_logs/$callId"
            db.collection("users").document(uid).collection("call_logs").document(callId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun encodeCompressedThumbnail(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val maxDim = 360f
            val scale = minOf(maxDim / decoded.width, maxDim / decoded.height, 1f)
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(decoded, w, h, true) else decoded
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 68, out)
            val bytes = out.toByteArray()
            if (bytes.size > 160_000) return@withContext null
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}
