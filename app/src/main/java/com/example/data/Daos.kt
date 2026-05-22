package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WaslDao {
    // --- User Session ---
    @Query("SELECT * FROM user_sessions LIMIT 1")
    fun getActiveSession(): Flow<UserSession?>

    @Query("SELECT * FROM user_sessions LIMIT 1")
    suspend fun getActiveSessionSync(): UserSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: UserSession)

    @Query("DELETE FROM user_sessions")
    suspend fun clearSessions()

    // --- User Profile ---
    @Query("SELECT * FROM user_profiles WHERE email = :email")
    suspend fun getProfileByEmailSync(email: String): UserProfile?

    @Query("SELECT * FROM user_profiles WHERE email = :email")
    fun getProfileFlow(email: String): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE email != :currentUserEmail")
    suspend fun getCandidatePoolSync(currentUserEmail: String): List<UserProfile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfile)

    // --- Circles ---
    @Query("SELECT * FROM circles")
    fun getAllCirclesFlow(): Flow<List<Circle>>

    @Query("SELECT * FROM circles WHERE id = :id")
    suspend fun getCircleById(id: Int): Circle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCircle(circle: Circle)

    // --- Joined Circles ---
    @Query("SELECT circleId FROM joined_circles WHERE userEmail = :email")
    fun getJoinedCircleIdsFlow(email: String): Flow<List<Int>>

    @Query("SELECT circleId FROM joined_circles WHERE userEmail = :email")
    suspend fun getJoinedCircleIdsSync(email: String): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun joinCircle(joinedCircle: JoinedCircle)

    @Query("DELETE FROM joined_circles WHERE userEmail = :email AND circleId = :circleId")
    suspend fun leaveCircle(email: String, circleId: Int)

    // --- Posts ---
    // Read posts and filter out from blocked users, and ensure they are approved.
    @Query("""
        SELECT * FROM posts 
        WHERE circleId = :circleId 
        AND moderationStatus != 'REJECTED'
        AND authorEmail NOT IN (SELECT blockedEmail FROM blocked_users WHERE userEmail = :currentUserEmail)
        ORDER BY timestamp DESC
    """)
    fun getPostsInCircleFlow(circleId: Int, currentUserEmail: String): Flow<List<Post>>

    @Query("""
        SELECT * FROM posts 
        WHERE moderationStatus != 'REJECTED'
        AND authorEmail NOT IN (SELECT blockedEmail FROM blocked_users WHERE userEmail = :currentUserEmail)
        ORDER BY timestamp DESC
    """)
    fun getGlobalFeedFlow(currentUserEmail: String): Flow<List<Post>>

    @Query("SELECT * FROM posts WHERE id = :id")
    suspend fun getPostById(id: Int): Post?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: Post): Long

    @Update
    suspend fun updatePost(post: Post)

    // --- Events ---
    @Query("SELECT * FROM events ORDER BY timestamp DESC")
    fun getAllEventsFlow(): Flow<List<Event>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Event)

    @Query("SELECT * FROM event_rsvps WHERE eventId = :eventId")
    fun getGuestsForEventFlow(eventId: Int): Flow<List<EventRsvp>>

    @Query("SELECT * FROM event_rsvps WHERE eventId = :eventId AND userEmail = :email")
    fun hasRsvpedFlow(eventId: Int, email: String): Flow<EventRsvp?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addRsvp(rsvp: EventRsvp)

    @Query("DELETE FROM event_rsvps WHERE eventId = :eventId AND userEmail = :email")
    suspend fun removeRsvp(eventId: Int, email: String)

    // --- DM / Messages ---
    @Query("""
        SELECT * FROM messages 
        WHERE (senderEmail = :user1 AND receiverEmail = :user2) 
           OR (senderEmail = :user2 AND receiverEmail = :user1)
        ORDER BY timestamp ASC
    """)
    fun getChatHistoryFlow(user1: String, user2: String): Flow<List<Message>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun sendMessage(message: Message)

    // --- Block and Reports ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun blockUser(block: BlockedUser)

    @Query("SELECT blockedEmail FROM blocked_users WHERE userEmail = :email")
    fun getBlockedUsersFlow(email: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun submitReport(report: ReportedUser)

    // --- Snippets (مقتطفات / الفيديوهات القصيرة) ---
    @Query("SELECT * FROM snippets ORDER BY timestamp DESC")
    fun getAllSnippetsFlow(): Flow<List<Snippet>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: Snippet): Long

    @Query("UPDATE snippets SET likes = likes + 1 WHERE id = :id")
    suspend fun incrementSnippetLikes(id: Int)

    @Query("UPDATE snippets SET likes = likes - 1 WHERE id = :id")
    suspend fun decrementSnippetLikes(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippetLike(like: SnippetLike)

    @Query("DELETE FROM snippet_likes WHERE snippetId = :snippetId AND userEmail = :userEmail")
    suspend fun deleteSnippetLike(snippetId: Int, userEmail: String)

    @Query("SELECT snippetId FROM snippet_likes WHERE userEmail = :userEmail")
    fun getLikedSnippetIdsFlow(userEmail: String): Flow<List<Int>>
}
