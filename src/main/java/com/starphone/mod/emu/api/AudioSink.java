package com.starphone.mod.emu.api;

/**
 * Destino do audio. Recebe PCM de 16 bits, estereo, little-endian.
 * E chamado na thread da emulacao: deve ser rapido e nunca bloquear.
 */
@FunctionalInterface
public interface AudioSink {
    AudioSink NONE = (pcm, length, sampleRate) -> { };

    void onAudio(byte[] pcm, int length, int sampleRate);
}
