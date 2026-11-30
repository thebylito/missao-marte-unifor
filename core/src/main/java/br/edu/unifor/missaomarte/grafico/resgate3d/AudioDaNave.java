package br.edu.unifor.missaomarte.grafico.resgate3d;

import br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;

/** Som local do motor, sem depender do estado de áudio dos outros modos. */
final class AudioDaNave implements Disposable {
    private Sound motor;
    private long voz = -1;
    AudioDaNave() {
        try { motor = Gdx.audio.newSound(Gdx.files.internal("resgate3d/motor.wav")); }
        catch (RuntimeException e) { Gdx.app.log("Resgate3D", "Áudio do motor indisponível: " + e.getMessage()); }
    }
    void atualizar(MissaoResgate3D.Quadro quadro, boolean suspenso) {
        if (motor == null) return;
        boolean ativo = !suspenso && quadro.nave().motorLigado() && quadro.estado() == MissaoResgate3D.Estado.EM_ANDAMENTO;
        try {
            if (!ativo) { if (voz != -1) motor.stop(voz); voz = -1; return; }
            float potencia = (float)Math.min(1, .4 + Math.abs(quadro.nave().vy()) / 18
                    + Math.hypot(quadro.nave().vx(), quadro.nave().vz()) / 55);
            if (voz == -1) voz = motor.loop(.15f);
            motor.setVolume(voz, .09f + .13f * potencia);
            motor.setPitch(voz, .75f + .5f * potencia);
        } catch (RuntimeException e) {
            motor.dispose(); motor = null; voz = -1;
        }
    }
    @Override public void dispose() { if (motor != null) { motor.stop(); motor.dispose(); motor = null; } }
}
