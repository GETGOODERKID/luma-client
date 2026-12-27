# Building Veyra Client

## Requirements

- JDK 21
- A network connection for the first build (Gradle and Minecraft/Fabric dependencies are downloaded as needed).

The Gradle Wrapper pins Gradle 9.9.3, so a separate system Gradle installation is not required.

## Build

Linux/macOS:

```sh
./gradlew build
```

Windows:

```bat
gradlew.bat build
```

The distributable remapped JAR is written to `build/libs/`.

GitHub Actions runs the same wrapper-based build for pushes and pull requests. If dependency downloads fail, check network access to the official Gradle and Fabric Maven hosts; do not change Minecraft, Yarn, Loader, Loom, Java, or Gradle versions merely to work around a temporary network failure.
