package com.tuff.browser

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** İndirme sürerken uygulamanın arka planda öldürülmemesi için ön plan hizmeti (yalnızca bildirimi taşır). */
class DownloadService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = Downloader.buildNotification()
        if (Build.VERSION.SDK_INT >= 29) startForeground(Downloader.NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else startForeground(Downloader.NID, n)
        return START_NOT_STICKY
    }
}
