# Capítulo 13: Definições e preferências

A página **Definições** contém as preferências, os controlos do perfil, as cópias de segurança, os feeds de calendário, as notificações e a comunicação de problemas. Abra-a a partir da barra lateral ou do menu do perfil.

---

## Guardar as preferências

No canto superior direito da página existem dois botões:
*   **«Guardar alterações»**: fica **verde** quando há alterações por guardar (tema, idioma, cópia de segurança automática) e está desativado quando tudo está guardado.
*   **«Repor predefinições»**: repõe as definições nos valores originais (após confirmação).

As outras secções (perfil do espaço de trabalho, palavra-passe, notificações, exportações) atuam **de imediato**, sem passar por «Guardar alterações».

---

## Aspeto

### Tema
Escolha entre dois temas visuais:
*   **Claro**: interface limpa e luminosa.
*   **Escuro**: interface mais escura, que descansa a vista com pouca luz.

A alteração é mostrada **de imediato** como pré-visualização; clique em **«Guardar alterações»** para a tornar permanente.

### Zoom da interface
Aumenta ou reduz toda a interface, de 25% a 200%. Aplica-se de imediato e fica guardado neste computador. Pelo teclado: **Ctrl +** e **Ctrl −** (**Cmd** no macOS) passam ao nível seguinte e **Ctrl 0** regressa a 100%.

### Densidade
**Compacta** (a predefinição) mostra mais linhas nas tabelas e no gráfico de Gantt; **Confortável** deixa mais espaço entre os elementos. Aplica-se de imediato e fica guardada neste computador.

### Idioma
Escolha um dos idiomas disponíveis, cada um apresentado com o seu próprio nome (por exemplo, **Deutsch** ou **Français**). A interface, as datas e os montantes são atualizados de imediato e as Guias abrem no mesmo idioma; guarde para manter a escolha no arranque seguinte.

> **Nota:** o idioma deste **Guia** é escolhido separadamente, com o seletor no topo da página Guias.

---

## Perfil do espaço de trabalho

Um conjunto de cartões com os perfis disponíveis (p. ex., **Pessoal**, **Operações de equipa**, **PM / PMO simplificado**, **Sem fins lucrativos e donativos**, **Concursos e subvenções**, **Agência / consultoria**, **Consórcio de I&D**). Cada cartão mostra uma descrição e os módulos associados; o ativo tem uma margem azul e um visto. Clique num cartão para o ativar: a escolha é guardada de imediato.

### Módulos
Por baixo dos perfis, os interruptores **Módulos** ativam ou desativam **Planeamento** (páginas Gantt e Recursos), **Finanças**, **Subvenções** e **Carteira**. Um módulo desativado sai do menu; Finanças e Subvenções também fecham os seus dados até os voltar a ativar. Nada é apagado: ao reativar o módulo, encontra tudo como estava. Escolher um perfil define os módulos desse perfil; enquanto não escolher um perfil nem tocar num interruptor, todos os módulos ficam ativos. Também pode escolher o perfil ao criar o seu perfil de utilizador (Capítulo 1).

---

## Fluxo de trabalho

O cartão **Fluxo de trabalho** decide que mudanças de estado cada tipo de tarefa permite, para todo o espaço de trabalho.
*   Escolha o **Tipo de tarefa**: a tabela tem uma linha para o estado de partida e uma coluna para o estado de chegada.
*   Assinale as mudanças permitidas e prima **Guardar fluxo de trabalho**. Por exemplo, para os erros pode permitir só «Por fazer → Em curso» e «Em curso → Concluído».
*   Um tipo sem nada assinalado fica **livre**: pode passar para qualquer estado. **Permitir qualquer mudança** volta a essa situação.

Com um fluxo definido, o Kanban e o editor propõem só os estados permitidos e o LibrePM recusa as outras mudanças, venham de onde vierem.

## Segurança

### Alterar palavra-passe
Preencha **Palavra-passe atual**, **Nova palavra-passe** e **Confirmar palavra-passe** (cada campo tem um botão de olho para mostrar ou ocultar o texto) e, em seguida, clique em **«Alterar palavra-passe»**.
*   A nova palavra-passe tem de ter pelo menos **4 caracteres** e os dois campos têm de coincidir.
*   Se o seu perfil ainda não tiver palavra-passe, deixe «Palavra-passe atual» vazio.

