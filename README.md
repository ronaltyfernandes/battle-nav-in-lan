# Duelo Oculto - Operação Aérea

Jogo de combate aéreo tático por radar desenvolvido em **Java 17 + JavaFX 21 + Maven**, com modo solo contra IA e multiplayer 1v1 em rede local (LAN) usando **KryoNet**.

## Screenshots

| Combate na Arena | Lobby LAN | Tela de Fim de Jogo |
|---|---|---|
| ![Gameplay](screenShots/gameplay-POO.PNG) | ![Lobby LAN](screenShots/tela-lan-POO.PNG) | ![Tela Abatido](screenShots/tela%20abatido.PNG) |

## Requisitos

- **JDK 17 ou superior**
- **Maven** (ou suporte Maven integrado do IntelliJ IDEA)

## Como executar

### Pelo IntelliJ IDEA

1. Abra a pasta do projeto no IntelliJ IDEA.
2. Se o projeto ainda não estiver importado como Maven, clique com o botão direito em `pom.xml` e selecione **Add as Maven Project**.
3. Aguarde o download das dependências do JavaFX e do KryoNet.
4. Execute a classe `duelo.Inicializador` (ou utilize a configuração **Duelo Oculto - Operacao Aerea (Inicializador)** no topo da IDE).

> Execute `duelo.Inicializador` em vez de `duelo.Aplicacao` diretamente pela IDE para evitar erro de carregamento dos módulos do JavaFX. Em JDK 24 ou superior, mantenha o argumento `--enable-native-access=ALL-UNNAMED` nas opções da VM.

Também é possível rodar pela aba **Maven** do IntelliJ em `Plugins > javafx > javafx:run`.

### Pelo terminal com Maven

```bash
mvn javafx:run
```

### Executando ou gerando o `.jar`

O fat JAR pronto para execução já está na raiz do repositório (`duelo-oculto-lan-1.0.jar`, ao lado da pasta `dados/`):

```bash
java --enable-native-access=ALL-UNNAMED -jar duelo-oculto-lan-1.0.jar
```

Para recompilar e empacotar novamente:

```bash
mvn clean package
java --enable-native-access=ALL-UNNAMED -jar target/duelo-oculto-lan-1.0.jar
```

*(Em JDK 17 a 23 o parâmetro `--enable-native-access=ALL-UNNAMED` não é necessário.)*

## Controles e mecânicas

| Comando | Ação |
|---|---|
| W A S D / Setas | pilotar o caça no espaço aéreo aliado |
| Mouse / Q / E | mirar |
| Clique esquerdo / Espaço | disparo rápido (1 de dano e vida) |
| Segurar até 3,2 s e soltar | míssil carregado (2 a 8 de dano e vida) |
| Shift / Clique direito | poder especial da classe (recarga de 9 s) |
| P / ESC | pausar e retomar partida |
| ENTER | iniciar no menu ou confirmar ação |
| F1 (no menu) | abrir tela de comandos e regras |
| H (no menu) | abrir histórico de missões persistido |
| M | ligar ou desligar o som |

- Cada aeronave possui **8 pontos de blindagem**.
- O oponente permanece oculto na névoa de guerra: seus disparos só aparecem na tela e emitem o alerta de radar quando cruzam a linha central da arena.
- Projéteis opostos colidem entre si e descontam vida um do outro, permitindo enfraquecer ou derrubar mísseis pesados com tiros normais.

### Classes de naves

| Classe | Modelos | Poder especial |
|---|---|---|
| **Interceptora** | E1105, J39RE, J35RP | **Flares:** absorve até 6 pontos de vida dos projéteis hostis visíveis num raio de 150 |
| **Assalto** | A21RV3, DB5, E128 | **Cluster:** dispara um projétil de 3 de vida que se divide em 5 tiros em leque ao cruzar a linha central ou ao colidir |

## Multiplayer em Rede Local (LAN)

