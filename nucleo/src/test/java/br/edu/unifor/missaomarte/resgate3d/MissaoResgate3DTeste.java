package br.edu.unifor.missaomarte.resgate3d;

import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;

class MissaoResgate3DTeste {
    private static final Entrada SUBIR = new Entrada(0, 0, 1, false);
    private static final Entrada DESCER = new Entrada(0, 0, -1, true);
    private static final Entrada AVANCAR = new Entrada(1, 0, 0, false);
    private final MissaoResgate3D missao = new MissaoResgate3D();

    @Test
    void comecaPousadaNaBaseComTresPessoasEsperando() {
        Quadro q = missao.quadro();
        assertTrue(q.nave().pousada());
        assertEquals("base", q.nave().plataformaId());
        assertEquals(2.1, q.nave().y(), 1e-8);
        assertEquals(3, q.total());
        assertEquals("aurora", q.destino().id());
        assertEquals(3, q.passageiros().stream().filter(p -> p.situacao() == Situacao.ESPERANDO).count());
        assertThrows(UnsupportedOperationException.class, () -> missao.plataformas().clear());
        assertThrows(UnsupportedOperationException.class, () -> missao.rochas().clear());
        assertThrows(UnsupportedOperationException.class, () -> q.passageiros().clear());
    }

    @Test
    void motorAceleraNaveInclinadaEJoystickSoltoMantemInercia() {
        missao.atualizar(2, SUBIR);
        missao.atualizar(.1, new Entrada(1, 0, 1, false));
        missao.atualizar(1, new Entrada(0, 0, 1, false));
        assertFalse(nave().pousada());
        assertTrue(nave().vz() > 1);
        double velocidade = nave().vz();
        missao.atualizar(.5, Entrada.PARADA);
        assertTrue(nave().vz() > velocidade * .96);
        assertEquals(20, nave().inclinacaoFrente(), 1e-8);
        assertTrue(missao.quadro().combustivel() < 100);
        assertEquals(Estado.EM_ANDAMENTO, missao.quadro().estado());
    }

    @Test
    void passosDeDiferentesTamanhosProduzemOMesmoVoo() {
        MissaoResgate3D outra = new MissaoResgate3D();
        Entrada curva = new Entrada(0.03, 0.02, 1, false);
        missao.atualizar(4, curva);
        for (int i = 0; i < 240; i++) outra.atualizar(1.0 / 60, curva);
        assertTrue(nave().x() > 3);
        assertEquals(missao.quadro(), outra.quadro());
    }

    @Test
    void pousoControladoExigeTresSegundosContinuosParaEmbarque() {
        voarPara("aurora");
        assertEquals(3.6, nave().y(), 1e-8);
        assertEquals(100, missao.quadro().casco());
        Quadro chegada = missao.quadro();
        missao.atualizar(1.4, Entrada.PARADA);
        assertEquals(Situacao.EMBARCANDO, passageiro(0).situacao());
        assertEquals(0.47, missao.quadro().progressoEmbarque(), 0.04);
        assertTrue(chegada.progressoEmbarque() < 0.03);
        assertTrue(chegada.passageiros().get(0).progresso() < 0.03);
        missao.atualizar(0.6, SUBIR);
        assertEquals(Situacao.ESPERANDO, passageiro(0).situacao());
        assertEquals(0, passageiro(0).progresso());
        pousar("aurora");
        missao.atualizar(2.8, Entrada.PARADA);
        assertEquals(0, missao.quadro().aBordo());
        missao.atualizar(0.3, Entrada.PARADA);
        assertEquals(Situacao.A_BORDO, passageiro(0).situacao());
        assertEquals(1, missao.quadro().aBordo());
    }

    @Test
    void lotacaoExigeDuasViagensEAEntregaFinalEncerraAMissao() {
        resgatar("aurora");
        resgatar("canion");
        assertEquals(2, missao.quadro().aBordo());
        assertTrue(missao.quadro().destino().base());
        assertEquals(Situacao.ESPERANDO, passageiro(2).situacao());
        voarPara("base");
        assertEquals(2, missao.quadro().entregues());
        assertEquals(0, missao.quadro().aBordo());
        assertEquals("posto", missao.quadro().destino().id());
        missao.atualizar(12, Entrada.PARADA);
        assertEquals(100, missao.quadro().combustivel());
        resgatar("posto");
        voarPara("base");
        assertEquals(3, missao.quadro().entregues());
        assertEquals(Estado.VITORIA, missao.quadro().estado());
        Quadro finalizado = missao.quadro();
        missao.abortar();
        missao.atualizar(60, AVANCAR);
        assertEquals(finalizado, missao.quadro());
    }

    @Test
    void cabineCheiaImpedeEmbarqueAdicional() throws Exception {
        Pouso posto = missao.plataformas().stream().filter(p -> p.id().equals("posto")).findFirst().orElseThrow();
        Field ocupacao = MissaoResgate3D.class.getDeclaredField("aBordo");
        ocupacao.setAccessible(true);
        ocupacao.setInt(missao, 2);
        Field pouso = MissaoResgate3D.class.getDeclaredField("pousadaEm");
        pouso.setAccessible(true);
        pouso.set(missao, posto);
        missao.atualizar(4, Entrada.PARADA);
        assertEquals(2, missao.quadro().aBordo());
        assertEquals(Situacao.ESPERANDO, passageiro(2).situacao());
        assertEquals(0, passageiro(2).progresso());
    }

