#include "SpeechInput.hpp"
#include <jni.h>
#include <memory>
#include <mutex>

namespace {
struct Model {
    std::unique_ptr<specmp::Synthesis> output;
    std::unique_ptr<specmp::Recognition> input;
    std::unique_ptr<specmp::SpeechInput> detection;
    std::atomic<bool> cancelled{false};
};

std::string bytes(JNIEnv *env, jbyteArray value) {
    std::string result(env->GetArrayLength(value), '\0');
    env->GetByteArrayRegion(value, 0, result.size(), reinterpret_cast<jbyte *>(result.data()));
    return result;
}

jbyteArray array(JNIEnv *env, const std::string &value) {
    auto result = env->NewByteArray(value.size());
    if (result) env->SetByteArrayRegion(result, 0, value.size(), reinterpret_cast<const jbyte *>(value.data()));
    return result;
}

void failed(JNIEnv *env) {
    if (!env->ExceptionCheck()) env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), "Voice graph failed");
}
}

#define VOICE_METHOD(name) Java_ru_alarmtrade_specmp_core_voicelocal_EdgeNative_##name

extern "C" JNIEXPORT jlong JNICALL VOICE_METHOD(open)(JNIEnv *env, jobject, jbyteArray directory, jboolean output) {
    try {
        static std::once_flag registered;
        std::call_once(registered, [] { giga_edge::EnsureNodesRegistered(); });
        auto model = std::make_unique<Model>();
        const auto path = bytes(env, directory);
        if (output) model->output = std::make_unique<specmp::Synthesis>(path);
        else model->input = std::make_unique<specmp::Recognition>(path);
        return reinterpret_cast<jlong>(model.release());
    } catch (...) {
        failed(env);
        return 0;
    }
}

extern "C" JNIEXPORT jbyteArray JNICALL VOICE_METHOD(synthesize)(
        JNIEnv *env, jobject, jlong handle, jbyteArray text, jboolean female) {
    try {
        auto &model = *reinterpret_cast<Model *>(handle);
        std::string audio;
        model.output->run(bytes(env, text), female, [&audio](const auto &pcm) {
            audio.append(reinterpret_cast<const char *>(pcm.data()), pcm.size() * sizeof(int16_t));
        }, model.cancelled);
        return array(env, audio);
    } catch (...) {
        failed(env);
        return nullptr;
    }
}

extern "C" JNIEXPORT jint JNICALL VOICE_METHOD(tick)(
        JNIEnv *env, jobject, jlong handle, jbyteArray directory, jbyteArray packet) {
    try {
        auto &model = *reinterpret_cast<Model *>(handle);
        if (!model.detection) model.detection = std::make_unique<specmp::SpeechInput>(bytes(env, directory));
        const auto data = bytes(env, packet);
        if (data.size() != 3201) throw std::invalid_argument("Invalid voice frame");
        return model.detection->push(data.data() + 1, data.size() - 1, data.front() != 0);
    } catch (...) {
        failed(env);
        return -1;
    }
}

extern "C" JNIEXPORT jbyteArray JNICALL VOICE_METHOD(recognize)(
        JNIEnv *env, jobject, jlong handle, jbyteArray pcm) {
    try {
        auto &model = *reinterpret_cast<Model *>(handle);
        if (!pcm) {
            if (!model.detection) throw std::logic_error("No stream");
            return array(env, model.detection->transcript(*model.input));
        }
        auto data = bytes(env, pcm);
        return array(env, model.input->run(data.data(), data.size()));
    } catch (...) {
        failed(env);
        return nullptr;
    }
}

extern "C" JNIEXPORT void JNICALL VOICE_METHOD(cancel)(JNIEnv *, jobject, jlong handle) {
    reinterpret_cast<Model *>(handle)->cancelled = true;
}

extern "C" JNIEXPORT void JNICALL VOICE_METHOD(close)(JNIEnv *, jobject, jlong handle) {
    delete reinterpret_cast<Model *>(handle);
}
