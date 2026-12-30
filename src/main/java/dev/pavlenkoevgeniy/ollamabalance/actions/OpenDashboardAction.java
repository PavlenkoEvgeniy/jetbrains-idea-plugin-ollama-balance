package dev.pavlenkoevgeniy.ollamabalance.actions;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareAction;

/** Opens the ollama.com dashboard in the system browser. */
public final class OpenDashboardAction extends DumbAwareAction {
  public static final String DASHBOARD_URL = "https://ollama.com/dashboard";

  @Override
  public void actionPerformed(AnActionEvent event) {
    BrowserUtil.browse(DASHBOARD_URL);
  }
}
