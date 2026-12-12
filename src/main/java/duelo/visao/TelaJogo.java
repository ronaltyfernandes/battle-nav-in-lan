package duelo.visao;

import duelo.audio.GerenciadorAudio;
import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Nave;
import duelo.modelo.ObservadorNave;
import duelo.nucleo.GerenciadorEntrada;
import duelo.nucleo.MotorJogo;
import duelo.nucleo.Mundo;
import duelo.rede.SessaoLan;
import javafx.event.EventHandler;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

public class TelaJogo implements MotorJogo.OuvinteQuadro, OuvinteEventoJogo {

    public static final double LARGURA_TELA = ConfiguracaoJogo.LARGURA_JANELA;
    public static final double ALTURA_TELA = 576;

    private final BorderPane raiz = new BorderPane();
    private final Canvas tela = new Canvas(LARGURA_TELA, ALTURA_TELA);
    private final Renderizador renderizador;
    private final CamadaEfeitos efeitos = new CamadaEfeitos();
    private final PainelNave painelJogador;
    private final PainelNave painelInimigo;
    private final StackPane sobreposicaoPausa;
    private final StackPane sobreposicaoQuedaLan;
    private final Button botaoRetomar;
    private final Button botaoVoltarQueda;
    private final Label rotuloStatusPausa;
    private final Label rotuloSubtituloPausa;
    private final Label rotuloMotivoQueda;
    private final Nave jogador;
    private final Nave inimigo;
    private final ObservadorNave observadorAudio;
    private final boolean modoLan;
    private int ultimoSegundoPing = -1;

    public TelaJogo(Mundo mundo) {
        this.jogador = mundo.getJogador();
        this.inimigo = mundo.getInimigo();
        this.renderizador = new Renderizador(tela.getGraphicsContext2D(), LARGURA_TELA, ALTURA_TELA);

        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        SessaoLan sessao = SessaoLan.obterAtual();
        this.modoLan = sessao != null;

        String tituloInimigo = modoLan ? "HOSTIL: " + cfg.getNomeAdversario() : "HOSTIL";
        String tituloJogador = modoLan ? "ALIADO: " + cfg.getNomePiloto() : "ALIADO";
        String seloDireita = modoLan
                ? "LAN: " + sessao.getPingMs() + " ms"
                : "IA: " + cfg.getDificuldade().getRotulo().toUpperCase();

        painelInimigo = new PainelNave(tituloInimigo, Cores.DISPARO_INIMIGO, false, seloDireita);
        painelJogador = new PainelNave(tituloJogador, Cores.DISPARO_JOGADOR, true, "P: pausar  M: som");
        jogador.adicionarObservador(painelJogador);
        observadorAudio = GerenciadorAudio.obterInstancia().criarObservadorJogador();
        jogador.adicionarObservador(observadorAudio);
        inimigo.adicionarObservador(painelInimigo);
        painelInimigo.atualizarCronometro(0);

        rotuloStatusPausa = ComponentesInterface.rotulo("STATUS: EM ESPERA", 11, FontWeight.BOLD, "etiqueta-operacao");
        rotuloSubtituloPausa = ComponentesInterface.rotulo(
                "Coordenadas da operação preservadas.", 12, FontWeight.NORMAL, "subtitulo-guerra");
        botaoRetomar = ComponentesInterface.botaoPrincipal("RETOMAR COMBATE", () -> MotorJogo.obterInstancia().retomar());
        sobreposicaoPausa = criarSobreposicaoPausa();
        sobreposicaoPausa.setVisible(false);

        rotuloMotivoQueda = ComponentesInterface.rotulo(
                "Conexão encerrada na rede local.", 12, FontWeight.NORMAL, "subtitulo-derrota");
        rotuloMotivoQueda.setWrapText(true);
        botaoVoltarQueda = ComponentesInterface.botaoPrincipal("RETORNAR À BASE",
                () -> GerenciadorTelas.obterInstancia().mostrarMenu());
        sobreposicaoQuedaLan = criarSobreposicaoQuedaLan();
        sobreposicaoQuedaLan.setVisible(false);

        raiz.setTop(painelInimigo);
        raiz.setCenter(new StackPane(tela, sobreposicaoPausa, sobreposicaoQuedaLan));
        raiz.setBottom(painelJogador);
        raiz.getStyleClass().add("tela");
        raiz.setPrefSize(ConfiguracaoJogo.LARGURA_JANELA, ConfiguracaoJogo.ALTURA_JANELA);

        configurarMouse();
        BarramentoEventos.obterInstancia().inscrever(this, TipoEventoJogo.JOGO_PAUSADO, TipoEventoJogo.JOGO_RETOMADO);
        renderizador.renderizar(mundo, efeitos, 0);
    }

    private StackPane criarSobreposicaoPausa() {
        Label titulo = ComponentesInterface.rotulo("COMANDO PAUSADO", 26, FontWeight.BOLD, "cabecalho-guerra");
        Button botaoReiniciar = ComponentesInterface.botaoSecundario("REINICIAR MISSÃO",
                () -> GerenciadorTelas.obterInstancia().iniciarPartida());
        if (modoLan) {
            botaoReiniciar.setVisible(false);
            botaoReiniciar.setManaged(false);
        }
        Button botaoMenu = ComponentesInterface.botaoSecundario(
                modoLan ? "DESCONECTAR E VOLTAR À BASE" : "RETORNAR À BASE",
                () -> GerenciadorTelas.obterInstancia().mostrarMenu());
        Label dica = ComponentesInterface.rotulo("Pressione P, ESC ou ENTER para continuar", 11, FontWeight.NORMAL, "dica-guerra");

        VBox painel = ComponentesInterface.painelGuerra(410);
        painel.getChildren().addAll(
                ComponentesInterface.faixaAlerta(346, 5),
                rotuloStatusPausa, titulo, rotuloSubtituloPausa,
                ComponentesInterface.espacador(4),
                botaoRetomar, botaoReiniciar, botaoMenu, dica);

        StackPane sobreposicao = new StackPane(painel);
        sobreposicao.getStyleClass().add("sobreposicao");
        return sobreposicao;
    }

