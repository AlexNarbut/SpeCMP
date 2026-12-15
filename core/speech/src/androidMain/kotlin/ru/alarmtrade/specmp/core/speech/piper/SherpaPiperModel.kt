package ru.alarmtrade.specmp.core.speech.piper

import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig

internal class SherpaPiperModel(private val tts: OfflineTts) : PiperModel {

    override fun synthesize(phonemes: IntArray): FloatArray = tts.generateWithConfig(
        text = "",
        config = GenerationConfig(silenceScale = PiperResources.SILENCE_SCALE, phonemeCodepoints = arrayOf(phonemes)),
    ).samples

    companion object {
        fun create(files: PiperModelFiles, voice: PiperVoiceConfig): PiperModel {
            val vits = OfflineTtsVitsModelConfig(
                model = files.model.path,
                tokens = files.tokens.path,
                noiseScale = voice.noiseScale,
                noiseScaleW = voice.noiseW,
                lengthScale = voice.lengthScale,
            )
            val model = OfflineTtsModelConfig(vits = vits, numThreads = PiperResources.NUM_THREADS)
            return SherpaPiperModel(
                OfflineTts(config = OfflineTtsConfig(model = model, silenceScale = PiperResources.SILENCE_SCALE)),
            )
        }
    }
}
