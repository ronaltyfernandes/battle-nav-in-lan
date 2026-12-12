package duelo.controle;

import duelo.modelo.Nave;
import duelo.nucleo.Mundo;

/** Define os comandos aplicados a uma nave a cada quadro da partida. */
public interface ControladorNave {

    void atualizar(Nave nave, Mundo mundo, double deltaTempo);

    /** Libera recursos (ex.: se desinscrever do BarramentoEventos). */
    default void encerrar() {
    }
}
