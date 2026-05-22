package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WaslViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application, viewModelScope)
    val dao = db.dao()

    init {
        Log.d("WaslViewModel", "Initializing WaslViewModel and seeding tables.")
    }

    // --- Localization Settings Helper ---
    // Standard key-value pairing for RTL/LTR swap
    var isArabic by mutableStateOf(false)

    fun t(en: String, ar: String): String {
        return if (isArabic) ar else en
    }

    // --- State Variables ---
    val currentSession: StateFlow<UserSession?> = dao.getActiveSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Reactive Profile loading based on active session email
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentProfile: StateFlow<UserProfile?> = currentSession
        .flatMapLatest { session ->
            if (session != null) dao.getProfileFlow(session.email) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val circles: StateFlow<List<Circle>> = dao.getAllCirclesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val joinedCircleIds: StateFlow<List<Int>> = currentSession
        .flatMapLatest { session ->
            if (session != null) dao.getJoinedCircleIdsFlow(session.email) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently Selected Circle ID (0 = Global Feed)
    var selectedCircleId by mutableStateOf(0)

    // Active screen navigation
    // "AUTH", "PROFILE", "CIRCLES", "FEED", "EVENTS", "DM_LIST", "SETTINGS"
    var currentScreen by mutableStateOf("AUTH")

    // DM Conversation State
    var activeChatPartnerEmail by mutableStateOf<String?>(null)
    var activeChatPartnerName by mutableStateOf<String?>(null)

    // Feed Posts Flow (Dynamic based on Selected Circle and Session)
    @OptIn(ExperimentalCoroutinesApi::class)
    val postsFlow: Flow<List<Post>> = combine(
        currentSession,
        snapshotFlow { selectedCircleId }
    ) { session, circleId ->
        Pair(session, circleId)
    }.flatMapLatest { (session, circleId) ->
        val email = session?.email ?: ""
        if (circleId == 0) {
            dao.getGlobalFeedFlow(email)
        } else {
            dao.getPostsInCircleFlow(circleId, email)
        }
    }

    val postsState: StateFlow<List<Post>> = postsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Chat messages ---
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<Message>> = combine(
        currentSession,
        snapshotFlow { activeChatPartnerEmail }
    ) { session, partnerEmail ->
        Pair(session?.email, partnerEmail)
    }.flatMapLatest { (myEmail, partnerEmail) ->
        if (myEmail != null && partnerEmail != null) {
            dao.getChatHistoryFlow(myEmail, partnerEmail)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Events Flow ---
    val events: StateFlow<List<Event>> = dao.getAllEventsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Snippets (مقتطفات) Flow ---
    val snippets: StateFlow<List<Snippet>> = dao.getAllSnippetsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val likedSnippetIds: StateFlow<List<Int>> = currentSession
        .flatMapLatest { session ->
            if (session != null) dao.getLikedSnippetIdsFlow(session.email) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- AI Interactive State ---
    var isAIOperationRunning by mutableStateOf(false)
    var aiErrorMessage by mutableStateOf<String?>(null)

    // Matching Results
    var activeMatches by mutableStateOf<List<MatchItem>>(emptyList())
    var matchSearchRunOnce by mutableStateOf(false)

    // AI Feed Ranking Result
    var aiRankedPostIds by mutableStateOf<List<Int>>(emptyList())
    var aiRankingReason by mutableStateOf<String?>(null)
    var isFeedRankedByAI by mutableStateOf(false)

    // Blocking List
    @OptIn(ExperimentalCoroutinesApi::class)
    val blockedUsers: StateFlow<List<String>> = currentSession
        .flatMapLatest { session ->
            if (session != null) dao.getBlockedUsersFlow(session.email) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Authentication Actions ---
    fun onLogin(email: String, name: String) = viewModelScope.launch(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        // Check if Profile exists, if not create a default one
        val profile = dao.getProfileByEmailSync(cleanEmail)
        if (profile == null) {
            dao.insertProfile(
                UserProfile(
                    email = cleanEmail,
                    name = name,
                    city = "Riyadh",
                    fieldOfStudy = "Undergrad",
                    interests = "Volunteering, Study, Quran Circles",
                    goal = "Networking with other brothers & sisters"
                )
            )
        }
        dao.insertSession(UserSession(email = cleanEmail, name = name, isAuthenticated = true))
        withContext(Dispatchers.Main) {
            currentScreen = "CIRCLES"
        }
    }

    fun onRegister(email: String, name: String, city: String, study: String, interests: String, goal: String) = viewModelScope.launch(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        // Save profile
        dao.insertProfile(
            UserProfile(
                email = cleanEmail,
                name = name,
                city = city,
                fieldOfStudy = study,
                interests = interests,
                goal = goal
            )
        )
        // Automatically sign in upon registration
        dao.insertSession(UserSession(email = cleanEmail, name = name, isAuthenticated = true))
        withContext(Dispatchers.Main) {
            currentScreen = "CIRCLES"
        }
    }

    fun onLogout() = viewModelScope.launch(Dispatchers.IO) {
        dao.clearSessions()
        withContext(Dispatchers.Main) {
            currentScreen = "AUTH"
            isFeedRankedByAI = false
            aiRankedPostIds = emptyList()
            aiRankingReason = null
            activeMatches = emptyList()
            matchSearchRunOnce = false
        }
    }

    // --- Profile Updates ---
    fun updateProfile(city: String, study: String, interests: String, goal: String) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        val current = dao.getProfileByEmailSync(session.email) ?: return@launch
        val updated = current.copy(
            city = city,
            fieldOfStudy = study,
            interests = interests,
            goal = goal
        )
        dao.insertProfile(updated)
    }

    // --- Circle Interactions ---
    fun joinCircle(circleId: Int) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        dao.joinCircle(JoinedCircle(userEmail = session.email, circleId = circleId))
    }

    fun leaveCircle(circleId: Int) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        dao.leaveCircle(email = session.email, circleId = circleId)
    }

    // --- Task 2 & 4: Create Post with Moderation & Spam Detection ---
    fun createPost(circleId: Int, content: String, requestType: String, onComplete: (Boolean, String) -> Unit) = viewModelScope.launch {
        if (content.length > 500) {
            onComplete(false, "Post exceeds 500 characters limit.")
            return@launch
        }

        isAIOperationRunning = true
        aiErrorMessage = null

        val session = withContext(Dispatchers.IO) { dao.getActiveSessionSync() }
        val profile = withContext(Dispatchers.IO) { session?.let { dao.getProfileByEmailSync(it.email) } }

        if (session == null || profile == null) {
            isAIOperationRunning = false
            onComplete(false, "No active user profile.")
            return@launch
        }

        withContext(Dispatchers.Default) {
            try {
                // 1. Run Spam Detection Check (Task 4)
                val spamResult = GeminiClient.detectSpam(content)
                if (spamResult.is_spam) {
                    isAIOperationRunning = false
                    withContext(Dispatchers.Main) {
                        onComplete(false, "تم رصد منشورك كرسالة غير مرغوب فيها (سبام) من نوع: ${spamResult.spam_type}")
                    }
                    return@withContext
                }

                // 2. Run Moderation Check (Task 2)
                val modResult = GeminiClient.moderateText(content)
                if (modResult.status == "reject") {
                    isAIOperationRunning = false
                    withContext(Dispatchers.Main) {
                        onComplete(false, "تم الرفض بواسطة مراجّع الذكاء الاصطناعي: ${modResult.reason}")
                    }
                    return@withContext
                }

                // 3. Insert approved post to database
                val post = Post(
                    circleId = circleId,
                    authorEmail = session.email,
                    authorName = session.name,
                    authorStudy = profile.fieldOfStudy,
                    content = content,
                    requestType = requestType,
                    isSpam = spamResult.is_spam,
                    moderationStatus = if (modResult.status == "review_needed") "REVIEW" else "APPROVED"
                )

                withContext(Dispatchers.IO) {
                    dao.insertPost(post)
                }

                isAIOperationRunning = false
                withContext(Dispatchers.Main) {
                    val statusText = if (modResult.status == "review_needed") "تحت المراجعة" else "تم النشر بنجاح"
                    onComplete(true, statusText)
                }

            } catch (e: Exception) {
                Log.e("WaslViewModel", "Post safety verification failed, using local safety layer", e)
                // Local fallback validation
                val isHarmful = content.lowercase().contains("crypto") || content.lowercase().contains("scam")
                if (isHarmful) {
                    isAIOperationRunning = false
                    onComplete(false, "تم الرفض بواسطة الفحص المحلي (تبدو ترويجية أو احتيالية)")
                } else {
                    val post = Post(
                        circleId = circleId,
                        authorEmail = session.email,
                        authorName = session.name,
                        authorStudy = profile.fieldOfStudy,
                        content = content,
                        requestType = requestType,
                        isSpam = false,
                        moderationStatus = "APPROVED"
                    )
                    withContext(Dispatchers.IO) { dao.insertPost(post) }
                    isAIOperationRunning = false
                    onComplete(true, "تم النشر بنجاح (فحص محلي)")
                }
            }
        }
    }

    // --- Task 3: Feed Ranking via Gemini ---
    fun triggerFeedRanking() = viewModelScope.launch {
        val currentPosts = postsState.value
        val profile = currentProfile.value
        if (currentPosts.isEmpty() || profile == null) return@launch

        isAIOperationRunning = true
        try {
            val userJson = """
                {"email":"${profile.email}", "fieldOfStudy":"${profile.fieldOfStudy}", "interests":"${profile.interests}", "goal":"${profile.goal}"}
            """.trimIndent()

            val postsArrayBuilder = StringBuilder("[")
            currentPosts.forEachIndexed { idx, post ->
                postsArrayBuilder.append("{\"id\":${post.id}, \"content\":\"${post.content.replace("\"", "\\\"")}\", \"type\":\"${post.requestType}\"}")
                if (idx < currentPosts.lastIndex) postsArrayBuilder.append(",")
            }
            postsArrayBuilder.append("]")

            val result = withContext(Dispatchers.Default) {
                GeminiClient.rankFeed(userJson, postsArrayBuilder.toString())
            }

            aiRankedPostIds = result.ranked_post_ids
            aiRankingReason = result.reason
            isFeedRankedByAI = true
        } catch (e: Exception) {
            Log.e("WaslViewModel", "Failed to rank feed", e)
            aiErrorMessage = "يرجى التحقق من إعدادات الذكاء الاصطناعي والمفتاح الخاص بك"
            isFeedRankedByAI = false
        } finally {
            isAIOperationRunning = false
        }
    }

    fun clearFeedRanking() {
        isFeedRankedByAI = false
        aiRankedPostIds = emptyList()
        aiRankingReason = null
    }

    // --- Task 1: Find Matches via Gemini ---
    fun findMatches() = viewModelScope.launch {
        val profile = currentProfile.value ?: return@launch
        isAIOperationRunning = true
        matchSearchRunOnce = true
        try {
            val targetUserJson = """
                {"email":"${profile.email}", "name":"${profile.name}", "city":"${profile.city}", "fieldOfStudy":"${profile.fieldOfStudy}", "interests":"${profile.interests}", "goal":"${profile.goal}"}
            """.trimIndent()

            val candidates = withContext(Dispatchers.IO) {
                dao.getCandidatePoolSync(profile.email)
            }

            if (candidates.isEmpty()) {
                activeMatches = emptyList()
                return@launch
            }

            val candidatesArrayBuilder = StringBuilder("[")
            candidates.forEachIndexed { idx, c ->
                candidatesArrayBuilder.append("{\"email\":\"${c.email}\", \"name\":\"${c.name}\", \"city\":\"${c.city}\", \"fieldOfStudy\":\"${c.fieldOfStudy}\", \"interests\":\"${c.interests}\", \"goal\":\"${c.goal}\"}")
                if (idx < candidates.lastIndex) candidatesArrayBuilder.append(",")
            }
            candidatesArrayBuilder.append("]")

            val result = withContext(Dispatchers.Default) {
                GeminiClient.getMatches(targetUserJson, candidatesArrayBuilder.toString())
            }

            activeMatches = result.matches
        } catch (e: Exception) {
            Log.e("WaslViewModel", "Failed to search matches", e)
            aiErrorMessage = "حدث خطأ أثناء الاتصال بالذكاء الاصطناعي للمطابقة"
        } finally {
            isAIOperationRunning = false
        }
    }

    // --- Chat Mechanisms ---
    fun sendDirectMessage(content: String) = viewModelScope.launch(Dispatchers.IO) {
        val myEmail = currentSession.value?.email ?: return@launch
        val destination = activeChatPartnerEmail ?: return@launch
        if (content.trim().isEmpty()) return@launch

        // Check safety via local word scanner or quick moderation
        val isClean = withContext(Dispatchers.Default) {
            val check = GeminiClient.moderateText(content)
            check.status != "reject"
        }

        if (!isClean) {
            // Drop or flag message
            Log.w("WaslViewModel", "Block message due to safety trigger.")
            return@launch
        }

        dao.sendMessage(
            Message(
                senderEmail = myEmail,
                receiverEmail = destination,
                content = content.trim()
            )
        )
    }

    fun startChat(partnerEmail: String, partnerName: String) {
        activeChatPartnerEmail = partnerEmail
        activeChatPartnerName = partnerName
        currentScreen = "DM"
    }

    // --- Events Actions ---
    fun createEvent(title: String, desc: String, date: String, location: String) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        dao.insertEvent(
            Event(
                title = title,
                description = desc,
                dateText = date,
                locationText = location,
                creatorEmail = session.email,
                creatorName = session.name
            )
        )
    }

    fun toggleRsvp(eventId: Int, hasRsvped: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        if (hasRsvped) {
            dao.removeRsvp(eventId, session.email)
        } else {
            dao.addRsvp(EventRsvp(eventId = eventId, userEmail = session.email))
        }
    }

    // --- Settings & Moderation Logs ---
    fun blockUser(targetEmail: String) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        if (session.email == targetEmail) return@launch
        dao.blockUser(BlockedUser(userEmail = session.email, blockedEmail = targetEmail))
    }

    fun submitReport(reportedEmail: String, reason: String) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        dao.submitReport(
            ReportedUser(
                reporterEmail = session.email,
                reportedEmail = reportedEmail,
                reason = reason
            )
        )
    }

    // --- Snippets (مقتطفات) Actions ---
    fun publishSnippet(title: String, description: String, category: String) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        dao.insertSnippet(
            Snippet(
                creatorEmail = session.email,
                creatorName = session.name,
                title = title.trim(),
                description = description.trim(),
                category = category
            )
        )
    }

    fun toggleSnippetLike(snippetId: Int) = viewModelScope.launch(Dispatchers.IO) {
        val session = dao.getActiveSessionSync() ?: return@launch
        val currentlyLiked = likedSnippetIds.value.contains(snippetId)
        if (currentlyLiked) {
            dao.deleteSnippetLike(snippetId, session.email)
            dao.decrementSnippetLikes(snippetId)
        } else {
            dao.insertSnippetLike(SnippetLike(snippetId = snippetId, userEmail = session.email))
            dao.incrementSnippetLikes(snippetId)
        }
    }
}
