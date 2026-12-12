package duelo.rede;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.ModeloNave;
import duelo.configuracao.ModoJogo;
import duelo.controle.ControladorJogador;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.Projetil;
import duelo.nucleo.EstatisticasPartida;
import duelo.nucleo.MotorJogo;
import duelo.nucleo.Mundo;
import duelo.rede.ProtocoloLan.EstadoProjetil;
import duelo.rede.ProtocoloLan.EventoRemoto;
import duelo.rede.ProtocoloLan.IniciarPartida;
import duelo.rede.ProtocoloLan.InputJogador;
import duelo.rede.ProtocoloLan.MensagemLan;
import duelo.rede.ProtocoloLan.PausaRemota;
import duelo.rede.ProtocoloLan.PedidoRevanche;
import duelo.rede.ProtocoloLan.SnapshotMundo;
import javafx.animation.AnimationTimer;

import java.util.ArrayList;
import java.util.List;

/**
 * Gerencia uma sessão multiplayer ativa em rede local (Host ou Cliente),
 * integrando a conexão TCP, o mundo da partida, os eventos e o fluxo de revanche.
 */
public final class SessaoLan implements OuvinteEventoJogo {

    private static SessaoLan atual;

    private final boolean host;
    private final ConexaoLan conexao;
    private final ControladorRemoto controladorRemoto;
    private final AnimationTimer vigiaForaDePartida;

    private boolean emPartida;
    private boolean revancheLocal;
    private boolean revancheRemota;
    private boolean pausaCausadaRemotamente;
    private java.lang.Runnable ouvinteTelaFim;
    private java.lang.Runnable acaoIniciarNovaPartida;

    public SessaoLan(boolean host, ConexaoLan conexao, String nomeAdversario,
                     ModeloNave modeloJogador, ModeloNave modeloAdversario) {
        this.host = host;
        this.conexao = conexao;
        this.controladorRemoto = host ? new ControladorRemoto() : null;

        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        cfg.setModoJogo(host ? ModoJogo.LAN_HOST : ModoJogo.LAN_CLIENTE);
        cfg.setModeloJogador(modeloJogador);
        cfg.setModeloInimigo(modeloAdversario);
        cfg.setNomeAdversario(nomeAdversario);

        this.vigiaForaDePartida = new AnimationTimer() {
            @Override
            public void handle(long agora) {
                processarForaDePartida();
            }
        };
    }

    public static SessaoLan obterAtual() {
        return atual;
    }

    public static void definirAtual(SessaoLan novaSessao, java.lang.Runnable acaoIniciarPartida) {
        encerrarAtual("Nova sessão iniciada.");
        atual = novaSessao;
        if (atual != null) {
            atual.acaoIniciarNovaPartida = acaoIniciarPartida;
            atual.vigiaForaDePartida.start();
        }
    }

    public static void encerrarAtual(String motivo) {
        if (atual != null) {
            SessaoLan antiga = atual;
            atual = null;
            antiga.encerrarInterno(motivo);
        }
        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        if (cfg.getModoJogo().ehLan()) {
            cfg.setModoJogo(ModoJogo.SINGLEPLAYER_IA);
        }
    }

    /** Cria a instância de Mundo correspondente ao papel desta máquina na sessão. */
    public Mundo criarMundoPartida() {
        revancheLocal = false;
        revancheRemota = false;
        pausaCausadaRemotamente = false;
        if (host) {
            controladorRemoto.limpar();
            return new Mundo(new ControladorJogador(), controladorRemoto);
        }
        return Mundo.criarClienteLan(new ControladorJogador());
    }

    public void aoIniciarLacoPartida() {
        emPartida = true;
        vigiaForaDePartida.stop();
        if (host) {
            BarramentoEventos.obterInstancia().inscrever(this,
                    TipoEventoJogo.PROJETIL_DISPARADO,
                    TipoEventoJogo.PROJETIL_ANULADO,
                    TipoEventoJogo.NAVE_ATINGIDA,
                    TipoEventoJogo.NAVE_DESTRUIDA,
                    TipoEventoJogo.HABILIDADE_ATIVADA);
        }
    }