### Remover palavra-passe
O botão **«Remover palavra-passe»** remove a palavra-passe do seu perfil; requer a sua **Palavra-passe atual**. Sem palavra-passe, qualquer pessoa que utilize o computador pode abrir o seu perfil.

> **Esqueceu-se da palavra-passe?** Pode repô-la a partir do ecrã de início de sessão, confirmando o seu nome de utilizador (capítulo 1).

---

## Calendário externo (iCal)

O LibrePM disponibiliza um **feed iCal** pessoal com:
*   as tarefas **atribuídas a si**, não arquivadas, que têm prazo ou início previsto;
*   os **marcos** dos projetos que pode ler, com o símbolo ◆ antes do título.

No cartão encontra:
*   **Ligação**: o seu endereço pessoal, só de leitura, com o botão **Copiar**. Por baixo aparece quando um calendário a leu pela última vez.
*   **Regenerar token**: cria uma nova ligação após confirmação; a anterior deixa de funcionar.
*   **Desativar o feed**: após confirmação, a ligação deixa de funcionar de imediato e o cartão indica-o. **Ativar com uma nova ligação** volta a ligar o feed com um endereço novo.

> **Acessibilidade da ligação:** a ligação aponta para o backend que está a ser executado no seu computador (`localhost`). Funciona com aplicações de calendário instaladas no mesmo computador enquanto o LibrePM estiver aberto; os serviços online, como o Google Calendar, não a conseguem alcançar.

A página Integrações mostra o mesmo cartão (Capítulo 12).

---

## Ligação à base de dados

Na aplicação de ambiente de trabalho, escolha **SQLite** local ou **MariaDB** partilhada. **Base de dados ativa** identifica o motor efetivamente em uso; o formulário descreve a configuração a aplicar.

1. Selecione o **Tipo de base de dados**. Para MariaDB, introduza **Anfitrião**, **Porta**, **Nome da base de dados**, **Utilizador da base de dados** e **Palavra-passe da base de dados**. Todos os campos continuam editáveis para corrigir erros.
2. Mantenha ativada a opção **TLS com verificação do certificado e do nome do anfitrião** para uma ligação protegida. Desative-a apenas numa rede de teste controlada.
3. Clique em **Testar ligação**: verifica o acesso e a compatibilidade sem alterar o esquema remoto. As bases de dados não relacionadas ou incompatíveis são recusadas.
4. Uma base de dados vazia oferece **Inicializar esquema vazio**. A confirmação do sistema cria apenas o esquema do LibrePM: não é copiado nenhum dado do SQLite. A inicialização mantém-se mesmo que a mudança de ligação falhe posteriormente.
5. Clique em **Aplicar e reiniciar** e confirme. A aplicação reinicia o seu backend local e exige um novo início de sessão na base de dados selecionada. A configuração é guardada após a verificação do backend. Em caso de falha, tenta restaurar a ligação anterior; corrija as definições e tente novamente.

**Memorizar a palavra-passe no porta-chaves do sistema** só está disponível com um armazenamento protegido do sistema operativo. Caso contrário, a palavra-passe fica em memória durante a sessão: volte a abrir **Configura database** na janela de arranque e introduza-a novamente. As palavras-passe nunca são guardadas em texto simples; deixar o campo vazio mantém uma palavra-passe disponível apenas para o mesmo destino. Alterar o anfitrião, a porta, a base de dados, o nome de utilizador ou o TLS obriga a introduzi-la novamente.

**Recuperação:** quando o servidor está inacessível ou as definições estão erradas, **Configura database** continua acessível antes do início de sessão. Corrija os campos ou selecione SQLite e aplique. Regressar ao SQLite abre a base de dados local preservada; os dados remotos ficam no servidor. A mudança não funde nem transfere bases de dados.

No browser ou com um backend gerido externamente, a configuração continua a ser da responsabilidade do administrador. Consulte o **capítulo 21** para o trabalho partilhado e as cópias de segurança.

---

## Cópia de segurança e sincronização

### Cópia de segurança automática
Um interruptor que guarda a sua preferência (ativado por predefinição). É guardado com **«Guardar alterações»**.

> **Estado atual:** nesta versão, nenhum processo executa cópias de segurança agendadas com base neste interruptor: não o considere uma cópia de segurança.

