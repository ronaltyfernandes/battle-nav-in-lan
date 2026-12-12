package duelo.modelo;

/** Recebe notificações de mudança de estado de uma nave (vida, energia, carga e habilidade). */
public interface ObservadorNave {

    default void aoMudarVida(Nave nave) {
    }

    default void aoMudarEnergia(Nave nave) {
    }

    default void aoMudarCarga(Nave nave) {
    }

    default void aoMudarHabilidade(Nave nave) {
    }

    default void aoSerDestruida(Nave nave) {
    }
}
