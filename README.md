# Naqal

**Naqal helps you get quick answers while you work.** Look up a keyboard shortcut, polish a message, or ask about something on your screen. Type a question or select **Answer screen** to get help without leaving your desktop.

Naqal uses JavaFX for the overlay and llama.cpp for local text and vision models.

[Install on macOS](#install-on-your-mac) · [First launch](#first-launch) · [Configure models](#configuration) · [Build from source](#build-and-run)

## UI examples

| Find a keyboard shortcut | Polish a message |
| --- | --- |
| ![Naqal showing how to reopen a closed Chrome tab on Mac, Windows and Linux](assets/ui/shortcut.png) | ![Naqal rewriting a request for a Friday draft in a friendlier tone](assets/ui/rewrite.png) |
| “How do I reopen a closed tab in Chrome?” | “Make this friendlier: Send the draft by Friday.” |

These examples use sample content in light and dark mode. Controls vary by platform.

## Install on your Mac

From the project root, run `./scripts/install-mac.sh` with Maven and a full JDK 21 or newer installed. If Naqal already lives in `/Applications`, the installer updates that copy. Otherwise it installs **Naqal.app** on the Desktop. The bundle includes Java and JavaFX. The llama.cpp server and models still run separately.

The first install copies your settings and prompt into `~/Library/Application Support/Naqal/`. Edit `settings/settings.json` and `skills/baseSkill.md` there for the installed app. Quit Naqal and rerun the script to update it. Updates keep those files and move the previous bundle to the Trash.

Use `./scripts/install-mac.sh --build-only` to create a bundle under `target/` without updating the installed app or its settings. When migrating credentials, launch version 1.1.0 or later. Older builds read only the JSON credential and can misreport an authentication failure as a screen recording problem.

The installed app starts with **Show in Dock** enabled and remembers your choice independently of Maven launches. This build is intended for local use and is not notarized for distribution.

## JavaFX overlay

Run `mvn compile javafx:run` from the project root. The floating window activates when clicked. Drag the title to move it. Settings retain the theme, opacity, size mode, position, presentation shortcut and confirmed Dock preference.

### First launch

**Test system and requirements** checks the local text model registration and base instructions. **Not now** opens the workspace without storing success. A completed check skips onboarding on later launches. Use **Settings → Check setup** to repeat diagnostics. Vision and screen recording are optional for typed questions. A successful discovery check doesn't measure inference speed or guarantee available memory.

### Controls

| Action | Shortcut or control |
|---|---|
| Send, insert a line break | Enter, Shift+Enter |
| Focus the prompt | Command+L |
| Cancel a request, leave editing, close settings or minimize, in that order | Escape |
| Clear the current session | Command+Shift+Backspace |
| Copy the full answer | Command+Shift+C |
| Hide or restore all Naqal windows | `⌘\` or Command+Shift+Option+H (alternate letter configurable to J or K) |

Select **Expand** for a wider reading area and **Select text** for selectable plain text. The previous answer remains available while the next answer streams. You can draft the next question during generation. Stop interrupts the local client and waits for the worker to finish. Already accepted server work may continue briefly. The overall request deadline is two minutes.

Typed conversation memory is off by default. If enabled, it retains up to three recent exchanges within 6,000 characters in memory. Clear removes the current answer, draft and history. **Copy on this Mac only** limits the answer copy controls to the current host when the native bridge is available. Other local applications may still read the clipboard.

### Screen capture and privacy

Click **Answer screen** once. Naqal captures the display containing most of its window, excludes its own app, and looks for questions automatically. Move Naqal to the screen you want to read first. Other apps and notifications visible there may be included. Capture runs only on request. If the display disappears, the request stops.

Apple Vision reads the pixels locally. Naqal looks for a question block and nearby choices, keeping more context for separate questions or code. Clear text can go directly to the local text model. Uncertain layouts may also send a PNG to the same Mac's vision model. The image is downscaled on context errors, with redundant sizes skipped. Naqal does not persist screenshot files. Your separately managed llama.cpp server has its own logging and retention settings.

Turn **Show in Dock** off to keep Naqal open locally, remove its Dock icon and request exclusion from compatible capture tools. Turning it back on restores normal sharing. Apple calls the [window sharing flag](https://developer.apple.com/documentation/appkit/nswindow/sharingtype-swift.enum/none) a legacy setting. **Full-display sharing can still expose Naqal.** Share a specific browser tab or another application's window and check the receiving device before displaying private content.

Press **Command + backslash** to hide Naqal completely. Press it again from any app to restore the overlay. Hiding preserves the previous answer and draft, cancels active requests and blocks new ones until restored. Settings shows which shortcuts registered. If another app owns Command + backslash, use the alternate shortcut.

When an extended display is available, Settings offers **Use display**. Pin Naqal to an unshared monitor and share only the other display. Disconnecting that monitor, mirroring or sleeping triggers hiding. A transition can still expose pixels before the OS delivers an event.

Grant Screen & System Audio Recording permission to the launching app when prompted. Ad-hoc rebuilds can change the app identity. If the permission stops working, remove the old entry, add the current Naqal.app and reopen it. On systems without the macOS bridge, the app is text-only.

### Model setup

The overlay opens without downloading models. It requires a running model server to answer questions. The separate model setup service can perform these steps.

1. Reads the application settings and base skill.
2. Checks the local llama.cpp router for registered models.
3. Checks the Hugging Face cache for the configured model repository.
4. Checks `~/.naqal/models` for previously downloaded models.
5. Downloads missing GGUF files and multimodal projectors.
6. Registers missing model presets and refreshes the router.

## Requirements

- JDK 17 or newer for development, or a full JDK 21 or newer for the macOS installer
- macOS 14 or newer and Xcode Command Line Tools with a macOS 14+ SDK for the native bridge
- Maven
- llama.cpp with router support
- Network access for the initial model download

## Frontend structure

[NaqalApplication](ui/overlay/NaqalApplication.java) creates the model, view and controllers. All frontend classes live under `ui/overlay`.

| Package | Responsibility |
| --- | --- |
| [model](ui/overlay/model) | `OverlayModel` tracks the draft, answer, request phase and window settings. `OverlayPreferences` saves onboarding completion, theme and Dock visibility. |
| [view](ui/overlay/view) | `OverlayView` composes the header, answer, composer and settings. `AnswerMarkdown` formats prose and `Syntax` highlights code. |
| [controller](ui/overlay/controller) | `OverlayController` handles questions, screenshots and cancellation. `WindowController` handles dragging, focus, minimize and macOS settings. |
| [service](ui/overlay/service) | `AnswerService` calls the existing text and vision clients on a worker thread. |
| [platform](ui/overlay/platform) | `ScreenCapture` reads the display. The macOS classes handle native window behavior. |

The Swift bridge in [native/Naqal.swift](native/Naqal.swift) handles capture, structured OCR, display identity, local clipboard writes and the global shortcut. The Maven macOS profile compiles it into `target/native`. The installer embeds it in the app.

## Architecture

```mermaid
flowchart TD
    A[Selected content] --> B[Apple Vision]
    B -->|Readable text| C[Text model on loopback]
    B -->|Uncertain| D[Vision model on loopback]
    D --> C
    E[Typed question] --> C
    C --> F[Streaming answer]
```

## Configuration

Development launches read `settings/settings.json` from the project root. The installed Mac app reads `~/Library/Application Support/Naqal/settings/settings.json`. A minimal configuration looks like this.

```json
{
  "NaqalSettings": {
    "modelName": "qwen7",
    "visionModel": "qwen-vision",
    "modelRepo": "bartowski/Qwen2.5-Coder-7B-Instruct-GGUF",
    "modelFile": "Qwen2.5-Coder-7B-Instruct-Q4_K_M.gguf",
    "url": "http://localhost:8080/v1/chat/completions",
    "stream": true,
    "textOutputTokens": 1024,
    "visionOutputTokens": 1024
  }
}
```

| Key | Description |
| --- | --- |
| `modelName` | Registered text model identifier |
| `visionModel` | Registered vision model identifier |
| `modelRepo` | Hugging Face repository containing the text model |
| `modelFile` | GGUF file name without a directory path |
| `url` | Local llama.cpp inference endpoint |
| `stream` | Whether streamed responses are enabled |
| `textOutputTokens` | Maximum generated text tokens. Legacy `context` is accepted as a fallback. |
| `visionOutputTokens` | Maximum transcription tokens, default 1024 |

Configure the actual context window in llama.cpp. Changes to settings take effect on restart. Existing installed settings keep their `stream` selection. Enable it explicitly to see partial responses. The text system prompt lives in `skills/baseSkill.md`.

Only loopback HTTP endpoints are allowed. `localhost` maps to `127.0.0.1`. IPv6 loopback is also supported. Router and inference calls bypass proxies and reject redirects. Keep your local server bound to loopback and configure it to use local model files.

### Authentication

For an authenticated server, create a generic password in macOS Keychain Access. Use `com.naqal.desktop.router` as the item name and the normalized server authority, such as `127.0.0.1:8080`, as the account. The application reads it with macOS security and caches it in memory for the session. Approve the Keychain prompt if needed.

To migrate an existing installed JSON credential, run `xcrun swift scripts/import-key.swift < "$HOME/Library/Application Support/Naqal/settings/settings.json"`. This preserves any existing Keychain item. Verify access, then remove the obsolete `NAQAL_API_KEY` property from the old file. The application ignores JSON credentials. Rotate any credential that was previously committed. Keep secrets out of source control.

## Build and Run

All commands should be executed from the project root containing `pom.xml`.

### Compile and test

```bash
mvn test
mvn '-Dtest=*IT' test
bash scripts/test-native.sh
```

The integration tests open a temporary JavaFX window with synthetic data. The native test exercises OCR and PNG resizing in memory. To opt into two real synthetic model requests, run `mvn -Dtest=LocalRouterIT -Dnaqal.localSmoke=true test`. This may load the configured model. The receiver-side checks are listed in [the release checklist](docs/release-checks.md).

For a live macOS test, run `mvn -Dtest=LiveWindowIT -Dnaqal.liveWindow=true test` from a terminal with screen recording access. This opens disposable practice windows and captures only the window matching the test process and title. The tests check arithmetic, multiple choice, two questions together, rewriting, a Python starter and the image-only fallback using the local models. No screenshots are saved and generated code is never executed. Add `-Djpackage.app-path=/Applications/Naqal.app/Contents/MacOS/Naqal` to use the installed bridge and settings with the current Java source. Check **Settings → Check setup** inside Naqal separately because its screen permission can differ from the terminal's.

Run `mvn '-Dtest=LiveWindowIT#currentDisplay' -Dnaqal.liveWindow=true -Dnaqal.liveDisplay=true test` to exercise one-click display capture. The test covers the primary screen with a practice question and places a JavaFX overlay above it. It reads the display once and checks the question before local inference. Close sensitive content first.

### Run the application

```bash
mvn compile javafx:run
```

### Clean build and run

```bash
mvn clean compile javafx:run
```

### Generate Javadoc API documentation

```bash
mvn javadoc:javadoc
```

The generated HTML is written to `target/reports/apidocs/`.

## Model Storage

- Hugging Face cache: `~/.cache/huggingface/hub`
- Naqal downloads: `~/.naqal/models`
- Router configuration: `~/.config/llama-local/models.ini`
- Download format: Temporary `.part` files moved into place after successful completion.

Model downloads use a 15-second connection timeout and a 120-second socket read timeout.

## Development Challenges

### Model Management

- Downloaded models required explicit registration with the llama.cpp router.
- Model identifiers had to match registered aliases to prevent unnecessary downloads.
- Vision models required compatible multimodal projector files.
- Authentication had to be handled consistently across router and inference requests.

### Vision and Text Extraction

- The vision model occasionally skipped unnumbered questions or duplicated extracted content.
- Programming examples were incorrectly assigned language labels.
- Excessive reasoning consumed the available generation budget, resulting in incomplete responses.
- A 256-token reasoning budget was introduced to preserve capacity for transcription.
- Prompt refinement improved extraction accuracy and consistency.

### Language Model Reliability

- Multiple-choice responses occasionally contained incorrect option letters despite correct calculations.
- The model sometimes answered only the first question in a multi-question input.
- The model sometimes repeated sample output instead of generating code.
- Generated code sometimes omitted required imports.
- Unnecessary explanations significantly increased inference latency.

### Hardware Limitations

Development and testing were conducted on an Apple M2 Mac with 8 GB of unified memory.

- Sequential model loading was used to reduce memory pressure.
- Switching between vision and text models introduced additional latency.
- Quantization required balancing memory consumption, inference speed, and output quality.
- Limited hardware resources restricted experimentation with larger models.

### Performance Optimization

Prompt refinement reduced unnecessary generation while maintaining accuracy on selected test cases.

During one benchmark with three requests, text generation was reduced from 457 to 39 tokens, decreasing generation time from approximately 31.55 seconds to 2.97 seconds while retaining all three correct answers.

## Performance Benchmarks

Historical measurements on an Apple M2 Mac with 8 GB of unified memory. These used a different text model from the current development settings.

| Metric | Observed Performance |
| --- | --- |
| Vision model | Qwen3.5 0.8B Q4_0 |
| Vision projector | Q8_0 |
| Text model | Qwen2.5 Coder 7B Heretic Q3_K_M |
| Vision generation speed | 60–78 tokens/sec |
| Text generation speed | 10–15 tokens/sec |
| Vision reasoning budget | 256 tokens |
| Multiple-choice processing | Approximately 25–40 seconds on concise runs |
| Code generation from a screenshot | Approximately 27–46 seconds on typical runs |
| Inference environment | Local llama.cpp server |

These measurements represent individual development tests and are not standardized performance or accuracy benchmarks.

## Known Limitations

- Inconsistent extraction of complex or densely populated screenshots.
- Occasional hallucinations and mathematical inaccuracies.
- Inconsistent response formatting.
- Limited validation of generated code and answer completeness.
- Increased latency on devices with limited available memory.
- Dependency on a locally configured llama.cpp server.

## Credits

[Wizard icon](https://www.flaticon.com/free-icon/wizard_477103) by Magnific on Flaticon.
