package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.NotePost

object NoteNotificationHelper {
    private const val CHANNEL_ID = "notevault_new_posts"
    private const val CHANNEL_NAME = "নতুন নোট পোস্ট ও আপডেট"
    private const val PREFS_NAME = "notevault_notif_prefs"
    private const val KEY_SEEN_POST_IDS = "seen_post_ids"
    private const val KEY_NOTIFIED_POST_IDS = "notified_post_ids"
    private const val KEY_INITIALIZED = "notif_initialized"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "অ্যাডমিন নতুন কোনো নোট ফাইল পোস্ট করলে নোটিফিকেশন দেখাবে।"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getSeenPostIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_SEEN_POST_IDS, emptySet())?.toSet() ?: emptySet()
    }

    fun markPostsAsSeen(context: Context, postIds: Collection<String>) {
        if (postIds.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentSeen = prefs.getStringSet(KEY_SEEN_POST_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val currentNotified = prefs.getStringSet(KEY_NOTIFIED_POST_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        currentSeen.addAll(postIds)
        currentNotified.addAll(postIds)
        prefs.edit()
            .putStringSet(KEY_SEEN_POST_IDS, currentSeen)
            .putStringSet(KEY_NOTIFIED_POST_IDS, currentNotified)
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    fun notifyNewPostsIfNeeded(
        context: Context,
        posts: List<NotePost>,
        currentUserId: String
    ): Int {
        if (posts.isEmpty()) return 0
        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenIds = prefs.getStringSet(KEY_SEEN_POST_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val notifiedIds = prefs.getStringSet(KEY_NOTIFIED_POST_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val initialized = prefs.getBoolean(KEY_INITIALIZED, false)

        val unnotifiedFromOthers = posts.filter { it.id !in notifiedIds && it.authorUid != currentUserId }
        val toNotify = if (!initialized) {
            unnotifiedFromOthers.take(1)
        } else {
            unnotifiedFromOthers.take(3)
        }

        if (toNotify.isNotEmpty() && hasNotificationPermission(context)) {
            toNotify.forEach { post ->
                showSystemNotification(context, post)
            }
        }

        // Record which posts already triggered an OS notification (and ignore own posts)
        val updatedNotified = notifiedIds.toMutableSet()
        if (!initialized) {
            posts.forEach { updatedNotified.add(it.id) }
            // Keep the newest post unread in-app on first run, mark older backlog seen
            posts.drop(1).forEach { seenIds.add(it.id) }
        } else {
            toNotify.forEach { updatedNotified.add(it.id) }
        }
        posts.filter { it.authorUid == currentUserId }.forEach {
            updatedNotified.add(it.id)
            seenIds.add(it.id)
        }

        prefs.edit()
            .putStringSet(KEY_NOTIFIED_POST_IDS, updatedNotified)
            .putStringSet(KEY_SEEN_POST_IDS, seenIds)
            .putBoolean(KEY_INITIALIZED, true)
            .apply()

        return posts.count { it.id !in seenIds && it.authorUid != currentUserId }
    }

    private fun showSystemNotification(context: Context, post: NotePost) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("post_id", post.id)
            putExtra("folder_id", post.folderId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            post.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(post.title)
            .setContentText("${post.fileName} (${post.fileType}) • ৳${post.priceBdt} — ডাউনলোড করতে ট্যাপ করুন")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    buildString {
                        if (post.message.isNotBlank()) {
                            append(post.message)
                            append("\n")
                        }
                        append("ফোল্ডার: ${post.folderName} • ফাইল: ${post.fileName} (৳${post.priceBdt})")
                    }
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(post.id.hashCode(), notification)
    }
}
