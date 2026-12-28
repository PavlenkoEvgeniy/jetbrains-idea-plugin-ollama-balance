package dev.pavlenkoevgeniy.ollamabalance.actions;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.DumbAwareAction;
import dev.pavlenkoevgeniy.ollamabalance.OllamaBalanceConfigurable;

public final class OpenSettingsAction extends DumbAwareAction {
  @Override
  public void actionPerformed(AnActionEvent event) {
    ShowSettingsUtil.getInstance().showSettingsDialog(event.getProject(), OllamaBalanceConfigurable.class);
  }
}
