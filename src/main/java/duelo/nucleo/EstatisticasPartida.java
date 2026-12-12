package duelo.nucleo;

import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.Lado;
import duelo.modelo.Projetil;
import duelo.modelo.TipoDisparo;

/** Contabiliza disparos e acertos da partida para o relatório final. */
public class EstatisticasPartida implements OuvinteEventoJogo {

    private final int[] disparos = new int[Lado.values().length];
    private final int[] disparosCarregados = new int[Lado.values().length];
    private final int[] acertos = new int[Lado.values().length];
    private double duracao;
    private int vidaRestanteJogador;
    private int vidaRestanteInimigo;

    public EstatisticasPartida() {
        BarramentoEventos.obterInstancia().inscrever(
                this, TipoEventoJogo.PROJETIL_DISPARADO, TipoEventoJogo.NAVE_ATINGIDA);
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        Projetil projetil = evento.getProjetil();
        int indiceLado = projetil.getDono().ordinal();
        if (evento.getTipo() == TipoEventoJogo.PROJETIL_DISPARADO) {
            disparos[indiceLado]++;
            if (projetil.getTipo() == TipoDisparo.CARREGADO) {
                disparosCarregados[indiceLado]++;
            }
        } else if (evento.getTipo() == TipoEventoJogo.NAVE_ATINGIDA) {
            acertos[indiceLado]++;
        }
    }

    void finalizar(double duracao, int vidaRestanteJogador, int vidaRestanteInimigo) {
        this.duracao = duracao;
        this.vidaRestanteJogador = vidaRestanteJogador;
        this.vidaRestanteInimigo = vidaRestanteInimigo;
    }

    /** Aplica no Cliente LAN os números finais contabilizados pelo Host. */
    public void aplicarAutoritativo(double duracao,
                                    int disparosJogador, int carregadosJogador, int acertosJogador,
                                    int disparosInimigo, int carregadosInimigo, int acertosInimigo,
                                    int vidaRestanteJogador, int vidaRestanteInimigo) {
        this.duracao = duracao;
        this.disparos[Lado.JOGADOR.ordinal()] = disparosJogador;
        this.disparosCarregados[Lado.JOGADOR.ordinal()] = carregadosJogador;
        this.acertos[Lado.JOGADOR.ordinal()] = acertosJogador;
        this.disparos[Lado.INIMIGO.ordinal()] = disparosInimigo;
        this.disparosCarregados[Lado.INIMIGO.ordinal()] = carregadosInimigo;
        this.acertos[Lado.INIMIGO.ordinal()] = acertosInimigo;
        this.vidaRestanteJogador = vidaRestanteJogador;
        this.vidaRestanteInimigo = vidaRestanteInimigo;
    }

    public void encerrar() {
        BarramentoEventos.obterInstancia().desinscrever(this);
    }

    public int getDisparos(Lado lado) { return disparos[lado.ordinal()]; }
    public int getDisparosCarregados(Lado lado) { return disparosCarregados[lado.ordinal()]; }
    public int getAcertos(Lado lado) { return acertos[lado.ordinal()]; }

    public double getDuracao() { return duracao; }
    public int getVidaRestanteJogador() { return vidaRestanteJogador; }
    public int getVidaRestanteInimigo() { return vidaRestanteInimigo; }
}
