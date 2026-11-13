package app.materialdrive.core.media

import android.service.notification.NotificationListenerService

/**
 * Does nothing itself. Android only lets an app read other apps' media sessions when it is an enabled
 * notification listener, so this is the component enabled under "Notification access".
 */
class MediaListenerService : NotificationListenerService()
