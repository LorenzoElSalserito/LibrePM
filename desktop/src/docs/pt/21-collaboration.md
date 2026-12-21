# Capítulo 21: Base de dados partilhada e colaboração

A aplicação de ambiente de trabalho utiliza uma base de dados local por predefinição. Um administrador pode configurar o MariaDB para que vários computadores possam trabalhar nos mesmos projetos.

Neste capítulo vemos os dois modos de funcionamento do LibrePM e o que muda quando utiliza uma **base de dados partilhada**.

---

## Modo local (predefinição)

Por predefinição, o LibrePM guarda tudo numa base de dados **SQLite** na pasta de dados do seu computador (pode encontrar o caminho através de Menu do perfil → **Abrir pasta de dados**).
*   Funciona sem Internet e sem servidor.
*   Vários perfis no mesmo computador partilham a mesma base de dados: cada um inicia sessão com a sua própria palavra-passe.
*   Os outros computadores não veem os seus dados: para os mover, utilize a exportação da base de dados ou a cópia de segurança cifrada (capítulo 13), ou a exportação/importação JSON (capítulo 12).

---

## Modo partilhado (MariaDB)

Um **administrador** pode ligar o LibrePM a uma base de dados **MariaDB** partilhada. Dessa forma, várias instalações de ambiente de trabalho leem e escrevem os mesmos dados: projetos, tarefas, notas, mensagens, ficheiros anexos, notificações, membros da equipa.

### Configuração e administração no ambiente de trabalho

Abra **Definições → Ligação à base de dados** para selecionar MariaDB, corrigir todos os campos da ligação, testar o acesso e aplicar a ligação com um reinício do backend local. Se o arranque falhar, **Configura database** aparece na janela de arranque para a recuperação antes do início de sessão. O arranque normal não mostra este botão. O **capítulo 13** aborda as palavras-passe, o TLS, a inicialização e o regresso ao SQLite.

O administrador prepara uma base de dados vazia e um utilizador com as permissões necessárias. A inicialização a partir da interface requer confirmação e cria apenas o esquema, sem copiar dados locais. Cada instalação liga-se à mesma base de dados com as respetivas definições de ligação. O TLS do servidor, as regras da firewall, as cópias de segurança e a recuperação continuam a ser da responsabilidade do administrador.

O aprovisionamento e a importação de uma base de dados SQLite existente continuam a ser operações administrativas explícitas por linha de comandos com `LIBREPM_DB_*`, documentadas no `README.md` do projeto e em `deploy/README.md`. Mudar de ligação a partir da interface nunca executa essa importação.

---

## O que muda para si

Quando o seu LibrePM está ligado à base de dados partilhada:

### Perfis
O ecrã **«Selecione um perfil»** (capítulo 1) mostra os perfis de **todas as pessoas** registadas na base de dados partilhada. Cada pessoa inicia sessão com a sua própria palavra-passe. Evite o início de sessão automático em computadores utilizados por várias pessoas.

### Projetos e funções
Vê os projetos de que é **membro**. O proprietário partilha-os adicionando colegas a partir da página **Equipa** (capítulo 6), com uma destas funções:
*   **Proprietário** e **Administrador**: podem fazer tudo no projeto.
*   **Editor**: pode ler e editar.
*   **Leitor**: só pode ler.

### O que o LibrePM protege e o que não protege
O LibrePM verifica cada pedido: quem o faz, a sua função no projeto e se o item pertence realmente a esse projeto.
*   Quem não é membro não pode ver nem alterar nada no projeto: orçamentos, custos, subvenções, patrocinadores, doadores, fases, revisões de estado, pacotes de evidências, relatórios.
*   Um **Leitor** pode ler, mas não alterar.
*   Não é possível chegar a um item de outro projeto através de um projeto de que é membro.
*   Os patrocinadores e os doadores pertencem ao projeto em que os regista: não aparecem noutros projetos.

Estas verificações evitam erros e acessos não intencionais a partir da interface. **Não são uma barreira contra quem tem as credenciais da base de dados**: todos os computadores ligados ao MariaDB as têm, e um cliente SQL pode ler e alterar os dados diretamente. Por esse motivo:
*   ligue à base de dados partilhada apenas computadores e pessoas de confiança, como faria com uma pasta de rede;
*   utilize um utilizador MariaDB dedicado ao LibrePM, TLS e uma rede protegida (capítulo 13);
*   se precisar de limites mais rigorosos entre as pessoas, o administrador pode publicar o LibrePM como servidor acessível por HTTPS, com acesso autenticado (`deploy/README.md`): as credenciais da base de dados ficam apenas no servidor.

