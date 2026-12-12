package duelo.nucleo;

import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.ModoJogo;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.modelo.Lado;
import duelo.rede.SessaoLan;
import javafx.animation.AnimationTimer;
import javafx.scene.input.KeyCode;

/** Controla o laço de atualização (AnimationTimer), pausa e ciclo da partida ativa. */
public final class MotorJogo {

    /** Quem desenha a partida (a TelaJogo) recebe uma chamada por quadro. */
    public interface OuvinteQuadro {
        void aoAtualizarQuadro(Mundo mundo, double deltaTempo, boolean pausado);
    }

    private static MotorJogo instancia;
    private static final double DELTA_TEMPO_MAXIMO = 1.0 / 30.0;

    private final AnimationTimer temporizador;
    private Mundo mundo;
    private OuvinteQuadro ouvinteQuadro;
    private boolean emExecucao;
    private boolean pausado;
    private long ultimoNano;

    private MotorJogo() {
        temporizador = new AnimationTimer() {
            @Override
            public void handle(long agora) {
                atualizarQuadro(agora);
            }
        };
    }

    public static synchronized MotorJogo obterInstancia() {
        if (instancia == null) {
            instancia = new MotorJogo();
        }
        return instancia;
    }

    /** Cria uma partida nova (encerrando a anterior, se houver). */
    public Mundo novaPartida() {
        parar();
        GerenciadorEntrada.obterInstancia().limpar();
        ConfiguracoesPartida configuracoes = ConfiguracoesPartida.obterInstancia();
        SessaoLan sessao = SessaoLan.obterAtual();
        if (sessao != null && sessao.estaConectada()) {
            mundo = sessao.criarMundoPartida();
        } else {
            configuracoes.setModoJogo(ModoJogo.SINGLEPLAYER_IA);
            configuracoes.sortearModeloInimigo();
            mundo = new Mundo(configuracoes.getDificuldade());
        }
        pausado = false;
        return mundo;
    }

    /** Inicia o laço da partida preparada em novaPartida(). */
    public void iniciar(OuvinteQuadro ouvinte) {
        if (mundo == null) {
            throw new IllegalStateException("Chame novaPartida() antes de iniciar().");
        }
        ouvinteQuadro = ouvinte;
        ultimoNano = 0;
        emExecucao = true;
        GerenciadorEntrada.obterInstancia().definirCapturaTeclasJogo(true);
        SessaoLan sessao = SessaoLan.obterAtual();
        if (sessao != null && sessao.estaConectada()) {
            sessao.aoIniciarLacoPartida();
        }
        temporizador.start();
        BarramentoEventos.obterInstancia().publicar(EventoJogo.partidaIniciada());
    }

    private void atualizarQuadro(long agora) {
        if (mundo == null) {
            return;
        }
        double deltaTempo = ultimoNano == 0 ? 0 : Math.min((agora - ultimoNano) / 1e9, DELTA_TEMPO_MAXIMO);
        ultimoNano = agora;

        SessaoLan sessao = SessaoLan.obterAtual();
        if (sessao != null) {
            sessao.processarAntesDoQuadro(mundo, this);
            if (!sessao.estaConectada()) {
                GerenciadorEntrada.obterInstancia().definirCapturaTeclasJogo(false);
                if (ouvinteQuadro != null) {
                    ouvinteQuadro.aoAtualizarQuadro(mundo, 0, true);
                }
                return;
            }
        }

        GerenciadorEntrada entrada = GerenciadorEntrada.obterInstancia();
        boolean esc = entrada.consumirToque(KeyCode.ESCAPE);
        boolean teclaP = entrada.consumirToque(KeyCode.P);
        boolean enter = entrada.consumirToque(KeyCode.ENTER);
        if (esc || teclaP) {
            alternarPausa();
        } else if (pausado && enter) {
            retomar();
        }

        if (!pausado) {
            mundo.atualizar(deltaTempo);
            if (sessao != null) {
                sessao.aposAtualizarMundo(mundo);
            }
        }
        if (ouvinteQuadro != null) {
            ouvinteQuadro.aoAtualizarQuadro(mundo, pausado ? 0 : deltaTempo, pausado);
        }

        if (mundo.estaFinalizado()) {
            if (sessao != null && sessao.ehHost()) {
                sessao.enviarFimDeJogoAutoritativo(mundo);
            }
            Lado vencedor = mundo.getVencedor();
            EstatisticasPartida estatisticas = mundo.getEstatisticas();
            parar();
            BarramentoEventos.obterInstancia().publicar(EventoJogo.fimDeJogo(vencedor, estatisticas));
        }
    }

    public void alternarPausa() {
        if (pausado) {
            retomar();
        } else {
            pausar();
        }
    }

    public void pausar() {
        pausarInterno(true);
    }

    public void retomar() {
        retomarInterno(true);
    }

    /** Aplica pausa ou retomada comandada pelo adversário via LAN (sem reenviar pela rede). */
    public void aplicarPausaRemota(boolean devePausar) {
        if (devePausar) {
            pausarInterno(false);
        } else {
            retomarInterno(false);
        }
    }

    private void pausarInterno(boolean notificarRede) {
        if (!emExecucao || pausado || mundo.terminou()) {
            return;
        }
        pausado = true;
        GerenciadorEntrada entrada = GerenciadorEntrada.obterInstancia();
        entrada.definirCapturaTeclasJogo(false);
        entrada.soltarDisparo();
        if (notificarRede && SessaoLan.obterAtual() != null) {
            SessaoLan.obterAtual().notificarPausaLocal(true);
        }
        BarramentoEventos.obterInstancia().publicar(EventoJogo.jogoPausado());
    }

    private void retomarInterno(boolean notificarRede) {
        if (!emExecucao || !pausado) {
            return;
        }
        pausado = false;
        GerenciadorEntrada entrada = GerenciadorEntrada.obterInstancia();
        entrada.soltarDisparo();
        entrada.definirCapturaTeclasJogo(true);
        if (notificarRede && SessaoLan.obterAtual() != null) {
            SessaoLan.obterAtual().notificarPausaLocal(false);
        }
        BarramentoEventos.obterInstancia().publicar(EventoJogo.jogoRetomado());
    }

    /** Para o laço e descarta a partida atual. */
    public void parar() {
        boolean estavaRodando = emExecucao;
        temporizador.stop();
        emExecucao = false;
        pausado = false;
        ouvinteQuadro = null;
        GerenciadorEntrada.obterInstancia().definirCapturaTeclasJogo(false);
        if (SessaoLan.obterAtual() != null) {
            SessaoLan.obterAtual().aoPararLacoPartida();
        }
        if (mundo != null) {
            mundo.encerrar();
            mundo = null;
        }
        if (estavaRodando) {
            BarramentoEventos.obterInstancia().publicar(EventoJogo.partidaEncerrada());
        }
    }
}
