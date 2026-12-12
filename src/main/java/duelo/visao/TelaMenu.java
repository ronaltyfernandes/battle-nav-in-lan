package duelo.visao;

import duelo.audio.GerenciadorAudio;
import duelo.audio.Som;
import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.Dificuldade;
import duelo.configuracao.Fase;
import duelo.configuracao.ModeloNave;
import duelo.modelo.ClasseNave;
import duelo.persistencia.RepositorioDados;
import duelo.rede.SessaoLan;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.util.EnumMap;
import java.util.Map;

public class TelaMenu {

    private final StackPane raiz;

    public TelaMenu() {
        // Barra superior
        Label setor = ComponentesInterface.rotulo("SETOR AÉREO 04-BRAVO", 11, FontWeight.BOLD, "dica-guerra");
        Region espacoTopo = new Region();
        HBox.setHgrow(espacoTopo, Priority.ALWAYS);
        Label selo = ComponentesInterface.rotulo("CONFIDENCIAL", 11, FontWeight.BOLD, "selo-confidencial");
        HBox barraTopo = new HBox(setor, espacoTopo, selo);
        barraTopo.setAlignment(Pos.CENTER_LEFT);
        barraTopo.setPadding(new Insets(12, 22, 8, 22));
        barraTopo.getStyleClass().add("barra-topo-menu");

        // Conteúdo central
        Label operacao = ComponentesInterface.rotulo("O P E R A Ç Ã O   A É R E A", 12, FontWeight.BOLD, "etiqueta-operacao");
        Label titulo = ComponentesInterface.rotulo("DUELO OCULTO", 40, FontWeight.BOLD, "titulo-guerra");
        Label subtitulo = ComponentesInterface.rotulo("COMBATE TÁTICO POR RADAR", 12, FontWeight.BOLD, "subtitulo-guerra");

        Button botaoJogar = ComponentesInterface.botaoPrincipal("INICIAR MISSÃO", () -> {
            SessaoLan.encerrarAtual("Iniciando missão solo.");
            GerenciadorTelas.obterInstancia().iniciarPartida();
        });
        botaoJogar.setMaxWidth(320);

        Button botaoOnline = ComponentesInterface.botaoSecundario("OPERAR EM REDE (LAN)",
                () -> GerenciadorTelas.obterInstancia().mostrarLobbyLan());
        botaoOnline.setMaxWidth(320);
        StackPane envoltorioOnline = new StackPane(botaoOnline);
        envoltorioOnline.setMaxWidth(320);
        Tooltip.install(envoltorioOnline, new Tooltip("Criar ou entrar em uma partida multiplayer 1v1 na rede local (LAN)."));

        Button botaoSair = ComponentesInterface.botaoSecundario("ENCERRAR", Platform::exit);
        botaoSair.setMaxWidth(320);

        HBox seletoresPartida = new HBox(24, criarSeletorDificuldade(), criarSeletorFase());
        seletoresPartida.setAlignment(Pos.CENTER);

        VBox centro = new VBox(9,
                operacao,
                titulo,
                ComponentesInterface.faixaAlerta(210, 5),
                subtitulo,
                ComponentesInterface.espacador(6),
                botaoJogar,
                envoltorioOnline,
                criarSeletorNave(),
                seletoresPartida,
                ComponentesInterface.espacador(2),
                botaoSair);
        centro.setAlignment(Pos.CENTER);
        centro.setPadding(new Insets(8, 20, 8, 20));

        // Barra inferior com atalhos
        Label dicaManual = ComponentesInterface.rotulo("[F1] MANUAL DE VOO", 11, FontWeight.BOLD, "dica-guerra");
        dicaManual.setCursor(Cursor.HAND);
        dicaManual.setOnMouseClicked(evento -> GerenciadorTelas.obterInstancia().mostrarControles());
        Label dicaHistorico = ComponentesInterface.rotulo("[H] HISTÓRICO", 11, FontWeight.BOLD, "dica-guerra");
        dicaHistorico.setCursor(Cursor.HAND);
        dicaHistorico.setOnMouseClicked(evento -> GerenciadorTelas.obterInstancia().mostrarHistorico());
        Region espacoRodape = new Region();
        HBox.setHgrow(espacoRodape, Priority.ALWAYS);
        Label dicaDecolar = ComponentesInterface.rotulo("[ENTER] DECOLAR", 11, FontWeight.BOLD, "dica-guerra");

        GerenciadorAudio audio = GerenciadorAudio.obterInstancia();
        Label dicaSom = ComponentesInterface.rotulo("", 11, FontWeight.BOLD, "dica-guerra");
        dicaSom.textProperty().bind(Bindings.when(audio.mudoProperty())
                .then("[M] SOM: DESLIGADO")
                .otherwise("[M] SOM: LIGADO"));
        dicaSom.setCursor(Cursor.HAND);
        dicaSom.setOnMouseClicked(evento -> audio.alternarMudo());
        Region espacoRodapeDireita = new Region();
        HBox.setHgrow(espacoRodapeDireita, Priority.ALWAYS);

        HBox barraRodape = new HBox(14, dicaManual, dicaHistorico, espacoRodape, dicaSom, espacoRodapeDireita, dicaDecolar);
        barraRodape.setAlignment(Pos.CENTER_LEFT);
        barraRodape.setPadding(new Insets(8, 22, 12, 22));
        barraRodape.getStyleClass().add("barra-rodape-menu");

        String erroPersistencia = RepositorioDados.obterInstancia().getUltimoErro();
        if (erroPersistencia != null) {
            Label avisoErro = ComponentesInterface.rotulo(erroPersistencia, 11, FontWeight.BOLD, "subtitulo-derrota");
            avisoErro.setWrapText(true);
            avisoErro.setMaxWidth(560);
            avisoErro.setAlignment(Pos.CENTER);
            centro.getChildren().add(avisoErro);
        }

        BorderPane layout = new BorderPane();
        layout.setTop(barraTopo);
        layout.setCenter(centro);
        layout.setBottom(barraRodape);

        raiz = new StackPane(
                ComponentesInterface.fundoComando(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA),
                layout);
        raiz.getStyleClass().add("tela");
        raiz.setPrefSize(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA);
        Platform.runLater(botaoJogar::requestFocus);
    }

