package duelo.nucleo;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.configuracao.ConfiguracoesPartida;
import duelo.configuracao.Dificuldade;
import duelo.controle.ControladorIA;
import duelo.controle.ControladorJogador;
import duelo.controle.ControladorNave;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.Projetil;
import duelo.modelo.TipoDisparo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import duelo.rede.ProtocoloLan;

 // Estado de uma partida: naves, projéteis e colisões.
public class Mundo {

    private final Nave jogador;
    private final Nave inimigo;
    private final ControladorNave controladorJogador;
    private final ControladorNave controladorInimigo;
    private final boolean modoCliente;
    private final List<Projetil> projeteis = new ArrayList<>();
    private final Map<Integer, Projetil> projeteisPorId = new HashMap<>();
    private final Set<Integer> inimigosReveladosIds = new HashSet<>();
    private final EstatisticasPartida estatisticas = new EstatisticasPartida();
    private final BarramentoEventos barramento = BarramentoEventos.obterInstancia();

    private Lado vencedor;
    private double tempoEncerramento;
    private boolean finalizado;
    private double tempoDecorrido;

    /** Partida normal: jogador no teclado/mouse contra a IA. */
    public Mundo(Dificuldade dificuldade) {
        this(new ControladorJogador(), new ControladorIA(Lado.INIMIGO, dificuldade));
    }

    /** Permite trocar os controladores das naves (usado pelo Host LAN). */
    public Mundo(ControladorNave controladorJogador, ControladorNave controladorInimigo) {
        this(controladorJogador, controladorInimigo, false);
    }

    private Mundo(ControladorNave controladorJogador, ControladorNave controladorInimigo, boolean modoCliente) {
        this.jogador = new Nave(Lado.JOGADOR, ConfiguracaoJogo.LARGURA_ARENA / 2, ConfiguracaoJogo.ALTURA_ARENA - 70);
        this.inimigo = new Nave(Lado.INIMIGO, ConfiguracaoJogo.LARGURA_ARENA / 2, 70);
        this.controladorJogador = controladorJogador;
        this.controladorInimigo = controladorInimigo;
        this.modoCliente = modoCliente;
        ConfiguracoesPartida cfg = ConfiguracoesPartida.obterInstancia();
        this.jogador.definirClasse(cfg.getModeloJogador().getClasse());
        this.inimigo.definirClasse(cfg.getModeloInimigo().getClasse());
    }

    /** Cria um mundo em modo espelho para o Cliente LAN (física e colisões são autoritativas no Host). */
    public static Mundo criarClienteLan(ControladorNave controladorJogador) {
        return new Mundo(controladorJogador, null, true);
    }

    public void atualizar(double deltaTempo) {
        if (finalizado) return;
        if (modoCliente) {
            atualizarModoCliente(deltaTempo);
            return;
        }
        if (vencedor == null) {
            tempoDecorrido += deltaTempo;
            controladorJogador.atualizar(jogador, this, deltaTempo);
            controladorInimigo.atualizar(inimigo, this, deltaTempo);
        } else {
            jogador.pararEntradas();
            inimigo.pararEntradas();
        }

        atualizarNave(jogador, deltaTempo);
        atualizarNave(inimigo, deltaTempo);
        atualizarProjeteis(deltaTempo);
        tratarColisoesProjeteis();
        tratarImpactos();

        if (vencedor != null) {
            tempoEncerramento -= deltaTempo;
            if (tempoEncerramento <= 0) {
                finalizado = true;
            }
        }
    }

    private void atualizarNave(Nave nave, double deltaTempo) {
        Nave.Disparo disparo = nave.atualizar(deltaTempo);
        if (disparo != null) {
            Projetil projetil = new Projetil(nave.getLado(), disparo.tipo(), disparo.potencia(),
                    nave.getBicoX(), nave.getBicoY(), nave.getAnguloMira());
            projeteis.add(projetil);
            barramento.publicar(EventoJogo.projetilDisparado(projetil));
        }
        if (nave.consumirHabilidadeAcionada()) {
            executarHabilidade(nave);
        }
    }

    // Poderes especiais por classe
    private void executarHabilidade(Nave nave) {
        barramento.publicar(EventoJogo.habilidadeAtivada(nave));
        switch (nave.getClasse()) {
            case INTERCEPTORA -> lancarFlares(nave);
            case ASSALTO -> {
                Projetil cluster = new Projetil(nave.getLado(), TipoDisparo.CLUSTER, ConfiguracaoJogo.CLUSTER_VIDA,
                        nave.getBicoX(), nave.getBicoY(), nave.getAnguloMira());
                projeteis.add(cluster);
                barramento.publicar(EventoJogo.projetilDisparado(cluster));
            }
        }
    }