### Notas partilhadas
As notas associadas a um **projeto** ou a uma **tarefa** (capítulo 5) são visíveis para todos os membros do projeto:
*   Todos os membros (Proprietário, Editor, Leitor…) podem **ler** as notas uns dos outros.
*   Todos os membros, **Leitores incluídos**, podem também **escrever** notas em tarefas e projetos: ao contrário das Mensagens, as notas não seguem a função só de leitura.
*   Só **o autor** pode editar ou eliminar a sua própria nota; para todos os outros, é só de leitura.
*   A caixa **Notas associadas** de uma tarefa mostra apenas notas de projetos de que é membro, e só o autor de uma nota a pode associar a outros itens.
*   As notas de uma tarefa ou de um projeto são listadas por ordem cronológica, mesmo quando dois colegas escrevem no mesmo instante.
*   Quando alguém cria uma nota, os outros membros recebem uma notificação **«Novo comentário»** no sino.
*   Na página Notas, os âmbitos **Todas / Caixa de entrada / Enviadas** ajudam a separar as notas que recebeu das que escreveu.

### Ficheiros e anexos partilhados
Os anexos das **tarefas** (capítulo 3) e os **Ficheiros do projeto** do Painel são guardados **na base de dados**, e não apenas no disco de quem os carregou. É por isso que um colega noutro PC os vê na lista e os abre com um clique.
*   Todos os membros do projeto (Leitores incluídos) podem **ver e transferir** os ficheiros.
*   **Carregar** ficheiros requer permissão de edição (Proprietário, Administrador, Editor); os Leitores não podem carregar ficheiros.
*   Só **quem carregou o ficheiro** o pode eliminar, e a eliminação aplica-se a todos.
*   Quem não é membro do projeto não vê os ficheiros e não os pode transferir nem carregar.
*   Quando alguém adiciona um ficheiro, os outros membros recebem uma notificação **«Novo ficheiro»** no sino: o botão **Abrir ficheiros** leva-o à tarefa (no Planeador) ou ao Painel do projeto.
*   Máximo de **50 MB** por ficheiro. No seu PC, o LibrePM mantém uma cópia dos ficheiros que já abriu na pasta de dados (`assets`), para que as aberturas seguintes sejam instantâneas.
*   Os ficheiros carregados antes desta versão estavam apenas no PC de quem os carregou: são copiados automaticamente para a base de dados da próxima vez que o LibrePM arrancar **nesse PC**. Até lá, os outros veem o ficheiro na lista, mas a transferência indica que o conteúdo ainda não está disponível.

> **Nota:** também no modo local, os ficheiros são guardados na base de dados SQLite: se a pasta `assets` se perder, o LibrePM volta a criá-la da primeira vez que os abrir.

### Mensagens
A página **Mensagens** (capítulo 19) mostra a mesma conversa do projeto em todos os computadores.

### Até que ponto é em «tempo real»?
O LibrePM não utiliza uma ligação em direto: as páginas são atualizadas lendo a base de dados.
*   As **Mensagens** são atualizadas sozinhas a cada 10 segundos.
*   O contador do **sino** é atualizado a cada 30 segundos.
*   As outras páginas mostram as alterações dos seus colegas quando as reabre ou utiliza o respetivo botão de atualização.

---
Se um carregamento falhar, o ficheiro fica em **Ficheiros a carregar** com o motivo. **Tentar novamente** retoma a mesma tentativa sem adicionar outra cópia. **Descartar carregamento** apenas remove a tentativa da fila local: os ficheiros já recebidos ficam no servidor e na lista atualizada. Isto permite guardar outras alterações mesmo quando um ficheiro é recusado de forma definitiva. A fila mantém-se até a tarefa ser fechada ou a página ser recarregada. **Recarregar anexos** atualiza os ficheiros guardados.


## Conflitos de sincronização

A página **Conflitos de sincronização** (intitulada **«Revisão de conflitos»**) serve para resolver manualmente os casos em que a mesma informação existe em duas versões diferentes, uma **local** e uma **remota**, que o LibrePM não consegue fundir sozinho.

*   Se estiver tudo bem, verá *«Não há conflitos pendentes»*: é a situação normal.
*   Se houver conflitos, um distintivo amarelo junto ao título mostra quantos. À esquerda está a lista: tipo de elemento, momento em que o conflito foi detetado e, para as tarefas, o título.
*   Clique num conflito para ver as duas versões campo a campo, com **"Versão local"** e **"Versão remota"** lado a lado; as linhas diferentes ficam destacadas.
*   Escolha:
    *   **"Manter local"**: volta a escrever a versão local. Só funciona para tarefas e só para os campos que um ramo pode propor: título, descrição, datas previstas, prazo e estimativa. Se mudarem datas ou estimativas, o LibrePM recalcula o plano.
    *   **"Aceitar remota"**: mantém a versão atual sem alterar nada. Para os outros tipos de elemento é a única escolha.
*   Um aviso confirma a resolução e o conflito desaparece da lista. É preciso ter permissão para alterar o elemento.

> **Nota:** com a base de dados partilhada, todos escrevem diretamente nos mesmos dados, pelo que esta página normalmente permanece vazia.

---
