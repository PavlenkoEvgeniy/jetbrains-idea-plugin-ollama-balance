package dev.pavlenkoevgeniy.ollamabalance;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.StatusBarWidget;
import com.intellij.openapi.wm.StatusBarWidgetFactory;

/** Registers the status bar widget in plugin.xml. */
public final class OllamaBalanceStatusBarWidgetFactory implements StatusBarWidgetFactory {
  @Override
  public String getId() {
    return OllamaBalanceStatusBarWidget.WIDGET_ID;
  }

  @Override
  public String getDisplayName() {
    return "Ollama Balance";
  }

  @Override
  public boolean isAvailable(Project project) {
    return true;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public StatusBarWidget createWidget(Project project) {
    return new OllamaBalanceStatusBarWidget();
  }

  @Override
  public void disposeWidget(StatusBarWidget widget) {
    widget.dispose();
  }
}
