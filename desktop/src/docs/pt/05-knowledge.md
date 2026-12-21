# Capítulo 5: Notas, indicadores e gestão de dados

As **notas** contêm documentos e informações associados a projetos ou tarefas. Este capítulo aborda também os indicadores, o Markdown e as ferramentas de exportação.


---

## Notas

As **notas** são páginas onde pode escrever o que quiser, em Markdown.
Exemplo: «Ideias para o novo logótipo», «Ata da reunião», «Porque escolhemos este fornecedor».

Aceda à página **«Notas»** na barra lateral: o título da página é **«Notas e feed»**.

> **É necessário um projeto:** a página Notas funciona sempre no contexto do **projeto atual**. Se ainda não tiver nenhum projeto, verá a mensagem *«Selecione ou crie um projeto para gerir as notas.»*
A pesquisa na página Notas inclui as notas partilhadas do projeto de acordo com as permissões de acesso. A pesquisa pessoal devolve apenas as suas próprias notas não eliminadas, por título ou conteúdo; `%`, `_` e `!` são caracteres literais e não alargam os resultados.


### Como criar uma nota
1. Clique em **«Nova nota»** no canto superior direito.
2. Uma caixa de diálogo pede:
    *   **Título** (obrigatório): dê-lhe um nome (p. ex., «Ideias para o logótipo»).
    *   **Tipo de nota**: que tipo de nota é? Escolha entre *Memorando* (predefinido), *Justificação*, *Nota de reunião*, *Nota de risco*, *Nota de subvenção*, *Nota de patrocinador*, *Nota de auditoria*, *Decisão* e *Síntese*.
    *   **Associar a**: associe a nota ao **Projeto atual** ou a uma **Tarefa específica**.
    *   Se escolher «Tarefa específica», aparece uma lista pendente com as tarefas do projeto.
3. Clique em **«Criar nota»**.

> **Sugestão:** se já tiver filtrado a barra lateral por uma tarefa, a caixa de diálogo pré-seleciona essa tarefa.

Também pode criar notas noutros pontos da aplicação: no separador de notas do **editor de tarefas** (capítulo 3) e na caixa **«Notas do projeto»** do Painel (ver abaixo).

### Associar notas
As notas não vivem isoladas: estão sempre associadas a um **projeto** ou a uma **tarefa**.
Exemplo: a nota «Ideias para o logótipo» pertence ao projeto «Sítio web».

### Notas partilhadas com a equipa
As notas são partilhadas com todos os **membros do projeto** (capítulo 6):
*   Todos os membros (Proprietário, Editor ou Leitor) podem **ler** as notas do projeto e das suas tarefas.
*   Só o **autor** de uma nota a pode editar ou eliminar.
*   Quando alguém cria uma nota, os outros membros do projeto recebem uma **notificação** no sino.

> **Notas ≠ Mensagens:** as notas são documentos associados a um projeto ou a uma tarefa. Para uma conversa livre com a equipa, utilize a página **Mensagens** (capítulo 19).

### Âmbitos das notas (feed)
A página Notas tem uma barra lateral esquerda com três **botões de âmbito**:
*   **Todas**: todas as notas dos projetos de que é membro.
*   **Caixa de entrada**: notas escritas por **outros** membros nos seus projetos.
*   **Enviadas**: notas escritas por **si**.

> **Nota:** o feed inclui notas de **todos** os projetos a que pertence, não apenas do atual. Alterar o âmbito repõe o filtro de contexto.

### Filtros
Por baixo dos botões de âmbito pode restringir ainda mais a lista:
*   **Todos os contextos**: o feed do âmbito selecionado.
*   **Projeto**: apenas as notas associadas diretamente ao projeto atual.
*   **Tarefa**: apenas as notas de uma tarefa (aparece uma lista pendente **«Selecionar tarefa...»** para a escolher).
*   **Todos os tipos**: um menu para mostrar apenas um tipo de nota (p. ex., apenas *Decisão*).
*   **Apenas evidências** (ícone de escudo): mostra apenas as notas marcadas como evidência.

No canto superior direito existe também um campo **«Pesquisar notas...»** que filtra as notas por título e conteúdo.

### A lista de notas
Cada nota da lista mostra o título, uma pré-visualização do conteúdo e a data da última alteração. Além disso:
*   Uma **margem esquerda verde** assinala as suas notas e uma **cinzenta** as notas de outras pessoas (nestas, é também apresentado o nome do autor).
*   Um ícone de escudo assinala uma nota de **Evidência** e um cadeado uma nota **Congelada**.

