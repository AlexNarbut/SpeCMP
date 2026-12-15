#include "SpeechInput.hpp"
#include <filesystem>

#include <cstdint>
#include <cstdio>
#include <iostream>
#ifdef _WIN32
#include <fcntl.h>
#include <io.h>
#else
#include <unistd.h>
#endif

namespace {
bool readPacket(std::string &data, uint32_t limit) {
    unsigned char header[4];
    if (!std::cin.read(reinterpret_cast<char *>(header), sizeof(header))) return false;
    const uint32_t size = uint32_t(header[0]) << 24 | uint32_t(header[1]) << 16 | uint32_t(header[2]) << 8 | header[3];
    if (!size || size > limit) throw std::runtime_error("Invalid packet size");
    data.resize(size);
    return bool(std::cin.read(data.data(), data.size()));
}

void sendPacket(FILE *out, const void *data = nullptr, uint32_t size = 0) {
    const uint8_t header[] = {uint8_t(size >> 24), uint8_t(size >> 16), uint8_t(size >> 8), uint8_t(size)};
    if (fwrite(&header, sizeof(header), 1, out) != 1 ||
        (size && fwrite(data, 1, size, out) != size) || fflush(out)) {
        throw std::runtime_error("Output closed");
    }
}

void recognize(FILE *out, const std::string &path) {
    specmp::Recognition model(path);
    std::unique_ptr<specmp::SpeechInput> speech;
    sendPacket(out);
    std::string raw;
    while (readPacket(raw, 16000 * 2 * 25)) {
        // Whole PCM16 phrases have even length. Stream control packets use an odd length.
        if (raw.size() == 3201) {
            if (!speech) {
                auto base = std::filesystem::path(path).parent_path().parent_path();
                speech = std::make_unique<specmp::SpeechInput>((base / "eou/model").string());
            }
            const uint8_t event = speech->push(raw.data() + 1, raw.size() - 1, raw.front() != 0);
            sendPacket(out, &event, sizeof(event));
            continue;
        }
        const auto text = raw.size() == 1 && raw.front() == 2 && speech ?
            speech->transcript(model) : model.run(raw.data(), raw.size());
        sendPacket(out, text.data(), text.size());
    }
}

void synthesize(FILE *out, const std::string &path) {
    specmp::Synthesis model(path);
    sendPacket(out);
    std::string request;
    const std::atomic<bool> cancelled{false};
    while (readPacket(request, 16384)) {
        if (request.size() < 2) throw std::runtime_error("Empty synthesis request");
        model.run(request.substr(1), request[0] == '1', [out](const auto &pcm) {
            sendPacket(out, pcm.data(), pcm.size() * sizeof(int16_t));
        }, cancelled);
        sendPacket(out);
    }
}
} // namespace

int main(int argc, char **argv) {
    if (argc == 2 && std::string(argv[1]) == "--ort-version") {
        const auto *api = OrtGetApiBase();
        if (!api->GetApi(ORT_API_VERSION)) return 4;
        std::cout << api->GetVersionString() << std::endl;
        return 0;
    }
    if (argc != 3) return 2;
    // Keep SDK diagnostics out of the binary stream.
#ifdef _WIN32
    _setmode(_fileno(stdin), _O_BINARY);
    _setmode(_fileno(stdout), _O_BINARY);
    FILE *out = _fdopen(_dup(_fileno(stdout)), "wb");
    if (!out || _dup2(_fileno(stderr), _fileno(stdout)) < 0) return 3;
#else
    FILE *out = fdopen(dup(STDOUT_FILENO), "wb");
    if (!out || dup2(STDERR_FILENO, STDOUT_FILENO) < 0) return 3;
#endif
    try {
        giga_edge::EnsureNodesRegistered();
        const std::string kind(argv[1]);
        if (kind == "tts") synthesize(out, argv[2]);
        else if (kind == "asr") recognize(out, argv[2]);
        else return 2;
    } catch (const std::exception &error) {
        std::cerr << "GigaEdge: " << error.what() << '\n';
        return 1;
    }
    return 0;
}