No menu principal, clique em **OPERAR EM REDE (LAN)**:

- **Host (Criar Sala):** abre um `Server` do KryoNet na porta TCP `45454` (partida) e na porta UDP `45455` (descoberta de salas). O Host processa a física, as colisões e o placar, espelhando verticalmente as coordenadas enviadas ao Cliente para que os dois joguem na metade inferior da tela sem revelar a posição inimiga na névoa de guerra.
- **Cliente (Entrar em Sala):** busca salas abertas na rede local via UDP (`45455`) ou conecta pelo IP e porta do Host (aceita `127.0.0.1` para testar duas janelas na mesma máquina).
- **IPs locais:** `DescobertaLan` lista os endereços IPv4 da máquina dando prioridade para Wi-Fi/Ethernet e deixando adaptadores virtuais (WSL, Hyper-V, Docker, VirtualBox e VMware) por último.
- **Firewall:** na primeira execução em rede local, libere o acesso do Java nas portas **TCP 45454** e **UDP 45455**.

## Sincronização de Rede (KryoNet + JavaFX)

Como a interface e o `AnimationTimer` do JavaFX rodam na thread principal da UI, a comunicação de rede fica nas threads do KryoNet e troca mensagens com o jogo por uma fila concorrente (`ConcurrentLinkedQueue`), evitando travamentos e problemas de concorrência no `Mundo`:

1. **Protocolo (`ProtocoloLan`):** mensagens binárias registradas no Kryo (versão 3), incluindo conexão inicial (`Ola`, `BemVindo`, `IniciarPartida`), atualização contínua (`InputJogador` do Cliente para o Host e `SnapshotMundo` do Host para o Cliente) e controle (`EventoRemoto`, `PausaRemota`, `PedidoRevanche`, `Desconectar`).
2. **Conexão (`ConexaoLan`):** mantém o `Server` ou `Client` ativo, mede o ping (RTT) pelo próprio KryoNet e coloca os pacotes recebidos na fila sem tocar direto nas entidades da partida.
3. **Ciclo do quadro (`SessaoLan` + `MotorJogo`):**
   - Antes de atualizar o quadro, a thread do JavaFX consome a fila de pacotes recebidos.
   - O Host simula o movimento, tiros, habilidades e colisões; o Cliente atualiza a tela a partir dos snapshots recebidos.
   - Ao final do quadro, o Host envia o `SnapshotMundo` espelhado (omitindo sua posição real e só enviando tiros após cruzarem a linha central) e o Cliente envia seu `InputJogador`.

## Persistência de Dados

Os dados ficam salvos na pasta `dados/` (já preenchida no repositório e copiada automaticamente pelo `.jar` se não existir no diretório de execução):

- `dados/preferencias.properties`: guarda nome do piloto, caça selecionado, dificuldade da IA e cenário escolhido.
- `dados/historico_partidas.csv`: guarda o histórico de partidas concluídas, consultado na tela **Registro de Missões** (`[H]` no menu).

## Estrutura de pacotes

- `duelo.modelo`: entidades da partida (`Nave`, `Projetil`, `ClasseNave`, `TipoDisparo`, `Lado`, `ObservadorNave`).
- `duelo.nucleo`: loop do jogo (`MotorJogo`), regras e colisões (`Mundo`), leitura de teclado/mouse (`GerenciadorEntrada`) e estatísticas.
- `duelo.controle`: controle pelo jogador local e pela IA.
- `duelo.eventos`: publicação e escuta de eventos entre mundo, som, telas e rede.
- `duelo.persistencia`: leitura e gravação de preferências e histórico (`RepositorioDados`, `RegistroPartida`).
- `duelo.rede`: busca de salas, protocolo KryoNet, conexão TCP, espelhamento da arena e controle da sessão LAN.
- `duelo.visao` e `duelo.audio`: telas JavaFX, renderização da arena e efeitos sonoros.