package dev.pavlenkoevgeniy.ollamabalance.actions;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.ui.Messages;
import dev.pavlenkoevgeniy.ollamabalance.OllamaBalanceService;

public final class SetApiKeyAction extends DumbAwareAction {
  @Override
  public void actionPerformed(AnActionEvent event) {
    String key = Messages.showPasswordDialog(
        event.getProject(),
        "API key for ollama.com (create one at https://ollama.com/settings/keys)",
        "Ollama Balance",
        Messages.getQuestionIcon());
    if (key == null || key.trim().isEmpty()) return;
    ApplicationManager.getApplication().getService(OllamaBalanceService.class).storeApiKey(key);
  }
}
