# Capítulo 1: Introdução e início de sessão

O LibrePM gere projetos, tarefas, documentos e dados de planeamento. Este capítulo aborda o início de sessão, os perfis e a navegação.

O perfil de ambiente de trabalho utiliza SQLite local por predefinição. As funcionalidades locais não necessitam de acesso à Internet; uma base de dados partilhada requer acesso à rede configurada.

## Instalação e atualização

Transfira o LibrePM apenas a partir da [página oficial de versões](https://github.com/LorenzoElSalserito/LibrePM/releases). Os pacotes para Windows e macOS ainda não têm assinatura digital, pelo que, da primeira vez que os abrir, o sistema avisa que o editor é desconhecido. Este aviso é normal.

**Windows**
1. Abra o ficheiro `librepm_v<version>.exe`.
2. Em **O Windows protegeu o seu PC**, selecione **Mais informações**.
3. Selecione **Executar mesmo assim** e conclua a instalação.

**macOS**
1. Abra o ficheiro `.dmg`, arraste o LibrePM para **Aplicações** e, em seguida, abra a aplicação.
2. Quando o macOS indicar que não consegue verificar o programador, feche a mensagem e abra **Definições do Sistema › Privacidade e segurança**.
3. Junto à mensagem sobre o LibrePM, selecione **Abrir mesmo assim** e confirme com a sua palavra-passe.

Basta fazê-lo uma vez; após uma atualização, o aviso pode aparecer mais uma vez. No macOS 15 e posterior, clicar com o botão direito › Abrir já não funciona: utilize **Abrir mesmo assim**. O ficheiro `.dmg` destina-se a Macs com Apple silicon (M1 ou posterior); os Macs com processador Intel não são suportados. Se o macOS indicar que a aplicação «está danificada e não pode ser aberta», abra o **Terminal**, execute `xattr -cr /Applications/LibrePM.app` e volte a abrir a aplicação.

**Linux**
- AppImage: torne o ficheiro executável (`chmod +x librepm_v<version>.AppImage`) e abra-o.
- Debian e Ubuntu: `sudo apt install ./librepm_v<version>.deb`.
- Fedora até à 44: `sudo dnf install ./librepm_v<version>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (o pacote não está assinado, pelo que, sem esta opção, o zypper para e pede confirmação). A partir do Fedora 45 o sistema recusa um pacote não assinado: instale o LibrePM a partir do [repositório assinado](https://lorenzoelsalserito.github.io/AppRelease/), que também traz as atualizações.

**Atualização.** Instale a nova versão por cima da existente: os seus dados e definições são mantidos.

## Iniciar a aplicação

Abra o LibrePM a partir do atalho instalado. A aplicação inicia o seu backend Java e aguarda que este esteja disponível antes de mostrar a interface. Na configuração de ambiente de trabalho não é necessário iniciar um servidor à parte. Ao fechar a aplicação, o backend que ela iniciou é parado.

Se o arranque falhar, leia a mensagem no ecrã de arranque. **Configura database** abre a recuperação antes do início de sessão: corrija o anfitrião, a porta e as credenciais do MariaDB, ou selecione SQLite. Teste a ligação e aplique a escolha após a confirmação para reiniciar o backend. O ecrã de arranque nativo utiliza etiquetas em italiano; **Riprova** volta a tentar o arranque. O capítulo 21 descreve a configuração administrativa de uma base de dados partilhada.

> **Trabalha em equipa?** Um administrador pode ligar vários computadores à mesma base de dados partilhada (MariaDB), para que o utilizador e os seus colegas vejam os mesmos projetos, notas e mensagens. Tudo é explicado no capítulo 21.

---

## Passo 1: Quem é? (O perfil)

Cada pessoa que utiliza o LibrePM tem um **Perfil**, protegido por uma palavra-passe.
O perfil identifica o utilizador nas atividades registadas e guarda as suas preferências.

### Escolha o idioma desde o início
No canto superior direito do ecrã inicial está o botão do idioma, com um globo e o código do idioma atual (por exemplo **IT**). Clique nele para abrir a lista de idiomas, cada um com o seu próprio nome, e escolha um ainda antes de iniciar sessão. Com o teclado: Enter abre a lista, as setas deslocam a seleção, uma letra leva ao idioma que começa por essa letra e Esc fecha.

### Criar o seu perfil
No primeiro arranque ainda não existem perfis, pelo que o LibrePM mostra de imediato o formulário **«Crie o seu perfil»**. (Se já existirem outros perfis, clique em **«Criar novo perfil»** por baixo da lista.)

1. **Nome de utilizador** *(obrigatório)*: um identificador único com pelo menos 3 caracteres (p. ex., «mario.rossi»).
2. **Nome apresentado** *(obrigatório)*: como pretende ser tratado (p. ex., «Mario Rossi»).
3. **Email** *(opcional)*: se o introduzir, tem de ser um endereço válido.
4. **Palavra-passe** *(obrigatória)*: pelo menos 8 caracteres, com pelo menos uma letra maiúscula, uma letra minúscula, um número e um carácter especial (p. ex., `!@#`). O botão do olho mostra ou oculta o que escreve.
5. Opcionalmente, assinale **«Iniciar sessão automaticamente no próximo arranque»**.
6. Clique em **«Criar perfil e começar»**.

Se o nome de utilizador já estiver em uso, o LibrePM indica-o por baixo do campo.

#### Escolha o seu espaço de trabalho (opcional)
Logo após a criação, se estiver disponível mais de um perfil de espaço de trabalho, aparece o ecrã **«Escolha o seu espaço de trabalho»**: clique no perfil que melhor corresponde à sua forma de trabalhar, ou em **«Ignorar por agora»**. Pode alterá-lo mais tarde em **Definições** → **Perfil do espaço de trabalho** (capítulo 13).

 **Concluído!** Já entrou.

### Iniciar sessão com um perfil existente
Se já existirem perfis, verá o ecrã **«Selecione um perfil»**:
1. Clique no cartão do seu perfil (o último utilizado tem a etiqueta **«Utilizado pela última vez»**).
2. Introduza a sua **Palavra-passe** e clique em **«Iniciar sessão»** (ou prima Enter). **«Cancelar»** fecha a caixa.

### Esqueceu-se da palavra-passe?
1. Selecione o seu perfil e clique em **«Esqueceu-se da palavra-passe?»**.
2. Em **«Confirmar nome de utilizador»**, volte a escrever o nome de utilizador do perfil (tem de coincidir).
3. Introduza a **«Nova palavra-passe»** e **«Confirmar nova palavra-passe»** (com as mesmas regras da criação de um perfil).
4. Clique em **«Repor palavra-passe»**: a palavra-passe é alterada e a sessão é iniciada diretamente.

### Início de sessão automático
Por baixo da lista de perfis existe a caixa de verificação **«Iniciar sessão automaticamente com o último perfil utilizado»**. Se estiver assinalada quando iniciar sessão, no arranque seguinte o LibrePM inicia sessão sozinho com esse perfil, **sem pedir a palavra-passe**: utilize-a apenas num computador pessoal. O início de sessão automático é desativado quando utiliza **Mudar de perfil** ou **Sair**.

### Eliminar um perfil
Cada cartão tem um **ícone de caixote do lixo** (**«Eliminar perfil»**). Após a confirmação, o perfil é eliminado: esta ação não pode ser anulada.

> **Perfis separados:** crie vários perfis no mesmo computador para distinguir as atividades profissionais das pessoais.

---

## Estrutura da interface

A interface está organizada em quatro áreas.

### 1. A barra lateral (à esquerda)
Utilize a barra lateral para abrir as páginas da aplicação, organizadas nos grupos Visão geral, Projetos, Planeamento, Colaboração, Governação, Ferramentas e Ajuda. As páginas aparecem por esta ordem:
*   **Painel**: a visão geral do seu trabalho (capítulo 5).
*   **Caixa de entrada**: registo rápido de tarefas para organizar em projetos mais tarde (capítulo 3).
*   **Projetos**: lista de projetos e acesso aos respetivos dados (capítulo 2).
*   **Termo de abertura**: painel executivo com termo de abertura do projeto, OKR, riscos, entregáveis e linhas de base (capítulo 8).
*   **Galeria**: modelos prontos a usar para iniciar novos projetos rapidamente (capítulo 10).
*   **Planeador**: lista de tarefas do projeto (capítulo 3).
*   **Gantt**: uma cronologia com dependências e marcos (capítulo 4).
*   **Kanban**: cartões que se movem entre colunas (capítulo 3).
*   **Calendário**: uma vista de calendário das suas tarefas e eventos (capítulo 7).
*   **Recursos**: cargas de trabalho e afetação de pessoas (capítulo 9).
*   **Registo de tempo**: temporizador e registo manual do tempo trabalhado (capítulo 20).
*   **Mensagens**: as conversas partilhadas do projeto (capítulo 19).
*   **Notas**: documentos Markdown partilhados com os membros do projeto (capítulo 5).
*   **Equipa**: os membros dos seus projetos e as respetivas funções (capítulo 6).
*   **Contactos**: a sua rede de outros utilizadores do LibrePM (capítulo 6).
*   **Finanças**: orçamentos, financiamento e custos (capítulo 14).
*   **Subvenções**: concursos de financiamento e respetivas obrigações (capítulo 15).
*   **Partes interessadas**: registo e mapa das partes interessadas (capítulo 15).
*   **Controlo de alterações**: pedidos de alteração, ramos e decisões (capítulo 16).
*   **Carteira**: programas que agrupam vários projetos (capítulo 17).
*   **Análise**: gráficos e estatísticas sobre a sua produtividade (capítulo 11).
*   **Integrações**: feed de calendário, importação e exportação de dados (capítulo 12).
*   **Conflitos de sincronização**: revisão de eventuais conflitos de sincronização (capítulo 21).
*   **Definições**: aspeto, segurança, cópias de segurança e preferências (capítulo 13).
*   **Guias**: manual do utilizador no idioma da interface.

Todos os itens estão sempre visíveis, independentemente do perfil de espaço de trabalho escolhido. A barra lateral pode ser **recolhida** clicando no botão de seta na parte inferior: ficam apenas os ícones (passe o rato por cima de um para ler o seu nome).

> **Última página:** o LibrePM memoriza a última página que abriu e volta a mostrá-la da próxima vez que iniciar sessão.

### 2. A barra superior (em cima)
À esquerda vê o título da página atual. À direita:

*   **Ações da página**: botões que mudam consoante a página (p. ex., «+ Novo projeto», pesquisas, filtros).
*   **Sino de notificações**: uma etiqueta vermelha mostra quantas notificações não lidas tem (o número é atualizado a cada 30 segundos). Clique no sino para ver as notificações **por ler**, cada uma com o motivo, uma frase que diz quem fez o quê, e a data e a hora:
    *   **Menção**: alguém o nomeou com **@** e o seu nome de utilizador numa nota, num comentário de tarefa ou numa página wiki.
    *   **Atribuição**, **Lembrete**, **Novo ficheiro**, **Novo comentário**, **Revisões e aprovações**, **Contactos**: os restantes avisos do trabalho em equipa.
    *   **Elemento seguido**: outra pessoa alterou uma tarefa, página wiki, documento, orçamento ou concurso que segue.
    *   **É responsável**: a despesa de um projeto pelo qual é responsável atingiu o limiar de alerta do orçamento, ou todo o previsto.
    *   **Abrir** leva ao assunto da notificação, no respetivo projeto (para ficheiros: **Abrir ficheiros**). **Marcar como lida** e **Marcar todas como lidas** retiram-na da lista; **Todas as notificações** abre o centro de notificações.
*   **Centro de notificações**: reúne todas as suas notificações, incluindo as já lidas, da mais recente para a mais antiga. Pode filtrá-las por **motivo**, por **projeto** e **apenas por ler**, voltar a marcá-las como por ler ou eliminá-las (após confirmação). As notificações de projetos que já não pode ler não aparecem.
*   **Seguir**: o botão com o olho em tarefas, páginas wiki, documentos, orçamentos e concursos. Quem segue um elemento recebe uma notificação quando outras pessoas o alteram, enquanto o puder ler; o número ao lado indica quantas pessoas o seguem.
*   **Mencionar**: nos editores de notas e da wiki abre a lista de pessoas do projeto e acrescenta **@nomedeutilizador** ao texto. Ao guardar, só as pessoas nomeadas pela primeira vez que podem ler esse texto recebem a notificação.
*   **Painel ▸ / Painel ◂**: mostra ou oculta o painel de informações à direita.
*   **Menu do perfil**: as suas iniciais num círculo. Clique para abrir um menu com:
    *   O seu nome e nome de utilizador no topo.
    *   **Definições**: abre a página Definições.
    *   **Informações sobre o LibrePM**: uma janela com a versão, o sítio web, os direitos de autor, a licença e o botão **«Donativos»**.
    *   **Abrir pasta de dados**: mostra, num aviso, o caminho da pasta onde o LibrePM guarda os seus dados.
    *   **Exportar dados (JSON)**: exporta rapidamente todos os projetos do perfil para um ficheiro JSON, tal como **«Exportar JSON»** em Integrações (capítulo 12). Para uma cópia de segurança completa da base de dados, utilize as Definições (capítulo 13).
    *   **Mudar de perfil**: regressa ao ecrã de seleção de perfil (com confirmação).
    *   **Sair**: termina a sessão (com confirmação) e desativa o início de sessão automático.

### 3. O espaço de trabalho (ao centro)
A área principal apresenta a página selecionada, como os cartões de projeto ou a lista do Planeador.

### 4. O painel direito (lado direito)
**Apoiar o LibrePM** fica no topo do painel direito e abre a janela interna de apoio. As informações de contexto deslizam por baixo do botão sem o tapar. Quando o painel está oculto, o comando continua disponível na parte inferior da barra lateral esquerda.

No lado direito do ecrã existe um **painel de informações** que se adapta à página em que se encontra. Pode mostrar detalhes do item selecionado, estatísticas e sugestões. No fundo indica se a base de dados, o serviço e a rede estão disponíveis. Numa janela estreita começa fechado e abre-se por cima da página.

Pode mostrá-lo ou ocultá-lo em qualquer momento com o botão **«Painel»** na barra superior, ou fechá-lo com **Esc**.

---

## Paleta de comandos

O LibrePM tem uma **paleta de comandos**: uma barra de pesquisa rápida para navegar e encontrar o que precisa num instante.

### Como abri-la:
Prima **Ctrl+K** (ou **Cmd+K** no Mac). Prima novamente **Ctrl+K** ou **Esc** para a fechar.

### O que pode fazer:
*   **Com o campo vazio** vê as **Ações** (**Novo projeto**, **Nova reunião** no projeto ativo, **Registar tempo**, **Exportar os dados**), os elementos **Recentes** abertos a partir da paleta e **Ir para…** para cada página que tem, incluindo **Notificações** (as páginas dos módulos desativados não aparecem).
*   **Ao escrever** filtra ações e páginas; a primeira ação passa a ser **Criar a tarefa «texto»**: com **Enter** a tarefa é criada no projeto ativo e abre no Planner. A partir de 2 caracteres o LibrePM pesquisa também em **tarefas, notas, páginas wiki, documentos, reuniões, concursos e partes interessadas**, só onde a sua função os pode ler; escolha um resultado para o abrir no respetivo projeto.
*   Quando a pesquisa encontra tarefas, as três primeiras aparecem também entre as ações como **Atribuir a mim: …**: escolha-a para ficar com a tarefa (se a sua função a puder alterar).
*   Use as **setas** para percorrer a lista e **Enter** para escolher; **Tab** passa do campo para a lista de resultados e de volta, **Esc** fecha e devolve o foco onde estava.

---

## Atalhos de teclado

| Atalho | O que faz |
|----------|--------------|
| **Ctrl+K** | Abre/fecha a paleta de comandos |
| **Ctrl+N** | Vai para o **Planeador** |
| **Ctrl+Shift+N** | Vai para **Notas** |
| **Ctrl+L** | Bloqueia a sessão: regressa diretamente à seleção de perfil (sem confirmação) e desativa o início de sessão automático |
| **Esc** | Fecha o painel direito, a paleta de comandos ou a caixa de diálogo aberta |

No Mac, utilize **Cmd** em vez de **Ctrl**.

---

## Passo 4: Claro e escuro (temas)

O LibrePM suporta dois temas visuais:
*   **Claro**: limpo e luminoso, ideal para trabalhar de dia.
*   **Escuro**: descansa a vista, perfeito para sessões noturnas (é o tema predefinido).

Pode mudar de tema em **Definições** → **Aspeto** → **Tema**. A pré-visualização é imediata; lembre-se de guardar (capítulo 13).

---

## Passo 5: O seu idioma

O LibrePM está disponível em italiano, inglês, alemão, espanhol, francês, neerlandês, polaco e português. Escolha o idioma em **Definições** → **Aspeto** → **Idioma**; no ecrã inicial, utilize o botão do idioma no canto superior direito.

> **Nota:** na página **Guias** pode escolher o idioma do manual com um seletor próprio, independentemente do idioma da interface.

---

## Apoiar o LibrePM

Na primeira abertura após o início de sessão em cada mês civil, a aplicação apresenta um convite para apoiar o projeto. Isto aplica-se também ao início de sessão automático e é independente para cada perfil neste dispositivo. Feche o convite com **Continuar a trabalhar**, o botão de fechar, **Esc** ou um clique fora da janela. Não existe nenhuma definição para desativar os convites mensais futuros.

O botão **Apoiar o LibrePM** na barra lateral abre a janela em qualquer momento, mesmo com a navegação recolhida. O capítulo 13 descreve os montantes e o método de pagamento. As contribuições são voluntárias e confirmadas no PayPal; a aplicação não inicia pagamentos automáticos.

## Capítulo seguinte

Consulte o capítulo 2: **Projetos**.
