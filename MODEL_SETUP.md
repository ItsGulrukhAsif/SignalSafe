# Bundled offline AI model

SignalSafe's current `Guide` is a small verified offline library. It is not an LLM yet.

The recommended first model is **SmolLM2-135M-Instruct Q3_K_M**. The GGUF file is about 93.5 MB and uses the Apache-2.0 license. It is intentionally small enough for a wide range of Android phones, but it is not ChatGPT-level and must not be trusted for emergency-critical decisions.

## Why this is not switched on automatically

An Android app needs both:

1. The model weights (`.gguf`), bundled into the app or installed into private storage.
2. A native inference runtime such as `llama.cpp` compiled for Android.

The repository currently has neither binary. Adding only the model would increase the APK size without making it executable. Adding the runtime also requires native C++/NDK builds and device-performance testing.

## Source model

Download the `SmolLM2-135M-Instruct-Q3_K_M.gguf` file from the model card:

https://huggingface.co/tensorblock/SmolLM2-135M-Instruct-GGUF

The eventual Android build should place it under `app/src/main/assets/models/` and load it through the Android llama.cpp binding. The official llama.cpp Android example is documented here:

https://github.com/ggml-org/llama.cpp/tree/master/examples/llama.android

Do not put model files or user prompts into analytics, logs, or a cloud service.
