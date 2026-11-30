package br.edu.unifor.missaomarte.grafico.apresentacao;

import br.edu.unifor.missaomarte.aplicacao.ServicoRanking;
import br.edu.unifor.missaomarte.grafico.online.HordaAtual;
import br.edu.unifor.missaomarte.grafico.online.ServidorDoJogo;
import br.edu.unifor.missaomarte.grafico.online.Sessao;
import com.badlogic.gdx.Input.Keys;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Ações do menu e estado da solicitação de entrada na Horda. */
public final class ControladorDoMenu {

    public enum Acao { NENHUMA, NOVA_PARTIDA, RANKING, SAIR, HISTORICO, TROCAR_PILOTO, HANGAR, HORDA, RESGATE_3D }

    public static final String PERGUNTA_APAGAR = "Você realmente deseja limpar o histórico de ranking? (S/N)";
    public static final String CONVITE_PARA_ENTRAR = "Entre com uma conta para jogar a Horda";

    private final ServicoRanking servicoRanking;
    private final FaixaDaHorda faixa;
    private final BooleanSupplier conectado;
    private HordaAtual aguardandoBilhete;
    private boolean confirmandoApagar;
    private String mensagem = "";

    public ControladorDoMenu(ServicoRanking servicoRanking) {
        this(servicoRanking, ServidorDoJogo.DESLIGADO, () -> false);
    }

    public ControladorDoMenu(ServicoRanking servicoRanking, ServidorDoJogo servidor, BooleanSupplier conectado) {
        this(servicoRanking, servidor, conectado, () -> System.nanoTime() / 1_000_000);
    }

    ControladorDoMenu(ServicoRanking servicoRanking, ServidorDoJogo servidor, BooleanSupplier conectado,
                      LongSupplier relogio) {
        this(servicoRanking, new FaixaDaHorda(servidor, relogio), conectado);
    }

    public ControladorDoMenu(ServicoRanking servicoRanking, FaixaDaHorda faixa, BooleanSupplier conectado) {
        this.servicoRanking = servicoRanking;
        this.conectado = conectado;
        this.faixa = faixa;
    }

    public void atualizarHorda() { faixa.atualizar(); }
    public List<String> faixaDaHorda() { return faixa.linhas(); }
    public HordaAtual hordaAtual() { return aguardandoBilhete; }

    public void falhaAoIniciarHorda(String motivo) {
        aguardandoBilhete = null;
        mensagem = motivo;
    }

    public Acao teclaPressionada(int tecla) {
        if (confirmandoApagar) {
            confirmandoApagar = false;
            mensagem = tecla == Keys.S ? apagarRanking() : "Operação cancelada.";
            return Acao.NENHUMA;
        }
        switch (tecla) {
            case Keys.NUM_0:
            case Keys.NUMPAD_0:
                mensagem = "";
                return Acao.RESGATE_3D;
            case Keys.H:
                HordaAtual disponivel = faixa.disponivel();
                if (!conectado.getAsBoolean()) {
                    mensagem = CONVITE_PARA_ENTRAR;
                } else if (disponivel == null) {
                    mensagem = "A horda está indisponível no momento.";
                } else if (aguardandoBilhete == null) {
                    aguardandoBilhete = disponivel;
                    mensagem = "Solicitando bilhete da horda...";
                    return Acao.HORDA;
                }
                return Acao.NENHUMA;
            case Keys.NUM_1:
            case Keys.NUMPAD_1:
                mensagem = "";
                return Acao.NOVA_PARTIDA;
            case Keys.NUM_2:
            case Keys.NUMPAD_2:
                mensagem = "";
                return Acao.RANKING;
            case Keys.NUM_3:
            case Keys.NUMPAD_3:
                confirmandoApagar = true;
                mensagem = PERGUNTA_APAGAR;
                return Acao.NENHUMA;
            case Keys.NUM_4:
            case Keys.NUMPAD_4:
                return Acao.SAIR;
            case Keys.NUM_5:              // Fase 5: histórico no servidor
            case Keys.NUMPAD_5:
                mensagem = "";
                return Acao.HISTORICO;
            case Keys.NUM_6:              // Fase 5: entrar com outra conta ou como convidado
            case Keys.NUMPAD_6:
                mensagem = "";
                return Acao.TROCAR_PILOTO;
            case Keys.NUM_7:
            case Keys.NUMPAD_7:
                mensagem = "";
                return Acao.HANGAR;
            default:
                mensagem = "Opção inválida. Tente novamente.";
                return Acao.NENHUMA;
        }
    }

    public static Optional<String> textoDoSaldo(Optional<Sessao> sessao, Integer saldo) {
        return sessao.map(piloto -> "Moedas: " + (saldo == null ? "—" : saldo));
    }

    private String apagarRanking() {
        try {
            servicoRanking.apagar();
            return "Ranking resetado com sucesso!";
        } catch (IOException e) {
            return "Erro ao resetar ranking: " + e.getMessage();
        }
    }

    public boolean isConfirmandoApagar() {
        return confirmandoApagar;
    }

    /** Resposta à última tecla ("Opção inválida...", "Ranking resetado..."), ou vazio. */
    public String getMensagem() {
        return mensagem;
    }
}