    /**
     * Cortina de flares: absorve ate FLARES_ABSORCAO de vida dos projeteis hostis proximos
     * que ja cruzaram a fronteira (so da para interceptar o que está na tela).
     */
    private void lancarFlares(Nave nave) {
        double centro = ConfiguracaoJogo.Y_LINHA_CENTRAL;
        List<Projetil> alvos = new ArrayList<>();
        for (Projetil p : projeteis) {
            if (!p.estaAtivo() || p.getDono() == nave.getLado()) {
                continue;
            }
            boolean visivel = nave.getLado() == Lado.JOGADOR ? p.getY() >= centro : p.getY() <= centro;
            double distancia = Math.hypot(p.getX() - nave.getX(), p.getY() - nave.getY());
            if (visivel && distancia <= ConfiguracaoJogo.FLARES_RAIO + p.getRaio()) {
                alvos.add(p);
            }
        }
        alvos.sort(Comparator.comparingDouble(p -> Math.hypot(p.getX() - nave.getX(), p.getY() - nave.getY())));
        int orcamento = ConfiguracaoJogo.FLARES_ABSORCAO;
        for (Projetil p : alvos) {
            if (orcamento <= 0) {
                break;
            }
            int absorvido = Math.min(orcamento, p.getVida());
            p.receberDano(absorvido);
            orcamento -= absorvido;
            barramento.publicar(EventoJogo.projetilAnulado(p.getX(), p.getY()));
        }
        projeteis.removeIf(p -> !p.estaAtivo());
    }

    /** Divide um cluster em fragmentos (balas normais) em leque na direcao em que ele viajava. */
    private void fragmentarCluster(Projetil cluster, List<Projetil> novos) {
        double base = Math.atan2(cluster.getVelocidadeY(), cluster.getVelocidadeX());
        double abertura = Math.toRadians(ConfiguracaoJogo.CLUSTER_ABERTURA_GRAUS);
        int n = ConfiguracaoJogo.CLUSTER_FRAGMENTOS;
        for (int i = 0; i < n; i++) {
            double angulo = base + (i - (n - 1) / 2.0) * abertura / Math.max(1, n - 1);
            novos.add(new Projetil(cluster.getDono(), TipoDisparo.NORMAL, ConfiguracaoJogo.DANO_NORMAL,
                    cluster.getX(), cluster.getY(), angulo));
        }
        barramento.publicar(EventoJogo.projetilAnulado(cluster.getX(), cluster.getY()));
    }

    private void atualizarProjeteis(double deltaTempo) {
        List<Projetil> novos = new ArrayList<>();
        double centro = ConfiguracaoJogo.Y_LINHA_CENTRAL;
        for (Projetil projetil : projeteis) {
            projetil.atualizar(deltaTempo);
            if (projetil.getDono() == Lado.INIMIGO && projetil.getY() >= centro
                    && inimigosReveladosIds.add(projetil.getId())) {
                barramento.publicar(EventoJogo.projetilRevelado(projetil));
            }
            if (projetil.estaForaDaArena() || projetil.atingiuAlcanceMaximo()) {
                projetil.destruir();
            } else if (projetil.getTipo() == TipoDisparo.CLUSTER) {
                boolean cruzou = projetil.getDono() == Lado.JOGADOR ? projetil.getY() <= centro : projetil.getY() >= centro;
                if (cruzou) {
                    projetil.destruir();
                    fragmentarCluster(projetil, novos);
                }
            }
        }
        projeteis.removeIf(projetil -> !projetil.estaAtivo());
        projeteis.addAll(novos);
        for (Projetil novo : novos) {
            inimigosReveladosIds.add(novo.getId());
        }
        inimigosReveladosIds.retainAll(idsDe(projeteis));
    }

    private static Set<Integer> idsDe(List<Projetil> lista) {
        Set<Integer> ids = new HashSet<>();
        for (Projetil p : lista) {
            ids.add(p.getId());
        }
        return ids;
    }

    /**
     * Todos os projéteis adversários colidem entre si (incluindo balas pequenas).
     * Cada projétil tem "vida": o impacto reduz a vida de ambos pelo menor valor,
     * permitindo que várias balas reduzam o dano ou destruam um míssil grande.
     */
    private void tratarColisoesProjeteis() {
        for (int i = 0; i < projeteis.size(); i++) {
            Projetil primeiro = projeteis.get(i);
            for (int j = i + 1; j < projeteis.size(); j++) {
                Projetil segundo = projeteis.get(j);
                if (!primeiro.estaAtivo() || !segundo.estaAtivo()
                        || primeiro.getDono() == segundo.getDono()
                        || !primeiro.colideCom(segundo)) {
                    continue;
                }
                int danoTroca = Math.min(primeiro.getVida(), segundo.getVida());
                primeiro.receberDano(danoTroca);
                segundo.receberDano(danoTroca);
                barramento.publicar(EventoJogo.projetilAnulado(
                        (primeiro.getX() + segundo.getX()) / 2,
                        (primeiro.getY() + segundo.getY()) / 2));
            }
        }
        List<Projetil> fragmentos = new ArrayList<>();
        for (Projetil projetil : projeteis) {
            if (projetil.getTipo() == TipoDisparo.CLUSTER && !projetil.estaAtivo()) {
                fragmentarCluster(projetil, fragmentos);
            }
        }
        projeteis.removeIf(projetil -> !projetil.estaAtivo());
        projeteis.addAll(fragmentos);
    }

