package duelo.configuracao;

import duelo.persistencia.RepositorioDados;

import java.util.Properties;
import java.util.Random;

/** Opções selecionadas no menu e compartilhadas com a partida. */
public final class ConfiguracoesPartida {

    private static ConfiguracoesPartida instancia;

    private final Random aleatorio = new Random();
    private Dificuldade dificuldade = Dificuldade.NORMAL;
    private Fase fase = Fase.TERRENO;
    private ModoJogo modoJogo = ModoJogo.SINGLEPLAYER_IA;
    private ModeloNave modeloJogador = ModeloNave.J35RP;
    private ModeloNave modeloInimigo = ModeloNave.J39RE;
    private String nomePiloto = criarNomePadrao();
    private String nomeAdversario = "HOSTIL";

    private ConfiguracoesPartida() {
        carregarPreferencias();
    }

    private void carregarPreferencias() {
        Properties props = RepositorioDados.obterInstancia().carregarPreferencias();
        String nomeSalvo = props.getProperty("nomePiloto");
        if (nomeSalvo != null && !nomeSalvo.isBlank()) {
            String limpo = nomeSalvo.trim().toUpperCase();
            this.nomePiloto = limpo.length() > 16 ? limpo.substring(0, 16) : limpo;
        }
        String modeloSalvo = props.getProperty("modeloJogador");
        if (modeloSalvo != null) {
            try {
                this.modeloJogador = ModeloNave.valueOf(modeloSalvo.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }
        String dificuldadeSalva = props.getProperty("dificuldade");
        if (dificuldadeSalva != null) {
            try {
                this.dificuldade = Dificuldade.valueOf(dificuldadeSalva.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }
        String faseSalva = props.getProperty("fase");
        if (faseSalva != null) {
            try {
                this.fase = Fase.valueOf(faseSalva.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (this.modeloInimigo == this.modeloJogador) {
            sortearModeloInimigo();
        }
    }

    private void salvarPreferencias() {
        RepositorioDados.obterInstancia().salvarPreferencias(nomePiloto, modeloJogador, dificuldade, fase);
    }

    public static synchronized ConfiguracoesPartida obterInstancia() {
        if (instancia == null) {
            instancia = new ConfiguracoesPartida();
        }
        return instancia;
    }

    public Dificuldade getDificuldade() {
        return dificuldade;
    }

    public void setDificuldade(Dificuldade dificuldade) {
        if (dificuldade != null) {
            this.dificuldade = dificuldade;
            salvarPreferencias();
        }
    }

    public Fase getFase() {
        return fase;
    }

    public void setFase(Fase fase) {
        this.fase = fase != null ? fase : Fase.TERRENO;
        salvarPreferencias();
    }

    public ModoJogo getModoJogo() {
        return modoJogo;
    }

    public void setModoJogo(ModoJogo modoJogo) {
        this.modoJogo = modoJogo != null ? modoJogo : ModoJogo.SINGLEPLAYER_IA;
    }

    public String getNomePiloto() {
        return nomePiloto;
    }

    public void setNomePiloto(String nomePiloto) {
        if (nomePiloto != null && !nomePiloto.isBlank()) {
            String limpo = nomePiloto.trim().toUpperCase();
            this.nomePiloto = limpo.length() > 16 ? limpo.substring(0, 16) : limpo;
            salvarPreferencias();
        }
    }

    public String getNomeAdversario() {
        return nomeAdversario;
    }

    public void setNomeAdversario(String nomeAdversario) {
        if (nomeAdversario == null || nomeAdversario.isBlank()) {
            this.nomeAdversario = "HOSTIL";
        } else {
            String limpo = nomeAdversario.trim().toUpperCase();
            this.nomeAdversario = limpo.length() > 16 ? limpo.substring(0, 16) : limpo;
        }
    }

    public ModeloNave getModeloJogador() {
        return modeloJogador;
    }

    public void setModeloJogador(ModeloNave modeloJogador) {
        if (modeloJogador != null) {
            this.modeloJogador = modeloJogador;
            if (!modoJogo.ehLan() && this.modeloInimigo == modeloJogador) {
                sortearModeloInimigo();
            }
            salvarPreferencias();
        }
    }

    /** Aplica modelo e fase recebidos do Host LAN sem sobrescrever as preferências locais salvas. */
    public void aplicarDaRede(ModeloNave modeloJogador, ModeloNave modeloInimigo, Fase fase) {
        if (modeloJogador != null) {
            this.modeloJogador = modeloJogador;
        }
        if (modeloInimigo != null) {
            this.modeloInimigo = modeloInimigo;
        }
        if (fase != null) {
            this.fase = fase;
        }
    }

    public ModeloNave getModeloInimigo() {
        return modeloInimigo;
    }

    public void setModeloInimigo(ModeloNave modeloInimigo) {
        if (modeloInimigo != null) {
            this.modeloInimigo = modeloInimigo;
        }
    }

    /** Escolhe uma sprite diferente da do jogador para o inimigo na próxima partida. */
    public void sortearModeloInimigo() {
        ModeloNave[] todos = ModeloNave.values();
        ModeloNave escolhido;
        do {
            escolhido = todos[aleatorio.nextInt(todos.length)];
        } while (escolhido == modeloJogador && todos.length > 1);
        this.modeloInimigo = escolhido;
    }

    private static String criarNomePadrao() {
        String usuario = System.getProperty("user.name", "PILOTO").trim().toUpperCase();
        if (usuario.isEmpty()) {
            return "PILOTO";
        }
        return usuario.length() > 14 ? usuario.substring(0, 14) : usuario;
    }
}