### Cópia de segurança completa (base de dados e anexos)
*   **«Guardar uma cópia de segurança completa (.zip)»** (contorno azul): guarda num único ficheiro `LibrePM-backup-….zip` a base de dados local (todos os perfis), **todos os anexos** e uma lista com o tamanho e a impressão digital SHA-256 de cada ficheiro.
*   **«Restaurar uma cópia de segurança completa»** (contorno vermelho): depois da confirmação, o LibrePM **verifica cada ficheiro** da cópia com a sua impressão digital antes de alterar quaisquer dados. Se um ficheiro foi alterado, falta ou está a mais, o restauro para com uma mensagem que diz o que não corresponde e **nada é restaurado**. Se a verificação correr bem, o LibrePM reinicia o backend: a base de dados e os anexos atuais são postos de parte em `config/backup` (junto ao ficheiro `.db`, na pasta de dados) e substituídos pelos da cópia, ficheiro a ficheiro.
*   O disco precisa de, pelo menos, tanto espaço livre como o tamanho da cópia, mais uma margem: caso contrário a verificação não começa e os seus dados ficam como estão.

### Ficheiro de base de dados (.db)
*   **«Exportar base de dados (.db)»** (contorno azul): guarda uma cópia completa e coerente da base de dados local (todos os perfis) num ficheiro `LibrePM-db-….db` escolhido com a caixa de diálogo do sistema.
*   **«Importar base de dados (.db)»** (contorno vermelho): restaura um ficheiro `.db` exportado anteriormente, **substituindo todos os dados atuais**. Depois de confirmar, o LibrePM:
    1.  verifica se o ficheiro é realmente uma base de dados LibrePM íntegra e não criada por uma versão mais recente (caso contrário, é recusado e nada muda);
    2.  guarda uma **cópia de segurança** da base de dados atual em `config/backup/librepm-before-import-….db` na pasta de dados (encontre-a com **«Abrir pasta de dados»** no menu do perfil);
    3.  reinicia o backend, aplica o ficheiro e recarrega a aplicação.

Durante o restauro é apresentado um indicador de progresso; não feche a aplicação até que seja recarregada.

> **Base de dados partilhada (MariaDB):** quando o administrador configurou uma base de dados partilhada, os botões `.db` e de cópia de segurança cifrada ficam **desativados** com um aviso: num servidor partilhado, as cópias de segurança são da responsabilidade do administrador (capítulo 21). A exportação/importação **JSON** em Integrações (capítulo 12) continua a funcionar.

### Cópia de segurança cifrada

A frase-passe mantém-se no respetivo campo quando altera a visibilidade ou muda outras definições. Depois de sair da página ou de recarregar a aplicação, introduza-a novamente.
Introduza uma **Frase-passe** (pelo menos 4 caracteres) e clique em **«Exportar cifrado»**: o LibrePM guarda um ficheiro `LibrePM-encrypted-….enc.json` que contém a base de dados cifrada com **AES-256-GCM**. Guarde a frase-passe em segurança: sem ela, o ficheiro não pode ser decifrado.

Para a restaurar, introduza **a mesma frase-passe**, clique em **«Importar cópia de segurança cifrada»** e escolha o ficheiro. O restauro funciona como a importação `.db` (validação, cópia de segurança, reinício). Com uma frase-passe errada é apresentado um erro e os seus dados atuais permanecem inalterados.

---

## Atualizações e cópia automática

Quando instala uma nova versão, o LibrePM pode ter de atualizar a estrutura dos seus dados. Antes de o fazer, guarda por si só uma **cópia de segurança** em `backups/pre-migration_v…_….db`, dentro da pasta de dados (abra-a com **«Abrir pasta de dados»** no menu do perfil). Com uma base de dados MariaDB partilhada, a cópia é um ficheiro `.zip` com todas as tabelas. São mantidas as cinco cópias mais recentes e, enquanto uma atualização não tiver sido concluída com êxito, é também mantida a cópia feita antes da primeira tentativa. Só a sua conta de utilizador pode ler as cópias. Se a cópia falhar, a atualização não começa e os seus dados ficam como estavam.

### Se a atualização falhar

O LibrePM mostra uma janela com até quatro opções:

