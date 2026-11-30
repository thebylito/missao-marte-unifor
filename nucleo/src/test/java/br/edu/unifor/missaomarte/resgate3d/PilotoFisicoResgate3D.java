package br.edu.unifor.missaomarte.resgate3d;

import br.edu.unifor.missaomarte.pilotagem.ConfigDeVoo;

import static br.edu.unifor.missaomarte.resgate3d.MissaoResgate3D.*;

/** Piloto de teste: inclinação com controle proporcional/derivativo e motor por pulsos. */
final class PilotoFisicoResgate3D {
    private static final ConfigDeVoo VOO = ConfigDeVoo.medio();
    private static final double ESCALA = .05;
    private double pulsos;

    static void voarPara(MissaoResgate3D m, String id) {
        Pouso p = plataforma(m, id);
        PilotoFisicoResgate3D piloto = new PilotoFisicoResgate3D();
        boolean decolou = false;
        for (int i = 0; i < 16000 && m.quadro().estado() == Estado.EM_ANDAMENTO; i++) {
            Nave n = m.quadro().nave();
            if (!n.pousada()) decolou = true;
            if (decolou && n.pousada()) return;
            double distancia = Math.hypot(p.x() - n.x(), p.z() - n.z());
            double altitude = Math.min(23, p.y() + 1.0 + distancia * .9);
            piloto.passo(m, p.x(), altitude, p.z(), distancia < 6);
        }
    }

    static void pousar(MissaoResgate3D m, String id) {
        Pouso p = plataforma(m, id);
        PilotoFisicoResgate3D piloto = new PilotoFisicoResgate3D();
        for (int i = 0; i < 5000 && !m.quadro().nave().pousada() && m.quadro().estado() == Estado.EM_ANDAMENTO; i++) {
            piloto.passo(m, p.x(), p.y() + 1.0, p.z(), true);
        }
    }

    private void passo(MissaoResgate3D m, double x, double y, double z, boolean pousando) {
        Nave n = m.quadro().nave();
        double limite = pousando ? 2 : 5.5;
        double alvoVx = limitar((x - n.x()) * .6, -limite, limite);
        double alvoVz = limitar((z - n.z()) * .6, -limite, limite);
        double ax = limitar((alvoVx - n.vx()) * 1.4, -1.4, 1.4);
        double az = limitar((alvoVz - n.vz()) * 1.4, -1.4, 1.4);
        double alvoVy = limitar((y - n.y()) * .8, -1.5, 4);
        double ay = limitar((alvoVy - n.vy()) * 1.7, -1.1, 1.8);
        if (m.quadro().tempestade()) {
            double fase = m.quadro().tempo() + .01 - 120;
            ax -= .18 + .12 * Math.sin(fase * .75);
            az -= .14 * Math.cos(fase * .48);
        }
        double fy = VOO.gravidade() * ESCALA + ay;
        double frente = Math.atan2(az, Math.hypot(ax, fy));
        double lateral = Math.atan2(ax, fy);
        frente = limitar(Math.toDegrees(frente), -35, 35);
        lateral = limitar(Math.toDegrees(lateral), -35, 35);
        // Planeja dentro do disco do joystick, depois converte atitude desejada em velocidade angular.
        double raio = Math.hypot(frente, lateral);
        if (raio > 35) { frente *= 35 / raio; lateral *= 35 / raio; }
        double comandoFrente = limitar(Math.IEEEremainder(frente - n.inclinacaoFrente(), 360) / (VOO.giroGrausPorSegundo() * .01), -1, 1);
        double comandoLateral = limitar(Math.IEEEremainder(lateral - n.inclinacaoLateral(), 360) / (VOO.giroGrausPorSegundo() * .01), -1, 1);
        double comandoRaio = Math.hypot(comandoFrente, comandoLateral);
        if (comandoRaio > 1) { comandoFrente /= comandoRaio; comandoLateral /= comandoRaio; }
        double proximaFrente = n.inclinacaoFrente() + comandoFrente * VOO.giroGrausPorSegundo() * .01;
        double proximaLateral = n.inclinacaoLateral() + comandoLateral * VOO.giroGrausPorSegundo() * .01;
        double duty = limitar(fy / ((VOO.empuxo() * ESCALA) * Math.cos(Math.toRadians(proximaFrente))
                * Math.cos(Math.toRadians(proximaLateral))), 0, 1);
        pulsos += duty;
        boolean motor = pulsos >= 1;
        if (motor) pulsos -= 1;
        m.atualizar(.01, new Entrada(comandoFrente, comandoLateral, motor ? 1 : 0, false));
    }

    private static double limitar(double n, double min, double max) { return Math.max(min, Math.min(max, n)); }
    private static Pouso plataforma(MissaoResgate3D m, String id) {
        return m.plataformas().stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
    }
}
