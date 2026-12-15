package ru.alarmtrade.specmp.core.speech.piper

import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig

internal class SherpaPiperModel(private val tts: OfflineTts) : PiperModel {

    override fun synthesize(phonemes: IntArray): FloatArray {
        val generation = GenerationConfig()
        generation.silenceScale = PiperResources.SILENCE_SCALE
        generation.phonemeCodepoints = arrayOf(phonemes)
        return tts.generateWithConfig("", generation).samples
    }

    companion object {
        fun create(files: PiperModelFiles, voice: PiperVoiceConfig): PiperModel {
            val vits = OfflineTtsVitsModelConfig.builder()
                .setModel(files.model.path)
                .setTokens(files.tokens.path)
                .setNoiseScale(voice.noiseScale)
                .setNoiseScaleW(voice.noiseW)
                .setLengthScale(voice.lengthScale)
                .build()
            val model = OfflineTtsModelConfig.builder().setVits(vits).setNumThreads(PiperResources.NUM_THREADS).build()
            val config = OfflineTtsConfig.builder().setModel(
                model,
            ).setSilenceScale(PiperResources.SILENCE_SCALE).build()
            return SherpaPiperModel(OfflineTts(config))
        }
    }
}