*   **«Restore the copy»** (apenas para uma base de dados local com cópia): repõe os seus dados como estavam antes da atualização. Os dados que não foi possível atualizar não são eliminados: ficam em `backups/failed-upgrade_….db`. Em seguida, o LibrePM fecha-se: volte a abri-lo com a versão que utilizava antes, ou aguarde uma correção.
*   **«Open the log folder»**: mostra os ficheiros de registo.
*   **«Export diagnostics»**: guarda um ficheiro de texto apenas com as linhas que ajudam a explicar o problema. O LibrePM remove os dados reconhecíveis que conseguir encontrar (endereços de email, números de identificação fiscal, IBAN, números de telefone, números longos, texto entre aspas, o endereço da base de dados partilhada, o seu nome de utilizador nos caminhos de ficheiros): verifique o ficheiro mesmo assim antes de o enviar.
*   **«Quit»**.

### Completar os dados

Uma atualização nunca elimina dados. Quando o LibrePM não tem a certeza de onde pertencem alguns deles, coloca-os no local mais provável e pede-lhe que confirme na página **«Completar os dados»**. A página aparece em Ferramentas apenas enquanto houver casos pendentes, com o respetivo número ao lado.

1.  Uma faixa mostra quantos casos aguardam a sua decisão; clique em **«Iniciar a revisão»**.
2.  Vê um caso de cada vez: à esquerda, os dados como estavam; à direita, para onde vão. Mantenha a proposta e clique em **«Confirmar»**, ou escolha outro projeto e clique em **«Mover para aqui»**.
3.  **«Mais tarde»** passa ao caso seguinte sem decidir.

Os casos resolvidos continuam listados, com a escolha feita e a data. Só as pessoas que podem editar um projeto podem resolver os respetivos casos; os patrocinadores e os doadores exigem também permissão para editar as partes interessadas.

A adoção com o AssociaGo traz também propostas de ligação: à esquerda a referência do AssociaGo, à direita o projeto ou a pessoa do LibrePM, já escolhido quando o nome corresponde. **Ligar** liga-a, **Manter como referência** deixa-a como está. Só o perfil que fez o emparelhamento vê e resolve estas propostas.

---

## Preferências de notificações

Uma tabela com um tipo de evento por linha (p. ex., *Nova nota*, *Tarefa atribuída*, *Menção*, *Pedido de ligação*, *Prazo a aproximar-se*, *Limiar do orçamento*, *Aprovação pedida*) e duas colunas de canal: **Na aplicação** (o sino) e **Sistema** (notificação do sistema). Assinale ou desassinale uma caixa: cada alteração é guardada de imediato.

Três botões aplicam uma predefinição a toda a tabela:
*   **Todas**: todos os eventos ativados.
*   **Essenciais**: atribuições de tarefas, menções, prazos a aproximar-se e pedidos de aprovação.
*   **Apenas críticas**: apenas prazos a aproximar-se e limiares do orçamento.

---

## Diagnóstico

O botão **«Gerar pacote de diagnóstico»** transfere um ficheiro ZIP útil para a resolução de problemas. O pacote **não** contém dados pessoais nem conteúdos de projetos.

---

## Relatório de erro

Para enviar um relatório de problema:
*   Clique em **«Comunicar um erro»** (botão amarelo com um ícone de envelope).
*   Na aplicação de ambiente de trabalho, abre o seu cliente de email com uma mensagem pré-preenchida dirigida ao programador.
*   Descreva o problema e envie o email.

---

## Informação

Um cartão que mostra:
*   **Versão**: a versão atual do LibrePM.
*   **Direitos de autor**: © Lorenzo DM 2026.
*   **Licença**: AGPLv3.
*   **Sítio web**: ligação para https://www.lorenzodm.it
*   **Apoio**: um convite para apoiar o desenvolvimento, com um botão **«Donativos»**.
*   **Plataforma**: Ambiente de trabalho (Electron) ou Web.

As mesmas informações estão disponíveis no menu do perfil → **Informações sobre o LibrePM**.

---

## Os seus dados

Na parte inferior da página, o cartão **«Os seus dados»** oferece **«Exportar os meus dados»** e **«Pedir a eliminação dos dados»**. Estão descritos no **capítulo 18** (Privacidade e controlo dos dados).

---

## Armazenamento remoto de documentos

