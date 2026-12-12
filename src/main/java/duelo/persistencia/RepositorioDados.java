package duelo.persistencia;

import duelo.configuracao.Dificuldade;
import duelo.configuracao.Fase;
import duelo.configuracao.ModeloNave;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Gerencia a persistência local de preferências do piloto e histórico de partidas
 * na pasta {@code dados/}, com cópia automática dos arquivos iniciais do JAR quando ausentes.
 */
public final class RepositorioDados {

    private static final Path DIRETORIO_DADOS = Path.of("dados");
    private static final Path ARQUIVO_PREFERENCIAS = DIRETORIO_DADOS.resolve("preferencias.properties");
    private static final Path ARQUIVO_HISTORICO = DIRETORIO_DADOS.resolve("historico_partidas.csv");
    private static final String CABECALHO_HISTORICO =
            "dataHora;modo;fase;adversario;modeloJogador;modeloInimigo;vitoria;duracaoSegundos;disparosJogador;acertosJogador;vidaRestante";

    private static final String RECURSO_PREFERENCIAS = "/duelo/dados/preferencias.properties";
    private static final String RECURSO_HISTORICO = "/duelo/dados/historico_partidas.csv";

    private static RepositorioDados instancia;

    private String ultimoErro;

    private RepositorioDados() {
    }

    public static synchronized RepositorioDados obterInstancia() {
        if (instancia == null) {
            instancia = new RepositorioDados();
        }
        return instancia;
    }

    public synchronized String getUltimoErro() {
        return ultimoErro;
    }

    public synchronized void limparErro() {
        ultimoErro = null;
    }

    public synchronized Properties carregarPreferencias() {
        Properties props = new Properties();
        try {
            garantirArquivoInicial(ARQUIVO_PREFERENCIAS, RECURSO_PREFERENCIAS, null);
            if (Files.exists(ARQUIVO_PREFERENCIAS)) {
                try (BufferedReader leitor = Files.newBufferedReader(ARQUIVO_PREFERENCIAS, StandardCharsets.UTF_8)) {
                    props.load(leitor);
                }
            }
            ultimoErro = null;
        } catch (IOException | SecurityException | IllegalArgumentException erro) {
            ultimoErro = "Não foi possível carregar as preferências salvas na pasta 'dados'. Usando valores padrão.";
        }
        return props;
    }

    public synchronized boolean salvarPreferencias(String nomePiloto, ModeloNave modelo,
                                                   Dificuldade dificuldade, Fase fase) {
        Properties props = new Properties();
        props.setProperty("nomePiloto", nomePiloto != null ? nomePiloto : "PILOTO");
        props.setProperty("modeloJogador", (modelo != null ? modelo : ModeloNave.J35RP).name());
        props.setProperty("dificuldade", (dificuldade != null ? dificuldade : Dificuldade.NORMAL).name());
        props.setProperty("fase", (fase != null ? fase : Fase.TERRENO).name());

        try {
            Files.createDirectories(DIRETORIO_DADOS);
            try (OutputStream saida = Files.newOutputStream(ARQUIVO_PREFERENCIAS)) {
                props.store(saida, "Preferencias do piloto (Duelo Oculto - Operacao Aerea)");
            }
            ultimoErro = null;
            return true;
        } catch (IOException | SecurityException erro) {
            ultimoErro = "Não foi possível salvar as preferências na pasta 'dados'. Verifique as permissões de escrita.";
            return false;
        }
    }

    public synchronized List<RegistroPartida> carregarHistorico() {
        List<RegistroPartida> registros = new ArrayList<>();
        try {
            garantirArquivoInicial(ARQUIVO_HISTORICO, RECURSO_HISTORICO, CABECALHO_HISTORICO + System.lineSeparator());
            if (!Files.exists(ARQUIVO_HISTORICO)) {
                ultimoErro = null;
                return registros;
            }
            boolean linhaIgnorada = false;
            try (BufferedReader leitor = Files.newBufferedReader(ARQUIVO_HISTORICO, StandardCharsets.UTF_8)) {
                String linha;
                boolean primeiraLinha = true;
                while ((linha = leitor.readLine()) != null) {
                    if (linha.isBlank()) {
                        continue;
                    }
                    if (primeiraLinha && linha.startsWith("dataHora;")) {
                        primeiraLinha = false;
                        continue;
                    }
                    primeiraLinha = false;
                    try {
                        registros.add(RegistroPartida.deLinhaCsv(linha));
                    } catch (IllegalArgumentException erroLinha) {
                        linhaIgnorada = true;
                    }
                }
            }
            Collections.reverse(registros);
            ultimoErro = linhaIgnorada
                    ? "Alguns registros inválidos do histórico foram ignorados ao carregar o arquivo."
                    : null;
        } catch (IOException | SecurityException erro) {
            ultimoErro = "Não foi possível ler o histórico de partidas na pasta 'dados'.";
        }
        return registros;
    }

    public synchronized boolean registrarPartida(RegistroPartida registro) {
        if (registro == null) {
            return false;
        }
        try {
            garantirArquivoInicial(ARQUIVO_HISTORICO, RECURSO_HISTORICO, CABECALHO_HISTORICO + System.lineSeparator());
            boolean precisaCabecalho = !Files.exists(ARQUIVO_HISTORICO) || Files.size(ARQUIVO_HISTORICO) == 0;
            try (BufferedWriter escritor = Files.newBufferedWriter(
                    ARQUIVO_HISTORICO, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                if (precisaCabecalho) {
                    escritor.write(CABECALHO_HISTORICO);
                    escritor.newLine();
                }
                escritor.write(registro.paraLinhaCsv());
                escritor.newLine();
            }
            ultimoErro = null;
            return true;
        } catch (IOException | SecurityException erro) {
            ultimoErro = "Não foi possível gravar o resultado da partida no histórico em 'dados'.";
            return false;
        }
    }

    public synchronized boolean limparHistorico() {
        try {
            Files.createDirectories(DIRETORIO_DADOS);
            try (BufferedWriter escritor = Files.newBufferedWriter(
                    ARQUIVO_HISTORICO, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                escritor.write(CABECALHO_HISTORICO);
                escritor.newLine();
            }
            ultimoErro = null;
            return true;
        } catch (IOException | SecurityException erro) {
            ultimoErro = "Não foi possível limpar o histórico de partidas na pasta 'dados'.";
            return false;
        }
    }

    private void garantirArquivoInicial(Path destino, String recursoClasspath, String conteudoPadrao) throws IOException {
        if (Files.exists(destino)) {
            return;
        }
        Files.createDirectories(DIRETORIO_DADOS);
        try (InputStream entrada = RepositorioDados.class.getResourceAsStream(recursoClasspath)) {
            if (entrada != null) {
                try (BufferedReader leitor = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8));
                     BufferedWriter escritor = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
                    String linha;
                    while ((linha = leitor.readLine()) != null) {
                        escritor.write(linha);
                        escritor.newLine();
                    }
                }
                return;
            }
        }
        if (conteudoPadrao != null) {
            Files.writeString(destino, conteudoPadrao, StandardCharsets.UTF_8);
        }
    }
}
