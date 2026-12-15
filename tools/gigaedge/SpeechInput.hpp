#pragma once

#include "VoiceGraph.hpp"

namespace specmp {
class SpeechInput {
    static constexpr size_t tickBytes = 16000 * 2 / 20;
    static constexpr size_t leadBytes = 10 * tickBytes;
    static constexpr size_t maxBytes = 25 * 16000 * 2;
    std::string pcm;
    bool voice = false, end = false, finished = false, active = false;
    int quietTicks = 0;
    giga_edge::Runtime graph;

public:
    enum Event { Quiet, Speaking, Complete };

    explicit SpeechInput(const std::string &path) : graph(checkedModelPath(path), "standalone.yaml") {
        graph.Subscribe<bool>({}, "is_speech", [this](bool value, const auto &) { voice = value; });
        graph.Subscribe<bool>({}, "is_eou", [this](bool value, const auto &) { end = value; });
    }

    Event push(const void *data, size_t size, bool reset) {
        if (size != 2 * tickBytes) throw std::invalid_argument("Expected 100 ms of PCM16");
        if (finished || reset) {
            reset = true;
            pcm.clear();
            active = finished = false;
            quietTicks = 0;
        }
        // The SDK expects 50 ms ticks. Keep speech and end signals from both ticks.
        bool heard = false, ended = false;
        const auto *raw = static_cast<const char *>(data);
        for (size_t offset = 0; offset < size; offset += tickBytes) {
            graph.Push<bool>({}, "need_reset", reset && offset == 0, {});
            graph.Push<std::vector<float>>({}, "audio", samples(raw + offset, tickBytes), {});
            heard |= voice;
            ended |= end;
        }
        pcm.append(raw, size);
        active |= heard;
        if (!active) {
            if (pcm.size() > leadBytes) pcm.erase(0, pcm.size() - leadBytes);
            return Quiet;
        }
        quietTicks = heard ? 0 : quietTicks + 1;
        finished = (ended && quietTicks >= 4) || quietTicks >= 10 || pcm.size() >= maxBytes;
        return finished ? Complete : Speaking;
    }

    std::string transcript(Recognition &asr) const {
        return asr.run(pcm.data(), pcm.size());
    }
};
} // namespace specmp