    @Test
    void rochaInterceptaVooBaixoECascoTemIntervaloEntreImpactos() throws Exception {
        posicionar(-14.5, 5, 18, 4, 0, 0);
        missao.atualizar(.1, Entrada.PARADA);
        assertEquals(85, missao.quadro().casco());
        assertTrue(Math.hypot(nave().x() + 8, nave().z() - 18) >= 6.3 - 1e-8);
        missao.atualizar(.2, new Entrada(0, 1, 1, false));
        assertEquals(85, missao.quadro().casco());
    }

    @Test
    void lateralDaPlataformaBloqueiaAteNaveQueEstaSubindo() throws Exception {
        posicionar(0, 1.45, -8.6, 0, .5, 10);
        missao.atualizar(.12, new Entrada(0, 0, 1, false));
        assertTrue(nave().y() < 2.1);
        assertTrue(nave().z() <= -8);
        assertEquals(85, missao.quadro().casco());
        assertFalse(nave().pousada());
    }

    @Test
    void cruzarODequeEmAltaVelocidadeDestroiSemConfirmarPouso() throws Exception {
        posicionar(0, 2.4, -8.6, 0, -4, 10);
        missao.atualizar(.2, Entrada.PARADA);
        assertEquals(0, missao.quadro().casco());
        assertEquals(Estado.DERROTA, missao.quadro().estado());
        assertFalse(nave().pousada());
    }

    @Test
    void tetoEBordaDoValeLimitamVoo() throws Exception {
        missao.atualizar(8, SUBIR);
        assertEquals(34, nave().y(), 1e-8);
        posicionar(0, 34, 119.95, 0, 0, 20);
        missao.atualizar(.01, Entrada.PARADA);
        assertEquals(120, nave().z(), 1e-8);
    }

    @Test
    void rochaEncostadaNaBordaNaoEmpurraNaveParaForaDoVale() throws Exception {
        posicionar(-55, 10, 103, 0, 0, 18);
        for (int i = 0; i < 40; i++) {
            missao.atualizar(.01, new Entrada(0, 0, 1, false));
            assertTrue(nave().x() >= -55);
            assertTrue(Math.hypot(nave().x() + 45, nave().z() - 116) >= 11.3 - 1e-7);
        }
        assertTrue(nave().z() > 105);
    }

    @Test
    void tempestadeAnunciadaPassaAAplicarVentoAos120Segundos() throws Exception {
        missao.atualizar(104.9, Entrada.PARADA);
        assertFalse(missao.quadro().avisoTempestade());
        missao.atualizar(0.1, Entrada.PARADA);
        assertTrue(missao.quadro().avisoTempestade());
        assertFalse(missao.quadro().tempestade());
        missao.atualizar(12, Entrada.PARADA);
        missao.atualizar(1, SUBIR);
        missao.atualizar(1, Entrada.PARADA);
        assertEquals(0, nave().x());
        missao.atualizar(1, Entrada.PARADA);
        assertTrue(missao.quadro().tempestade());
        posicionar(0, 25, 0, 0, 0, 0);
        missao.atualizar(1, Entrada.PARADA);
        assertTrue(Math.hypot(nave().vx(), nave().vz()) > .05);
    }

    @Test
    void tempoECombustivelSaoCausasIndependentesDeDerrota() {
        missao.atualizar(400, Entrada.PARADA);
        assertEquals(300, missao.quadro().tempo(), 0.01);
        assertEquals(Estado.DERROTA, missao.quadro().estado());
        assertEquals(100, missao.quadro().combustivel());
        MissaoResgate3D semCombustivel = new MissaoResgate3D();
        semCombustivel.atualizar(1, SUBIR);
        semCombustivel.atualizar(300, SUBIR);
        assertEquals(Estado.DERROTA, semCombustivel.quadro().estado());
        assertEquals(0, semCombustivel.quadro().combustivel());
        assertTrue(semCombustivel.quadro().tempo() < 300);
    }

    @Test
    void abortarCongelaMissao() {
        missao.atualizar(1, SUBIR);
        missao.abortar();
        Quadro encerrado = missao.quadro();
        assertEquals(Estado.ABORTADA, encerrado.estado());
        missao.atualizar(3, SUBIR);
        assertEquals(encerrado, missao.quadro());
    }

    private Nave nave() { return missao.quadro().nave(); }
    private Passageiro passageiro(int indice) { return missao.quadro().passageiros().get(indice); }

    private void resgatar(String id) {
        voarPara(id);
        missao.atualizar(3.1, Entrada.PARADA);
    }

    private void voarPara(String id) {
        PilotoFisicoResgate3D.voarPara(missao, id);
        assertEquals(id, nave().plataformaId(), () -> missao.quadro().toString());
    }

    private void pousar(String id) {
        PilotoFisicoResgate3D.pousar(missao, id);
        assertEquals(id, nave().plataformaId(), () -> missao.quadro().toString());
    }

    private void posicionar(double x, double y, double z, double vx, double vy, double vz) throws Exception {
        Object[][] valores = {{"pousadaEm", null}, {"x", x}, {"y", y}, {"z", z}, {"vx", vx}, {"vy", vy}, {"vz", vz}};
        for (Object[] valor : valores) {
            Field f = MissaoResgate3D.class.getDeclaredField((String) valor[0]);
            f.setAccessible(true);
            f.set(missao, valor[1]);
        }
    }
}
