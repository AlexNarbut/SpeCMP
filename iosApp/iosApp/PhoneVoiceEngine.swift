#if GIGA_EDGE_TTS
import AVFoundation
import composeApp

class PhoneSynthesizer: NSObject, IosTtsBridge {
    fileprivate let synthesis = ModelSlot()
    fileprivate let session = AVAudioSession.sharedInstance()
    private var player: AVAudioPlayer?
    private var output: Data?
    fileprivate var active = false

    fileprivate func available(_ part: String) -> Bool {
        Bundle.main.url(forResource: "standalone", withExtension: "yaml", subdirectory: "GigaEdge/\(part)") != nil
    }

    func ttsAvailable() -> Bool { available("tts") }
    func prepareTts() -> Bool { synthesis.current.prepareTts() }
    func unloadTts() { synthesis.unload() }

    func synthesize(text: String, female: Bool) -> Bool {
        guard let pcm = synthesis.current.synthesize(text, female: female) else { return false }
        let count = UInt32(pcm.count)
        var wav = Data()
        for var word: UInt32 in [0x46464952, count + 36, 0x45564157, 0x20746d66, 16, 0x00010001,
                                 24000, 48000, 0x00100002, 0x61746164, count] {
            withUnsafeBytes(of: &word) { wav.append(contentsOf: $0) }
        }
        wav.append(pcm)
        output = wav
        return true
    }

    func play() -> Bool {
        guard let output else { return false }
        defer { self.output = nil }
        do {
            try session.setCategory(.playback, mode: .spokenAudio, options: .duckOthers)
            try session.setActive(true)
            active = true
            let audio = try AVAudioPlayer(data: output)
            player = audio
            return audio.play()
        } catch {
            releaseAudio()
            return false
        }
    }

    func playing() -> Bool { player?.isPlaying == true }

    func releaseAudio() {
        player?.stop()
        player = nil
        output = nil
        if active {
            try? session.setActive(false, options: .notifyOthersOnDeactivation)
            active = false
        }
    }
}

#if GIGA_EDGE_LAB
final class PhoneVoiceEngine: PhoneSynthesizer, IosVoiceEngine {
    private let metrics = SPEVoiceModels()
    private let recognition = ModelSlot()
    private let recording = FileManager.default.temporaryDirectory
        .appendingPathComponent(UUID().uuidString).appendingPathExtension("wav")
    private let liveInput = SpeechCapture()
    private var recorder: AVAudioRecorder?

    func asrAvailable() -> Bool { available("asr") }
    func detectionAvailable() -> Bool { available("eou") }
    func prepareAsr() -> Bool { recognition.current.prepareAsr() }
    func unloadAsr() { recognition.unload() }

    private func activateMic() throws {
        try session.setCategory(.playAndRecord, mode: .measurement, options: [.allowBluetoothHFP, .defaultToSpeaker])
        try session.setActive(true)
        active = true
    }

    func startStreaming() -> Bool {
        do {
            try activateMic()
            try liveInput.start()
            return true
        } catch {
            releaseAudio()
            return false
        }
    }

    func nextPulse(reset: Bool) -> Int32 {
        guard let frame = liveInput.take() else { return -2 }
        guard !frame.isEmpty else { return -1 }
        return recognition.current.pushFrame(frame, reset: reset)
    }

    func decodePhrase() -> String? { recognition.current.decodePhrase() }

    func startRecording() -> Bool {
        do {
            try activateMic()
            let audio = try AVAudioRecorder(url: recording, settings: [
                AVFormatIDKey: kAudioFormatLinearPCM,
                AVSampleRateKey: 16000,
                AVNumberOfChannelsKey: 1,
                AVLinearPCMBitDepthKey: 16,
                AVLinearPCMIsFloatKey: false,
                AVLinearPCMIsBigEndianKey: false
            ])
            recorder = audio
            return audio.record(forDuration: 25)
        } catch {
            releaseAudio()
            return false
        }
    }

    func stopRecording() -> Data? {
        recorder?.stop()
        recorder = nil
        return readPcm(recording)
    }

    func samplePcm() -> Data? {
        readPcm(Bundle.main.url(forResource: "ru_warmup", withExtension: "wav", subdirectory: "GigaEdge"))
    }

    func transcribe(pcm: Data) -> String? { recognition.current.recognize(pcm) }

    private func readPcm(_ url: URL?) -> Data? {
        guard let url,
              let file = try? AVAudioFile(forReading: url, commonFormat: .pcmFormatInt16, interleaved: true),
              file.processingFormat.channelCount == 1, file.processingFormat.sampleRate == 16000 else { return nil }
        let count = AVAudioFrameCount(min(file.length, 16000 * 25))
        guard count >= 320 else { return Data() }
        guard let buffer = AVAudioPCMBuffer(pcmFormat: file.processingFormat, frameCapacity: count),
              (try? file.read(into: buffer, frameCount: count)) != nil,
              let bytes = buffer.int16ChannelData?.pointee else { return nil }
        return Data(bytes: bytes, count: Int(buffer.frameLength) * 2)
    }

    func memoryMiB() -> Int32 { metrics.memoryMiB() }
    func cpuPercent() -> Int32 { metrics.cpuPercent() }
    func ttsLoaded() -> Bool { synthesis.current.ttsLoaded() }
    func asrLoaded() -> Bool { recognition.current.asrLoaded() }

    override func releaseAudio() {
        liveInput.stop()
        recorder?.stop()
        recorder = nil
        try? FileManager.default.removeItem(at: recording)
        super.releaseAudio()
    }
}
#endif

private final class ModelSlot {
    private let lock = NSLock()
    private var models = SPEVoiceModels()

    var current: SPEVoiceModels { lock.withLock { models } }

    func unload() {
        let old = lock.withLock {
            let previous = models
            models = SPEVoiceModels()
            return previous
        }
        old.invalidate()
    }
}
#endif