Em **Definições → Armazenamento remoto** pode enviar uma cópia dos documentos aprovados para um servidor ou nuvem próprios. Os documentos ficam também neste computador.
*   **Servidor WebDAV** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): endereço, utilizador e uma **palavra-passe de aplicação**, criada nas definições de segurança do servidor. Para um Nextcloud, o LibrePM sugere o endereço certo.
*   **Pasta de nuvem sincronizada**: uma pasta da aplicação de ambiente de trabalho da sua nuvem. O LibrePM só escreve na pasta; o envio é feito pela aplicação da nuvem.

**Testar a ligação** verifica se o armazenamento responde e aceita escrita. Sem https só são aceites servidores da sua rede. Um servidor com certificado próprio confirma-se com **Confiar neste certificado**, depois de verificar a impressão; se o certificado mudar, a cópia para e avisa.
A palavra-passe fica no porta-chaves do sistema e nunca chega ao resto da aplicação. As cópias vão para `Suite/LibrePM/<projeto>/documents/<ano>/`, cada uma com um ficheiro `.sha256` para a verificar. Com **Copiar cada documento quando é aprovado** a cópia começa sozinha; caso contrário, use o botão da nuvem no registo de documentos. Uma cópia falhada nunca trava o trabalho: o último resultado fica visível aqui.

## Suite com o AssociaGo

Em **Definições → Suite com o AssociaGo** emparelha o LibrePM com o AssociaGo instalado neste computador. Depois do emparelhamento, cada aplicação pode procurar e associar os registos da outra: projetos, tarefas, marcos e entregáveis circulam apenas como referência, ou seja, código de registo, nome e estado. Pessoas, montantes, descrições e dados pessoais nunca passam.
*   **Emparelhar a partir do AssociaGo**: carregue em **Mostrar um código de emparelhamento** e escreva o código de oito caracteres no AssociaGo, em Definições › Suite. O código vale cinco minutos e uma só vez; após cinco códigos errados, o emparelhamento fica bloqueado durante cinco minutos.
*   **Emparelhar com o código que o AssociaGo mostra**: com o AssociaGo aberto, o endereço preenche-se sozinho; caso contrário, escreva o que o AssociaGo mostra. Só são aceites endereços deste computador.

O AssociaGo vê apenas os projetos que o perfil que emparelhou pode ler. Quando cria um projeto, conclui um entregável ou envia um relatório da subvenção, o LibrePM informa o AssociaGo; se o AssociaGo estiver fechado, o aviso espera e é reenviado sozinho, e em **Eventos para o AssociaGo** vê o estado e pode carregar em **Tentar agora**. Só o perfil que emparelhou pode desfazer o emparelhamento; as referências já recebidas continuam legíveis.

**Adoção**: se usou o AssociaGo antes do LibrePM, ou ao contrário, o perfil que fez o emparelhamento encontra a secção **Adoção**. **Ler as referências do AssociaGo** mostra quantas referências há de cada tipo; para cada tipo escolha se as propõe como projetos, como pessoas ou se as mantém como referências, e prima **Criar as propostas**. O LibrePM procura o projeto ou a pessoa com o mesmo nome, sem ter em conta acentos, maiúsculas e pontuação, e só propõe a ligação se encontrar exatamente um. Nada se liga sozinho: cada proposta espera em **Completar os dados**. Um projeto ligado mostra a referência do AssociaGo em **Detalhe do projeto → Informação**.

**Rede local**: se o AssociaGo funcionar noutro computador da mesma rede, ative **Rede local** no fundo do separador: escolha o endereço deste computador e a porta (47812 se não a alterar), leia o aviso e assinale-o. O LibrePM responde então só à suite, por uma ligação cifrada com o seu próprio certificado, e só a endereços da rede local, nunca a endereços públicos. Para emparelhar, a aplicação que mostra o código mostra também a **impressão digital do seu certificado**; na aplicação onde escreve o código, prima **Ler a impressão digital**, confirme grupo a grupo que é a mesma e confirme-a. A partir daí cada aplicação só aceita esse certificado: se mudar, as chamadas são recusadas e é preciso emparelhar de novo. O certificado dura cinco anos; um mês antes de expirar aparece um aviso. **Gerar novo** cria um novo certificado e termina os emparelhamentos na rede local. **Desativar a rede local** fecha a porta de imediato.

## API local

