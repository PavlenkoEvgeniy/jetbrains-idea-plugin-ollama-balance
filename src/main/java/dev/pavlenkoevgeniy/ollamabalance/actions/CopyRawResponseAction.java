package dev.pavlenkoevgeniy.ollamabalance.actions;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.DumbAwareAction;
import dev.pavlenkoevgeniy.ollamabalance.OllamaBalanceService;

public final class CopyRawResponseAction extends DumbAwareAction {
  @Override
  public void actionPerformed(AnActionEvent event) {
    ApplicationManager.getApplication().getService(OllamaBalanceService.class).copyRawResponse();
  }
}
