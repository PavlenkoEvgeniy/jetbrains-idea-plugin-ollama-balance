package dev.pavlenkoevgeniy.ollamabalance.actions;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.ui.Messages;
import dev.pavlenkoevgeniy.ollamabalance.OllamaBalanceService;
import dev.pavlenkoevgeniy.ollamabalance.core.StatusRenderer;

public final class ShowDetailsAction extends DumbAwareAction {
  @Override
  public void actionPerformed(AnActionEvent event) {
    OllamaBalanceService service = ApplicationManager.getApplication().getService(OllamaBalanceService.class);
    String text = StatusRenderer.detailsText(service.getView());
    Messages.showInfoMessage(event.getProject(), text, "Ollama Balance — details");
  }
}
