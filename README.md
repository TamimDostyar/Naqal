# Naqal

Naqal is a lightweight Java application for getting answers locally using GGUF language models. It combines a vision model for image transcription with a language model for reasoning and answer generation through llama.cpp.

At startup, Naqal:

1. Reads the application settings and base skill.
2. Checks the local llama.cpp router for registered models.
3. Checks the Hugging Face cache for the configured model repository.
4. Checks `~/.naqal/models` for previously downloaded models.
5. Downloads missing GGUF files and multimodal projectors.
6. Registers missing model presets and refreshes the router.

## Requirements

- Java 11 or newer
- Maven
- llama.cpp with router support
- Network access for the initial model download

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

Application settings live in `settings/settings.json`:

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
mvn compile exec:java
```

### Clean build and run

```bash
mvn clean compile exec:java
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
- Coding challenges were occasionally interpreted as requests for example outputs.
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

During one three-question benchmark, text generation was reduced from 457 to 39 tokens, decreasing generation time from approximately 31.55 seconds to 2.97 seconds while retaining all three correct answers.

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
| Coding challenge processing | Approximately 27–46 seconds on typical runs |
| Inference environment | Local llama.cpp server |

These measurements represent individual development tests and are not standardized performance or accuracy benchmarks.

## Known Limitations

- Inconsistent extraction of complex or densely populated screenshots.
- Occasional hallucinations and mathematical inaccuracies.
- Inconsistent response formatting.
- Limited validation of generated code and answer completeness.
- Increased latency on devices with limited available memory.
- Dependency on a locally configured llama.cpp server.

## Planned Improvements

- [ ] JavaFX desktop interface
- [ ] Asynchronous inference
- [ ] Real-time download and inference progress
- [ ] Hardware-aware model configuration
- [ ] Structured response validation
- [ ] Automatic retry for incomplete responses
- [ ] Improved image preprocessing and segmentation
- [ ] Reduced model-switching overhead
- [ ] Automated accuracy and performance benchmarking
- [ ] Native application packaging and distribution