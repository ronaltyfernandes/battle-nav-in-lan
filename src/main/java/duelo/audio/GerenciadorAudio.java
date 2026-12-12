package duelo.audio;

import duelo.configuracao.ConfiguracaoJogo;
import duelo.eventos.BarramentoEventos;
import duelo.eventos.EventoJogo;
import duelo.eventos.OuvinteEventoJogo;
import duelo.eventos.TipoEventoJogo;
import duelo.modelo.ClasseNave;
import duelo.modelo.Lado;
import duelo.modelo.Nave;
import duelo.modelo.ObservadorNave;
import duelo.modelo.Projetil;
import duelo.modelo.TipoDisparo;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Reproduz os efeitos sonoros a partir dos eventos publicados na partida.
 * Os arquivos WAV ficam carregados em memória e tocam numa thread separada.
 */
public final class GerenciadorAudio implements OuvinteEventoJogo {

    private record Amostra(AudioFormat formato, byte[] dados) {
    }

    private static final int MAX_CLIPES_SIMULTANEOS = 24;
    private static final double VOLUME_MESTRE = 0.85;

    private static GerenciadorAudio instancia;

    private final Map<Som, Amostra> amostras = new EnumMap<>(Som.class);
    private final ExecutorService executor = Executors.newSingleThreadExecutor(tarefa -> {
        Thread thread = new Thread(tarefa, "audio-duelo");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicInteger clipesAtivos = new AtomicInteger();
    private final BooleanProperty mudo = new SimpleBooleanProperty(false);

    private volatile boolean mudoAtivo;
    private volatile boolean disponivel = true;
    private volatile boolean motorDesejado;
    private Clip clipeMotor; // acessado apenas pela thread de áudio

    private GerenciadorAudio() {
        carregarSons();
        BarramentoEventos.obterInstancia().inscrever(this,
                TipoEventoJogo.PARTIDA_INICIADA,
                TipoEventoJogo.PARTIDA_ENCERRADA,
                TipoEventoJogo.JOGO_PAUSADO,
                TipoEventoJogo.JOGO_RETOMADO,
                TipoEventoJogo.PROJETIL_DISPARADO,
                TipoEventoJogo.PROJETIL_ANULADO,
                TipoEventoJogo.NAVE_ATINGIDA,
                TipoEventoJogo.NAVE_DESTRUIDA,
                TipoEventoJogo.HABILIDADE_ATIVADA,
                TipoEventoJogo.PROJETIL_REVELADO,
                TipoEventoJogo.FIM_DE_JOGO);
    }

    public static synchronized GerenciadorAudio obterInstancia() {
        if (instancia == null) {
            instancia = new GerenciadorAudio();
        }
        return instancia;
    }

    private void carregarSons() {
        for (Som som : Som.values()) {
            URL recurso = GerenciadorAudio.class.getResource(som.getCaminhoRecurso());
            if (recurso == null) {
                System.err.println("Som não encontrado: " + som.getCaminhoRecurso());
                continue;
            }
            try (AudioInputStream entrada = AudioSystem.getAudioInputStream(recurso)) {
                amostras.put(som, new Amostra(entrada.getFormat(), entrada.readAllBytes()));
            } catch (Exception erro) {
                System.err.println("Falha ao carregar " + som + ": " + erro);
            }
        }
    }

    // Reprodução

    public void tocar(Som som) {
        tocar(som, 1.0);
    }

    public void tocar(Som som, double ganho) {
        if (mudoAtivo || !disponivel) {
            return;
        }
        Amostra amostra = amostras.get(som);
        if (amostra == null) {
            return;
        }
        double volume = som.getVolume() * ganho;
        executor.execute(() -> reproduzir(amostra, volume));
    }

    private void reproduzir(Amostra amostra, double volume) {
        if (clipesAtivos.get() >= MAX_CLIPES_SIMULTANEOS) {
            return;
        }
        try {
            Clip clipe = AudioSystem.getClip();
            clipe.open(amostra.formato(), amostra.dados(), 0, amostra.dados().length);
            aplicarVolume(clipe, volume);
            clipesAtivos.incrementAndGet();
            clipe.addLineListener(evento -> {
                if (evento.getType() == LineEvent.Type.STOP) {
                    clipe.close();
                    clipesAtivos.decrementAndGet();
                }
            });
            clipe.start();
        } catch (Exception erro) {
            tratarFalha(erro);
        }
    }

    private void aplicarVolume(Clip clipe, double volume) {
        if (!clipe.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl controle = (FloatControl) clipe.getControl(FloatControl.Type.MASTER_GAIN);
        double linear = Math.max(0.0001, Math.min(1.0, volume * VOLUME_MESTRE));
        float decibeis = (float) (20.0 * Math.log10(linear));
        controle.setValue(Math.max(controle.getMinimum(), Math.min(controle.getMaximum(), decibeis)));
    }

    private void tratarFalha(Exception erro) {
        // Sem dispositivo de áudio: desativa para não repetir a falha a cada som
        if (erro instanceof IllegalArgumentException) {
            disponivel = false;
            System.err.println("Áudio indisponível, o jogo seguirá sem som: " + erro.getMessage());
        }
    }

    // Motor da aeronave (loop contínuo durante a partida)

    public void iniciarMotor() {
        motorDesejado = true;
        atualizarMotor();
    }

    public void pararMotor() {
        motorDesejado = false;
        atualizarMotor();
    }

    private void atualizarMotor() {
        executor.execute(() -> {
            boolean deveTocar = motorDesejado && !mudoAtivo && disponivel;
            if (deveTocar && clipeMotor == null) {
                Amostra amostra = amostras.get(Som.MOTOR);
                if (amostra == null) {
                    return;
                }
                try {
                    Clip clipe = AudioSystem.getClip();
                    clipe.open(amostra.formato(), amostra.dados(), 0, amostra.dados().length);
                    aplicarVolume(clipe, Som.MOTOR.getVolume());
                    clipe.loop(Clip.LOOP_CONTINUOUSLY);
                    clipeMotor = clipe;
                } catch (Exception erro) {
                    tratarFalha(erro);
                }
            } else if (!deveTocar && clipeMotor != null) {
                clipeMotor.stop();
                clipeMotor.close();
                clipeMotor = null;
            }
        });
    }

    // Mudo

    /** Liga/desliga todo o som. Chamar a partir da thread do JavaFX. */
    public void alternarMudo() {
        mudoAtivo = !mudoAtivo;
        mudo.set(mudoAtivo);
        atualizarMotor();
        if (!mudoAtivo) {
            tocar(Som.CLIQUE);
        }
    }

    /** Propriedade observável para a interface mostrar "SOM: LIGADO/DESLIGADO". */
    public BooleanProperty mudoProperty() {
        return mudo;
    }

    @Override
    public void aoOcorrerEvento(EventoJogo evento) {
        switch (evento.getTipo()) {
            case PARTIDA_INICIADA, JOGO_RETOMADO -> {
                if (evento.getTipo() == TipoEventoJogo.JOGO_RETOMADO) {
                    tocar(Som.RETOMAR);
                }
                iniciarMotor();
            }
            case PARTIDA_ENCERRADA -> pararMotor();
            case JOGO_PAUSADO -> {
                pararMotor();
                tocar(Som.PAUSA);
            }
            case PROJETIL_DISPARADO -> aoDisparar(evento.getProjetil());
            case PROJETIL_REVELADO -> aoRevelar(evento.getProjetil());
            case PROJETIL_ANULADO -> tocar(Som.CHOQUE);
            case NAVE_ATINGIDA -> aoAtingir(evento.getNave(), evento.getProjetil());
            case NAVE_DESTRUIDA -> tocar(Som.EXPLOSAO);
            case HABILIDADE_ATIVADA -> {
                Nave usuaria = evento.getNave();
                if (usuaria.getLado() == Lado.JOGADOR && usuaria.getClasse() == ClasseNave.INTERCEPTORA) {
                    tocar(Som.CHOQUE, 1.0);
                    tocar(Som.PING_RADAR, 1.0);
                }
            }
            case FIM_DE_JOGO -> tocar(evento.getVencedor() == Lado.JOGADOR ? Som.VITORIA : Som.DERROTA);
            default -> {
            }
        }
    }

    private void aoDisparar(Projetil projetil) {
        boolean missil = projetil.getTipo() == TipoDisparo.CARREGADO;
        if (projetil.getDono() == Lado.JOGADOR) {
            if (projetil.getTipo() == TipoDisparo.CLUSTER) {
                tocar(Som.MISSIL, 0.5);
            } else if (missil) {
                // Quanto maior o míssil (x2..x8), mais forte o som
                double fracao = (double) (projetil.getVidaInicial() - ConfiguracaoJogo.DANO_CARREGADO_MINIMO)
                        / (ConfiguracaoJogo.DANO_CARREGADO_MAXIMO - ConfiguracaoJogo.DANO_CARREGADO_MINIMO);
                tocar(Som.MISSIL, 0.6 + 0.4 * Math.max(0, Math.min(1, fracao)));
            } else {
                tocar(Som.TIRO);
            }
        }
    }

    private long ultimoSomReveladoNanos;

    /** Projétil inimigo cruzou a linha central: ouve-se o ping de radar e o disparo distante. */
    private void aoRevelar(Projetil projetil) {
        long agora = System.nanoTime();
        if (agora - ultimoSomReveladoNanos < 80_000_000L) {
            return; // leque de fragmentos não vira uma rajada de sons
        }
        ultimoSomReveladoNanos = agora;
        boolean missil = projetil.getTipo() == TipoDisparo.CARREGADO;
        tocar(Som.PING_RADAR);
        tocar(missil ? Som.MISSIL : Som.TIRO_DISTANTE, missil ? 0.35 : 1.0);
    }

    private void aoAtingir(Nave nave, Projetil projetil) {
        boolean missil = projetil.getTipo() == TipoDisparo.CARREGADO;
        double ganho = missil ? 1.0 : 0.75;
        tocar(nave.getLado() == Lado.JOGADOR ? Som.IMPACTO_JOGADOR : Som.IMPACTO_INIMIGO, ganho);
    }

    /**
     * Observador da nave do jogador: toca um "blip" a cada nível de carga do míssil
     * (x2..x8) e o alerta quando a energia esgota.
     */
    public ObservadorNave criarObservadorJogador() {
        return new ObservadorNave() {
            private int ultimaPotencia;
            private boolean estavaEsgotada;

            @Override
            public void aoMudarCarga(Nave nave) {
                int potencia = nave.getPotenciaCarga();
                if (potencia >= ConfiguracaoJogo.DANO_CARREGADO_MINIMO && potencia > ultimaPotencia) {
                    tocar(Som.carga(potencia));
                }
                ultimaPotencia = potencia;
            }

            @Override
            public void aoMudarEnergia(Nave nave) {
                boolean esgotada = nave.estaEsgotada();
                if (esgotada && !estavaEsgotada) {
                    tocar(Som.ALERTA_ENERGIA);
                }
                estavaEsgotada = esgotada;
            }
        };
    }

    /** Libera o áudio ao fechar a aplicação. */
    public void encerrar() {
        motorDesejado = false;
        atualizarMotor();
        executor.shutdown();
        try {
            executor.awaitTermination(300, TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrompido) {
            Thread.currentThread().interrupt();
        }
    }
}
