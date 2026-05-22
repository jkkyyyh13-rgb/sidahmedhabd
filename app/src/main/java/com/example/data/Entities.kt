package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_sessions")
data class UserSession(
    @PrimaryKey val email: String,
    val name: String,
    val isAuthenticated: Boolean = false
)

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val email: String,
    val name: String,
    val city: String,
    val fieldOfStudy: String,
    val interests: String,
    val goal: String,
    val avatarIndex: Int = 0
)

@Entity(tableName = "circles")
data class Circle(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val category: String
)

@Entity(tableName = "joined_circles", primaryKeys = ["userEmail", "circleId"])
data class JoinedCircle(
    val userEmail: String,
    val circleId: Int
)

@Entity(tableName = "posts")
data class Post(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val circleId: Int,
    val authorEmail: String,
    val authorName: String,
    val authorStudy: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val requestType: String = "NONE", // NONE, HELP, TEACH (for Skill Exchange Requests)
    val isSpam: Boolean = false,
    val moderationStatus: String = "APPROVED" // APPROVED, REJECTED, REVIEW
)

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val dateText: String,
    val locationText: String,
    val creatorEmail: String,
    val creatorName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "event_rsvps", primaryKeys = ["eventId", "userEmail"])
data class EventRsvp(
    val eventId: Int,
    val userEmail: String
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderEmail: String,
    val receiverEmail: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_users", primaryKeys = ["userEmail", "blockedEmail"])
data class BlockedUser(
    val userEmail: String,
    val blockedEmail: String
)

@Entity(tableName = "reported_users")
data class ReportedUser(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val reporterEmail: String,
    val reportedEmail: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "snippets")
data class Snippet(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val creatorEmail: String,
    val creatorName: String,
    val title: String,
    val description: String,
    val category: String, // Tech, Quran, Volunteer, Academic
    val likes: Int = 0,
    val views: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "snippet_likes", primaryKeys = ["snippetId", "userEmail"])
data class SnippetLike(
    val snippetId: Int,
    val userEmail: String
)