    private void tratarImpactos() {
        for (Projetil projetil : projeteis) {
            if (!projetil.estaAtivo()) {
                continue;
            }
            Nave alvo = projetil.getDono() == Lado.JOGADOR ? inimigo : jogador;
            if (alvo.estaViva() && projetil.colideCom(alvo.getX(), alvo.getY(), ConfiguracaoJogo.RAIO_NAVE)) {
                int dano = projetil.getDano();
                projetil.destruir();
                alvo.receberImpacto(dano);
                barramento.publicar(EventoJogo.naveAtingida(alvo, projetil));
                if (!alvo.estaViva()) {
                    aoDestruirNave(alvo);
                }
            }
        }
        projeteis.removeIf(projetil -> !projetil.estaAtivo());
    }

    private void aoDestruirNave(Nave nave) {
        if (vencedor != null) {
            return;
        }
        vencedor = nave.getLado().adversario();
        tempoEncerramento = ConfiguracaoJogo.ATRASO_FIM_PARTIDA;
        estatisticas.finalizar(tempoDecorrido, jogador.getVida(), inimigo.getVida());
        barramento.publicar(EventoJogo.naveDestruida(nave));
    }

    private void atualizarModoCliente(double deltaTempo) {
        if (vencedor == null) {
            tempoDecorrido += deltaTempo;
            controladorJogador.atualizar(jogador, this, deltaTempo);
            jogador.avancarPredicaoCliente(deltaTempo);
        } else {
            jogador.pararEntradas();
        }
        for (Projetil projetil : projeteis) {
            projetil.atualizar(deltaTempo);
        }
    }

    /** Aplica um snapshot autoritativo recebido do Host no Cliente LAN. */
    public void aplicarSnapshotCliente(ProtocoloLan.SnapshotMundo snap) {
        this.tempoDecorrido = snap.tempoDecorrido();
        if (snap.vencedor() != null) {
            this.vencedor = snap.vencedor();
        }

        boolean sincronizarAngulo = snap.vencedor() != null;
        jogador.aplicarEstadoRemoto(
                snap.jogadorX(), snap.jogadorY(), snap.jogadorAngulo(), sincronizarAngulo,
                snap.jogadorVida(), snap.jogadorEnergia(), snap.jogadorEsgotada(),
                snap.jogadorCarregando(), snap.jogadorEnergiaAcumulada(),
                snap.jogadorCarga(), snap.jogadorClaraoImpacto(), snap.jogadorRecargaHabilidade());

        inimigo.aplicarEstadoPublicoInimigo(
                snap.inimigoVida(), snap.inimigoRevelado(),
                snap.inimigoX(), snap.inimigoY(), snap.inimigoAngulo());

        List<ProtocoloLan.EstadoProjetil> remotos = snap.projeteis();
        Set<Integer> idsAtivos = new HashSet<>(remotos.size() * 2);
        List<Projetil> novaLista = new ArrayList<>(remotos.size());
        for (ProtocoloLan.EstadoProjetil ep : remotos) {
            idsAtivos.add(ep.id());
            Projetil existente = projeteisPorId.get(ep.id());
            if (existente != null) {
                existente.sincronizarRemoto(ep.x(), ep.y(), ep.vida());
                novaLista.add(existente);
            } else {
                Projetil novo = new Projetil(
                        ep.id(), ep.dono(), ep.tipo(), ep.vidaInicial(), ep.vida(),
                        ep.origemX(), ep.origemY(), ep.x(), ep.y(),
                        ep.velocidadeX(), ep.velocidadeY());
                projeteisPorId.put(ep.id(), novo);
                novaLista.add(novo);
                if (novo.getDono() == Lado.INIMIGO) {
                    // Primeira vez que o Cliente vê este projétil: ele acabou de cruzar a linha central
                    barramento.publicar(EventoJogo.projetilRevelado(novo));
                }
            }
        }
        projeteisPorId.keySet().retainAll(idsAtivos);
        projeteis.clear();
        projeteis.addAll(novaLista);
    }

