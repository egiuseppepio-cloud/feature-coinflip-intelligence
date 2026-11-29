# Development

- Exact game target: Minecraft Java 26.1.
- JDK: 25.
- Gradle: 9.4.0.
- Loom: 1.15.5, plugin ID `net.fabricmc.fabric-loom`.
- Fabric API: 0.145.1+26.1.

Run `gradle clean test build` before submitting changes. Do not change the Minecraft dependency to 26.1.1/26.1.2 or to a broad version range. Tests must use deterministic synthetic samples and must not infer predictive value from in-sample fit.

The runtime is client-only. Use Fabric events when available; introduce mixins only with a documented reason and verified target signatures.
