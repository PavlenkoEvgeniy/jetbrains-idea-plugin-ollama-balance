package dev.pavlenkoevgeniy.ollamabalance;

import com.intellij.notification.Notification;
import com.intellij.notification.NotificationAction;
import com.intellij.notification.NotificationGroup;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.notification.Notifications;

/** Thin wrapper around IDE balloon notifications for the plugin. */
public final class OllamaBalanceNotifier {
  private static final String GROUP_ID = "Ollama Balance";

  private OllamaBalanceNotifier() {}

  public static void info(String content) {
    notify(content, NotificationType.INFORMATION, null);
  }

  public static void warn(String content, Runnable retry) {
    notify(content, NotificationType.WARNING, retry);
  }

  private static void notify(String content, NotificationType type, Runnable retry) {
    NotificationGroup group = NotificationGroupManager.getInstance().getNotificationGroup(GROUP_ID);
    Notification notification = group.createNotification("Ollama Balance", content, type);
    if (retry != null) {
      notification.addAction(NotificationAction.createSimple("Retry now", retry));
    }
    Notifications.Bus.notify(notification);
  }
}