### O editor
Quando seleciona uma nota, a área principal mostra um editor Markdown. Tem **três modos** (botões no canto superior direito):
*   **Editor**: escreva e edite o código Markdown.
*   **Editor + pré-visualização**: editor e pré-visualização em direto lado a lado.
*   **Pré-visualização**: apenas o resultado formatado.

Junto ao título pode alterar o **tipo** da nota. O botão **«Guardar»** fica **verde** quando há alterações por guardar e mostra **«Guardado»** quando tudo está atualizado.

> **Só de leitura**: se uma nota tiver sido escrita por outra pessoa, pode lê-la mas não editá-la. Aparece uma etiqueta **«Só de leitura»** junto ao título e o editor mostra apenas a pré-visualização.

### Evidência, congelamento e revisões
Nas suas próprias notas dispõe de algumas ferramentas de governação:
*   **Marcar como evidência** (ícone de escudo): assinala a nota como prova documental (p. ex., uma ata que tem de conservar). Clique novamente para **«Remover evidência»**.
*   **Congelar nota** (ícone de cadeado): bloqueia a nota. Uma nota **Congelada** não pode ser editada até a desbloquear com **«Descongelar nota»**.
*   **Revisões** (ícone de relógio, disponível para todos): abre o painel do histórico. Sempre que guarda uma alteração ao conteúdo, o LibrePM regista uma revisão numerada. Clique numa revisão para a carregar de novo no editor e, em seguida, clique em **«Guardar»** para a restaurar.

### Eliminar notas
Pode eliminar as notas de que é autor clicando no **ícone do caixote do lixo** da nota na lista. É-lhe pedida confirmação.

### Quem lê uma nota
O botão ao lado do tipo da nota indica quem a pode ler; o autor muda-o a qualquer momento:
*   **Todos no projeto**: quem lê o projeto, como antes.
*   **Equipa do projeto**: só os membros que podem escrever notas.
*   **Funções escolhidas**: só as funções que assinalar (proprietário, administrador, editor, leitor e as funções do catálogo).

O autor lê sempre as próprias notas. Quem não pode ler uma nota não a vê nas listas, na pesquisa, no feed nem nas notificações.

---

## Wiki, documentos e arquivo de ficheiros

No topo da página Notas, com um projeto aberto, quatro botões mudam a vista: **Notas**, **Wiki**, **Documentos** e **Ficheiros**. As vistas seguem a função no projeto: quem não tem acesso à wiki e aos documentos vê uma mensagem que o explica.

### Wiki do projeto
As páginas formam uma árvore: **Nova página** cria uma página no topo, **Nova subpágina** uma página sob a que está aberta. O texto é Markdown, com pré-visualização.
*   `[[Título]]` liga outra página do projeto; se a página não existir, a pré-visualização indica-o.
*   `{{tasks}}` insere a tabela de tarefas do projeto. Filtros: `status`, `type`, `priority`, `tag`, `assignee` (um nome ou `me`), `due=overdue`, `limit`. Exemplo: `{{tasks status="Em curso" assignee=me}}`. A tabela atualiza-se sozinha e não executa código.
*   Cada gravação é uma nova **versão**. Em **Histórico** compara duas versões linha a linha e **repõe** uma versão anterior, que passa a ser a mais recente: nada se perde.
*   Se alguém guardar a página enquanto escreve, a sua gravação é recusada e o texto fica no ecrã: copie o que precisar e recarregue a página.

### Registo de documentos
O registo reúne os documentos de trabalho do projeto: tipo (plano, relatório, contrato, entregável, política, ata, outro), estado (rascunho, em revisão, aprovado, substituído), versão, responsável, prazo e ficheiro anexo.
Um documento pode cumprir um **requisito de um concurso** (Capítulo 15): quando passa a **Aprovado**, o requisito fica assinalado. Ligar um requisito cabe a quem pode alterar concursos.

### Arquivo de ficheiros
A vista **Ficheiros** lista todos os ficheiros do projeto e das suas tarefas, com tamanho, autor e data.
*   **Verificar todos os ficheiros** volta a ler cada ficheiro e compara-o com a impressão tirada no carregamento: *Íntegro*, *Alterado desde o carregamento* ou *Não está neste computador*.
*   **Nova versão** substitui o conteúdo que todos transferem; as versões anteriores ficam no histórico, no computador que as recebeu.
*   Os ficheiros ficam neste computador e na base de dados do projeto.

---

## Escrever com estilo (Markdown)

O LibrePM suporta a formatação **Markdown**.

Em vez de clicar em botões para negrito ou listas, utiliza símbolos do teclado.

Eis os principais truques:

*   **Títulos**: coloque um `#` antes do texto.
    *   `# Big Title` -> **Big Title**
    *   `## Medium Title` -> **Medium Title**