    public void aoPararLacoPartida() {
        if (host) {
            BarramentoEventos.obterInstancia().desinscrever(this);
        }
        emPartida = false;
        if (conexao.estaAtiva()) {
            vigiaForaDePartida.start();
        }
    }

    /** Processa pacotes recebidos pela rede no início de cada quadro. */
    public void processarAntesDoQuadro(Mundo mundo, MotorJogo motor) {
        MensagemLan msg;
        while ((msg = conexao.receberProxima()) != null) {
            if (host) {
                if (msg instanceof InputJogador input) {
                    controladorRemoto.definirIntencao(
                            input.movimentoX(),
                            EspelhoArena.espelharDy(input.movimentoY()),
                            EspelhoArena.espelharAngulo(input.anguloMira()),
                            input.gatilhoPressionado(),
                            input.habilidadePressionada());
                } else if (msg instanceof PausaRemota pausa) {
                    pausaCausadaRemotamente = pausa.pausado();
                    motor.aplicarPausaRemota(pausa.pausado());
                } else if (msg instanceof PedidoRevanche) {
                    revancheRemota = true;
                }
            } else {
                if (msg instanceof EventoRemoto ev) {
                    mundo.aplicarEventoRemotoCliente(ev);
                } else if (msg instanceof SnapshotMundo snap) {
                    mundo.aplicarSnapshotCliente(snap);
                } else if (msg instanceof PausaRemota pausa) {
                    pausaCausadaRemotamente = pausa.pausado();
                    motor.aplicarPausaRemota(pausa.pausado());
                }
            }
        }
    }

    /** Envia o snapshot do mundo (no Host) ou as intenções do jogador (no Cliente) após simular o quadro. */
    public void aposAtualizarMundo(Mundo mundo) {
        if (!conexao.estaAtiva()) {
            return;
        }
        if (host) {
            conexao.enviar(construirSnapshotParaCliente(mundo));
        } else if (!mundo.terminou()) {
            Nave local = mundo.getJogador();
            conexao.enviar(new InputJogador(
                    local.getMovimentoX(),
                    local.getMovimentoY(),
                    local.getAnguloMira(),
                    local.isGatilhoPressionado(),
                    local.isHabilidadePressionada()));
        }
    }

    /** Envia o estado final e as estatísticas autoritativas para o Cliente encerrar a partida em sincronia. */
    public void enviarFimDeJogoAutoritativo(Mundo mundo) {
        if (!host || !conexao.estaAtiva()) {
            return;
        }
        conexao.enviar(construirSnapshotParaCliente(mundo));
        EstatisticasPartida est = mundo.getEstatisticas();
        Lado vencedorCliente = EspelhoArena.espelharLado(mundo.getVencedor());
        // Espelha os índices: o INIMIGO do Host é o JOGADOR do Cliente e vice-versa
        EventoRemoto fim = new EventoRemoto(
                TipoEventoJogo.FIM_DE_JOGO,
                vencedorCliente,
                null, null, 0, 0,
                0, 0, 0, 0, 0,
                est.getDuracao(),
                est.getDisparos(Lado.INIMIGO),
                est.getDisparosCarregados(Lado.INIMIGO),
                est.getAcertos(Lado.INIMIGO),
                est.getDisparos(Lado.JOGADOR),
                est.getDisparosCarregados(Lado.JOGADOR),
                est.getAcertos(Lado.JOGADOR),
                est.getVidaRestanteInimigo(),
                est.getVidaRestanteJogador());
        conexao.enviar(fim);
    }

    public void notificarPausaLocal(boolean pausado) {
        pausaCausadaRemotamente = false;
        if (conexao.estaAtiva()) {
            conexao.enviar(new PausaRemota(pausado));
        }
    }

    // Revanche e mensagens fora da partida (TelaFimDeJogo)

    public void definirOuvinteTelaFim(java.lang.Runnable ouvinte) {
        this.ouvinteTelaFim = ouvinte;
    }

    public void solicitarRevanche() {
        if (!conexao.estaAtiva() || revancheLocal) {
            return;
        }
        revancheLocal = true;
        conexao.enviar(new PedidoRevanche());
        notificarOuvinteTelaFim();
        verificarInicioRevancheNoHost();
    }

