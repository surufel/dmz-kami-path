# libs/

DragonMineZ is not published to a Maven repository, so the addon compiles against a local jar.

1. `git clone https://github.com/DragonMineZ/dragonminez`
2. Check out the commit whose `gradle.properties` says `mod_version=2.2.1`.
3. Run `.\gradlew.bat build -x test` (Java 17).
4. Copy `build/libs/dragonminez-2.2.1.jar` into this folder.

`libs/*.jar` is git-ignored.
