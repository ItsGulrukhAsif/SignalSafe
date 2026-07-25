package app.signalsafe;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.content.pm.ServiceInfo;

/** Keeps the nearby mesh listening while the screen is locked. Always user-started. */
public final class MeshWatchService extends Service {
  static final String ACTION_STOP = "app.signalsafe.STOP_MESH_WATCH";
  private static final String CHANNEL = "mesh_watch", MESSAGES = "mesh_messages";
  private MeshTransport mesh;

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent != null && ACTION_STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
    ensureChannel();
    if (Build.VERSION.SDK_INT >= 29) startForeground(31, listeningNotification("Watch mode is listening nearby"), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
    else startForeground(31, listeningNotification("Watch mode is listening nearby"));
    if (mesh == null) {
      mesh = new MeshTransport(this);
      mesh.start(new MeshTransport.Listener() {
        @Override public void onStatus(String value) { }
        @Override public void onMessage(String sender, String text, int hops) { showMessage(sender, text, hops); }
      });
    }
    return START_NOT_STICKY;
  }
  @Override public void onDestroy() { if (mesh != null) mesh.stop(); super.onDestroy(); }
  @Override public IBinder onBind(Intent intent) { return null; }

  private void ensureChannel() {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel watch = new NotificationChannel(CHANNEL, "Nearby mesh watch", NotificationManager.IMPORTANCE_LOW);
      watch.setDescription("Keeps SignalSafe listening for nearby Bluetooth messages.");
      NotificationChannel messages = new NotificationChannel(MESSAGES, "Nearby mesh messages", NotificationManager.IMPORTANCE_HIGH);
      messages.setDescription("Alerts for received SignalSafe messages.");
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(watch);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(messages);
    }
  }
  private Notification listeningNotification(String text) {
    Intent stop = new Intent(this, MeshWatchService.class).setAction(ACTION_STOP);
    PendingIntent stopIntent = PendingIntent.getService(this, 0, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    return new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
      .setContentTitle("SignalSafe nearby mesh").setContentText(text).setOngoing(true)
      .addAction(new Notification.Action.Builder(null, "Stop", stopIntent).build()).build();
  }
  private void showMessage(String sender, String text, int hops) {
    Notification n = new Notification.Builder(this, MESSAGES).setSmallIcon(android.R.drawable.stat_notify_chat)
      .setContentTitle("SignalSafe message from " + sender).setContentText(text + " · " + hops + " hops")
      .setAutoCancel(true).build();
    ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify((sender + text).hashCode(), n);
  }
}
