package com.starphone.mod.emu;

/**
 * Configuracoes de desempenho de uma sessao de emulacao.
 *
 * @param frameSkip    quantos quadros pular entre cada imagem enviada para a tela (0 = todos).
 *                     Nao muda a velocidade do jogo, so diminui o trabalho de desenhar.
 * @param audioEnabled liga/desliga o audio
 * @param volume       volume de 0 a 100
 * @param sampleRate   taxa de amostragem do audio (Hz)
 * @param lowPower     modo economico: thread de baixa prioridade e imagem a cada 3 quadros
 */
public record EmulationSettings(int frameSkip, boolean audioEnabled, int volume, int sampleRate,
                                boolean lowPower) {

    public static final EmulationSettings DEFAULT = new EmulationSettings(0, true, 80, 44100, false);

    public EmulationSettings {
        frameSkip = Math.max(0, Math.min(frameSkip, 5));
        volume = Math.max(0, Math.min(volume, 100));
        sampleRate = (sampleRate == 22050 || sampleRate == 32000 || sampleRate == 48000) ? sampleRate : 44100;
    }

    /** Quantos quadros pular de fato, considerando o modo economico. */
    public int effectiveFrameSkip() {
        return lowPower ? Math.max(frameSkip, 2) : frameSkip;
    }
}
