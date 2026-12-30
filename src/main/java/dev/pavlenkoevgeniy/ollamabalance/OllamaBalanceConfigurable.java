package dev.pavlenkoevgeniy.ollamabalance;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.options.Configurable;
import com.intellij.util.ui.UIUtil;
import dev.pavlenkoevgeniy.ollamabalance.core.PollingPolicy;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;

/** Settings UI for the poll interval. The API key stays in PasswordSafe. */
public final class OllamaBalanceConfigurable implements Configurable {
  private JPanel panel;
  private JSpinner spinner;

  @Override
  public String getDisplayName() {
    return "Ollama Balance";
  }

  @Override
  public JComponent createComponent() {
    if (panel == null) {
      OllamaBalanceSettings settings =
          ApplicationManager.getApplication().getService(OllamaBalanceSettings.class);
      spinner = new JSpinner(new SpinnerNumberModel(
          settings.getPollIntervalSeconds(),
          PollingPolicy.MIN_INTERVAL_SECONDS,
          PollingPolicy.MAX_INTERVAL_SECONDS,
          10));
      JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
      row.add(new JLabel("Poll interval (seconds):"));
      row.add(spinner);

      JTextArea hint = new JTextArea("Time interval for balance update.");
      hint.setEditable(false);
      hint.setFocusable(false);
      hint.setOpaque(false);
      hint.setBorder(null);
      hint.setLineWrap(true);
      hint.setWrapStyleWord(true);
      hint.setRows(1);
      hint.setFont(UIUtil.getLabelFont());
      hint.setForeground(UIUtil.getLabelForeground());
      JPanel hintPanel = new JPanel(new BorderLayout());
      hintPanel.add(hint, BorderLayout.CENTER);

      panel = new JPanel(new BorderLayout(8, 12));
      panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
      panel.add(row, BorderLayout.NORTH);
      panel.add(hintPanel, BorderLayout.CENTER);
    }
    return panel;
  }

  @Override
  public boolean isModified() {
    if (spinner == null) return false;
    int current = ((Number) spinner.getValue()).intValue();
    OllamaBalanceSettings settings = ApplicationManager.getApplication().getService(OllamaBalanceSettings.class);
    return current != settings.getPollIntervalSeconds();
  }

  @Override
  public void apply() {
    if (spinner == null) return;
    int value = PollingPolicy.clampInterval(((Number) spinner.getValue()).intValue());
    OllamaBalanceSettings settings = ApplicationManager.getApplication().getService(OllamaBalanceSettings.class);
    if (value != settings.getPollIntervalSeconds()) {
      settings.setPollIntervalSeconds(value);
      ApplicationManager.getApplication().getService(OllamaBalanceService.class).settingsChanged();
    }
  }

  @Override
  public void reset() {
    if (spinner == null) return;
    OllamaBalanceSettings settings = ApplicationManager.getApplication().getService(OllamaBalanceSettings.class);
    spinner.setValue(settings.getPollIntervalSeconds());
  }

  @Override
  public JComponent getPreferredFocusedComponent() {
    return spinner;
  }

  @Override
  public void disposeUIResources() {
    panel = null;
    spinner = null;
  }
}
