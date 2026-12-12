package duelo.eventos;

/** Tipos de evento publicados durante a partida. */
public enum TipoEventoJogo {
    PARTIDA_INICIADA,
    PARTIDA_ENCERRADA,
    JOGO_PAUSADO,
    JOGO_RETOMADO,
    PROJETIL_DISPARADO,
    PROJETIL_ANULADO,
    NAVE_ATINGIDA,
    NAVE_DESTRUIDA,
    FIM_DE_JOGO,
    HABILIDADE_ATIVADA,
    /** Disparado localmente quando um projétil inimigo cruza a linha central. */
    PROJETIL_REVELADO
}