    private VBox criarSeletorNave() {
        Label rotulo = ComponentesInterface.rotulo("HANGAR - ESCOLHA SUA AERONAVE", 11, FontWeight.BOLD, "rotulo-secao");
        ToggleGroup grupo = new ToggleGroup();
        HBox opcoes = new HBox(8);
        opcoes.setAlignment(Pos.CENTER);
        ConfiguracoesPartida configuracoes = ConfiguracoesPartida.obterInstancia();
        Map<ModeloNave, ImageView> miniaturas = new EnumMap<>(ModeloNave.class);

        for (ModeloNave modelo : ModeloNave.values()) {
            ImageView miniatura = new ImageView(DesenhoNave.obterQuadroAnimado(modelo, 0, 0, 0));
            miniatura.setFitWidth(38);
            miniatura.setFitHeight(38);
            miniatura.setPreserveRatio(true);
            miniatura.setSmooth(false);
            miniaturas.put(modelo, miniatura);

            ToggleButton botao = new ToggleButton(modelo.getNome(), miniatura);
            botao.setContentDisplay(ContentDisplay.TOP);
            botao.setGraphicTextGap(4);
            botao.setFont(ComponentesInterface.fonteMono(10, FontWeight.BOLD));
            botao.getStyleClass().add("botao-nave");
            botao.setToggleGroup(grupo);
            botao.setUserData(modelo);
            botao.setTooltip(new Tooltip(modelo.getNome() + " - CLASSE " + modelo.getClasse().getRotulo()
                    + " (" + modelo.getClasse().getHabilidade() + ")"));
            botao.setSelected(modelo == configuracoes.getModeloJogador());
            opcoes.getChildren().add(botao);
        }

        Label descricaoClasse = ComponentesInterface.rotulo("", 10, FontWeight.NORMAL, "dica-guerra");
        descricaoClasse.setWrapText(true);
        descricaoClasse.setMaxWidth(520);
        descricaoClasse.setAlignment(Pos.CENTER);
        descricaoClasse.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        Runnable atualizarDescricao = () -> {
            ClasseNave classe = configuracoes.getModeloJogador().getClasse();
            descricaoClasse.setText("CLASSE " + classe.getRotulo() + " - PODER: " + classe.getHabilidade()
                    + " (SHIFT / clique direito)\n" + classe.getDescricao());
        };
        atualizarDescricao.run();

        grupo.selectedToggleProperty().addListener((observavel, anterior, selecionado) -> {
            if (selecionado == null) {
                anterior.setSelected(true);
            } else {
                configuracoes.setModeloJogador((ModeloNave) selecionado.getUserData());
                GerenciadorAudio.obterInstancia().tocar(Som.SELECAO);
                atualizarDescricao.run();
            }
        });

        VBox caixa = new VBox(5, rotulo, opcoes, descricaoClasse);
        caixa.setAlignment(Pos.CENTER);
        VBox.setMargin(caixa, new Insets(4, 0, 2, 0));

        // Anima as miniaturas no hangar (turbinas/luzes em todos e manobra demonstrativa no caça selecionado)
        double[] tempoMenu = {0};
        Timeline animacaoHangar = new Timeline(new KeyFrame(Duration.millis(80), ev -> {
            tempoMenu[0] += 0.08;
            double t = tempoMenu[0];
            ModeloNave escolhido = configuracoes.getModeloJogador();
            for (Map.Entry<ModeloNave, ImageView> entry : miniaturas.entrySet()) {
                ModeloNave m = entry.getKey();
                double inc = (m == escolhido) ? Math.sin(t * 2.2) * 0.95 : 0;
                double prop = (m == escolhido && Math.cos(t * 1.4) > 0.35) ? 0.8 : 0;
                entry.getValue().setImage(DesenhoNave.obterQuadroAnimado(m, inc, prop, t));
            }
        }));
        animacaoHangar.setCycleCount(Animation.INDEFINITE);
        caixa.sceneProperty().addListener((obs, cenaAntiga, cenaNova) -> {
            if (cenaNova != null) {
                animacaoHangar.play();
            } else {
                animacaoHangar.stop();
            }
        });

        return caixa;
    }

