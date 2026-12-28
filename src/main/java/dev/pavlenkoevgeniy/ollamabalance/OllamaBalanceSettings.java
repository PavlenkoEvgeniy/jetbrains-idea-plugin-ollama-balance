package dev.pavlenkoevgeniy.ollamabalance;

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import dev.pavlenkoevgeniy.ollamabalance.core.PollingPolicy;

/** Application-level settings persisted to ollama-balance.xml. Never stores the API key. */
@State(
    name = "OllamaBalanceSettings",
    storages = @Storage("ollama-balance.xml"))
@Service(Service.Level.APP)
public final class OllamaBalanceSettings implements PersistentStateComponent<OllamaBalanceSettings.State> {
  public static class State {
    public int pollIntervalSeconds = PollingPolicy.DEFAULT_INTERVAL_SECONDS;
  }

  private State state = new State();

  public int getPollIntervalSeconds() {
    return PollingPolicy.clampInterval(state.pollIntervalSeconds);
  }

  public void setPollIntervalSeconds(int seconds) {
    state.pollIntervalSeconds = PollingPolicy.clampInterval(seconds);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state == null ? new State() : state;
    this.state.pollIntervalSeconds = PollingPolicy.clampInterval(this.state.pollIntervalSeconds);
  }
}
