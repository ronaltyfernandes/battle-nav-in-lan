package duelo.eventos;

import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.Projetil;
import duelo.nucleo.EstatisticasPartida;

/**
 * Um acontecimento do jogo. Criado pelos métodos de fábrica estáticos.
 * Campos que não fazem sentido para o tipo ficam nulos.
 */
public final class EventoJogo {

    private final TipoEventoJogo tipo;
    private final Nave nave;
    private final Projetil projetil;
    private final Lado vencedor;
    private final EstatisticasPartida estatisticas;
    private final double x;
    private final double y;

    private EventoJogo(TipoEventoJogo tipo, Nave nave, Projetil projetil,
                       Lado vencedor, EstatisticasPartida estatisticas, double x, double y) {
        this.tipo = tipo;
        this.nave = nave;
        this.projetil = projetil;
        this.vencedor = vencedor;
        this.estatisticas = estatisticas;
        this.x = x;
        this.y = y;
    }

    public static EventoJogo partidaIniciada() {
        return new EventoJogo(TipoEventoJogo.PARTIDA_INICIADA, null, null, null, null, 0, 0);
    }

    /** A partida em andamento foi interrompida ou terminou (o laço do jogo parou). */
    public static EventoJogo partidaEncerrada() {
        return new EventoJogo(TipoEventoJogo.PARTIDA_ENCERRADA, null, null, null, null, 0, 0);
    }

    public static EventoJogo jogoPausado() {
        return new EventoJogo(TipoEventoJogo.JOGO_PAUSADO, null, null, null, null, 0, 0);
    }

    public static EventoJogo jogoRetomado() {
        return new EventoJogo(TipoEventoJogo.JOGO_RETOMADO, null, null, null, null, 0, 0);
    }

    public static EventoJogo projetilDisparado(Projetil projetil) {
        return new EventoJogo(TipoEventoJogo.PROJETIL_DISPARADO, null, projetil, null, null,
                projetil.getX(), projetil.getY());
    }

    /** Dois projéteis se anularam no ponto (x, y). */
    public static EventoJogo projetilAnulado(double x, double y) {
        return new EventoJogo(TipoEventoJogo.PROJETIL_ANULADO, null, null, null, null, x, y);
    }

    public static EventoJogo naveAtingida(Nave alvo, Projetil projetil) {
        return new EventoJogo(TipoEventoJogo.NAVE_ATINGIDA, alvo, projetil, null, null,
                projetil.getX(), projetil.getY());
    }

    public static EventoJogo naveDestruida(Nave nave) {
        return new EventoJogo(TipoEventoJogo.NAVE_DESTRUIDA, nave, null, null, null, nave.getX(), nave.getY());
    }

    public static EventoJogo projetilRevelado(Projetil projetil) {
        return new EventoJogo(TipoEventoJogo.PROJETIL_REVELADO, null, projetil, null, null,
                projetil.getX(), projetil.getY());
    }

    public static EventoJogo habilidadeAtivada(Nave nave) {
        return new EventoJogo(TipoEventoJogo.HABILIDADE_ATIVADA, nave, null, null, null, nave.getX(), nave.getY());
    }

    public static EventoJogo fimDeJogo(Lado vencedor, EstatisticasPartida estatisticas) {
        return new EventoJogo(TipoEventoJogo.FIM_DE_JOGO, null, null, vencedor, estatisticas, 0, 0);
    }

    public TipoEventoJogo getTipo() { return tipo; }
    public Nave getNave() { return nave; }
    public Projetil getProjetil() { return projetil; }
    public Lado getVencedor() { return vencedor; }
    public EstatisticasPartida getEstatisticas() { return estatisticas; }
    public double getX() { return x; }
    public double getY() { return y; }
}
