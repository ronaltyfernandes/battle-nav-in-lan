package duelo.rede;

import duelo.controle.ControladorNave;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.nucleo.Mundo;

/** Aplica na nave remota do Host as entradas recebidas do Cliente via LAN. */
public final class ControladorRemoto implements ControladorNave {

    private double movimentoX;
    private double movimentoY;
    private double anguloMira = Lado.INIMIGO.getAnguloFrontal();
    private boolean gatilhoPressionado;
    private boolean habilidadePressionada;

    public void definirIntencao(double movimentoX, double movimentoY, double anguloMira,
                                boolean gatilhoPressionado, boolean habilidadePressionada) {
        this.movimentoX = movimentoX;
        this.movimentoY = movimentoY;
        this.anguloMira = anguloMira;
        this.gatilhoPressionado = gatilhoPressionado;
        this.habilidadePressionada = habilidadePressionada;
    }

    public void limpar() {
        this.movimentoX = 0;
        this.movimentoY = 0;
        this.anguloMira = Lado.INIMIGO.getAnguloFrontal();
        this.gatilhoPressionado = false;
        this.habilidadePressionada = false;
    }

    @Override
    public void atualizar(Nave nave, Mundo mundo, double deltaTempo) {
        nave.definirMovimento(movimentoX, movimentoY);
        nave.definirAnguloMira(anguloMira);
        nave.definirGatilhoPressionado(gatilhoPressionado);
        nave.definirHabilidadePressionada(habilidadePressionada);
    }
}
