package com.example.lab_week_08

import android.app.*
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class NotificationService : Service() {

    // In order to make the required notification, a service is required
    // to do the job for us in the foreground process
    // Create the notification builder that'll be called later on
    private lateinit var notificationBuilder: NotificationCompat.Builder

    // Create a system handler which controls what thread the process is being executed on
    private lateinit var serviceHandler: Handler

    // This is used to bind a two-way communication
    // In this tutorial, we will only be using a one-way communication
    // therefore, the return can be set to null
    override fun onBind(intent: Intent): IBinder? = null

    // This is a callback and part of the lifecycle
    // The onCreate callback will be called when this service is created for the first time
    override fun onCreate() {
        super.onCreate()

        // Create the notification with all of its contents and configurations
        // in the startForegroundService() custom function
        notificationBuilder = startForegroundNotification()

        // Create the handler to control which thread the notification will be executed on.
        // 'HandlerThread' provides a different thread for the process to be executed on,
        // while on the other hand, 'Handler' enqueues the process to HandlerThread to be executed.
        // Here, we're instantiating a new HandlerThread called "SecondThread"
        // then we pass that HandlerThread into the main Handler called serviceHandler
        val handlerThread = HandlerThread("SecondThread").apply { start() }
        serviceHandler = Handler(handlerThread.looper)
    }

    // Create the notification with all of its contents and configurations all set up
    private fun startForegroundNotification(): NotificationCompat.Builder {
        val pendingIntent = getPendingIntent()
        val channelId = createNotificationChannel()
        val builder = getNotificationBuilder(pendingIntent, channelId)

        // Start the foreground service and show the notification
        startForeground(NOTIFICATION_ID, builder.build())
        return builder
    }

    // A PendingIntent is used to be executed when the user clicks the notification
    private fun getPendingIntent(): PendingIntent {
        // In order to create a PendingIntent, a flag is needed
        // A flag basically controls whether the Intent can be modified or not later on
        // Unfortunately, FLAG_IMMUTABLE exists only for API 31 and above,
        // therefore we need to check for the SDK version of the device first
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_IMMUTABLE else 0

        // When the user clicks the notification, they will be redirected to MainActivity
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(this, 0, intent, flag)
    }

    // To make a notification, a channel is required to set up the required configurations
    // A notification channel includes a couple of attributes:
    // channel id, channel name, and the channel priority
    private fun createNotificationChannel(): String {
        val channelId = "001"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = "001 Channel"

            // There are 3 common types of priority:
            // IMPORTANCE_HIGH - makes a sound, vibrates, appears as heads-up notification
            // IMPORTANCE_DEFAULT - makes a sound but doesn't appear as heads-up notification
            // IMPORTANCE_LOW - silent and doesn't appear as heads-up notification
            val channelPriority = NotificationManager.IMPORTANCE_DEFAULT

            // Build the channel notification based on all 3 previous attributes
            val channel = NotificationChannel(channelId, channelName, channelPriority)

            // Get the NotificationManager service
            val service = requireNotNull(
                ContextCompat.getSystemService(this, NotificationManager::class.java)
            )

            // Bind the channel into the NotificationManager
            // NotificationManager will trigger the notification later on
            service.createNotificationChannel(channel)
        }
        return channelId
    }

    // Build the notification with all of its contents and configurations
    private fun getNotificationBuilder(
        pendingIntent: PendingIntent,
        channelId: String
    ): NotificationCompat.Builder {
        return NotificationCompat.Builder(this, channelId)
            // Sets the title
            .setContentTitle("Second worker process is done")
            // Sets the content
            .setContentText("Check it out!")
            // Sets the notification icon
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            // Sets the action/intent to be executed when the user clicks the notification
            .setContentIntent(pendingIntent)
            // Sets the ticker message (brief message on top of your device)
            .setTicker("Second worker process is done, check it out!")
            // setOngoing() controls whether the notification is dismissible or not by the user
            // If true, the notification is not dismissible and can only be closed by the app
            .setOngoing(true)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val returnValue = super.onStartCommand(intent, flags, startId)

        // Gets the channel id passed from the MainActivity through the Intent
        val Id = intent?.getStringExtra(EXTRA_ID)
            ?: throw IllegalStateException("Channel ID must be provided")

        // Posts the notification task to the handler, executed on a different thread
        serviceHandler.post {
            // Count down from 10 to 0 in the notification
            countDownFromTenToZero(notificationBuilder)

            // Notify MainActivity that the service process is done
            notifyCompletion(Id)

            // Stop the foreground service (removes notification)
            stopForeground(STOP_FOREGROUND_REMOVE)

            // Stop and destroy the service
            stopSelf()
        }

        return returnValue
    }

    // A function to update the notification to display a count down from 10 to 0
    private fun countDownFromTenToZero(notificationBuilder: NotificationCompat.Builder) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        for (i in 10 downTo 0) {
            Thread.sleep(1000L)
            notificationBuilder.setContentText("$i seconds until last warning")
                .setSilent(true)
            notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
        }
    }

    // Update the LiveData with the returned channel id through the Main Thread
    private fun notifyCompletion(Id: String) {
        Handler(Looper.getMainLooper()).post {
            mutableID.value = Id
        }
    }

    companion object {
        const val NOTIFICATION_ID = 0xCA7
        const val EXTRA_ID = "Id"

        // This is a LiveData which is a data holder that automatically
        // updates the UI based on what is observed.
        // It'll return the channel ID into the LiveData after
        // the countdown has reached 0, giving a sign that
        // the service process is done
        private val mutableID = MutableLiveData<String>()
        val trackingCompletion: LiveData<String> = mutableID
    }
}
