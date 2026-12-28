package dev.pavlenkoevgeniy.ollamabalance;

import com.intellij.credentialStore.CredentialAttributes;
import com.intellij.ide.passwordSafe.PasswordSafe;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.util.concurrency.AppExecutorUtil;
import dev.pavlenkoevgeniy.ollamabalance.core.OllamaApi;
import dev.pavlenkoevgeniy.ollamabalance.core.PollingPolicy;
import dev.pavlenkoevgeniy.ollamabalance.core.QuotaSnapshot;
import dev.pavlenkoevgeniy.ollamabalance.core.RawResponse;
import dev.pavlenkoevgeniy.ollamabalance.core.RequestError;
import dev.pavlenkoevgeniy.ollamabalance.core.Snapshot;
import dev.pavlenkoevgeniy.ollamabalance.core.Spend;
import dev.pavlenkoevgeniy.ollamabalance.core.SpendSnapshot;
import dev.pavlenkoevgeniy.ollamabalance.core.StatusRenderer;
import dev.pavlenkoevgeniy.ollamabalance.core.View;
import java.awt.datatransfer.StringSelection;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Application service that owns polling, the latest snapshot, raw diagnostics
 * and notification deduplication.
 */
@Service(Service.Level.APP)
public final class OllamaBalanceService implements Disposable {
  private static final Logger LOG = Logger.getInstance(OllamaBalanceService.class);
  private static final int MAX_REMEMBERED_RESPONSES = 4;
  private static final CredentialAttributes CREDENTIALS =
      new CredentialAttributes("OllamaBalance", "apiKey");

  public interface Listener {
    void onStateChanged();
  }

  private final OllamaApi api;
  private final ScheduledExecutorService scheduler;
  private final List<Listener> listeners = new CopyOnWriteArrayList<>();
  private final AtomicBoolean inFlight = new AtomicBoolean(false);
  private final AtomicBoolean pendingManual = new AtomicBoolean(false);

  private volatile boolean started;
  private volatile int backoffMultiplier = 1;
  private volatile ScheduledFuture<?> scheduled;
  private volatile View view = new View.NoKey(null);
  private volatile Snapshot lastSnapshot;
  private volatile Instant lastUpdated;
  private volatile String notifiedErrorKind;
  private volatile List<RawResponse> remembered = List.of();

  public OllamaBalanceService() {
    this(new OllamaApi(), AppExecutorUtil.getAppScheduledExecutorService());
  }

  OllamaBalanceService(OllamaApi api, ScheduledExecutorService scheduler) {
    this.api = api;
    this.scheduler = scheduler;
  }

  public void start() {
    refresh(false);
  }

  public void addListener(Listener listener) {
    listeners.add(listener);
  }

  public void removeListener(Listener listener) {
    listeners.remove(listener);
  }

  public View getView() {
    return view;
  }

  public List<RawResponse> getRemembered() {
    return remembered;
  }

  public void refresh(boolean manual) {
    synchronized (this) {
      if (!started) started = true;
    }
    if (manual) pendingManual.set(true);
    if (!inFlight.compareAndSet(false, true)) return;

    boolean effectiveManual = pendingManual.getAndSet(false);
    ApplicationManager.getApplication().executeOnPooledThread(() -> {
      try {
        poll(effectiveManual);
      } finally {
        inFlight.set(false);
        if (pendingManual.get()) {
          ApplicationManager.getApplication().invokeLater(() -> refresh(true));
        }
      }
    });
  }

  public void settingsChanged() {
    ApplicationManager.getApplication().invokeLater(() -> {
      backoffMultiplier = 1;
      if (started) schedule(null);
    });
  }

  public boolean storeApiKey(String key) {
    if (key == null || key.trim().isEmpty()) return false;
    try {
      PasswordSafe.getInstance().setPassword(CREDENTIALS, key);
    } catch (RuntimeException e) {
      LOG.warn("Failed to store the Ollama Balance API key in PasswordSafe: " + e.getClass().getSimpleName());
      OllamaBalanceNotifier.warn("Could not store the API key in the system keychain.", null);
      return false;
    }
    OllamaBalanceNotifier.info("API key stored in the system keychain.");
    refresh(true);
    return true;
  }

