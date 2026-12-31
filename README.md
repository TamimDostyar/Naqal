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

From the project root, run `./scripts/install-mac.sh` with Maven and a full JDK 21 or newer installed. This builds **Naqal.app** for your Mac on the Desktop. Double-click the wizard to launch it. The bundle includes Java and JavaFX. The llama.cpp server and models still run separately.

The first install copies your settings and prompt into `~/Library/Application Support/Naqal/`. Edit `settings/settings.json` and `skills/baseSkill.md` there for the installed app. Quit Naqal and rerun the script to update it. Updates keep those files and move the previous bundle to the Trash.

The installed app starts with **Show in Dock** enabled and remembers your choice independently of Maven launches. This build is intended for local use and is not notarized for distribution.

## JavaFX overlay

Run `mvn compile javafx:run` from the project root. The JavaFX classes and stylesheet live in [ui/overlay](ui/overlay). Drag the header to move Naqal. Press Enter to send a text question to the configured model server. Use the stop button to cancel or press Escape while Naqal has focus to minimize it.

### First launch

| Check your setup | Ask a question |
| --- | --- |
| ![Naqal welcome screen with the system check button](assets/ui/onboarding.png) | ![Naqal overlay with the question field and Answer screen button](assets/ui/overlay.png) |

Select **Test system and requirements** to check settings, the base skill, local router access, text model registration, vision image support and macOS screen recording permission. This test runs without capturing your screen, sending an inference request or downloading models.

After a successful check, Naqal saves completion in your local Java preferences and skips onboarding on later launches. Choose **Open Naqal** to continue. If a check fails, correct the reported issue and select **Test again**. **Not now** opens the overlay for this session and leaves onboarding available next time.

### Overlay controls

While Naqal reads the screen or generates an answer, the overlay shrinks to a status row beneath the header. Select **Stop** to cancel. The full controls return when the request finishes or you cancel it.

![Compact dark overlay showing Thinking and the Stop button](assets/ui/thinking.png)

Select the **moon** for dark mode or the **sun** for light mode. Naqal remembers your choice across launches. Adjust **Opacity** from 25% to 96% to change how much of the desktop shows through. Text stays opaque.

### Screen capture and privacy

**Answer screen** captures one image of the entire display, including other visible apps. On macOS, Naqal uses the display containing most of the active app’s window. On other platforms, it uses the display containing most of the overlay.

On macOS, Naqal first uses Apple Vision to read the screenshot locally at native display resolution. When it recognizes a Python exercise with a problem statement and method signature, it sends the extracted task directly to the text model. Otherwise, Naqal sends the image to the configured vision endpoint and the resulting text to the language model. Check the endpoint in `settings/settings.json` and close sensitive content before capturing. On macOS, grant screen recording permission to the launching app if prompted.

**Screen recordings and shared displays can include Naqal.** The macOS **Limit capture** setting requests a window exclusion that some recorders ignore. **Show in Dock** only controls the Dock and app switcher.

### macOS controls

Click the question field to type. The blue border indicates that Naqal is receiving keyboard input. Press **Enter** to send or **Escape** to finish editing. Drag the header to move the overlay.

The installed app shows the Dock icon by default. Development launches start with it off. The minus button minimizes Naqal to the Dock when enabled and collapses it to the header otherwise.

For IDE launches, use `overlay.Launcher` as the main class. The macOS prompt uses JavaFX 21’s internal Glass window API. For modular JavaFX launches, add `--add-exports=javafx.graphics/com.sun.glass.ui=ALL-UNNAMED` to the VM options. Maven already supplies this option.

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

When you click **Answer screen**, the controller hides the popup briefly and captures the image on the JavaFX thread. While the worker runs, the model moves from reading to thinking. The view observes these changes and displays the final answer.

## Architecture

```mermaid
flowchart TD
    A[Input Image] --> B[Vision Model - 0.8B]
    B --> C[Text Extraction]
    C --> D[Prompt Construction]
    D --> E[Language Model - 7B]
    E --> F[Final Answer]
```

Naqal separates visual recognition from reasoning, allowing each model to perform a specialized task while operating within limited hardware resources.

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
    "stream": false,
    "context": 1024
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
| `context` | Configured token budget |
| `NAQAL_API_KEY` | Optional API authentication key |

The system prompt used by Naqal is stored in `skills/baseSkill.md`.

If the model API requires authentication, configure the optional
`NAQAL_API_KEY` setting in `settings/settings.json`. Naqal sends it as a Bearer token.

Do not commit a real API key.

## Build and Run

All commands should be executed from the project root containing `pom.xml`.

### Compile and test

```bash
mvn test
```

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

Observed during local development using an Apple M2 Mac with 8 GB of unified memory.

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
