package dev.pavlenkoevgeniy.ollamabalance;

import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionPopupMenu;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.IconLoader;
import com.intellij.openapi.wm.CustomStatusBarWidget;
import com.intellij.openapi.wm.StatusBar;
import com.intellij.ui.JBColor;
import com.intellij.util.ui.UIUtil;
import dev.pavlenkoevgeniy.ollamabalance.core.StatusRenderer;
import dev.pavlenkoevgeniy.ollamabalance.core.View;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/** Status bar label that renders the current quota view and opens the action popup on click. */
public final class OllamaBalanceStatusBarWidget implements CustomStatusBarWidget, OllamaBalanceService.Listener {
  public static final String WIDGET_ID = "OllamaBalance";
  private static final Icon OLLAMA_ICON =
      IconLoader.getIcon("/icons/ollama.svg", OllamaBalanceStatusBarWidget.class);
  private static final JBColor WARNING_COLOR = new JBColor(0xB45309, 0xFBBF24);
  private static final JBColor DANGER_COLOR = new JBColor(0xB91C1C, 0xF87171);

  private final JLabel label;
  private volatile StatusBar statusBar;
  private volatile OllamaBalanceService service;

  public OllamaBalanceStatusBarWidget() {
    label = new JLabel(OLLAMA_ICON);
    label.setOpaque(false);
    label.setFont(UIUtil.getLabelFont());
    label.setForeground(UIUtil.getLabelForeground());
    label.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
    label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    label.setToolTipText("Ollama Balance");
    label.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent event) {
        showPopup(event);
      }
    });
  }

  @Override
  public JLabel getComponent() {
    return label;
  }

  public String getId() {
    return WIDGET_ID;
  }

  public String ID() {
    return WIDGET_ID;
  }

  @Override
  public void install(StatusBar statusBar) {
    this.statusBar = statusBar;
    OllamaBalanceService current = ApplicationManager.getApplication().getService(OllamaBalanceService.class);
    this.service = current;
    current.addListener(this);
    current.start();
    updateFromService();
  }

  @Override
  public void onStateChanged() {
    if (SwingUtilities.isEventDispatchThread()) {
      updateFromService();
    } else {
      ApplicationManager.getApplication().invokeLater(this::updateFromService);
    }
  }

  private void updateFromService() {
    OllamaBalanceService current = service;
    if (current == null) return;
    View view = current.getView();
    StatusRenderer.ShortText shortText = StatusRenderer.shortText(view);
    label.setText(shortText.text());
    label.setToolTipText(StatusRenderer.tooltipHtml(view));
    switch (StatusRenderer.tone(shortText.used())) {
      case WARNING:
        label.setForeground(WARNING_COLOR);
        break;
      case DANGER:
        label.setForeground(DANGER_COLOR);
        break;
      case NORMAL:
      default:
        label.setForeground(UIUtil.getLabelForeground());
        break;
    }
    StatusBar bar = statusBar;
    if (bar != null) bar.updateWidget(WIDGET_ID);
  }

  private void showPopup(MouseEvent event) {
    AnAction action = ActionManager.getInstance().getAction("OllamaBalance.Popup");
    if (!(action instanceof ActionGroup group)) return;
    ActionPopupMenu popup = ActionManager.getInstance()
        .createActionPopupMenu(ActionPlaces.STATUS_BAR_PLACE, group);
    popup.setTargetComponent(label);
    popup.getComponent().show(label, event.getX(), event.getY());
  }

  @Override
  public void dispose() {
    OllamaBalanceService current = service;
    if (current != null) current.removeListener(this);
    statusBar = null;
  }
}
