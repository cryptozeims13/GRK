# GRK — Geometrinen Resonanssi Kone

GRK is an Android tool for representing, comparing and validating geometric resonance structures.

Havainto → rakenne → laskenta → validointi

## Features

- Native Android application in Kotlin and Jetpack Compose (Material 3)
- Interactive canvas for rings, polygons, stars, spirals, lattices and custom node layouts
- Structure creation and editing with live validation feedback
- Deterministic local resonance calculation (`GRK-CORE-1.0.0`)
- Derived symmetry and coherence from angular regularity, radial balance, weight balance and reflection symmetry
- Side-by-side comparison of 2–4 structures with ranking and pairwise deltas
- Built-in presets and examples
- Local persistence so saved structures can be reopened later
- Text export and Android sharing of results and comparisons
- Input validation and unit tests
- Automated debug APK build

## Model

Each structure is a named set of nodes with frequency, angle, radius and weight. GRK derives normalized symmetry and coherence from the geometry, then scores the structure with:

```
phase = |sin(frequency × φ⁻¹ × π)|
score = 100 × (0.40 × symmetry + 0.40 × coherence + 0.20 × phase)
```

where `φ⁻¹` is the golden-ratio conjugate.

The calculation is local and deterministic: the same structure always produces the same metrics and score.

## Android APK

Every push to `main` and every pull request targeting `main` triggers **Build Android APK** in GitHub Actions.

1. Open the repository **Actions** tab.
2. Open the latest successful **Build Android APK** run.
3. Download the `GRK-debug-apk` artifact.
4. Extract the ZIP and install `app-debug.apk` on Android.

## Current milestone: 1.0

- Finished structure library, editor, comparison and about flows
- Local save/load
- Presets, canvas rendering, validation, comparison and sharing
- Expanded unit tests for the calculation engine, determinism, geometry metrics, comparison, validation, codec and persistence

> GRK output is exploratory. It is not independently validated scientific evidence and must not be represented as such.
