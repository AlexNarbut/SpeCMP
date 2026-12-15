#pragma once

#include "giga_edge/lib/runtime/runtime.h"
#include "giga_edge/modules/tts/synthesized_audio.h"
#include "giga_edge/nodes/registration.h"

#include <onnxruntime/onnxruntime_c_api.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstring>
#include <stdexcept>
#include <thread>

namespace specmp {
inline const std::string &checkedModelPath(const std::string &path) {
    const auto *api = OrtGetApiBase();
    if (std::strcmp(api->GetVersionString(), SPECMP_ORT_VERSION) || !api->GetApi(ORT_API_VERSION)) {
        throw std::runtime_error("Expected ONNX Runtime " SPECMP_ORT_VERSION);
    }
    return path;
}

inline std::vector<float> samples(const void *pcm, size_t bytes) {
    std::vector<float> audio(bytes / 2);
    for (size_t i = 0; i < audio.size(); ++i) {
        int16_t value;
        std::memcpy(&value, static_cast<const char *>(pcm) + 2 * i, sizeof(value));
        audio[i] = value / 32768.f;
    }
    return audio;
}

class Recognition {
    std::string result;
    giga_edge::Runtime graph;

public:
    explicit Recognition(const std::string &path) : graph(checkedModelPath(path), "standalone.yaml") {
        graph.Subscribe<std::string>({}, "text", [this](const std::string &text, const std::any &) {
            result += text;
        });
    }

    std::string run(const void *pcm, size_t bytes) {
        if (bytes % 2 || bytes > 16000 * 2 * 25) throw std::runtime_error("Invalid recording size");
        result.clear();
        auto audio = samples(pcm, bytes);
        graph.Push<bool>({}, "need_reset", true, {});
        graph.Push<bool>({}, "is_eou", true, {});
        graph.Push<std::vector<float>>({}, "audio", std::move(audio), {});
        return result;
    }
};

class Synthesis {
    using Output = std::function<void(const std::vector<int16_t> &)>;
    Output emit;
    bool done = false;
    giga_edge::Runtime graph;

public:
    explicit Synthesis(const std::string &path) : graph(checkedModelPath(path), "standalone.yaml") {
        graph.Subscribe<giga_edge::SynthesizedAudio>({}, "audio", [this](const auto &audio, const auto &) {
            if (!audio.samples.empty()) {
                std::vector<int16_t> pcm;
                pcm.reserve(audio.samples.size());
                for (float sample : audio.samples) pcm.push_back(std::clamp(sample, -1.f, 1.f) * 32767);
                emit(pcm);
            }
            done = audio.is_last;
        });
    }

    void run(std::string text, bool female, Output output, const std::atomic<bool> &cancelled) {
        done = false;
        emit = std::move(output);
        const std::string voice = female ? "voice_1" : "voice_2";
        while (!done && !cancelled) {
            graph.Push<std::string>({}, "voice", voice, {});
            graph.Push<std::string>({}, "text", text, {});
            text.clear();
            if (!done) std::this_thread::sleep_for(std::chrono::milliseconds(5));
        }
        emit = {};
    }
};
} // namespace specmp
