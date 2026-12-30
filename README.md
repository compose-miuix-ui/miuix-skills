# miuix-skills

English · [简体中文](README.zh-CN.md)

The [`miuix`](skills/miuix/SKILL.md) skill helps coding agents build, migrate, and review [Miuix](https://github.com/compose-miuix-ui/miuix) interfaces for Android Jetpack Compose, Compose Multiplatform, and Desktop JVM.

## What it covers

- **Project setup:** Generate Kotlin sources for a HyperOS 3 (OS3) or HyperOS 4 (OS4) settings page, a Gradle dependency snippet, and an optional desktop entry point.
- **Components and theme:** Prefer `miuix-preference` for standard settings rows. For OS4 dialogs, sheets, dropdowns, and menus, prefer the Glass components in the target version. Handle light and dark modes, Monet colors, smooth corners, background blur, and device fallbacks.
- **Layout and scrolling:** Adapt bottom bars, navigation rails, list-detail panes, and system insets. Coordinate collapsing top app bars, section headings, overscroll, [page transitions](skills/miuix/references/navigation.md#tabs) and [vertical scrolling during a page change](skills/miuix/references/layout.md#pager).
- **Navigation and interaction:** Separate destinations from contextual actions. Handle grouped dropdowns, search history, dialog focus, system back, and state restoration.
- **Debugging and review:** Check components against the resolved library version. Diagnose ghosting, hairline seams, double padding, and lost state.

Browse [capabilities and Kotlin examples](CAPABILITIES.md), [setup](skills/miuix/references/setup.md), the [component guide](skills/miuix/references/surfaces.md), or the [verification checklist](skills/miuix/references/verify.md).

## Install

Install the same `miuix` skill for every language. The English instructions in `skills/miuix` are authoritative. The agent replies in your language unless you specify another.

### Skills CLI

From the root of your app project:

```sh
npx skills add compose-miuix-ui/miuix-skills --skill miuix --copy
```

For a local checkout, replace `compose-miuix-ui/miuix-skills` with its path, such as `/path/to/miuix-skills`.

### Third-party skill managers

Choose the GitHub or Git repository import option your manager supports:

| Import mode | Source |
| --- | --- |
| Scan a repository | `https://github.com/compose-miuix-ui/miuix-skills`, then select `miuix` |
| Select a subdirectory | Branch `main`, path `skills/miuix` in the repository above |
| Paste a GitHub directory URL | `https://github.com/compose-miuix-ui/miuix-skills/tree/main/skills/miuix` |

### Manual or offline install

Use a local checkout or extract **Code → Download ZIP** from GitHub. Import the entire `skills/miuix` directory or copy it into `.agents/skills/` or `.claude/skills/` in your app project.

The installed `miuix/` directory needs `SKILL.md`, `references/`, `assets/`, and `scripts/`. If your manager imported only `SKILL.md`, copy the full directory to include the guides, templates, and generator.

## Example request

> Use $miuix to migrate the existing settings page to OS4. Preserve preference storage and back behavior. Use a bottom bar in narrow windows and a navigation rail in wide windows.

## Generate a settings page

Use Python 3.9+ and adjust the script path to your installation. This example targets a KMP module with a desktop JVM target named `desktop`. For a shared UI module without a desktop launcher, omit `--window`.

```sh
python3 .agents/skills/miuix/scripts/starter.py --platform kmp --theme os4 --layout adaptive --window --package demo.settings --out miuix-starter
```

Merge the generated sources and the Gradle snippet printed to the terminal into an existing Compose module. Replace the starter's English labels with your project's localized resources.

The starter targets [Miuix 0.9.5-rc08](skills/miuix/references/verify.md#sources). Android requires [compile SDK 37.2 or later and a back event host](skills/miuix/references/setup.md#android). For existing projects, see [upgrade notes](skills/miuix/references/verify.md#upgrade).

## Maintain the guides

Update the English instructions and the Simplified Chinese reading edition in the same change. Keep API constraints, recommendations, and starter defaults distinct in both. If a translation reveals an ambiguity, clarify both versions. Only `skills/miuix` ships with the skill. Explain each rule where it applies and link to bundled examples. Keep optional, versioned source links in [the verification guide](skills/miuix/references/verify.md#sources).

Run `python3 tests/check.py` here to check both editions and the generator. See [local verification](CAPABILITIES.md#checks) for desktop interactions and Android builds.
