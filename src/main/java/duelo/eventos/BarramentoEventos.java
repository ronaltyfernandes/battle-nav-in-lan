package duelo.eventos;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Central de publicação e escuta de eventos da partida entre camadas. */
public final class BarramentoEventos {

    private static BarramentoEventos instancia;

    private final Map<TipoEventoJogo, List<OuvinteEventoJogo>> ouvintes =
            new EnumMap<>(TipoEventoJogo.class);

    private BarramentoEventos() {
        for (TipoEventoJogo tipo : TipoEventoJogo.values()) {
            // CopyOnWriteArrayList: permite se desinscrever durante a notificação
            ouvintes.put(tipo, new CopyOnWriteArrayList<>());
        }
    }

    public static synchronized BarramentoEventos obterInstancia() {
        if (instancia == null) {
            instancia = new BarramentoEventos();
        }
        return instancia;
    }

    /** Inscreve o observador nos tipos de evento informados. */
    public void inscrever(OuvinteEventoJogo ouvinte, TipoEventoJogo... tipos) {
        for (TipoEventoJogo tipo : tipos) {
            List<OuvinteEventoJogo> lista = ouvintes.get(tipo);
            if (!lista.contains(ouvinte)) {
                lista.add(ouvinte);
            }
        }
    }

    /** Remove o observador de todos os tipos de evento. */
    public void desinscrever(OuvinteEventoJogo ouvinte) {
        for (List<OuvinteEventoJogo> lista : ouvintes.values()) {
            lista.remove(ouvinte);
        }
    }

    /** Notifica todos os observadores inscritos no tipo do evento. */
    public void publicar(EventoJogo evento) {
        for (OuvinteEventoJogo ouvinte : ouvintes.get(evento.getTipo())) {
            ouvinte.aoOcorrerEvento(evento);
        }
    }
}
