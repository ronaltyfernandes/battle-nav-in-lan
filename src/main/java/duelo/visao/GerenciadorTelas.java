package duelo.visao;

import duelo.audio.GerenciadorAudio;
import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Lado;
import duelo.nucleo.EstatisticasPartida;
import duelo.nucleo.GerenciadorEntrada;
import duelo.nucleo.MotorJogo;
import duelo.nucleo.Mundo;
import duelo.persistencia.RegistroPartida;
import duelo.persistencia.RepositorioDados;
import duelo.rede.SessaoLan;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class GerenciadorTelas implements OuvinteEventoJogo {

    private enum EstadoTela {
        MENU,
        CONTROLES,
        HISTORICO,
        LOBBY_LAN,
        JOGANDO,
        FIM_DE_JOGO
    }

    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final double LARGURA = ConfiguracaoJogo.LARGURA_JANELA;
    private static final double ALTURA = ConfiguracaoJogo.ALTURA_JANELA;

    private static GerenciadorTelas instancia;

    private StackPane areaDesenho;
    private TelaJogo telaJogoAtual;
    private TelaLobbyLan telaLobbyAtual;
    private EstadoTela telaAtual = EstadoTela.MENU;

    private GerenciadorTelas() {
    }

    public static synchronized GerenciadorTelas obterInstancia() {
        if (instancia == null) {
            instancia = new GerenciadorTelas();
        }
        return instancia;
    }

    public void inicializar(Stage palco) {
        areaDesenho = new StackPane();
        areaDesenho.setMinSize(LARGURA, ALTURA);
        areaDesenho.setPrefSize(LARGURA, ALTURA);
        areaDesenho.setMaxSize(LARGURA, ALTURA);

        StackPane externo = new StackPane(areaDesenho);
        externo.getStyleClass().add("raiz-aplicacao");
        externo.setMinSize(0, 0);

        // Escala o conteúdo para caber na janela, mantendo a proporção
        DoubleBinding escala = Bindings.createDoubleBinding(
                () -> Math.min(externo.getWidth() / LARGURA, externo.getHeight() / ALTURA),
                externo.widthProperty(), externo.heightProperty());
        areaDesenho.scaleXProperty().bind(escala);
        areaDesenho.scaleYProperty().bind(escala);

        Rectangle2D monitor = Screen.getPrimary().getVisualBounds();
        double ajuste = Math.min(1.0, Math.min((monitor.getWidth() - 40) / LARGURA, (monitor.getHeight() - 60) / ALTURA));
        Scene cena = new Scene(externo, LARGURA * ajuste, ALTURA * ajuste);
        cena.getStylesheets().add(getClass().getResource("/duelo/estilo.css").toExternalForm());
        cena.addEventHandler(KeyEvent.KEY_PRESSED, this::tratarTeclaNavegacao);

        palco.setScene(cena);
        palco.setMinWidth(360);
        palco.setMinHeight(340);
        GerenciadorEntrada.obterInstancia().vincular(cena);
        GerenciadorAudio.obterInstancia(); // carrega os sons e passa a ouvir os eventos do jogo
        BarramentoEventos.obterInstancia().inscrever(this, TipoEventoJogo.FIM_DE_JOGO);
    }

    private void tratarTeclaNavegacao(KeyEvent evento) {
        KeyCode tecla = evento.getCode();
        boolean digitandoTexto = evento.getTarget() instanceof TextInputControl;
        if (!digitandoTexto && tecla == KeyCode.M) {
            GerenciadorAudio.obterInstancia().alternarMudo();
            evento.consume();
            return;
        }
        switch (telaAtual) {
            case MENU -> {
                if (tecla == KeyCode.F1) {
                    mostrarControles();
                    evento.consume();
                } else if (tecla == KeyCode.H) {
                    mostrarHistorico();
                    evento.consume();
                } else if (tecla == KeyCode.ENTER) {
                    SessaoLan.encerrarAtual("Iniciando missão solo.");
                    iniciarPartida();
                    evento.consume();
                }
            }
            case CONTROLES, HISTORICO -> {
                if (tecla == KeyCode.ESCAPE || tecla == KeyCode.ENTER) {
                    mostrarMenu();
                    evento.consume();
                }
            }
            case LOBBY_LAN -> {
                if (tecla == KeyCode.ESCAPE) {
                    mostrarMenu();
                    evento.consume();
                }
            }
            case FIM_DE_JOGO -> {
                if (tecla == KeyCode.ENTER) {
                    SessaoLan sessao = SessaoLan.obterAtual();
                    if (sessao != null) {
                        sessao.solicitarRevanche();
                    } else {
                        iniciarPartida();
                    }
                    evento.consume();
                } else if (tecla == KeyCode.ESCAPE) {
                    mostrarMenu();
                    evento.consume();
                }
            }
            case JOGANDO -> {
                // Atalhos durante a partida (P, ESC, ENTER na pausa) ficam no MotorJogo
            }
        }
    }

    public void mostrarMenu() {
        SessaoLan.encerrarAtual("O adversário retornou à base.");
        MotorJogo.obterInstancia().parar();
        encerrarTelaLobby();
        encerrarTelaJogo();
        telaAtual = EstadoTela.MENU;
        definirConteudo(new TelaMenu().getRaiz());
    }

    public void mostrarControles() {
        encerrarTelaLobby();
        telaAtual = EstadoTela.CONTROLES;
        definirConteudo(new TelaControles().getRaiz());
    }

    public void mostrarHistorico() {
        encerrarTelaLobby();
        telaAtual = EstadoTela.HISTORICO;
        definirConteudo(new TelaHistorico().getRaiz());
    }

    public void mostrarLobbyLan() {
        MotorJogo.obterInstancia().parar();
        encerrarTelaLobby();
        encerrarTelaJogo();
        telaLobbyAtual = new TelaLobbyLan();
        telaAtual = EstadoTela.LOBBY_LAN;
        definirConteudo(telaLobbyAtual.getRaiz());
    }

    public void iniciarPartida() {
        encerrarTelaLobby();
        encerrarTelaJogo();
        MotorJogo motor = MotorJogo.obterInstancia();
        Mundo mundo = motor.novaPartida();
        TelaJogo telaJogo = new TelaJogo(mundo);
        telaJogoAtual = telaJogo;
        telaAtual = EstadoTela.JOGANDO;
        definirConteudo(telaJogo.getRaiz());
        motor.iniciar(telaJogo);
        telaJogo.focar();
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        if (evento.getTipo() == TipoEventoJogo.FIM_DE_JOGO) {
            encerrarTelaJogo();
            registrarPartidaNoHistorico(evento.getVencedor(), evento.getEstatisticas());
            telaAtual = EstadoTela.FIM_DE_JOGO;
            definirConteudo(new TelaFimDeJogo(evento.getVencedor(), evento.getEstatisticas()).getRaiz());
        }
    }

    private void registrarPartidaNoHistorico(Lado vencedor, EstatisticasPartida estatisticas) {
        if (estatisticas == null) {
            return;
        }
        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        boolean modoLan = SessaoLan.obterAtual() != null;
        String adversario = modoLan
                ? cfg.getNomeAdversario()
                : cfg.getDificuldade().getRotulo().toUpperCase();
        RegistroPartida registro = new RegistroPartida(
                LocalDateTime.now().format(FORMATO_DATA_HORA),
                modoLan ? "LAN" : "SOLO",
                cfg.getFase(),
                adversario,
                cfg.getModeloJogador(),
                cfg.getModeloInimigo(),
                vencedor == Lado.JOGADOR,
                (int) Math.round(estatisticas.getDuracao()),
                estatisticas.getDisparos(Lado.JOGADOR),
                estatisticas.getAcertos(Lado.JOGADOR),
                estatisticas.getVidaRestanteJogador());
        RepositorioDados.obterInstancia().registrarPartida(registro);
    }

    private void definirConteudo(Parent conteudo) {
        areaDesenho.getChildren().setAll(conteudo);
    }

    public void encerrarTudo() {
        encerrarTelaLobby();
        encerrarTelaJogo();
    }

    private void encerrarTelaLobby() {
        if (telaLobbyAtual != null) {
            telaLobbyAtual.encerrar();
            telaLobbyAtual = null;
        }
    }

    private void encerrarTelaJogo() {
        if (telaJogoAtual != null) {
            telaJogoAtual.encerrar();
            telaJogoAtual = null;
        }
    }
}