    /** Reproduz no Cliente LAN um evento discreto enviado pelo Host (sons, efeitos e fim de partida). */
    public void aplicarEventoRemotoCliente(ProtocoloLan.EventoRemoto ev) {
        switch (ev.tipo()) {
            case PROJETIL_DISPARADO -> {
                if (ev.donoProjetil() == Lado.INIMIGO && ev.tipoDisparo() != null) {
                    // Disparo inimigo permanece oculto até cruzar o meio,
                    // mas publica o evento para som de disparo distante e contagem de estatísticas
                    Projetil oculto = new Projetil(
                            ev.idProjetil(), Lado.INIMIGO, ev.tipoDisparo(),
                            ev.potenciaProjetil(), ev.potenciaProjetil(),
                            ev.x(), ev.y(), ev.x(), ev.y(), 0, 0);
                    barramento.publicar(EventoJogo.projetilDisparado(oculto));
                    break;
                }
                Projetil p = projeteisPorId.get(ev.idProjetil());
                if (p == null && ev.tipoDisparo() != null && ev.donoProjetil() != null) {
                    double vel = ev.tipoDisparo().getVelocidade();
                    p = new Projetil(
                            ev.idProjetil(), ev.donoProjetil(), ev.tipoDisparo(),
                            ev.potenciaProjetil(), ev.potenciaProjetil(),
                            ev.x(), ev.y(), ev.x(), ev.y(),
                            Math.cos(ev.naveAngulo()) * vel, Math.sin(ev.naveAngulo()) * vel);
                    projeteisPorId.put(p.getId(), p);
                    projeteis.add(p);
                }
                if (p != null) {
                    barramento.publicar(EventoJogo.projetilDisparado(p));
                }
            }
            case PROJETIL_ANULADO -> barramento.publicar(EventoJogo.projetilAnulado(ev.x(), ev.y()));
            case HABILIDADE_ATIVADA -> {
                Nave usuaria = ev.ladoAlvoOuVencedor() == Lado.JOGADOR ? jogador : inimigo;
                barramento.publicar(EventoJogo.habilidadeAtivada(usuaria));
            }
            case NAVE_ATINGIDA -> {
                Nave alvo = ev.ladoAlvoOuVencedor() == Lado.JOGADOR ? jogador : inimigo;
                if (alvo == inimigo) {
                    inimigo.definirPosicaoRevelada(ev.naveX(), ev.naveY(), ev.naveAngulo());
                }
                Projetil removido = projeteisPorId.remove(ev.idProjetil());
                if (removido != null) {
                    projeteis.remove(removido);
                }
                if (ev.donoProjetil() != null && ev.tipoDisparo() != null) {
                    Projetil impacto = new Projetil(
                            ev.idProjetil(), ev.donoProjetil(), ev.tipoDisparo(),
                            ev.potenciaProjetil(), ev.potenciaProjetil(),
                            ev.x(), ev.y(), ev.x(), ev.y(), 0, 0);
                    barramento.publicar(EventoJogo.naveAtingida(alvo, impacto));
                }
            }
            case NAVE_DESTRUIDA -> {
                Nave alvo = ev.ladoAlvoOuVencedor() == Lado.JOGADOR ? jogador : inimigo;
                alvo.definirPosicaoRevelada(ev.naveX(), ev.naveY(), ev.naveAngulo());
                if (vencedor == null) {
                    vencedor = alvo.getLado().adversario();
                }
                barramento.publicar(EventoJogo.naveDestruida(alvo));
            }
            case FIM_DE_JOGO -> {
                this.vencedor = ev.ladoAlvoOuVencedor();
                estatisticas.aplicarAutoritativo(
                        ev.duracaoPartida(),
                        ev.disparosJogador(), ev.carregadosJogador(), ev.acertosJogador(),
                        ev.disparosInimigo(), ev.carregadosInimigo(), ev.acertosInimigo(),
                        ev.vidaFinalJogador(), ev.vidaFinalInimigo());
                this.finalizado = true;
            }
            default -> {
            }
        }
    }

    /** Remove os observadores criados para esta partida. */
    public void encerrar() {
        controladorJogador.encerrar();
        if (controladorInimigo != null) {
            controladorInimigo.encerrar();
        }
        estatisticas.encerrar();
    }

    public Nave getJogador() { return jogador; }
    public Nave getInimigo() { return inimigo; }
    public List<Projetil> getProjeteis() { return Collections.unmodifiableList(projeteis); }
    public Lado getVencedor() { return vencedor; }
    /** Alguém já foi destruído (a explosão ainda pode estar acontecendo). */
    public boolean terminou() { return vencedor != null; }
    /** Acabou a explosão: hora de mostrar a tela final. */
    public boolean estaFinalizado() { return finalizado; }
    public EstatisticasPartida getEstatisticas() { return estatisticas; }
    public double getTempoDecorrido() { return tempoDecorrido; }
}
