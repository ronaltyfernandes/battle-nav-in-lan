package duelo.visao;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.persistencia.RegistroPartida;
import duelo.persistencia.RepositorioDados;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

import java.util.List;

public class TelaHistorico {

    private final StackPane raiz;
    private final VBox resumoBox = new VBox(5);
    private final VBox listaRegistros = new VBox(5);
    private final Label rotuloStatus = ComponentesInterface.rotulo("", 11, FontWeight.BOLD, "subtitulo-guerra");

    public TelaHistorico() {
        Label titulo = ComponentesInterface.rotulo("REGISTRO DE MISSÕES", 24, FontWeight.BOLD, "cabecalho-guerra");
        Label subtitulo = ComponentesInterface.rotulo("HISTÓRICO E ESTATÍSTICAS PERSISTIDAS", 11, FontWeight.BOLD, "etiqueta-operacao");

        ScrollPane rolagem = new ScrollPane(listaRegistros);
        rolagem.setFitToWidth(true);
        rolagem.setPrefHeight(220);
        rolagem.setMaxHeight(220);
        rolagem.getStyleClass().add("painel-interno");
        rolagem.setStyle("-fx-background: #141913; -fx-background-color: #141913;");
        listaRegistros.setPadding(new Insets(8));

        rotuloStatus.setWrapText(true);
        rotuloStatus.setMaxWidth(520);
        rotuloStatus.setAlignment(Pos.CENTER);

        Button botaoLimpar = ComponentesInterface.botaoSecundario("LIMPAR HISTÓRICO", this::limparHistorico);
        Button botaoVoltar = ComponentesInterface.botaoPrincipal("RETORNAR À BASE",
                () -> GerenciadorTelas.obterInstancia().mostrarMenu());

        HBox botoes = new HBox(10, botaoLimpar, botaoVoltar);
        botoes.setAlignment(Pos.CENTER);

        Label dica = ComponentesInterface.rotulo("Pressione ESC ou ENTER para voltar", 11, FontWeight.NORMAL, "dica-guerra");

        VBox painel = ComponentesInterface.painelGuerra(580);
        painel.getChildren().addAll(
                ComponentesInterface.faixaAlerta(516, 5),
                titulo,
                subtitulo,
                ComponentesInterface.espacador(2),
                resumoBox,
                ComponentesInterface.rotulo("ÚLTIMAS OPERAÇÕES", 11, FontWeight.BOLD, "rotulo-secao"),
                rolagem,
                rotuloStatus,
                botoes,
                dica);

        raiz = new StackPane(
                ComponentesInterface.fundoComando(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA),
                painel);
        raiz.getStyleClass().add("tela");
        raiz.setPrefSize(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA);

        atualizarDados(null);
        Platform.runLater(botaoVoltar::requestFocus);
    }

    private void atualizarDados(String mensagemConfirmacao) {
        RepositorioDados repo = RepositorioDados.obterInstancia();
        List<RegistroPartida> registros = repo.carregarHistorico();

        int total = registros.size();
        int vitorias = 0;
        int melhorTempoVitoria = -1;
        for (RegistroPartida reg : registros) {
            if (reg.isVitoria()) {
                vitorias++;
                if (melhorTempoVitoria < 0 || reg.getDuracaoSegundos() < melhorTempoVitoria) {
                    melhorTempoVitoria = reg.getDuracaoSegundos();
                }
            }
        }
        int derrotas = total - vitorias;
        int taxaVitoria = total > 0 ? (int) Math.round((vitorias * 100.0) / total) : 0;
        String textoMelhorTempo = melhorTempoVitoria >= 0
                ? String.format("%d:%02d", melhorTempoVitoria / 60, melhorTempoVitoria % 60)
                : "--:--";

        resumoBox.getChildren().setAll(
                ComponentesInterface.linhaInformacao("MISSÕES CONCLUÍDAS",
                        total + " (" + vitorias + "V / " + derrotas + "D)"),
                ComponentesInterface.linhaInformacao("TAXA DE SUCESSO", taxaVitoria + "%"),
                ComponentesInterface.linhaInformacao("VITÓRIA MAIS RÁPIDA", textoMelhorTempo));

        listaRegistros.getChildren().clear();
        if (registros.isEmpty()) {
            Label vazio = ComponentesInterface.rotulo("Nenhuma missão registrada até o momento.", 11,
                    FontWeight.NORMAL, "dica-guerra");
            vazio.setPadding(new Insets(12, 4, 12, 4));
            listaRegistros.getChildren().add(vazio);
        } else {
            for (RegistroPartida reg : registros) {
                listaRegistros.getChildren().add(criarLinhaRegistro(reg));
            }
        }

        String erro = repo.getUltimoErro();
        if (erro != null) {
            atualizarMensagemStatus(erro, true);
        } else if (mensagemConfirmacao != null) {
            atualizarMensagemStatus(mensagemConfirmacao, false);
        } else {
            rotuloStatus.setVisible(false);
            rotuloStatus.setManaged(false);
        }
    }

    private HBox criarLinhaRegistro(RegistroPartida reg) {
        String resultado = reg.isVitoria() ? "VITÓRIA" : "BAIXA";
        String estiloResultado = reg.isVitoria() ? "subtitulo-vitoria" : "subtitulo-derrota";
        int seg = reg.getDuracaoSegundos();
        String duracao = String.format("%d:%02d", seg / 60, seg % 60);

        Label seloResultado = ComponentesInterface.rotulo(resultado, 11, FontWeight.BOLD, estiloResultado);
        Label detalhes = ComponentesInterface.rotulo(
                String.format("%s | %s (%s) | %s vs %s (%s)",
                        reg.getDataHora(),
                        reg.getModo(),
                        reg.getFase().getRotulo().toUpperCase(),
                        reg.getModeloJogador().getNome(),
                        reg.getModeloInimigo().getNome(),
                        reg.getAdversario()),
                10, FontWeight.NORMAL, "dica-guerra");
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        Label tempo = ComponentesInterface.rotulo(duracao, 11, FontWeight.BOLD, "valor-info");

        HBox linha = new HBox(8, seloResultado, detalhes, espaco, tempo);
        linha.setAlignment(Pos.CENTER_LEFT);
        linha.setPadding(new Insets(4, 6, 4, 6));
        linha.setStyle("-fx-border-color: #2c3828; -fx-border-width: 0 0 1 0;");
        return linha;
    }

    private void limparHistorico() {
        RepositorioDados repo = RepositorioDados.obterInstancia();
        if (repo.limparHistorico()) {
            atualizarDados("Histórico de missões limpo com sucesso.");
        } else {
            atualizarDados(null);
        }
    }

    private void atualizarMensagemStatus(String texto, boolean erro) {
        rotuloStatus.setText(texto);
        rotuloStatus.getStyleClass().removeAll("subtitulo-derrota", "subtitulo-vitoria");
        rotuloStatus.getStyleClass().add(erro ? "subtitulo-derrota" : "subtitulo-vitoria");
        rotuloStatus.setVisible(true);
        rotuloStatus.setManaged(true);
    }

    public Parent getRaiz() {
        return raiz;
    }
}