    private void processarForaDePartida() {
        if (emPartida) {
            return;
        }
        if (!conexao.estaAtiva()) {
            vigiaForaDePartida.stop();
            notificarOuvinteTelaFim();
            return;
        }
        MensagemLan msg;
        while ((msg = conexao.receberProxima()) != null) {
            if (msg instanceof PedidoRevanche) {
                revancheRemota = true;
                notificarOuvinteTelaFim();
                verificarInicioRevancheNoHost();
            } else if (!host && msg instanceof IniciarPartida inicio) {
                ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
                cfg.setModeloJogador(inicio.modeloJogadorLocal());
                cfg.setModeloInimigo(inicio.modeloAdversario());
                cfg.setFase(inicio.fase());
                if (acaoIniciarNovaPartida != null) {
                    acaoIniciarNovaPartida.run();
                    return;
                }
            }
        }
    }

    private void verificarInicioRevancheNoHost() {
        if (host && revancheLocal && revancheRemota && conexao.estaAtiva()) {
            ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
            conexao.enviar(new IniciarPartida(cfg.getModeloInimigo(), cfg.getModeloJogador(), cfg.getFase()));
            if (acaoIniciarNovaPartida != null) {
                acaoIniciarNovaPartida.run();
            }
        }
    }

    private void notificarOuvinteTelaFim() {
        if (ouvinteTelaFim != null) {
            ouvinteTelaFim.run();
        }
    }

    // Construção de snapshots e eventos espelhados (Host -> Cliente)

