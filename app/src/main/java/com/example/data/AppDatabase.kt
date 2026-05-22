package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserSession::class,
        UserProfile::class,
        Circle::class,
        JoinedCircle::class,
        Post::class,
        Event::class,
        EventRsvp::class,
        Message::class,
        BlockedUser::class,
        ReportedUser::class,
        Snippet::class,
        SnippetLike::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): WaslDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wasl_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    val dao = database.dao()
                    // Populate default Circles
                    dao.insertCircle(
                        Circle(
                            id = 1,
                            name = "Tech Projects",
                            description = "Collaborate on local apps, web platforms & open source initiatives for Muslim communities.",
                            category = "Study & Work"
                        )
                    )
                    dao.insertCircle(
                        Circle(
                            id = 2,
                            name = "Quran Hifz Riyadh",
                            description = "Daily memorization companion, circles of revision, and reading corrections in Riyadh.",
                            category = "Spiritual"
                        )
                    )
                    dao.insertCircle(
                        Circle(
                            id = 3,
                            name = "Youth Volunteers Guild",
                            description = "Organizing local meetups, cleanups, food distribution campaigns, and masjid assistance.",
                            category = "Volunteering"
                        )
                    )
                    dao.insertCircle(
                        Circle(
                            id = 4,
                            name = "Medina Arabic Study Group",
                            description = "Study circle for classical Arabic grammar, vocabulary retention, and book discussions.",
                            category = "Study & Work"
                        )
                    )

                    // Inject dummy candidate profiles to facilitate rich matchmaking out of the box
                    dao.insertProfile(
                        UserProfile(
                            email = "ahmed.tech@wasl.net",
                            name = "Ahmed Al-Mansoori",
                            city = "Riyadh",
                            fieldOfStudy = "Computer Science",
                            interests = "Mobile Development, AI Ethics, Quran Studies",
                            goal = "Build open source apps for charity and volunteer in local masjids.",
                            avatarIndex = 1
                        )
                    )
                    dao.insertProfile(
                        UserProfile(
                            email = "abdullah.hifz@wasl.net",
                            name = "Abdullah Qari",
                            city = "Riyadh",
                            fieldOfStudy = "Islamic Theology",
                            interests = "Tajweed, Memorization, Mentorship",
                            goal = "Help 50 Muslim youths complete or improve their Quran memorization.",
                            avatarIndex = 2
                        )
                    )
                    dao.insertProfile(
                        UserProfile(
                            email = "fatimah.design@wasl.net",
                            name = "Fatimah Zahra",
                            city = "Jeddah",
                            fieldOfStudy = "UX Design",
                            interests = "Graphic Design, Islamic Art, Community Outreach",
                            goal = "Exchange knowledge regarding styling clean responsive user interfaces.",
                            avatarIndex = 3
                        )
                    )
                    dao.insertProfile(
                        UserProfile(
                            email = "zayd.engineer@wasl.net",
                            name = "Zayd Shaker",
                            city = "Dammam",
                            fieldOfStudy = "Electrical Engineering",
                            interests = "Hardware Projects, Quran Halaqa, Robotics",
                            goal = "Seek collaborators for localized solar-powered mosque sound devices.",
                            avatarIndex = 4
                        )
                    )

                    // Inject a couple of initial global posts
                    dao.insertPost(
                        Post(
                            circleId = 1,
                            authorEmail = "ahmed.tech@wasl.net",
                            authorName = "Ahmed Al-Mansoori",
                            authorStudy = "Computer Science",
                            content = "Assalamu Alaikum! I am starting a mobile app to help coordinate volunteering opportunities in neighborhood mosques. Looking for Kotlin/Compose developers in Riyadh to co-author this. If you are interested, join Circle 1 and DM me!",
                            requestType = "HELP"
                        )
                    )
                    dao.insertPost(
                        Post(
                            circleId = 2,
                            authorEmail = "abdullah.hifz@wasl.net",
                            authorName = "Abdullah Qari",
                            authorStudy = "Islamic Theology",
                            content = "Alhamdulillah, I can teach proper tajweed pronunciation and revision schemas for Juz Amma and Juz Tabarak. Free of charge, purely for the sake of Allah. Let us organize a group of 5 students.",
                            requestType = "TEACH"
                        )
                    )

                    // Seed default snippets / clips (مقتطفات)
                    dao.insertSnippet(
                        Snippet(
                            id = 1,
                            creatorEmail = "ahmed.tech@wasl.net",
                            creatorName = "Ahmed Al-Mansoori",
                            title = "كيف تعمل بنية التطبيقات المفيدة؟",
                            description = "شرح مبسط لكيفية تصميم وبناء التطبيقات الخدمية التي تخدم المساجد والجمعيات الخيرية، وأهم الأنظمة الحديثة التي نوجه شبابنا لتعلمها.",
                            category = "Tech",
                            likes = 42,
                            views = 312
                        )
                    )
                    dao.insertSnippet(
                        Snippet(
                            id = 2,
                            creatorEmail = "abdullah.hifz@wasl.net",
                            creatorName = "Abdullah Qari",
                            title = "أسهل طريقة لضبط الحفظ والتشابهات",
                            description = "مشاركتي لثلاث خطوات عملية لضبط حفظ القرآن الكريم وتفادي الخلط في المتشابهات اللفظية مع المراجعة اليومية الفعالة.",
                            category = "Quran",
                            likes = 89,
                            views = 620
                        )
                    )
                    dao.insertSnippet(
                        Snippet(
                            id = 3,
                            creatorEmail = "fatimah.design@wasl.net",
                            creatorName = "Fatimah Zahra",
                            title = "فلسفة الألوان في التصاميم الهادفة",
                            description = "كيف تختار لوحة ألوان مناسبة ومهدئة للعين للتطبيقات الإسلامية والاجتماعية التي تستهدف فئات الشباب المختلفة.",
                            category = "Tech",
                            likes = 25,
                            views = 154
                        )
                    )
                }
            }
        }
    }
}
