package br.edu.unifor.missaomarte.resgate3d;

import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GravidadeResgate3DTeste {
    private static final Entrada SUBIR = new Entrada(0, 0, 1, false);

    @Test
    void soltarSubidaPreservaInerciaMasDepoisInverteVelocidadeEDesce() {
        MissaoResgate3D missao = new MissaoResgate3D();
        missao.atualizar(1, SUBIR);
        double alturaAoSoltar = missao.quadro().nave().y();
        double subidaAoSoltar = missao.quadro().nave().vy();
        missao.atualizar(0.2, Entrada.PARADA);
        assertTrue(missao.quadro().nave().vy() > 0, "a inércia não some instantaneamente");
        assertTrue(missao.quadro().nave().vy() < subidaAoSoltar);
        missao.atualizar(1.5, Entrada.PARADA);
        assertTrue(missao.quadro().nave().vy() < 0, "sem empuxo a nave deve começar a cair");
        missao.atualizar(1.5, Entrada.PARADA);
        assertTrue(missao.quadro().nave().y() < alturaAoSoltar);
    }

    @Test
    void entradaLegadaDeFreioNaoSustentaNave() {
        MissaoResgate3D livre = new MissaoResgate3D();
        MissaoResgate3D freada = new MissaoResgate3D();
        livre.atualizar(1, SUBIR);
        freada.atualizar(1, SUBIR);
        livre.atualizar(2, Entrada.PARADA);
        freada.atualizar(2, new Entrada(0, 0, 0, true));
        assertTrue(freada.quadro().nave().vy() < 0);
        assertEquals(livre.quadro().nave().y(), freada.quadro().nave().y(), 1e-8);
        assertEquals(livre.quadro().nave().vy(), freada.quadro().nave().vy(), 1e-8);
    }

    @Test
    void quedaLentaSemEmpuxoPermitePousoSobreABase() {
        MissaoResgate3D missao = new MissaoResgate3D();
        missao.atualizar(0.5, SUBIR);
        assertFalse(missao.quadro().nave().pousada());
        missao.atualizar(8, Entrada.PARADA);
        assertTrue(missao.quadro().nave().pousada());
        assertEquals("base", missao.quadro().nave().plataformaId());
        assertEquals(100, missao.quadro().casco());
    }
}