    private StackPane criarSobreposicaoQuedaLan() {
        Label status = ComponentesInterface.rotulo("STATUS: COMUNICAÇÃO INTERROMPIDA", 11, FontWeight.BOLD, "etiqueta-operacao");
        Label titulo = ComponentesInterface.rotulo("CONEXÃO PERDIDA", 26, FontWeight.BOLD, "derrota");

        VBox painel = ComponentesInterface.painelGuerra(420, "painel-guerra-derrota");
        painel.getChildren().addAll(
                ComponentesInterface.faixaAlerta(356, 5),
                status,
                titulo,
                rotuloMotivoQueda,
                ComponentesInterface.espacador(6),
                botaoVoltarQueda);

        StackPane sobreposicao = new StackPane(painel);
        sobreposicao.getStyleClass().add("sobreposicao");
        return sobreposicao;
    }

    private void configurarMouse() {
        GerenciadorEntrada entrada = GerenciadorEntrada.obterInstancia();
        tela.setCursor(Cursor.CROSSHAIR);
        tela.setFocusTraversable(true);

        // Converte coordenadas do canvas para coordenadas da arena
        EventHandler<MouseEvent> movimento = evento -> entrada.definirPosicaoMouse(
                evento.getX() - Renderizador.DESLOCAMENTO_X,
                evento.getY() - Renderizador.DESLOCAMENTO_Y);
        tela.setOnMouseMoved(movimento);
        tela.setOnMouseDragged(movimento);
        tela.setOnMousePressed(evento -> {
            movimento.handle(evento);
            if (evento.getButton() == MouseButton.PRIMARY) {
                entrada.definirDisparoMousePressionado(true);
            } else if (evento.getButton() == MouseButton.SECONDARY) {
                entrada.definirHabilidadeMousePressionada(true);
            }
            tela.requestFocus();
        });
        tela.setOnMouseReleased(evento -> {
            if (evento.getButton() == MouseButton.PRIMARY) {
                entrada.definirDisparoMousePressionado(false);
            } else if (evento.getButton() == MouseButton.SECONDARY) {
                entrada.definirHabilidadeMousePressionada(false);
            }
        });
    }

    @Override
    public void aoAtualizarQuadro(Mundo mundo, double deltaTempo, boolean pausado) {
        int segundoAtual = (int) mundo.getTempoDecorrido();
        painelInimigo.atualizarCronometro(segundoAtual);

        if (modoLan) {
            SessaoLan sessao = SessaoLan.obterAtual();
            if (sessao == null || !sessao.estaConectada()) {
                if (!sobreposicaoQuedaLan.isVisible()) {
                    rotuloMotivoQueda.setText(sessao != null ? sessao.getMotivoQueda() : "Sessão LAN encerrada.");
                    sobreposicaoPausa.setVisible(false);
                    sobreposicaoQuedaLan.setVisible(true);
                    botaoVoltarQueda.requestFocus();
                }
            } else if (segundoAtual != ultimoSegundoPing) {
                ultimoSegundoPing = segundoAtual;
                painelInimigo.atualizarTextoDireita("LAN: " + sessao.getPingMs() + " ms");
            }
        }

        efeitos.atualizar(deltaTempo);
        renderizador.renderizar(mundo, efeitos, deltaTempo);
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        if (evento.getTipo() == TipoEventoJogo.JOGO_PAUSADO) {
            if (sobreposicaoQuedaLan.isVisible()) {
                return;
            }
            SessaoLan sessao = SessaoLan.obterAtual();
            if (sessao != null && sessao.isPausaCausadaRemotamente()) {
                rotuloStatusPausa.setText("STATUS: PAUSA SOLICITADA PELO ADVERSÁRIO");
                rotuloSubtituloPausa.setText("Operação em rede aguardando retomada.");
            } else if (sessao != null) {
                rotuloStatusPausa.setText("STATUS: PAUSA SINCRONIZADA EM LAN");
                rotuloSubtituloPausa.setText("Ambos os caças estão com a simulação em espera.");
            } else {
                rotuloStatusPausa.setText("STATUS: EM ESPERA");
                rotuloSubtituloPausa.setText("Coordenadas da operação preservadas.");
            }
            sobreposicaoPausa.setVisible(true);
            botaoRetomar.requestFocus();
        } else if (evento.getTipo() == TipoEventoJogo.JOGO_RETOMADO) {
            sobreposicaoPausa.setVisible(false);
            tela.requestFocus();
        }
    }

    public void focar() {
        tela.requestFocus();
    }

    public void encerrar() {
        BarramentoEventos.obterInstancia().desinscrever(this);
        efeitos.encerrar();
        jogador.removerObservador(painelJogador);
        jogador.removerObservador(observadorAudio);
        inimigo.removerObservador(painelInimigo);
    }

    public Parent getRaiz() {
        return raiz;
    }
}
