#import "VoiceEngine.h"
#include "SpeechInput.hpp"
#include <mach/mach.h>
#include <mach/mach_time.h>
#include <mutex>

@implementation SPEVoiceModels {
    std::unique_ptr<specmp::Synthesis> _tts;
    std::unique_ptr<specmp::Recognition> _asr;
    std::unique_ptr<specmp::SpeechInput> _speech;
    std::mutex _use;
    std::atomic<bool> _cancelled;
    std::atomic<bool> _hasSpeech;
    std::atomic<bool> _hasRecognition;
    uint64_t _lastTick, _lastCpu;
}

- (instancetype)init {
    if ((self = [super init])) {
        static std::once_flag registered;
        std::call_once(registered, [] { giga_edge::EnsureNodesRegistered(); });
        _cancelled = _hasSpeech = _hasRecognition = false;
    }
    return self;
}

- (std::string)modelPath:(NSString *)part {
    NSString *root = [NSBundle.mainBundle.resourcePath stringByAppendingPathComponent:@"GigaEdge"];
    return [[root stringByAppendingPathComponent:part] fileSystemRepresentation];
}

- (BOOL)prepareTts {
    std::lock_guard lock(_use);
    if (_cancelled) return NO;
    try {
        if (!_tts) _tts = std::make_unique<specmp::Synthesis>([self modelPath:@"tts"]);
        _hasSpeech = true;
        return YES;
    } catch (const std::exception &error) {
        NSLog(@"GigaEdge TTS: %s", error.what());
        return NO;
    }
}

- (BOOL)prepareAsr {
    std::lock_guard lock(_use);
    if (_cancelled) return NO;
    try {
        if (!_asr) _asr = std::make_unique<specmp::Recognition>([self modelPath:@"asr"]);
        _hasRecognition = true;
        return YES;
    } catch (const std::exception &error) {
        NSLog(@"GigaEdge ASR: %s", error.what());
        return NO;
    }
}

- (NSData *)synthesize:(NSString *)text female:(BOOL)female {
    if (![self prepareTts]) return nil;
    std::lock_guard lock(_use);
    if (_cancelled) return nil;
    try {
        NSMutableData *audio = [NSMutableData data];
        _tts->run(text.UTF8String, female, [audio](const auto &pcm) {
            [audio appendBytes:pcm.data() length:pcm.size() * sizeof(int16_t)];
        }, _cancelled);
        return _cancelled || !audio.length ? nil : audio;
    } catch (const std::exception &error) {
        NSLog(@"GigaEdge TTS: %s", error.what());
        _tts.reset();
        _hasSpeech = false;
        return nil;
    }
}

- (NSString *)recognize:(NSData *)pcm {
    if (![self prepareAsr]) return nil;
    std::lock_guard lock(_use);
    if (_cancelled) return nil;
    try {
        auto text = _asr->run(pcm.bytes, pcm.length);
        return [NSString stringWithUTF8String:text.c_str()];
    } catch (const std::exception &error) {
        NSLog(@"GigaEdge ASR: %s", error.what());
        _asr.reset();
        _hasRecognition = false;
        return nil;
    }
}

- (int32_t)pushFrame:(NSData *)pcm reset:(BOOL)reset {
    std::lock_guard lock(_use);
    if (_cancelled) return -1;
    try {
        if (!_speech) _speech = std::make_unique<specmp::SpeechInput>([self modelPath:@"eou"]);
        return _speech->push(pcm.bytes, pcm.length, reset);
    } catch (const std::exception &error) {
        NSLog(@"GigaEdge EOU: %s", error.what());
        return -1;
    }
}

- (NSString *)decodePhrase {
    if (![self prepareAsr]) return nil;
    std::lock_guard lock(_use);
    if (_cancelled || !_speech) return nil;
    try {
        const auto text = _speech->transcript(*_asr);
        return [NSString stringWithUTF8String:text.c_str()];
    } catch (const std::exception &error) {
        NSLog(@"GigaEdge phrase: %s", error.what());
        return nil;
    }
}

- (BOOL)ttsLoaded { return _hasSpeech.load(); }
- (BOOL)asrLoaded { return _hasRecognition.load(); }
- (void)invalidate {
    _cancelled = true;
    // Never destroy an active graph or wait for its current ONNX call on the main thread.
    dispatch_async(dispatch_get_global_queue(QOS_CLASS_USER_INITIATED, 0), ^{
        std::lock_guard lock(self->_use);
        self->_tts.reset();
        self->_asr.reset();
        self->_speech.reset();
        self->_hasSpeech = self->_hasRecognition = false;
    });
}

- (int32_t)memoryMiB {
    mach_task_basic_info_data_t info{};
    mach_msg_type_number_t count = MACH_TASK_BASIC_INFO_COUNT;
    if (task_info(mach_task_self(), MACH_TASK_BASIC_INFO, (task_info_t)&info, &count) != KERN_SUCCESS) return -1;
    return (int32_t)(info.resident_size / (1024 * 1024));
}

- (int32_t)cpuPercent {
    task_absolutetime_info_data_t info{};
    mach_msg_type_number_t count = TASK_ABSOLUTETIME_INFO_COUNT;
    if (task_info(mach_task_self(), TASK_ABSOLUTETIME_INFO, (task_info_t)&info, &count) != KERN_SUCCESS) return -1;
    const uint64_t tick = mach_absolute_time();
    const uint64_t cpu = info.total_user + info.total_system;
    int32_t result = _lastTick && tick > _lastTick && cpu >= _lastCpu ?
        (int32_t)(100.0 * (cpu - _lastCpu) / (tick - _lastTick)) : 0;
    _lastTick = tick;
    _lastCpu = cpu;
    return result;
}
@end
