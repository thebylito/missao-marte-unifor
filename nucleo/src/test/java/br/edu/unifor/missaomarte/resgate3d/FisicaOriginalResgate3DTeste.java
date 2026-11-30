package br.edu.unifor.missaomarte.resgate3d;

import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;
import static org.junit.jupiter.api.Assertions.*;
import br.edu.unifor.missaomarte.pilotagem.ConfigDeVoo;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class FisicaOriginalResgate3DTeste {
    private static final double ESCALA = 0.05;
    private static final ConfigDeVoo ORIGINAL = ConfigDeVoo.medio();

    @Test
    void motorAplicaEmpuxoEGravidadeOriginaisNaEscalaDoCenario() throws Exception {
        MissaoResgate3D m = noAr();
        m.atualizar(0.01, new Entrada(0, 0, 1, false));
        double vy = (ORIGINAL.empuxo() - ORIGINAL.gravidade()) * ESCALA * .01
                * (1 - ORIGINAL.arrasto() * .01);
        assertEquals(vy, m.quadro().nave().vy(), 1e-12);
        assertEquals(100 - ORIGINAL.consumoPorSegundo() * .01, m.quadro().combustivel(), 1e-9);
    }

    @Test
    void desligarMotorAceleraQuedaSemGastarCombustivel() throws Exception {
        MissaoResgate3D m = noAr();
        m.atualizar(.01, Entrada.PARADA);
        double primeira = m.quadro().nave().vy();
        assertEquals(-ORIGINAL.gravidade() * ESCALA * .01 * (1 - ORIGINAL.arrasto() * .01), primeira, 1e-12);
        m.atualizar(.5, Entrada.PARADA);
        assertTrue(m.quadro().nave().vy() < primeira);
        assertEquals(100, m.quadro().combustivel());
    }

    @Test
    void comandoNegativoNaoAcrescentaForcaDeDescida() throws Exception {
        MissaoResgate3D neutra = noAr(), negativa = noAr();
        neutra.atualizar(.5, Entrada.PARADA);
        negativa.atualizar(.5, new Entrada(0, 0, -1, false));
        assertEquals(neutra.quadro().nave(), negativa.quadro().nave());
        assertEquals(neutra.quadro().combustivel(), negativa.quadro().combustivel());
    }

    @Test
    void joystickSemMotorNaoGeraMovimentoHorizontal() throws Exception {
        MissaoResgate3D m = noAr();
        m.atualizar(.5, new Entrada(1, 1, 0, false));
        assertEquals(0, m.quadro().nave().vx(), 1e-12);
        assertEquals(0, m.quadro().nave().vz(), 1e-12);
        assertEquals(0, m.quadro().nave().rumo());
    }

    @Test
    void largarJoystickPreservaInerciaComArrastoOriginal() throws Exception {
        MissaoResgate3D m = noAr();
        campo(m, "vx", 4.0);
        campo(m, "vz", -3.0);
        m.atualizar(.01, Entrada.PARADA);
        double arrasto = 1 - ORIGINAL.arrasto() * .01;
        assertEquals(4 * arrasto, m.quadro().nave().vx(), 1e-12);
        assertEquals(-3 * arrasto, m.quadro().nave().vz(), 1e-12);
    }

    @Test
    void pousoForteEmPlataformaTambemDestroi() throws Exception {
        MissaoResgate3D m = noAr();
        campo(m, "y", 2.13);
        campo(m, "vy", -4.5);
        m.atualizar(.02, Entrada.PARADA);
        assertEquals(Estado.DERROTA, m.quadro().estado());
        assertEquals(0, m.quadro().casco());
        assertFalse(m.quadro().nave().pousada());
    }

    @Test
    void inclinacaoDirecionaEmpuxoComGiroOriginalSemVirarRumo() throws Exception {
        MissaoResgate3D m = noAr();
        m.atualizar(.01, new Entrada(1, 1, 1, false));
        double angulo = Math.toRadians(ORIGINAL.giroGrausPorSegundo() * .01);
        double impulso = ORIGINAL.empuxo() * ESCALA * .01 * (1 - ORIGINAL.arrasto() * .01);
        assertEquals(Math.sin(angulo) * Math.cos(angulo) * impulso, m.quadro().nave().vx(), 1e-12);
        assertEquals(Math.sin(angulo) * impulso, m.quadro().nave().vz(), 1e-12);
        assertEquals(2, m.quadro().nave().inclinacaoFrente(), 1e-12);
        assertEquals(2, m.quadro().nave().inclinacaoLateral(), 1e-12);
        assertEquals(0, m.quadro().nave().rumo());
        assertTrue(m.quadro().nave().motorLigado());
    }

    @Test
    void largarGiroConservaInclinacaoEMotorSegueEssaDirecao() throws Exception {
        MissaoResgate3D m = noAr();
        m.atualizar(.1, new Entrada(1, 0, 0, false));
        assertEquals(20, m.quadro().nave().inclinacaoFrente(), 1e-8);
        m.atualizar(.2, Entrada.PARADA);
        assertEquals(20, m.quadro().nave().inclinacaoFrente(), 1e-8);
        double velocidadeAnterior = m.quadro().nave().vz();
        m.atualizar(.01, new Entrada(0, 0, 1, false));
        double esperado = (velocidadeAnterior + Math.sin(Math.toRadians(20)) * ORIGINAL.empuxo() * ESCALA * .01)
                * (1 - ORIGINAL.arrasto() * .01);
        assertEquals(esperado, m.quadro().nave().vz(), 1e-12);
    }

    @Test
    void entradaDoMotorEhBooleanaEFreioLegadoEhIgnorado() throws Exception {
        MissaoResgate3D integral = noAr(), minimo = noAr();
        integral.atualizar(.5, new Entrada(.5, -.4, 1, false));
        minimo.atualizar(.5, new Entrada(.5, -.4, .001, true));
        assertEquals(integral.quadro(), minimo.quadro());
        double frente = integral.quadro().nave().inclinacaoFrente();
        double lateral = integral.quadro().nave().inclinacaoLateral();
        integral.atualizar(.3, Entrada.PARADA);
        assertEquals(frente, integral.quadro().nave().inclinacaoFrente(), 1e-12);
        assertEquals(lateral, integral.quadro().nave().inclinacaoLateral(), 1e-12);
        assertFalse(integral.quadro().nave().motorLigado());
    }

    @Test
    void inclinacaoExcessivaTornaPousoLentoFatal() throws Exception {
        MissaoResgate3D m = noAr();
        campo(m, "y", 2.108);
        campo(m, "vy", -1.0);
        campo(m, "inclinacaoFrente", 25.0);
        m.atualizar(.01, Entrada.PARADA);
        assertEquals(Estado.DERROTA, m.quadro().estado());
        assertEquals(0, m.quadro().casco());
    }

    @Test
    void faltaDeCombustivelDesligaMotorMasMantemQuedaFisica() throws Exception {
        MissaoResgate3D m = noAr();
        campo(m, "combustivel", 0.0);
        m.atualizar(.01, new Entrada(0, 0, 1, false));
        assertFalse(m.quadro().nave().motorLigado());
        assertTrue(m.quadro().nave().vy() < 0);
        assertEquals(Estado.EM_ANDAMENTO, m.quadro().estado());
    }

    @Test
    void baseReabasteceNaTaxaOriginal() throws Exception {
        MissaoResgate3D m = new MissaoResgate3D();
        campo(m, "combustivel", 40.0);
        m.atualizar(1, Entrada.PARADA);
        assertEquals(40 + ORIGINAL.reabastecimentoPorSegundo(), m.quadro().combustivel(), 1e-8);
    }

    private static MissaoResgate3D noAr() throws Exception {
        MissaoResgate3D m = new MissaoResgate3D();
        campo(m, "pousadaEm", null);
        campo(m, "y", 25.0);
        return m;
    }

    private static void campo(MissaoResgate3D m, String nome, Object valor) throws Exception {
        Field f = MissaoResgate3D.class.getDeclaredField(nome);
        f.setAccessible(true);
        f.set(m, valor);
    }
}