  public boolean copyRawResponse() {
    List<RawResponse> snapshot = remembered;
    if (snapshot.isEmpty()) {
      OllamaBalanceNotifier.info("Nothing captured yet — run Update Now once the API key is set.");
      return false;
    }
    CopyPasteManager.getInstance().setContents(new StringSelection(StatusRenderer.rawDump(snapshot)));
    OllamaBalanceNotifier.info("Raw response copied to the clipboard (the API key is not included).");
    return true;
  }

  private void poll(boolean manual) {
    String apiKey = readApiKey();
    if (apiKey == null || apiKey.trim().isEmpty()) {
      ApplicationManager.getApplication().invokeLater(this::applyNoKey);
      return;
    }

    Long retryAfterSeconds = null;
    try {
      QuotaSnapshot quota = api.fetchQuota(apiKey);
      rememberRaw(quota.raw());

      // Spend is decoration: GET /api/usage is documented as statistics and its
      // failure must never take the quota reading down with it.
      Spend spend = null;
      try {
        SpendSnapshot spendSnapshot = api.fetchSpend(apiKey);
        rememberRaw(spendSnapshot.raw());
        spend = spendSnapshot.spend();
      } catch (RequestError spendError) {
        rememberRaw(spendError.raw);
        if (spendError.kind == RequestError.Kind.RATE_LIMIT) {
          retryAfterSeconds = spendError.retryAfterSeconds;
        }
      }

      Snapshot snapshot = new Snapshot(quota, spend);
      Long finalRetryAfter = retryAfterSeconds;
      ApplicationManager.getApplication().invokeLater(() -> applyOk(snapshot, finalRetryAfter));
    } catch (RequestError error) {
      rememberRaw(error.raw);
      ApplicationManager.getApplication().invokeLater(() -> applyFailure(error, manual));
    }
  }

  private String readApiKey() {
    try {
      return PasswordSafe.getInstance().getPassword(CREDENTIALS);
    } catch (RuntimeException e) {
      LOG.warn("Failed to read the Ollama Balance API key from PasswordSafe: " + e.getClass().getSimpleName());
      return null;
    }
  }

  private void applyNoKey() {
    View previous = view;
    if (!(previous instanceof View.NoKey)) {
      view = new View.NoKey(lastUpdated);
      notifyListeners();
    } else {
      view = new View.NoKey(lastUpdated);
    }
    backoffMultiplier = 1;
    schedule(null);
  }

  private void applyOk(Snapshot snapshot, Long retryAfterSeconds) {
    lastSnapshot = snapshot;
    lastUpdated = snapshot.quota().fetchedAt();
    backoffMultiplier = 1;
    notifiedErrorKind = null;
    view = new View.Ok(snapshot);
    notifyListeners();
    schedule(retryAfterSeconds);
  }

  private void applyFailure(RequestError error, boolean manual) {
    View previous = view;
    view = new View.Failed(error, lastSnapshot, lastUpdated);
    LOG.warn("Ollama Balance update failed (" + error.kind + "): " + error.getMessage());

    boolean newKind = !(previous instanceof View.Failed) || !error.kind.name().equals(notifiedErrorKind);
    if (manual || newKind) {
      notifiedErrorKind = error.kind.name();
      OllamaBalanceNotifier.warn("Update failed. " + error.getMessage(), () -> refresh(true));
    }

    backoffMultiplier = PollingPolicy.nextBackoffMultiplier(backoffMultiplier);
    notifyListeners();
    schedule(error.retryAfterSeconds);
  }

  private void schedule(Long retryAfterSeconds) {
    ScheduledFuture<?> previous = scheduled;
    if (previous != null) previous.cancel(false);
    int base = ApplicationManager.getApplication().getService(OllamaBalanceSettings.class).getPollIntervalSeconds();
    long delay = PollingPolicy.nextDelaySeconds(base, backoffMultiplier, retryAfterSeconds);
    scheduled = scheduler.schedule(() -> refresh(false), delay, TimeUnit.SECONDS);
  }

  private synchronized void rememberRaw(RawResponse raw) {
    if (raw == null) return;
    List<RawResponse> next = new ArrayList<>();
    next.add(raw);
    for (RawResponse other : remembered) {
      if (!other.url().equals(raw.url())) next.add(other);
    }
    remembered = List.copyOf(next.subList(0, Math.min(MAX_REMEMBERED_RESPONSES, next.size())));
  }

  private void notifyListeners() {
    for (Listener listener : listeners) {
      listener.onStateChanged();
    }
  }

  @Override
  public void dispose() {
    ScheduledFuture<?> current = scheduled;
    if (current != null) current.cancel(false);
    listeners.clear();
  }
}
