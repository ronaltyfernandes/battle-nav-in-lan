package duelo.visao;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.modelo.Lado;
import duelo.nucleo.EstatisticasPartida;
import duelo.persistencia.RepositorioDados;
import duelo.rede.SessaoLan;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

public class TelaFimDeJogo {

    private final StackPane raiz;
    private final Button botaoNovaPartida;
    private final Label rotuloStatusLan;

    public TelaFimDeJogo(Lado vencedor, EstatisticasPartida estatisticas) {
        boolean venceu = vencedor == Lado.JOGADOR;
        SessaoLan sessao = SessaoLan.obterAtual();
        boolean modoLan = sessao != null;
        String nomeAdversario = ConfiguracoesPartida.obterInstancia().getNomeAdversario();

        Label cabecalhoDoc = ComponentesInterface.rotulo(
                modoLan ? "RELATÓRIO DE MISSÃO - LAN" : "RELATÓRIO DE MISSÃO",
                11, FontWeight.BOLD, "subtitulo-guerra");
        Region espacoCabecalho = new Region();
        HBox.setHgrow(espacoCabecalho, Priority.ALWAYS);
        Label selo = ComponentesInterface.rotulo(
                venceu ? "CONFIRMADO" : "BAIXA", 11, FontWeight.BOLD,
                venceu ? "selo-confirmado" : "selo-confidencial");
        HBox topoRelatorio = new HBox(cabecalhoDoc, espacoCabecalho, selo);
        topoRelatorio.setAlignment(Pos.CENTER_LEFT);
        topoRelatorio.setMaxWidth(Double.MAX_VALUE);

        Label titulo = ComponentesInterface.rotulo(venceu ? "MISSÃO CUMPRIDA" : "CAÇA ABATIDO", 30, FontWeight.BOLD,
                venceu ? "vitoria" : "derrota");
        String textoSubtitulo = modoLan
                ? (venceu ? "CAÇA DE " + nomeAdversario + " ABATIDO" : "ABATIDO POR " + nomeAdversario)
                : (venceu ? "AERONAVE HOSTIL ABATIDA" : "SUA AERONAVE FOI ABATIDA");
        Label subtitulo = ComponentesInterface.rotulo(
                textoSubtitulo, 12, FontWeight.BOLD, venceu ? "subtitulo-vitoria" : "subtitulo-derrota");

        int segundos = (int) estatisticas.getDuracao();
        VBox caixaEstatisticas = new VBox(6,
                ComponentesInterface.linhaInformacao("TEMPO DE VOO", String.format("%d:%02d", segundos / 60, segundos % 60)),
                ComponentesInterface.linhaInformacao("BLINDAGEM RESTANTE",
                        estatisticas.getVidaRestanteJogador() + "/" + ConfiguracaoJogo.VIDA_MAXIMA),
                ComponentesInterface.linhaInformacao("MUNIÇÃO DISPARADA", estatisticas.getDisparos(Lado.JOGADOR)
                        + " (" + estatisticas.getDisparosCarregados(Lado.JOGADOR) + " mísseis)"),
                ComponentesInterface.linhaInformacao("DISPAROS HOSTIS", String.valueOf(estatisticas.getDisparos(Lado.INIMIGO))));

        botaoNovaPartida = ComponentesInterface.botaoPrincipal(
                modoLan ? "SOLICITAR REVANCHE" : "NOVA MISSÃO",
                () -> {
                    if (modoLan) {
                        SessaoLan atual = SessaoLan.obterAtual();
                        if (atual != null) {
                            atual.solicitarRevanche();
                        }
                    } else {
                        GerenciadorTelas.obterInstancia().iniciarPartida();
                    }
                });
        Button botaoMenu = ComponentesInterface.botaoSecundario(
                modoLan ? "ENCERRAR SALA (BASE)" : "BASE (MENU)",
                () -> GerenciadorTelas.obterInstancia().mostrarMenu());
        rotuloStatusLan = ComponentesInterface.rotulo("", 11, FontWeight.BOLD, "etiqueta-operacao");
        rotuloStatusLan.setVisible(modoLan);
        rotuloStatusLan.setManaged(modoLan);
        Label dica = ComponentesInterface.rotulo(
                modoLan ? "ENTER solicita revanche  |  ESC encerra conexão"
                        : "ENTER inicia nova missão  |  ESC retorna à base",
                11, FontWeight.NORMAL, "dica-guerra");

        VBox painel = ComponentesInterface.painelGuerra(490, venceu ? "painel-guerra-vitoria" : "painel-guerra-derrota");
        painel.getChildren().addAll(
                topoRelatorio,
                ComponentesInterface.faixaAlerta(426, 4),
                titulo, subtitulo,
                ComponentesInterface.espacador(2),
                caixaEstatisticas,
                rotuloStatusLan,
                ComponentesInterface.espacador(2),
                botaoNovaPartida, botaoMenu, dica);

        if (modoLan) {
            sessao.definirOuvinteTelaFim(this::atualizarEstadoLan);
            atualizarEstadoLan();
        }

        String erroPersistencia = RepositorioDados.obterInstancia().getUltimoErro();
        if (erroPersistencia != null) {
            Label avisoErro = ComponentesInterface.rotulo(erroPersistencia, 11, FontWeight.BOLD, "subtitulo-derrota");
            avisoErro.setWrapText(true);
            avisoErro.setMaxWidth(440);
            painel.getChildren().add(avisoErro);
        }

        raiz = new StackPane(
                ComponentesInterface.fundoComando(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA),
                painel);
        raiz.getStyleClass().add("tela");
        raiz.setPrefSize(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA);
        Platform.runLater(botaoNovaPartida::requestFocus);
    }

    private void atualizarEstadoLan() {
        SessaoLan sessao = SessaoLan.obterAtual();
        if (sessao == null || !sessao.estaConectada()) {
            botaoNovaPartida.setDisable(true);
            botaoNovaPartida.setText("CONEXÃO ENCERRADA");
            rotuloStatusLan.setText(sessao != null ? sessao.getMotivoQueda() : "Adversário desconectado.");
            return;
        }
        if (sessao.isRevancheLocal()) {
            botaoNovaPartida.setDisable(true);
            botaoNovaPartida.setText("AGUARDANDO ADVERSÁRIO...");
            rotuloStatusLan.setText("Pedido de revanche enviado. Aguardando confirmação...");
        } else if (sessao.isRevancheRemota()) {
            botaoNovaPartida.setDisable(false);
            botaoNovaPartida.setText("ACEITAR REVANCHE");
            rotuloStatusLan.setText("O adversário quer revanche! Clique para iniciar.");
        } else {
            botaoNovaPartida.setDisable(false);
            botaoNovaPartida.setText("SOLICITAR REVANCHE");
            rotuloStatusLan.setText("Sessão LAN ativa (" + sessao.getPingMs() + " ms).");
        }
    }

    public Parent getRaiz() {
        return raiz;
    }
}
