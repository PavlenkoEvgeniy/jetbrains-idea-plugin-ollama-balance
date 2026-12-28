# Java 17 and the IntelliJ Platform Gradle Plugin

The plugin is written in Java 17 rather than Kotlin. Reasons: no Kotlin compiler or related dependencies are needed, domain logic stays compact and is tested with plain JUnit, and the IntelliJ Platform API is fully available from Java. The build uses `org.jetbrains.intellij.platform` 2.x with `intellijIdeaCommunity("2024.3.5")`, `sinceBuild = "233"` and no upper IDE version bound (`untilBuild` is not set). The alternative — Kotlin and the older `org.jetbrains.intellij` 1.x — was rejected as heavier and outdated.

Domain logic is separated from the platform layer: the `core` package does not import the IntelliJ Platform, so tests do not require launching an IDE. The widget uses `CustomStatusBarWidget` with a `JLabel`, because `StatusBarWidget.TextPresentation` cannot change text colour at thresholds. The HTTP layer uses `java.net.http.HttpClient` and a small bespoke JSON parser, so there are no runtime dependencies.

## Consequences

- The plugin supports IntelliJ IDEA 2023.3+; the upper bound is open, and compatibility with future versions is checked by the build.
- On a slow-network machine, a quick local check is possible with `javac` against an already installed IDE; the normal build and tests run in GitHub Actions.
- Publishing to the JetBrains Marketplace is out of scope for the first release: the artifact is attached to the GitHub Release.
