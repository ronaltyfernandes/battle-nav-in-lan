package duelo.visao;

import duelo.configuracao.ConfiguracaoJogo;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

public class TelaControles {

    private final StackPane raiz;

    public TelaControles() {
        Label titulo = ComponentesInterface.rotulo("MANUAL DE VOO", 26, FontWeight.BOLD, "cabecalho-guerra");
        Label subtitulo = ComponentesInterface.rotulo("COMANDOS E REGRAS DA OPERAÇÃO", 12, FontWeight.BOLD, "etiqueta-operacao");

        VBox controles = new VBox(6,
                ComponentesInterface.linhaInformacao("PILOTAR CAÇA", "W A S D  ou  SETAS"),
                ComponentesInterface.linhaInformacao("MIRAR", "MOUSE  ou  Q / E"),
                ComponentesInterface.linhaInformacao("METRALHADORA (BALA)", "CLIQUE  ou  ESPAÇO"),
                ComponentesInterface.linhaInformacao("MÍSSIL CARREGADO",
                        String.format("SEGURAR ATÉ %.1fs (x%d a x%d)",
                                ConfiguracaoJogo.TEMPO_CARGA_MAXIMA,
                                ConfiguracaoJogo.DANO_CARREGADO_MINIMO,
                                ConfiguracaoJogo.DANO_CARREGADO_MAXIMO)),
                ComponentesInterface.linhaInformacao("PODER DA CLASSE", "SHIFT  ou  CLIQUE DIREITO"),
                ComponentesInterface.linhaInformacao("PAUSAR / RETOMAR", "P  ou  ESC"),
                ComponentesInterface.linhaInformacao("SOM LIGADO / DESLIGADO", "M"));

        Label tituloRegras = ComponentesInterface.rotulo("REGRAS DO COMBATE POR RADAR", 12, FontWeight.BOLD, "etiqueta-operacao");
        VBox.setMargin(tituloRegras, new Insets(4, 0, 0, 0));

        VBox regras = new VBox(4,
                criarRegra("O caça hostil e seus disparos ficam ocultos na névoa de guerra: os tiros só aparecem ao cruzar a linha central."),
                criarRegra("Cada caça tem " + ConfiguracaoJogo.VIDA_MAXIMA + " de blindagem. Acertar trava o alvo no radar por um instante."),
                criarRegra("Balas normais percorrem apenas 60% do mapa antes de sumirem; mísseis carregados atravessam toda a arena."),
                criarRegra(String.format("Míssil acumula energia (%.0f a %.0f): quanto mais energia, maior o míssil e o dano (até %d).",
                        ConfiguracaoJogo.CUSTO_CARREGADO_MINIMO,
                        ConfiguracaoJogo.CUSTO_CARREGADO_MAXIMO,
                        ConfiguracaoJogo.DANO_CARREGADO_MAXIMO)),
                criarRegra("Todo projétil tem vida e colide com tiros adversários: várias balas reduzem ou derrubam um míssil."),
                criarRegra("Classes: INTERCEPTORA (E1105, J39RE, J35RP) solta FLARES que absorvem projéteis; ASSALTO (A21RV3, DB5, E128) lança CLUSTER que se divide em leque. Recarga de "
                        + (int) ConfiguracaoJogo.RECARGA_HABILIDADE + "s."),
                criarRegra(String.format("Energia do lançador (máx. %.0f) recarrega após %.1fs; se zerar, trava até recarregar.",
                        ConfiguracaoJogo.ENERGIA_MAXIMA, ConfiguracaoJogo.ATRASO_RECARGA)));
        regras.setAlignment(Pos.CENTER_LEFT);

        Button botaoVoltar = ComponentesInterface.botaoSecundario("RETORNAR À BASE",
                () -> GerenciadorTelas.obterInstancia().mostrarMenu());
        Label dica = ComponentesInterface.rotulo("Pressione ESC ou ENTER para voltar", 11, FontWeight.NORMAL, "dica-guerra");

        VBox painel = ComponentesInterface.painelGuerra(560);
        painel.getChildren().addAll(
                ComponentesInterface.faixaAlerta(496, 5),
                titulo, subtitulo,
                ComponentesInterface.espacador(2),
                controles, tituloRegras, regras,
                ComponentesInterface.espacador(2),
                botaoVoltar, dica);

        raiz = new StackPane(
                ComponentesInterface.fundoComando(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA),
                painel);
        raiz.getStyleClass().add("tela");
        raiz.setPrefSize(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA);
        Platform.runLater(botaoVoltar::requestFocus);
    }

    private Label criarRegra(String texto) {
        Label etiqueta = ComponentesInterface.rotulo("• " + texto, 12, FontWeight.NORMAL, "texto-corpo");
        etiqueta.setWrapText(true);
        return etiqueta;
    }

    public Parent getRaiz() {
        return raiz;
    }
}