*   **Negrito**: coloque dois asteriscos `**` à volta da palavra.
    *   `**Important**` -> **Important**
*   **Itálico**: coloque um asterisco `*` à volta.
    *   `*Italic*` -> *Italic*
*   **Listas com marcas**: coloque um hífen `-` e um espaço.
    *   `- Bread`
    *   `- Milk`
*   **Listas numeradas**: coloque um número e um ponto.
    *   `1. First`
    *   `2. Second`
*   **Ligações**: coloque o texto entre parênteses retos `[]` e o endereço entre parênteses `()`.
    *   `[Google](https://google.com)`

Utilize a **Pré-visualização** para verificar como a nota é apresentada.

---

## Indicadores do Painel

O **Painel** é o resumo de todo o seu trabalho. Da primeira vez, o LibrePM começa aqui; depois reabre a última página que estava a usar. Os seus números são calculados pelo LibrePM com as mesmas regras em todo o lado, por isso o painel, os relatórios de Analytics e as notificações coincidem sempre.

*   **Projeto em destaque**: o menu no topo escolhe o projeto dos indicadores e dos painéis de orçamento, cobertura do financiamento, obrigações, desvio de esforço e notas.
*   **Indicadores**: conclusão, tarefas em atraso, marcos em atraso e a sua derrapagem em dias, riscos elevados, orçamento usado, cobertura do financiamento, horas registadas, obrigações a vencer e vencidas, relatórios em atraso. Cada indicador mostra o valor e um estado (**Em ordem**, **Requer atenção**, **Crítico**) por palavras e com um ícone, nunca só pela cor. Os números do orçamento e dos apoios só aparecem se a sua função os puder ler e os módulos estiverem ativos; um indicador sem dados diz porquê.
*   **Saúde dos projetos**: cada projeto ativo que pode ler, por nome, com o pior estado entre tarefas em atraso, marcos em atraso e riscos elevados. Não há classificação. Escolha um nome para o pôr em destaque.
*   **Tarefas em atraso** e **Marcos em atraso**: os dez mais antigos de cada lista, com o total.
*   **Orçamento**, **Cobertura do financiamento**, **Obrigações dos apoios**: os números do projeto em destaque, com o motivo quando não podem ser mostrados.
*   **Aprovações pendentes**, **Notas do projeto**, **Tempo de concentração**, **Estimativas** e **Desvio de esforço**, como antes.
*   **Ficheiros do projeto** e **Projetos concluídos / arquivados** ficam por baixo dos painéis.

### Personalizar o painel
**Personalizar o painel**, no topo, abre o painel de edição: **Adicionar um widget** propõe indicadores e painéis, **Repor a disposição predefinida** volta à escolha inicial e **Concluído** fecha o painel. Cada widget mostra então **Mover para antes**, **Mover para depois** e **Retirar**. Tudo funciona com o teclado, cada alteração é anunciada e guardada logo no seu perfil, só para si. Com uma base de dados partilhada, a disposição é a mesma em cada computador que a usa.

O botão **Atualizar** no topo recarrega todos os dados. Se ainda não tiver projetos, uma janela **«Ainda sem projetos»** convida-o a criar um com **«Ir para projetos»**.

> **Página relacionada:** para um painel mais avançado com OKR, linhas de base, riscos, entregáveis e carta do projeto, vá à página **Charter** (Capítulo 8).

---

## Guardar e exportar (cópia de segurança)

O LibrePM guarda tudo automaticamente na sua base de dados: nunca precisa de premir «guardar» nos seus projetos.
Se quiser uma cópia de segurança, as ferramentas estão em dois locais:

*   **Definições → Cópia de segurança e sincronização**: exportação/importação do ficheiro da base de dados (.db) e **cópia de segurança cifrada** com restauro (capítulo 13).
*   **Integrações → Importar / exportar dados**: exportação/importação JSON de projetos e exportação/importação CSV das tarefas de um projeto (capítulo 12).

Existe também um item **«Exportar dados (JSON)»** no menu do perfil (canto superior direito).

> **Sugestão:** para uma cópia de segurança completa, utilize a **cópia de segurança completa** (base de dados e anexos, cada ficheiro verificado no restauro); a exportação da base de dados (.db) e a cópia cifrada guardam apenas a base de dados; a exportação JSON é prática para mover projetos entre perfis ou computadores. Numa **base de dados partilhada** (MariaDB), as cópias de segurança completas são da responsabilidade do administrador do servidor (capítulo 21), mas a exportação/importação JSON continua disponível.

Para o **feed de calendário (iCal)**, consulte o capítulo 13.

---

## Capítulo seguinte

Consulte o capítulo 6: **Equipa e colaboração**.
