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
    /** Local (n\u00e3o vai pela rede): proj\u00e9til inimigo cruzou a linha central e ficou vis\u00edvel/aud\u00edvel. */
    PROJETIL_REVELADO
}
