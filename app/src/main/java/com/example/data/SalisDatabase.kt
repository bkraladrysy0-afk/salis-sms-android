package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        TemplateEntity::class,
        ScheduledSmsEntity::class,
        SpamRuleEntity::class,
        ForwardingRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SalisDatabase : RoomDatabase() {
    abstract fun dao(): SalisDao

    companion object {
        @Volatile
        private var INSTANCE: SalisDatabase? = null

        fun getInstance(context: Context): SalisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SalisDatabase::class.java,
                    "salis_sms.db"
                ).build().also { db ->
                    INSTANCE = db
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDefaultsIfNeeded(db.dao())
                    }
                }
            }
        }

        private suspend fun seedDefaultsIfNeeded(dao: SalisDao) {
            // Seed helpful quick-reply templates (configuration, NOT fake user SMS messages)
            if (dao.countTemplates() == 0) {
                val defaults = listOf(
                    TemplateEntity(title = "سأعاود الاتصال", body = "أنا مشغول حالياً، سأعاود الاتصال بك لاحقاً.", sortOrder = 0),
                    TemplateEntity(title = "في الطريق", body = "أنا في الطريق إليك الآن، أصل قريباً.", sortOrder = 1),
                    TemplateEntity(title = "تم الاستلام", body = "شكراً لك، تم استلام الرسالة بنجاح.", sortOrder = 2),
                    TemplateEntity(title = "داخل اجتماع", body = "أنا في اجتماع الآن، يمكنك إرسال التفاصيل هنا.", sortOrder = 3)
                )
                defaults.forEach { dao.insertTemplate(it) }
            }
            // Seed baseline anti-phishing spam filter rules
            if (dao.countSpamRules() == 0) {
                val defaultRules = listOf(
                    SpamRuleEntity(pattern = "bit.ly/", isUrlPattern = true, isEnabled = true),
                    SpamRuleEntity(pattern = "tinyurl.com/", isUrlPattern = true, isEnabled = true),
                    SpamRuleEntity(pattern = "مبروك ربحت", isUrlPattern = false, isEnabled = true),
                    SpamRuleEntity(pattern = "قرض فوري بدون", isUrlPattern = false, isEnabled = true),
                    SpamRuleEntity(pattern = "تم إيقاف حسابك البنكي", isUrlPattern = false, isEnabled = true)
                )
                defaultRules.forEach { dao.insertSpamRule(it) }
            }
        }
    }
}
