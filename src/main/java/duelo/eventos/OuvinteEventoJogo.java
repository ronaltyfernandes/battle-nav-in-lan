package duelo.eventos;

/** Recebe eventos publicados no BarramentoEventos. */
@FunctionalInterface
public interface OuvinteEventoJogo {
    void aoOcorrerEvento(EventoJogo evento);
}
