package br.edu.unifor.missaomarte.grafico.resgate3d;

/** A abertura é visual: seu tempo nunca é tempo da missão. */
public final class DirecaoDaApresentacao {
    private float tempo;
    public void atualizar(float delta, boolean pausado) {
        if (!pausado && Float.isFinite(delta) && delta > 0) tempo = Math.min(5, tempo + delta);
    }
    public void iniciarVoo() { tempo = 5; }
    public boolean emIntroducao() { return tempo < 5; }
    public float progressoIntroducao() { return tempo / 5; }
}
