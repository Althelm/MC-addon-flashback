# Optional local Flashback jar

The default Gradle build resolves Flashback 0.50.0 for Minecraft 26.3 from the Modrinth Maven repository.

For an offline build, or to compile against the exact Flashback version installed in your game, download the matching **primary client jar** from Modrinth and place it here as:

```
libs/flashback.jar
```

Do not commit or redistribute that jar. Flashback is distributed under its own license. The addon only references Flashback classes; it does not include Flashback source or binaries.