    private SnapshotMundo construirSnapshotParaCliente(Mundo mundo) {
        // No Host: mundo.getInimigo() é a nave controlada pelo Cliente; mundo.getJogador() é o Host
        Nave naveCliente = mundo.getInimigo();
        Nave naveHost = mundo.getJogador();
        boolean revelarHost = mundo.terminou();

        double hostX = revelarHost ? naveHost.getX() : ConfiguracaoJogo.LARGURA_ARENA / 2;
        double hostY = revelarHost ? EspelhoArena.espelharY(naveHost.getY()) : 70;
        double hostAngulo = revelarHost ? EspelhoArena.espelharAngulo(naveHost.getAnguloMira())
                : Lado.INIMIGO.getAnguloFrontal();

        List<Projetil> projeteisMundo = mundo.getProjeteis();
        List<EstadoProjetil> lista = new ArrayList<>(projeteisMundo.size());
        double centro = ConfiguracaoJogo.Y_LINHA_CENTRAL;
        for (Projetil p : projeteisMundo) {
            Lado donoNoCliente = EspelhoArena.espelharLado(p.getDono());
            double pyCliente = EspelhoArena.espelharY(p.getY());
            double oyCliente = EspelhoArena.espelharY(p.getOrigemY());
            double oxCliente = p.getOrigemX();

            if (donoNoCliente == Lado.INIMIGO) {
                // O disparo inimigo só existe para o Cliente após cruzar a linha central
                if (pyCliente < centro) {
                    continue;
                }
                // Trunca a origem na linha central para não vazar de onde o Host disparou
                if (oyCliente < centro && pyCliente > oyCliente) {
                    double fracao = (centro - oyCliente) / (pyCliente - oyCliente);
                    oxCliente = oxCliente + fracao * (p.getX() - oxCliente);
                    oyCliente = centro;
                }
            }

            lista.add(new EstadoProjetil(
                    p.getId(),
                    donoNoCliente,
                    p.getTipo(),
                    p.getVidaInicial(),
                    p.getVida(),
                    oxCliente,
                    oyCliente,
                    p.getX(),
                    pyCliente,
                    p.getVelocidadeX(),
                    EspelhoArena.espelharDy(p.getVelocidadeY())));
        }

        return new SnapshotMundo(
                mundo.getTempoDecorrido(),
                naveCliente.getX(),
                EspelhoArena.espelharY(naveCliente.getY()),
                EspelhoArena.espelharAngulo(naveCliente.getAnguloMira()),
                naveCliente.getVida(),
                naveCliente.getEnergia(),
                naveCliente.estaEsgotada(),
                naveCliente.estaCarregando(),
                naveCliente.getEnergiaAcumulada(),
                naveCliente.getCarga(),
                naveCliente.getClaraoImpacto(),
                naveCliente.getRecargaHabilidade(),
                naveHost.getVida(),
                revelarHost,
                hostX, hostY, hostAngulo,
                EspelhoArena.espelharLado(mundo.getVencedor()),
                mundo.estaFinalizado(),
                lista);
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        if (!host || !conexao.estaAtiva()) {
            return;
        }
        switch (evento.getTipo()) {
            case PROJETIL_DISPARADO -> {
                Projetil p = evento.getProjetil();
                Lado donoNoCliente = EspelhoArena.espelharLado(p.getDono());
                boolean tiroDoHost = donoNoCliente == Lado.INIMIGO;
                double anguloHost = Math.atan2(p.getVelocidadeY(), p.getVelocidadeX());
                double ox = tiroDoHost ? ConfiguracaoJogo.LARGURA_ARENA / 2 : p.getOrigemX();
                double oy = tiroDoHost ? 70 : EspelhoArena.espelharY(p.getOrigemY());
                double angulo = tiroDoHost
                        ? Lado.INIMIGO.getAnguloFrontal()
                        : EspelhoArena.espelharAngulo(anguloHost);
                conexao.enviar(new EventoRemoto(
                        TipoEventoJogo.PROJETIL_DISPARADO,
                        null,
                        donoNoCliente,
                        p.getTipo(),
                        p.getId(),
                        p.getVidaInicial(),
                        ox,
                        oy,
                        0, 0,
                        angulo,
                        0, 0, 0, 0, 0, 0, 0, 0, 0));
            }
            case PROJETIL_ANULADO -> conexao.enviar(new EventoRemoto(
                    TipoEventoJogo.PROJETIL_ANULADO,
                    null, null, null, 0, 0,
                    evento.getX(),
                    EspelhoArena.espelharY(evento.getY()),
                    0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0, 0));
            case NAVE_ATINGIDA -> {
                Nave alvo = evento.getNave();
                Projetil p = evento.getProjetil();
                conexao.enviar(new EventoRemoto(
                        TipoEventoJogo.NAVE_ATINGIDA,
                        EspelhoArena.espelharLado(alvo.getLado()),
                        EspelhoArena.espelharLado(p.getDono()),
                        p.getTipo(),
                        p.getId(),
                        p.getVidaInicial(),
                        evento.getX(),
                        EspelhoArena.espelharY(evento.getY()),
                        alvo.getX(),
                        EspelhoArena.espelharY(alvo.getY()),
                        EspelhoArena.espelharAngulo(alvo.getAnguloMira()),
                        0, 0, 0, 0, 0, 0, 0, 0, 0));
            }
            case NAVE_DESTRUIDA -> {
                Nave destruida = evento.getNave();
                conexao.enviar(new EventoRemoto(
                        TipoEventoJogo.NAVE_DESTRUIDA,
                        EspelhoArena.espelharLado(destruida.getLado()),
                        null, null, 0, 0,
                        destruida.getX(),
                        EspelhoArena.espelharY(destruida.getY()),
                        destruida.getX(),
                        EspelhoArena.espelharY(destruida.getY()),
                        EspelhoArena.espelharAngulo(destruida.getAnguloMira()),
                        0, 0, 0, 0, 0, 0, 0, 0, 0));
            }
            case HABILIDADE_ATIVADA -> conexao.enviar(new EventoRemoto(
                    TipoEventoJogo.HABILIDADE_ATIVADA,
                    EspelhoArena.espelharLado(evento.getNave().getLado()),
                    null, null, 0, 0,
                    0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0, 0));
            default -> {
            }
        }
    }

    private void encerrarInterno(String motivo) {
        vigiaForaDePartida.stop();
        if (host) {
            BarramentoEventos.obterInstancia().desinscrever(this);
        }
        ouvinteTelaFim = null;
        conexao.desconectar(motivo);
    }

    public boolean ehHost() { return host; }
    public boolean estaConectada() { return conexao.estaAtiva(); }
    public int getPingMs() { return conexao.getPingMs(); }
    public String getMotivoQueda() { return conexao.getMotivoFechamento(); }
    public boolean isRevancheLocal() { return revancheLocal; }
    public boolean isRevancheRemota() { return revancheRemota; }
    public boolean isPausaCausadaRemotamente() { return pausaCausadaRemotamente; }
}