Em **Definições → API local** permite que outros programas deste computador, como um script ou um assistente, leiam e alterem os seus dados com um token pessoal. A API local fica desativada até um perfil a ativar: primeiro aparece um aviso, para ler e confirmar com **Compreendo**. O LibrePM só responde aos programas deste computador; os de outros computadores são sempre recusados.
*   **Tokens pessoais**: em **Novo token** escolha um nome, as permissões, área a área (projetos, tarefas, métricas e relatórios, reuniões, wiki, registo de documentos, iterações e versões, tempo registado, prazos dos concursos) e a validade, de 7 a 365 dias. O token só é mostrado uma vez: copie-o logo, porque o LibrePM guarda apenas uma impressão dele.
*   **Permissões**: um token age como o seu perfil, nos projetos que pode abrir e com as permissões que neles tem. Um token só de leitura não altera nada e nenhum token vai além das permissões do perfil.
*   **Limites**: cada token faz no máximo 120 pedidos por minuto, depois o programa tem de esperar; cada perfil pode ter até 20 tokens.
*   **Endereço**: a porta muda sempre que o LibrePM arranca. Um programa lê a atual no ficheiro `config/backend.port` da pasta de dados do LibrePM (`.librepm` na sua pasta pessoal); a configuração para assistentes de IA fá-lo sozinha.
*   **Revogar**: **Revogar** pede confirmação e para o token de imediato; um token expirado deixa de funcionar sozinho. Ao eliminar um perfil eliminam-se também os seus tokens.

Enquanto a API está ativa, o cartão mostra o seu endereço e o da descrição das rotas em formato OpenAPI (`openapi.json`, e `openapi-areas.json` para reuniões, wiki, documentos, iterações, tempo e subvenções), que um programa lê com o seu token. Se a desativar, nenhum token é aceite até a voltar a ativar.

**Assistentes de IA (MCP)**: com a API ativa, o cartão mostra a configuração a copiar para um assistente de IA deste computador que suporte MCP. O assistente inicia o LibrePM como servidor MCP com um dos seus tokens e só vê as ferramentas que as permissões do token permitem: por exemplo, com um token só de leitura não pode criar nem alterar tarefas. O LibrePM nunca inicia sozinho o assistente nem o servidor; revogar o token retira de imediato o acesso ao assistente. O que um assistente lê é enviado à empresa que o gere. Dê-lhe apenas as permissões de que precisa.

Para ligar um assistente, crie um token, escolha o assistente no cartão, prima **Copiar** e cole onde o cartão indica. Abra o LibrePM antes do assistente e deixe-o aberto enquanto o usa: se o assistente arrancou primeiro, reinicie-o. Com a AppImage, a configuração contém o caminho do ficheiro: depois de uma atualização, dê ao novo ficheiro o nome e o local do antigo, ou substitua o caminho na configuração do assistente. Para alterar uma configuração já adicionada, por exemplo com um novo token, substitua a antiga em vez de adicionar outra; com o Claude Code, execute antes `claude mcp remove --scope user librepm`. Para encontrar um projeto, o assistente precisa também da permissão **Ler projetos**. Um exemplo para cada um:

*   **Claude Desktop**: cole a configuração no ficheiro que se abre em **Settings → Developer → Edit Config**, reinicie o Claude Desktop e pergunte «Que prazos dos concursos terminam nos próximos dois meses?». Permissão: **Ler os prazos dos concursos**.
*   **Claude Code**: execute o comando num terminal e depois peça «Lê a página da wiki com os passos da instalação e acrescenta o que mudou hoje». Permissões: **Ler a wiki** e **Escrever novas versões das páginas da wiki**; as versões anteriores da página mantêm-se.
*   **Codex**: adicione as linhas no fim de `~/.codex/config.toml` e depois pergunte «Em que ponto está a iteração ativa e quantas horas registei esta semana?». Permissões: **Ler iterações e versões** e **Ler o tempo registado**.
*   **Gemini CLI**: adicione a configuração a `~/.gemini/settings.json` e depois peça «Resume a ata da última reunião e adiciona uma ação para cada ponto em aberto». Permissões: **Ler reuniões** e **Adicionar ações às reuniões**; cada ação torna-se uma tarefa do projeto, sem ninguém atribuído.
*   **Outros assistentes**: adicione a configuração ao ficheiro MCP deles e depois pergunte «Que documentos ainda estão em revisão?». Permissão: **Ler o registo de documentos**.

O LibrePM não diz ao assistente quem participa numa reunião, quem é responsável por um documento nem quem registou tempo: do tempo, o assistente vê os totais e os seus próprios registos. Lê, no entanto, os nomes escritos nos textos, por exemplo numa ata.