    private VBox criarSeletorDificuldade() {
        Label rotulo = ComponentesInterface.rotulo("NÍVEL DO INIMIGO (IA)", 11, FontWeight.BOLD, "rotulo-secao");
        ToggleGroup grupo = new ToggleGroup();
        HBox opcoes = new HBox(6);
        opcoes.setAlignment(Pos.CENTER);
        ConfiguracoesPartida configuracoes = ConfiguracoesPartida.obterInstancia();

        for (Dificuldade dificuldade : Dificuldade.values()) {
            ToggleButton botao = new ToggleButton(dificuldade.getRotulo().toUpperCase());
            botao.setFont(ComponentesInterface.fonteMono(11, FontWeight.BOLD));
            botao.getStyleClass().add("botao-opcao");
            botao.setToggleGroup(grupo);
            botao.setUserData(dificuldade);
            botao.setSelected(dificuldade == configuracoes.getDificuldade());
            opcoes.getChildren().add(botao);
        }
        grupo.selectedToggleProperty().addListener((observavel, anterior, selecionado) -> {
            if (selecionado == null) {
                anterior.setSelected(true);
            } else {
                configuracoes.setDificuldade((Dificuldade) selecionado.getUserData());
                GerenciadorAudio.obterInstancia().tocar(Som.SELECAO);
            }
        });

        VBox caixa = new VBox(5, rotulo, opcoes);
        caixa.setAlignment(Pos.CENTER);
        return caixa;
    }

    private VBox criarSeletorFase() {
        Label rotulo = ComponentesInterface.rotulo("CENÁRIO DE COMBATE", 11, FontWeight.BOLD, "rotulo-secao");
        ToggleGroup grupo = new ToggleGroup();
        HBox opcoes = new HBox(6);
        opcoes.setAlignment(Pos.CENTER);
        ConfiguracoesPartida configuracoes = ConfiguracoesPartida.obterInstancia();

        for (Fase fase : Fase.values()) {
            ToggleButton botao = new ToggleButton(fase.getRotulo().toUpperCase());
            botao.setFont(ComponentesInterface.fonteMono(11, FontWeight.BOLD));
            botao.getStyleClass().add("botao-opcao");
            botao.setToggleGroup(grupo);
            botao.setUserData(fase);
            botao.setSelected(fase == configuracoes.getFase());
            opcoes.getChildren().add(botao);
        }
        grupo.selectedToggleProperty().addListener((observavel, anterior, selecionado) -> {
            if (selecionado == null) {
                anterior.setSelected(true);
            } else {
                configuracoes.setFase((Fase) selecionado.getUserData());
                GerenciadorAudio.obterInstancia().tocar(Som.SELECAO);
            }
        });

        VBox caixa = new VBox(5, rotulo, opcoes);
        caixa.setAlignment(Pos.CENTER);
        return caixa;
    }

    public Parent getRaiz() {
        return raiz;
    }
}
