package br.edu.unifor.missaomarte.resgate3d;

import br.edu.unifor.missaomarte.pilotagem.ConfigDeVoo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Missão offline. As coordenadas são em metros, o tempo em segundos e o rumo em graus a partir de +Z. */
public final class MissaoResgate3D {
    public record Entrada(double avanco, double giro, double vertical, boolean freio) {
        public static final Entrada PARADA = new Entrada(0, 0, 0, false);

        public Entrada {
            avanco = eixo(avanco);
            giro = eixo(giro);
            vertical = Math.max(0, eixo(vertical));
        }

        private static double eixo(double valor) {
            return Double.isFinite(valor) ? Math.max(-1, Math.min(1, valor)) : 0;
        }
    }
    public enum Estado { EM_ANDAMENTO, VITORIA, DERROTA, ABORTADA }
    public record Nave(double x, double y, double z, double vx, double vy, double vz,
                       double rumo, boolean pousada, String plataformaId,
                       double inclinacaoFrente, double inclinacaoLateral, boolean motorLigado) {}
    public record Pouso(String id, String nome, double x, double y, double z, double raio, boolean base) {}
    public record Rocha(double x, double z, double raio, double altura) {}
    /** Arco retangular: largura externa/abertura em X, profundidade total em Z e alturas desde o chão. */
    public record Travessia(String nome, double x, double z, double meiaLargura, double meiaAbertura,
                            double profundidade, double alturaLivre, double altura) {}
    private record Bloco(double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {}
    private record Contato(double fracao, int eixo, double normal) {}
    public enum Situacao { ESPERANDO, EMBARCANDO, A_BORDO, ENTREGUE }
    public record Passageiro(String id, String nome, String plataformaId, Situacao situacao, double progresso) {}
    public record Quadro(Nave nave, Estado estado, double tempo, double combustivel, double casco,
                         int aBordo, int entregues, int total, double progressoEmbarque, String mensagem,
                         boolean avisoTempestade, boolean tempestade, List<Passageiro> passageiros, Pouso destino) {
        public Quadro {
            passageiros = Collections.unmodifiableList(new ArrayList<>(passageiros));
        }
    }

    private static final Pouso BASE = new Pouso("base", "Base de resgate", 0, 1, 0, 8, true);
    private static final List<Pouso> PLATAFORMAS = Collections.unmodifiableList(Arrays.asList(
            BASE, new Pouso("aurora", "Estação Aurora", -18, 2.5, 30, 6, false),
            new Pouso("canion", "Cânion", 20, 5, 62, 6, false),
            new Pouso("posto", "Posto avançado", -14, 8, 96, 6, false)));
    private static final List<Rocha> ROCHAS = Collections.unmodifiableList(Arrays.asList(
            new Rocha(-38, 15, 7, 12), new Rocha(-8, 18, 5, 11), new Rocha(13, 22, 6, 13),
            new Rocha(36, 44, 8, 17), new Rocha(-25, 48, 7, 13), new Rocha(-5, 59, 6, 15),
            new Rocha(2, 81, 7, 18), new Rocha(-36, 86, 8, 15), new Rocha(30, 94, 10, 20),
            new Rocha(-45, 116, 10, 18)));
    private static final List<Travessia> TRAVESSIAS = List.of(
            new Travessia("Arco do abrigo", 0, 43, 11, 8, 8, 12.5, 16));
    private static final List<Bloco> BLOCOS_TRAVESSIAS = blocosDasTravessias();
    private final List<Passageiro> passageiros = Arrays.asList(
            new Passageiro("maria", "Maria", "aurora", Situacao.ESPERANDO, 0),
            new Passageiro("rosa", "Rosa", "canion", Situacao.ESPERANDO, 0),
            new Passageiro("silva", "Silva", "posto", Situacao.ESPERANDO, 0));

    private static final ConfigDeVoo VOO = ConfigDeVoo.medio();
    private static final double ESCALA = 0.05;
    private static final double PES = 1.1;
    private static final double TOPO_NAVE = 3.3;
    private static final double RAIO_NAVE = 1.3;
    private static final double PASSO = 0.01;  // 100 Hz também nos quadros irregulares do Android
    private static final int DURACAO = 30_000;
    private static final int AVISO = 10_500;
    private static final int TEMPESTADE = 12_000;
    private static final int EMBARQUE = 300;
    private static final int CAPACIDADE = 2;
    private int passos, ultimoImpacto = -200, passosEmbarque, aBordo, entregues;
    private double resto;
    private Pouso pousadaEm = BASE;
    private double x, y = BASE.y() + PES, z;
    private double vx, vy, vz, rumo, inclinacaoFrente, inclinacaoLateral;
    private boolean motorLigado;
    private double combustivel = 100, casco = 100;
    private Estado estado = Estado.EM_ANDAMENTO;
    private String mensagem = "Decole e siga até a Estação Aurora.";

    public List<Pouso> plataformas() { return PLATAFORMAS; }
    public List<Rocha> rochas() { return ROCHAS; }
    public List<Travessia> travessias() { return TRAVESSIAS; }

    public void atualizar(double segundos, Entrada entrada) {
        if (!Double.isFinite(segundos) || segundos <= 0 || estado != Estado.EM_ANDAMENTO) return;
        resto += segundos;
        while (resto >= PASSO - 1e-10 && estado == Estado.EM_ANDAMENTO) {
            resto -= PASSO;
            passos++;
            avancar(entrada);
        }
    }

    private void avancar(Entrada entrada) {
        motorLigado = entrada.vertical() > 0 && combustivel > 0;
        if (pousadaEm != null && motorLigado) {
            interromperEmbarque();
            pousadaEm = null;
            y += ESCALA;
            mensagem = "Em voo";
        }
        if (pousadaEm == null) voar(entrada);
        if (pousadaEm != null) operarPlataforma();
        if (estado != Estado.EM_ANDAMENTO) return;
        if (casco == 0) encerrar(Estado.DERROTA, "Casco destruído.");
        else if (passos >= DURACAO) encerrar(Estado.DERROTA, "Tempo de resgate esgotado.");
    }

    private void voar(Entrada entrada) {
        double giroMaximo = VOO.giroGrausPorSegundo() * PASSO;
        inclinacaoFrente = Math.IEEEremainder(inclinacaoFrente + entrada.avanco() * giroMaximo, 360);
        inclinacaoLateral = Math.IEEEremainder(inclinacaoLateral + entrada.giro() * giroMaximo, 360);
        double frente = Math.toRadians(inclinacaoFrente), lateral = Math.toRadians(inclinacaoLateral);
        double ax = 0, ay = -VOO.gravidade() * ESCALA, az = 0;
        if (motorLigado) {
            double empuxo = VOO.empuxo() * ESCALA;
            ax += Math.sin(lateral) * Math.cos(frente) * empuxo;
            ay += Math.cos(lateral) * Math.cos(frente) * empuxo;
            az += Math.sin(frente) * empuxo;
            combustivel = Math.max(0, combustivel - VOO.consumoPorSegundo() * PASSO);
        }
        if (passos >= TEMPESTADE) {
            double fase = (passos - TEMPESTADE) * PASSO;
            double intensidade = abrigada() ? 0.2 : 1;
            ax += intensidade * (0.18 + 0.12 * Math.sin(fase * 0.75));
            az += intensidade * 0.14 * Math.cos(fase * 0.48);
        }
        double amortecimento = 1 - VOO.arrasto() * PASSO;
        vx = (vx + ax * PASSO) * amortecimento;
        vy = (vy + ay * PASSO) * amortecimento;
        vz = (vz + az * PASSO) * amortecimento;
        double xAnterior = x, yAnterior = y, zAnterior = z, pesAnteriores = y - PES;
        x += vx * PASSO;
        y += vy * PASSO;
        z += vz * PASSO;
        conterNosLimites();
        colidirTravessias(xAnterior, yAnterior, zAnterior);
        if (estado != Estado.EM_ANDAMENTO) return;
        for (Rocha rocha : ROCHAS) {
            if (y - PES <= rocha.altura() && Math.hypot(x - rocha.x(), z - rocha.z()) < rocha.raio() + 1.3) {
                if (pesAnteriores >= rocha.altura() - 1e-8 && vy < 0) {
                    destruirForaDaPlataforma(rocha.altura());
                    return;
                } else {
                    repelirLateral(rocha.x(), rocha.z(), rocha.raio() + 1.3);
                }
            }
        }
        // Na junção entre a rocha e a parede do vale, a normal da rocha pode apontar para fora.
        if (x < -55 || x > 55 || z < -30 || z > 120) {
            x = xAnterior;
            z = zAnterior;
            vx = vz = 0;
        }
        Pouso pad = plataformaAbaixo();
        if (pad != null && y - PES <= pad.y()) {
            if (pesAnteriores < pad.y() - 1e-8) {
                repelirLateral(pad.x(), pad.z(), pad.raio() + 0.01);
            } else if (Math.hypot(vx, vz) <= VOO.deslizeMaximo() * ESCALA
                    && -vy <= VOO.quedaMaxima() * ESCALA
                    && Math.toDegrees(Math.acos(Math.cos(frente) * Math.cos(lateral))) <= VOO.inclinacaoMaxima()) {
                y = pad.y() + PES;
                vx = vy = vz = 0;
                pousadaEm = pad;
                inclinacaoFrente = inclinacaoLateral = 0;
                motorLigado = false;
                mensagem = "Pouso confirmado em " + pad.nome() + ".";
            } else {
                destruirPouso(pad.y(), "Pouso brusco. Nave destruída.");
            }
        } else if (y <= PES && vy <= 0) {
            destruirForaDaPlataforma(0);
        }
    }

    private boolean abrigada() {
        for (Travessia t : TRAVESSIAS) {
            if (Math.abs(x - t.x()) <= t.meiaAbertura()
                    && Math.abs(z - t.z()) <= t.profundidade() / 2
                    && y + TOPO_NAVE <= t.alturaLivre()) return true;
        }
        return false;
    }

    private static List<Bloco> blocosDasTravessias() {
        List<Bloco> blocos = new ArrayList<>();
        for (Travessia t : TRAVESSIAS) {
            double frente = t.z() - t.profundidade() / 2;
            double fundo = t.z() + t.profundidade() / 2;
            blocos.add(new Bloco(t.x() - t.meiaLargura(), t.x() + t.meiaLargura(),
                    t.alturaLivre(), t.altura(), frente, fundo));
            blocos.add(new Bloco(t.x() - t.meiaLargura(), t.x() - t.meiaAbertura(),
                    0, t.altura(), frente, fundo));
            blocos.add(new Bloco(t.x() + t.meiaAbertura(), t.x() + t.meiaLargura(),
                    0, t.altura(), frente, fundo));
        }
        return List.copyOf(blocos);
    }

    private void colidirTravessias(double anteriorX, double anteriorY, double anteriorZ) {
        Contato primeiro = null;
        for (Bloco bloco : BLOCOS_TRAVESSIAS) {
            Contato contato = cruzarBloco(bloco, anteriorX, anteriorY, anteriorZ);
            if (contato != null && (primeiro == null || contato.fracao() < primeiro.fracao())) {
                primeiro = contato;
            }
        }
        if (primeiro == null) return;
        double fracao = primeiro.fracao();
        x = anteriorX + (x - anteriorX) * fracao;
        y = anteriorY + (y - anteriorY) * fracao;
        z = anteriorZ + (z - anteriorZ) * fracao;
        // Afasta um mínimo da face para que movimentos tangenciais não causem novos impactos.
        if (primeiro.eixo() == 1 && primeiro.normal() > 0) {
            destruirForaDaPlataforma(y - PES);
            return;
        }
        double afastamento = primeiro.normal() * 1e-7;
        switch (primeiro.eixo()) {
            case 0 -> { x += afastamento; vx = 0; }
            case 1 -> { y += afastamento; vy = 0; }
            case 2 -> { z += afastamento; vz = 0; }
            default -> throw new IllegalStateException("Eixo de colisão inválido");
        }
        impacto();
    }

    /** Varre todo o passo contra o bloco expandido pelo volume da nave, inclusive por baixo do teto. */
    private Contato cruzarBloco(Bloco bloco, double anteriorX, double anteriorY, double anteriorZ) {
        double[] origem = { anteriorX, anteriorY, anteriorZ };
        double[] movimento = { x - anteriorX, y - anteriorY, z - anteriorZ };
        double[] minimo = { bloco.minX() - RAIO_NAVE, bloco.minY() - TOPO_NAVE, bloco.minZ() - RAIO_NAVE };
        double[] maximo = { bloco.maxX() + RAIO_NAVE, bloco.maxY() + PES, bloco.maxZ() + RAIO_NAVE };
        double entrada = Double.NEGATIVE_INFINITY, saida = Double.POSITIVE_INFINITY;
        int eixoEntrada = -1;
        double normal = 0;
        for (int eixo = 0; eixo < 3; eixo++) {
            if (Math.abs(movimento[eixo]) < 1e-12) {
                if (origem[eixo] <= minimo[eixo] || origem[eixo] >= maximo[eixo]) return null;
                continue;
            }
            double a = (minimo[eixo] - origem[eixo]) / movimento[eixo];
            double b = (maximo[eixo] - origem[eixo]) / movimento[eixo];
            double perto = Math.min(a, b);
            if (perto > entrada) {
                entrada = perto;
                eixoEntrada = eixo;
                normal = movimento[eixo] > 0 ? -1 : 1;
            }
            saida = Math.min(saida, Math.max(a, b));
            if (entrada >= saida) return null;
        }
        return entrada >= 0 && entrada <= 1 && eixoEntrada >= 0
                ? new Contato(entrada, eixoEntrada, normal) : null;
    }

    private Pouso plataformaAbaixo() {
        for (Pouso pad : PLATAFORMAS) {
            if (Math.hypot(x - pad.x(), z - pad.z()) <= pad.raio()) return pad;
        }
        return null;
    }

    private void conterNosLimites() {
        if (x < -55 || x > 55) {
            x = limitar(x, -55, 55);
            vx = 0;
            impacto();
        }
        if (z < -30 || z > 120) {
            z = limitar(z, -30, 120);
            vz = 0;
            impacto();
        }
        if (y > 34) {
            y = 34;
            vy = 0;
        }
    }

    private static double limitar(double valor, double minimo, double maximo) {
        return Math.min(maximo, Math.max(minimo, valor));
    }

    private void repelirLateral(double cx, double cz, double raio) {
        double dx = x - cx, dz = z - cz, distancia = Math.hypot(dx, dz);
        double nx = distancia > 0 ? dx / distancia : 1;
        double nz = distancia > 0 ? dz / distancia : 0;
        x = cx + nx * raio;
        z = cz + nz * raio;
        double entrando = Math.min(0, vx * nx + vz * nz);
        vx -= entrando * nx;
        vz -= entrando * nz;
        impacto();
    }

    private void destruirForaDaPlataforma(double topo) {
        destruirPouso(topo, "Pouso fora da plataforma. Nave destruída.");
    }

    private void destruirPouso(double topo, String motivo) {
        y = topo + PES;
        vx = vy = vz = 0;
        motorLigado = false;
        casco = 0;
        encerrar(Estado.DERROTA, motivo);
    }

    private void impacto() {
        if (passos - ultimoImpacto < 120) return;
        ultimoImpacto = passos;
        casco = Math.max(0, casco - 15);
        mensagem = "Impacto! Verifique o casco.";
    }

    private void operarPlataforma() {
        if (pousadaEm.base()) {
            combustivel = Math.min(100, combustivel + VOO.reabastecimentoPorSegundo() * PASSO);
            if (aBordo > 0) {
                for (int i = 0; i < passageiros.size(); i++) {
                    if (passageiros.get(i).situacao() == Situacao.A_BORDO) {
                        mudarPassageiro(i, Situacao.ENTREGUE, 1);
                        entregues++;
                    }
                }
                aBordo = 0;
                mensagem = "Tripulação entregue na base.";
                if (entregues == passageiros.size()) encerrar(Estado.VITORIA, "Todos os sobreviventes estão na base!");
            }
            return;
        }
        if (aBordo == CAPACIDADE) {
            mensagem = "Cabine cheia. Retorne à base.";
            return;
        }
        for (int i = 0; i < passageiros.size(); i++) {
            Passageiro p = passageiros.get(i);
            if (!p.plataformaId().equals(pousadaEm.id())) continue;
            if (p.situacao() != Situacao.ESPERANDO && p.situacao() != Situacao.EMBARCANDO) continue;
            passosEmbarque++;
            if (passosEmbarque == EMBARQUE) {
                mudarPassageiro(i, Situacao.A_BORDO, 1);
                aBordo++;
                passosEmbarque = 0;
                mensagem = p.nome() + " a bordo.";
            } else {
                if (passosEmbarque == 1) mensagem = p.nome() + " está embarcando.";
                mudarPassageiro(i, Situacao.EMBARCANDO, (double) passosEmbarque / EMBARQUE);
            }
            return;
        }
    }

    private void mudarPassageiro(int indice, Situacao situacao, double progresso) {
        Passageiro p = passageiros.get(indice);
        passageiros.set(indice, new Passageiro(p.id(), p.nome(), p.plataformaId(), situacao, progresso));
    }

    private void interromperEmbarque() {
        if (passosEmbarque == 0) return;
        for (int i = 0; i < passageiros.size(); i++) {
            if (passageiros.get(i).situacao() == Situacao.EMBARCANDO) mudarPassageiro(i, Situacao.ESPERANDO, 0);
        }
        passosEmbarque = 0;
    }

    public void abortar() {
        if (estado == Estado.EM_ANDAMENTO) encerrar(Estado.ABORTADA, "Missão abortada.");
    }

    private void encerrar(Estado finalizacao, String motivo) {
        estado = finalizacao;
        mensagem = motivo;
    }

    private Pouso destino() {
        if (aBordo == CAPACIDADE) return BASE;
        for (Passageiro p : passageiros) {
            if (p.situacao() != Situacao.ESPERANDO && p.situacao() != Situacao.EMBARCANDO) continue;
            for (Pouso pad : PLATAFORMAS) {
                if (p.plataformaId().equals(pad.id())) return pad;
            }
        }
        return BASE;
    }

    public Quadro quadro() {
        Nave nave = new Nave(x, y, z, vx, vy, vz, rumo, pousadaEm != null,
                pousadaEm == null ? null : pousadaEm.id(), inclinacaoFrente, inclinacaoLateral, motorLigado);
        return new Quadro(nave, estado, passos * PASSO, combustivel, casco, aBordo, entregues, passageiros.size(),
                (double) passosEmbarque / EMBARQUE, mensagem, passos >= AVISO && passos < TEMPESTADE,
                passos >= TEMPESTADE, passageiros, destino());
    }
}