## Plugins

Em **Definições → Plugins** instala um plugin: um ficheiro JSON, o *manifesto*, que acrescenta campos próprios às tarefas, tipos de tarefa baseados nos existentes (por exemplo um «turno de voluntariado» construído sobre uma reunião) e listas guardadas de tarefas. Um plugin é apenas uma descrição: não executa código e não pode ler nem enviar os seus dados.

*   **Antes de instalar**: escolha o ficheiro em **Manifesto do plugin (JSON)**. Se algo estiver errado, o cartão enumera cada problema com o seu lugar no ficheiro. Caso contrário, mostra nome, versão, autor e o que o plugin poderá fazer, com os seus campos, tipos e listas; **Instalar plugin** só fica disponível depois de marcar **Li o que o plugin acrescenta**.
*   **Nos projetos**: um plugin instalado não muda nada até um projeto o ativar. Quem gere o projeto ativa-o em **Detalhe do projeto → Módulos → Plugins**; ao desativá-lo, os valores ficam guardados para quando voltar.
*   **Nas tarefas**: com um plugin ativo, o editor da tarefa tem o separador **Plugins** com os campos que o plugin acrescenta. Se a tarefa for do tipo sobre o qual o plugin constrói um tipo próprio (por exemplo, uma reunião), **Tipo do plugin** transforma-a nesse tipo e mostra os seus campos. Cada valor é verificado segundo os limites do plugin antes de guardar, o que faz **Guardar os valores do plugin**, à parte dos campos da tarefa.
*   **Listas**: as listas guardadas dos plugins ativos no projeto aparecem em **Detalhe do projeto → Listas**, como tabela das tarefas que lhes correspondem, com as colunas e a ordem escolhidas pelo plugin.
*   **Atualizar**: um manifesto com o mesmo identificador e uma versão mais recente substitui o instalado; os valores dos campos retirados, ou que já não respeitam os novos limites, são eliminados, e o cartão avisa antes.
*   **Remover**: **Remover** retira o plugin de todos os projetos e elimina todos os valores que guardava.

## Apoio ao projeto

**Apoiar o LibrePM** abre uma janela interna com os montantes abaixo. O convite aparece após o início de sessão uma vez por mês civil local, para cada perfil neste dispositivo; fechá-lo não desativa os convites mensais futuros. Não é apresentado por cima de outra caixa de diálogo da aplicação.

| Montante | Apoio sugerido |
| --- | --- |
| 5 € | um serão de correções |
| 10 € — Sugerido | um passo mais perto de uma nova funcionalidade |
| 25 € | um mês de manutenção em três sistemas |
| 50 € | uma semana inteira de desenvolvimento |
| Outro montante | um montante à sua escolha no PayPal |

Cada montante fixo abre o destinatário PayPal existente do LibrePM com o montante e a moeda EUR pré-preenchidos. **Outro montante** abre a mesma página sem montante. Escolha e confirme no PayPal; o convite não confirma que um pagamento foi efetuado. O PayPal requer acesso à Internet; a janela de apoio e as funcionalidades locais continuam disponíveis offline.

O botão **Apoiar o LibrePM** fica no topo do painel direito, por cima das informações de contexto, que deslizam separadamente. Se fechar o painel, o botão aparece na parte inferior da barra lateral esquerda. Regresse ao trabalho com **Continuar a trabalhar**, o botão de fechar, **Esc** ou um clique fora da janela. Fechar um convite aberto a partir de qualquer um dos painéis devolve o foco ao respetivo botão.

## Capítulo seguinte

Consulte o capítulo 14: **Finanças do projeto**.


## Aviso de privacidade

Cada gravação de uma ligação MariaDB abre primeiro um aviso de privacidade: leia as responsabilidades do titular dos registos, transfira o modelo ODT e assinale a caixa de confirmação para continuar. Isto repete-se em cada gravação remota, incluindo a recuperação antes do início de sessão. O aviso abrange o fornecedor do servidor, a respetiva localização e as responsabilidades de tratamento de dados.

A confirmação não prova que as pessoas registadas receberam ou assinaram o respetivo aviso. A entrega do documento adaptado e a conservação das cópias assinadas continuam a ser da responsabilidade do titular dos registos. O modelo partilhado da suite é um ponto de partida em italiano, a completar e rever antes da utilização.
