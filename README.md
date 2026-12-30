# Naqal

Naqal is a lightweight Java application for getting answers locally with a GGUF language model.

At startup, Naqal:

1. Reads the application settings and base skill.
2. Checks the Hugging Face cache for the configured model repository.
3. Checks `~/.naqal/models` for a previously downloaded model.
4. Downloads the configured GGUF file when neither location contains a usable model.

## Requirements

- Java 11 or newer
- Maven
- Network access for the initial model download

## Configuration

Application settings live in `settings/settings.json`:

```json
{
  "NaqalSettings": {
    "modelName": "Qwen2.5 Coder 7B Heretic",
    "visionModel": "Qwen3.5-0.8B-GGUF",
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
| `modelName` | Display name of the text model |
| `visionModel` | Optional vision-model identifier |
| `modelRepo` | Hugging Face repository containing the model |
| `modelFile` | GGUF file name; must not contain a path |
| `url` | API endpoint for future or external model integration |
| `stream` | Whether streamed responses are enabled |
| `context` | Configured context-window size |

The prompt used by Naqal is stored in `skills/baseSkill.md`.

If the model API requires authentication, configure the optional
`NAQAL_API_KEY` setting in `settings/settings.json`. Naqal sends it as a Bearer
token. Do not commit a real API key.

## Build and run

Compile and test the project:

```bash
mvn test
```

Run the application:

```bash
mvn compile exec:java
```

Generate Javadoc API documentation:

```bash
mvn javadoc:javadoc
```

The generated HTML is written to `target/reports/apidocs/`.

## Model storage

- Hugging Face cache: `~/.cache/huggingface/hub`
- Naqal downloads: `~/.naqal/models`
- Download format: `.gguf.part` while downloading, then `.gguf` after completion

Model downloads use a 15-second connection timeout and a 120-second socket read timeout.
