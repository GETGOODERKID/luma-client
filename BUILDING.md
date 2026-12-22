# Building Luma Client

The project uses Gradle and Java 21.

Run `./gradlew build` from the repository root. The distributable JARs are written to `build/libs/`.

GitHub Actions runs the same build on pushes to `main` and publishes the JAR as a workflow artifact. Version tags matching `v*` also create a GitHub Release.
