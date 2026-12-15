#if GIGA_EDGE_LAB
import AVFoundation

final class SpeechCapture {
    private let lock = NSLock()
    private let tickSize = 3200
    private var pending = Data()
    private var failed = false
    private var engine: AVAudioEngine?

    func start() throws {
        let engine = AVAudioEngine()
        let input = engine.inputNode
        let format = input.outputFormat(forBus: 0)
        guard format.channelCount > 0, format.sampleRate > 0,
              let target = AVAudioFormat(commonFormat: .pcmFormatInt16, sampleRate: 16000, channels: 1, interleaved: true),
              let converter = AVAudioConverter(from: format, to: target) else {
            throw CocoaError(.fileReadUnsupportedScheme)
        }
        lock.withLock {
            pending.removeAll()
            failed = false
        }
        self.engine = engine
        input.installTap(onBus: 0, bufferSize: 1024, format: format) { [weak self] buffer, _ in
            self?.append(buffer, converter: converter)
        }
        engine.prepare()
        try engine.start()
    }

    private func append(_ buffer: AVAudioPCMBuffer, converter: AVAudioConverter) {
        let target = converter.outputFormat
        let ratio = target.sampleRate / buffer.format.sampleRate
        let capacity = AVAudioFrameCount(ceil(Double(buffer.frameLength) * ratio)) + 32
        guard let pcm = AVAudioPCMBuffer(pcmFormat: target, frameCapacity: capacity) else { return }
        var supplied = false
        var error: NSError?
        let status = converter.convert(to: pcm, error: &error) { _, flag in
            if supplied {
                flag.pointee = .noDataNow
                return nil
            }
            supplied = true
            flag.pointee = .haveData
            return buffer
        }
        lock.withLock {
            guard status != .error, let samples = pcm.int16ChannelData?.pointee else {
                failed = true
                return
            }
            // Bound queued audio while ASR is decoding the activation phrase.
            if pending.count >= tickSize * 50 {
                failed = true
                return
            }
            pending.append(UnsafeBufferPointer(start: samples, count: Int(pcm.frameLength)))
        }
    }

    func take() -> Data? {
        lock.withLock {
            if failed { return Data() }
            guard pending.count >= tickSize else { return nil }
            let frame = pending.prefix(tickSize)
            pending.removeFirst(tickSize)
            return Data(frame)
        }
    }

    func stop() {
        guard let engine else { return }
        engine.inputNode.removeTap(onBus: 0)
        engine.stop()
        self.engine = nil
        lock.withLock { pending.removeAll() }
    }
}
#endif
