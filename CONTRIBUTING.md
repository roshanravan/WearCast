# Contributing to WearCast

WearCast is an Android app written in Kotlin and Jetpack Compose. Read the [documentation index](docs/README.md), [capability inventory](docs/APP_CAPABILITIES.md), and [repository instructions](AGENTS.md). File bugs and feature ideas through [GitHub Issues](https://github.com/roshanravan/WearCast/issues/new/choose). For private support, contact developer Farshid Roshanravan (`roshanravan`) at [roshanravan@omg.lol](mailto:roshanravan@omg.lol).

Use JDK 17, Gradle 8.9, Android SDK 35 and Android Build Tools 35.0.0. Run:

```sh
gradle :app:assembleGithubDebug :app:lintGithubDebug :app:testGithubDebugUnitTest
```

Explain the intended behavior in your pull request, report verification, and update the relevant guide and release material. Preserve stable catalog IDs, existing preferences, prior assets and creator attribution. Illustrations should be original or appropriately licensed. Use public or labeled demonstration weather for screenshots.

For a security concern, follow [the private reporting instructions](SECURITY.md). Do not place signing credentials, service tokens or private fixture data in issues, PRs or logs. Contributions follow the project's [Apache-2.0 license](LICENSE).
