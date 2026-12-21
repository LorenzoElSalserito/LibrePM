# Capítulo 3: Tarefas, planeador e Kanban

As **tarefas** descrevem o trabalho a realizar. O Planeador e o Kanban oferecem formas diferentes de as ver e atualizar.

Cada tarefa pode incluir:
*   **Estado**: em que ponto estamos? (Por fazer, Em curso, Revisão, Concluído, Bloqueado, Cancelado)
*   **Prioridade**: qual a urgência? (Visível num relance.)
*   **Tempo**: prazos, planeamento e registo em tempo real (temporizador de foco).
*   **Subtarefas**: listas de verificação detalhadas.
*   **Contexto**: notas, anexos e conversas.

O LibrePM oferece três pontos de acesso principais às suas tarefas:
1.  **Caixa de entrada**: para registar uma ideia no momento, sem decidir ainda a que projeto pertence.
2.  **Planeador (lista)**: para uma visão geral estruturada e ordenável.
3.  **Kanban (quadro)**: para um fluxo de trabalho visual e dinâmico.

O Planeador, o Kanban, o Gantt e o Calendário trabalham sempre sobre o **projeto atual**, que pode alterar com o seletor no topo de cada página.

---

## Caixa de entrada: registo rápido

A página **«Caixa de entrada»** na barra lateral regista tarefas antes de serem atribuídas a um projeto: *«Registo rápido de tarefas: mova-as para um projeto quando estiver pronto.»*

### Adicionar uma tarefa
1. Escreva o título no campo **«Adicionar tarefa rápida...»** no topo.
2. Prima Enter ou clique em **«Adicionar»**.

A tarefa fica na sua Caixa de entrada pessoal, sem ter de escolher um projeto. Uma etiqueta no canto superior direito mostra quantas tarefas estão na Caixa de entrada.

### O que vê em cada tarefa
*   O título e a descrição, se existir.
*   Etiquetas coloridas de **estado** e **prioridade**.
*   O **prazo**, se estiver definido.

### Mover uma tarefa para um projeto
1. Clique em **«Mover»** junto à tarefa.
2. Escolha o projeto no menu **«Selecionar projeto»**.
3. Confirme com o botão verde de visto, ou cancele com o botão **X**.

A tarefa sai da Caixa de entrada e aparece no projeto escolhido (Planeador, Kanban, etc.).

Se a Caixa de entrada estiver vazia, verá: *«A sua caixa de entrada está vazia. Adicione uma tarefa para começar.»*

---

## Criação avançada de tarefas

No Planeador e no quadro Kanban, o botão **«+ Tarefa»** no topo abre o editor completo (o Gantt tem também **«Adicionar tarefa»**; no Calendário basta clicar num dia).

### O editor de tarefas
O editor contém os detalhes e as ações da tarefa. Para uma tarefa nova, o título é **«Nova tarefa»**; para uma tarefa existente é **«Editar tarefa»** e aparecem **três separadores**: **Detalhes**, **Notas e conversa** e **Histórico**.

#### Separador 1: Detalhes
1.  **Título** (obrigatório): o que é preciso fazer? (p. ex., «Escrever email»). Máximo de 500 caracteres.
2.  **Descrição breve**: uma explicação da tarefa, até 5000 caracteres.
3.  **Estado**: selecione numa lista pendente com os estados do fluxo de trabalho carregados do sistema (Por fazer, Em curso, Revisão, Concluído, Bloqueado, Cancelado). O valor predefinido das tarefas novas é Por fazer.
4.  **Prioridade**: qual a urgência? Selecione entre as prioridades do sistema; cada uma tem a sua cor para uma identificação rápida:
    *    **Baixa**: pode esperar (cinzento).
    *    **Média**: normal (azul, predefinida).
    *    **Alta**: importante (laranja).
    *    **Crítica**: prioridade crítica (vermelho).
5.  **Prazo**: até quando? Escolha uma data com o seletor. Pode limpá-la se a tarefa não tiver prazo.
6.  **Proprietário**: quem é o responsável? Selecione entre os membros da equipa do projeto.
7.  **Planeamento e Gantt** (caixa própria):
    *   **Tipo**: escolha o tipo de tarefa: Tarefa, Marco, Reunião, Chamada, Compromisso, Prazo, Lembrete, Bloco de tarefas, Tarefa de resumo, Tarefa de entregável, Tarefa de revisão, Tarefa financeira, Erro, Funcionalidade. Selecionar **Marco** torna o fim igual ao início e o esforço passa a «0 min».
    *   **Início previsto**: quando deve começar? Selecione a data e a hora.
    *   **Fim previsto**: quando deve terminar? Se estiver vazio quando escolher o início, é definido automaticamente como início + 1 dia. Não pode ser anterior ao início.
    *   **Esforço estimado**: o tempo necessário, em minutos. Aparece um ícone de calculadora quando o esforço é **calculado automaticamente a partir das datas**: o LibrePM conta os dias úteis (seg.–sex.) entre o início e o fim (pelo menos 1), multiplicados por 8 horas (480 min/dia). Pode sempre substituí-lo manualmente. A partir de 480 minutos, uma etiqueta mostra o equivalente em dias (p. ex., «≈ 5.0 dias»).
    *   **Iteração** e **Versão**: a iteração (ver Backlog e iterações, mais adiante) e a versão (Capítulo 7) a que a tarefa pertence. As versões arquivadas não são propostas.
    *   **Lembrete**: escolha a data e a hora; vazio significa sem lembrete. A essa hora o LibrePM mostra uma notificação do sistema e uma mensagem na janela, uma única vez, e guarda-a nas notificações do sino; depois da entrega o campo volta a ficar vazio. O lembrete chega à pessoa atribuída ou, se a tarefa não estiver atribuída, a quem é titular do projeto; se o LibrePM estiver fechado a essa hora, chega na próxima abertura.
8.  **Planeamento avançado** (secção recolhível; clique no título para a abrir): **Início real**, **Fim real**, **Horas estimadas**, **Horas reais** e os campos **Entregável** e **Parte interessada**, onde introduz o ID de um entregável ou de uma parte interessada associados. Depois de registado tempo na tarefa (capítulo 20), **Horas reais** é a sua soma e deixa de poder ser escrita. **Progresso (%)** indica em que ponto está a tarefa, de 0 a 100; com uma estimativa, o campo mostra as horas que faltam. A barra do Gantt mostra-o (capítulo 4); uma tarefa num estado concluído conta como 100%.
9.  **Contexto financeiro** (secção recolhível): o campo **Contexto de financiamento** para indicar de onde vem o dinheiro (p. ex., «Subvenção XYZ, rubrica orçamental 42»).
10. **Lista de verificação**: divida uma tarefa complexa em passos mais pequenos, até 1000 caracteres por item.
    *   *Exemplo*: tarefa «Preparar versão» → lista de verificação: «Atualizar versão», «Escrever changelog», «Carregar build».
    *   Escreva um item e prima Enter (ou clique no botão **+**) para o adicionar.
    *   Assinale os itens à medida que avança. Um indicador de percentagem mostra o progresso (p. ex., «67% concluído»).
    *   Clique no botão **X** para remover um item.
11. **Etiquetas**: adicione etiquetas para categorizar as suas tarefas.
    *   Escreva o nome de uma etiqueta e prima Enter (ou clique em **+**) para a adicionar.
    *   As etiquetas aparecem como distintivos. Clique no **X** de uma etiqueta para a remover.
    *   Úteis para agrupar tarefas por tema (p. ex., «frontend», «urgente», «design»).
Numa tarefa partilhada pode manter ou remover as etiquetas existentes; isto não elimina as etiquetas do perfil do respetivo autor. As etiquetas novas pertencem ao seu perfil.

12. **Notas Markdown (pessoais)**: um editor de texto para notas formatadas com estilos, ligações e código. Ative o interruptor **Pré-visualização** para ver o resultado.
13. **Relações** (só tarefas existentes): associe a tarefa a outra tarefa do mesmo projeto.
    *   **Relacionada com**: as duas tarefas tratam do mesmo tema; a relação aparece em ambas.
    *   **Duplica**: esta tarefa repete outra; a outra tarefa mostra-a como **Duplicada por**.
    *   Escolha o tipo e a tarefa e, em seguida, clique em **Adicionar relação**. O **X** junto a uma relação remove-a. A mesma relação não pode ser adicionada duas vezes.
    *   As subtarefas e os bloqueios têm campos próprios: as relações não alteram o cronograma.
14. **Anexos**: arraste ficheiros (arrastar e largar) diretamente para a zona de carregamento ou clique para procurar.
    *   **Tarefa nova**: os ficheiros são carregados quando guardar a tarefa.
    *   **Tarefa existente**: a caixa **Anexos** lista os ficheiros já presentes, com tamanho, autor do carregamento e data. Clique em **Carregar ficheiro** (ou largue ficheiros na caixa) para os carregar de imediato, sem guardar a tarefa.
    *   Clique no ícone **Transferir** para abrir ou guardar um ficheiro. Funciona também com ficheiros que um colega carregou a partir de outro PC: o conteúdo viaja com a base de dados (capítulo 21).
    *   Só **quem carregou o ficheiro** vê o ícone do caixote do lixo: após confirmar **«Eliminar para todos?»**, o ficheiro desaparece para todos os membros do projeto.
    *   Máximo de **50 MB** por ficheiro. Formatos aceites: imagens (png, jpg, jpeg, webp, gif), pdf, texto (txt, md, json, csv), documentos Office e OpenDocument (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) e zip.
    *   Os anexos do projeto (não associados a uma tarefa) são geridos a partir da caixa **Ficheiros do projeto** no Painel.

No painel Anexos de uma tarefa existente, um ficheiro que falhou permanece em fila com **Tentar novamente**. Se o ficheiro for rejeitado de forma definitiva, **Descartar carregamento** limpa a tentativa local e permite guardar as restantes alterações da tarefa. Não elimina um ficheiro já recebido pelo servidor; a lista é recarregada para o mostrar.

#### Separador 2: Notas e conversa (só tarefas existentes)
Uma **interface de conversa** integrada na tarefa para comunicar com a equipa. Cada mensagem é uma **nota associada à tarefa**, pelo que também a encontra na página Notas (capítulo 5):
*   No topo, a caixa **Notas associadas** lista as notas que fazem referência a esta tarefa; clicar numa abre-a na página Notas.
*   As suas mensagens aparecem à direita (azul), as dos outros membros à esquerda (cinzento) com as respetivas iniciais.
*   Cada mensagem mostra o autor, a data/hora e o conteúdo.
*   Escreva no campo **«Escreva uma nota...»** e prima Enter ou o botão de envio.
*   Nas **suas** mensagens encontra o lápis (abre a nota na página Notas para a editar) e o caixote do lixo (eliminar, com confirmação). As mensagens de outras pessoas são só de leitura.
*   Os outros membros do projeto recebem uma notificação sobre a nova nota.

> **Nota:** esta conversa pertence a uma única tarefa. Para uma conversa geral do projeto, utilize a página **Mensagens** (capítulo 19).

#### Separador 3: Histórico (só tarefas existentes)
Mostra a **atividade** da tarefa, da mais recente para a mais antiga: criação, alterações ao título, tipo, estado, prioridade, responsável, datas, esforço estimado e tarefa principal (com o valor antigo e o novo), edições da descrição, notas adicionadas e relações e bloqueios adicionados ou removidos. Cada entrada indica quem a fez e quando. Se ainda não houver atividade, verá *«Ainda sem histórico»*.

### Guardar a tarefa

Clique em **Criar tarefa** ou **Atualizar**. Os controlos permanecem desativados durante a gravação. O editor fecha-se depois de a tarefa, a lista de verificação e os ficheiros pedidos estarem confirmados.

Se um passo falhar, o editor permanece aberto com o erro e o seu rascunho. Corrija o problema e tente novamente no mesmo editor: os resultados confirmados são mantidos sem criar tarefas, itens da lista de verificação ou anexos duplicados. Estes passos são operações separadas: uma tarefa pode já existir enquanto um ficheiro ainda está por carregar. Fechar o editor de propósito descarta as alterações não guardadas e os ficheiros pendentes; os itens confirmados permanecem guardados.

As etiquetas e os itens da lista de verificação são mantidos ao reabrir. As datas mantêm o dia e a hora locais selecionados. Os campos opcionais podem ser limpos; se as restrições de calendarização o impedirem, um erro permite corrigir os campos relacionados. Abrir uma tarefa a partir do Gantt carrega o registo completo: as datas deduzidas apenas para desenhar uma barra não passam a datas previstas.

**Fechar** descarta as alterações não guardadas. **Pedir revisão**, disponível nas tarefas existentes, notifica o membro selecionado.

---

## O Planeador: ordem e precisão

Aceda à página **«Planeador»** (ou, no Detalhe do projeto, clique em **«Ir para o planeador»**).

A vista **Planeador** é ideal para planear e organizar.

### Controlos do cabeçalho
*   **Seletor de projeto**: uma lista pendente para alternar entre os seus projetos. Escolher a entrada **«Selecionar projeto...»** leva-o à página Projetos.
*   **Pesquisa** (**«Pesquisar...»**): filtra as tarefas procurando o texto no título ou na descrição.
*   **+ Tarefa**: o botão azul para criar uma nova tarefa (desativado se não houver nenhum projeto selecionado).

### A lista de tarefas
Aqui vê as suas tarefas umas por baixo das outras, cada uma com:

*   **Pega de arrastamento** (⋮⋮): agarre a linha para **reordenar as tarefas**, arrastando-as para cima ou para baixo. O LibrePM guarda automaticamente a nova ordem.
*   **Caixa de verificação**: clique na caixa para alternar uma tarefa entre Concluído e Por fazer. As tarefas concluídas aparecem riscadas e a cinzento.
*   **Título**: clique nele para abrir o editor de tarefas completo.
*   **Indicadores visuais**:
    *    **Etiqueta de atraso**: se o prazo tiver passado e a tarefa não estiver Concluída, aparece uma etiqueta vermelha «EM ATRASO» e a linha recebe uma margem vermelha.
    *    **Etiqueta de prioridade**: uma etiqueta colorida com o nome da prioridade.
    *    **Prazo**: a data limite com um ícone de calendário.
    *    **Proprietário** e  **Responsável**: quem é responsável pela tarefa.
    *    **Progresso da lista de verificação**: quantos subitens estão concluídos (p. ex., «3/5»).

### Ações rápidas
*   **Botão Notas**: um botão em cada tarefa que o leva diretamente à página Notas filtrada por essa tarefa, sem abrir o editor completo.
*   **Menu de três pontos** (⋮):
    *   **Marcar como concluída** / **Reabrir**: altera o estado da tarefa.
    *   **Eliminar tarefa**: remove a tarefa (com confirmação).

### Estado vazio
Se não houver tarefas, verá a mensagem: *«Nenhuma tarefa encontrada. Clique em «+ Tarefa» para criar uma.»*

### Vista de tabela
O botão **Tabela**, ao lado de **Lista** no topo, mostra as tarefas do projeto numa tabela. O LibrePM memoriza a escolha neste computador para o seu perfil.

*   **Colunas e ordenação**: clique no cabeçalho de uma coluna para ordenar por ordem crescente e clique novamente para a ordem decrescente. As prioridades seguem o seu nível e os valores vazios ficam no fim. Com **Colunas** escolhe quais mostrar; o título está sempre visível.
*   **Filtros**: **Texto** pesquisa no título e na descrição; **Tipo**, **Estado**, **Prioridade** e **Responsável** mostram apenas o valor escolhido (**Qualquer** desativa-os); **Só em atraso** mostra as tarefas com o prazo ultrapassado e não concluídas. Por cima da tabela vê quantas tarefas são mostradas e os filtros ativos: clique num filtro para o remover, ou use **Limpar filtros**.
*   **Agrupar por**: reúne as tarefas por estado, tipo, prioridade ou responsável, com o número de tarefas de cada grupo.
*   **Vistas guardadas**: **Guardar como vista** conserva filtros, ordenação, agrupamento e colunas com um nome. As vistas são privadas, pertencem ao projeto em que as guarda e reabrem-se a partir do menu de vistas; **Eliminar vista** apaga-a após uma confirmação.
*   **Detalhe**: clique no título de uma tarefa para a abrir à direita da tabela. A partir daí altera o estado e a prioridade sem sair da tabela, ou abre o editor completo com **Abrir o editor**.
*   **Largura**: arraste a linha entre a tabela e o detalhe para alterar as proporções. Com o teclado, coloque o foco na linha e use as setas esquerda e direita, Home ou End. O LibrePM memoriza a largura. Em janelas estreitas o detalhe aparece por baixo da tabela.

Exemplo: para acompanhar os marcos em atraso, escolha **Tipo** → **Marco**, ative **Só em atraso** e guarde o resultado como vista com o nome «Marcos em atraso».

---

## O quadro Kanban: o fluxo de trabalho

Abra o **Kanban** para ver as tarefas agrupadas por estado.

### 1. Colunas dinâmicas
As colunas são carregadas a partir dos estados do sistema: **Por fazer**, **Em curso**, **Revisão**, **Concluído**, **Bloqueado** e **Cancelado**. O cabeçalho de cada coluna mostra:
*   O **ícone do estado** e o **nome** sobre um fundo colorido.
*   Uma **etiqueta de contagem** que mostra quantas tarefas estão nessa coluna.

### 2. Arrastar e largar inteligente
*   **Agarrar e mover**: clique num cartão, mantenha premido e arraste-o para outra coluna.
*   Solte o rato. O estado da tarefa muda **automaticamente e de imediato** (uma mensagem confirma «Tarefa movida para»).
*   O cartão arrastado inclina-se ligeiramente com um efeito de sombra.
*   Uma margem azul tracejada destaca a coluna de destino.

O estado muda diretamente a partir do quadro, sem abrir o editor.

### 3. O cartão melhorado
Cada cartão oferece estas ações e detalhes:
*   **Margem colorida**: o lado esquerdo do cartão tem a cor da **Prioridade** (vermelho Crítica, laranja Alta, azul Média, cinzento Baixa).
*   **Título**: o nome da tarefa, em destaque.
*   **Descrição**: uma pré-visualização truncada (2 linhas) da descrição da tarefa.
*   **Etiqueta de prioridade**: uma etiqueta colorida com o nome da prioridade.
*   **Etiqueta da lista de verificação**: veja num relance o progresso das subtarefas (p. ex., `2/4`).
*   **Prazo**: dia e mês do prazo. Se estiver em atraso, fica **vermelho** com um ícone de aviso.
*   **Temporizador**:
    *   Cada cartão tem um botão **Reproduzir (▶)** («Iniciar temporizador»). Clique nele para iniciar o temporizador nessa tarefa: é o mesmo temporizador único da página **Registo de tempo** (capítulo 20) e continua em curso quando muda de página. O botão aparece a quem pode registar tempo no projeto.
    *   **Automatização**: quando inicia o temporizador, uma tarefa que ainda não está «Em curso» passa para lá sozinha, se puder editar tarefas e o seu fluxo de trabalho permitir a mudança.
    *   A margem direita do cartão da tarefa em curso fica **verde** e o seu botão passa a **Parar (■)** («Parar temporizador»). A barra superior mostra o temporizador em curso em todas as páginas. Só funciona um temporizador de cada vez: se estiver em curso noutra tarefa, o LibrePM pede-lhe que o pare primeiro.
    *   Ao clicar em **Parar (■)** abre-se a janela onde escolhe guardar o tempo, com os minutos, o dia e o tipo de trabalho, ou descartá-lo. Nada é registado sem a sua escolha.
    *   O tempo guardado soma-se às Horas reais da tarefa e alimenta o mapa de calor do tempo em Análise (capítulo 11).
*   **Menu rápido** (⋮): os três pontos no canto superior direito oferecem **Editar** (abre o editor) e **Eliminar** (com confirmação).

### 4. Filtros e controlos
*   **Seletor de projeto**: altera o projeto apresentado no quadro.
*   **«Pesquisar tarefas...»**: filtra o quadro de imediato pelo título.
*   **+ Tarefa**: cria uma nova tarefa.
*   **Atualizar**: recarrega as tarefas e os temporizadores ativos a partir do servidor.

### 5. Colunas, linhas e iteração
Por cima do quadro encontra as opções do quadro:
*   **Colunas**: agrupa os cartões por **Estado** (predefinido), **Responsável**, **Prioridade**, **Iteração** ou **Tipo**. Arrastar um cartão para outra coluna altera esse campo da tarefa: por exemplo, com colunas por responsável, o cartão passa para a pessoa da coluna de destino. **Versão** também está entre as opções: cada coluna é uma versão do projeto, mais **Sem versão**; as versões arquivadas deixam de ser propostas. No Kanban, a coluna de uma versão arquivada continua a mostrar as suas tarefas, mas não aceita novas.
*   **Linhas**: divide o quadro em linhas por responsável, prioridade ou tipo. Largar um cartão noutra linha altera também esse campo.
*   **Iteração**: mostra todas as tarefas, só as da iteração ativa, só o backlog ou uma única iteração.

O quadro lê as tarefas do projeto e não guarda cópias: o que move aqui é a mesma tarefa que vê no Planeador e no Gantt. Em vez de arrastar, o menu **⋮ → Mover para** lista as colunas de destino.

Se o tipo da tarefa tiver um fluxo de trabalho (Capítulo 13), o quadro propõe só os estados permitidos; arrastar para um estado não permitido é recusado com um aviso.

### 6. Limites WIP
Com as colunas por estado, o botão **Limites WIP** abre os campos para indicar o número máximo de tarefas que quer em cada estado ao mesmo tempo (vazio = sem limite) e depois **Guardar limites**.
*   O cabeçalho mostra a contagem e o limite, por exemplo `3 / 2`.
*   Uma coluna no limite tem a borda amarela; acima do limite tem a borda vermelha e o texto **Acima do limite WIP**.
*   O limite é um aviso: nenhuma mudança é bloqueada.

## Backlog e iterações

O botão **Backlog e iterações**, ao lado de **Quadro**, abre o planeamento por períodos de trabalho curtos.

### O backlog
À direita está o **backlog**: as tarefas abertas que não estão em nenhuma iteração. O menu **Adicionar a uma iteração…** de cada linha leva-a para uma iteração aberta.

### Criar uma iteração
**Nova iteração** pede **Nome**, **Objetivo**, **Início**, **Fim** e **Capacidade em horas** (o tempo que a equipa pode dedicar, no total). Depois de **Criar iteração**, o cartão mostra:
*   as horas estimadas comprometidas face à capacidade, com uma barra; se o trabalho ultrapassar a capacidade aparece **Mais trabalho do que capacidade**;
*   quantas tarefas estão concluídas no total;
*   a lista de tarefas, cada uma com um botão para a devolver ao backlog.

O editor de tarefas também tem os campos **Iteração** e **Versão**, na secção de planeamento.

### Iniciar e fechar
*   **Iniciar iteração** torna-a ativa. Um projeto tem uma só iteração ativa de cada vez.
*   **Fechar iteração** pede confirmação, devolve ao backlog as tarefas por terminar e guarda um resumo: tarefas comprometidas, concluídas, devolvidas ao backlog e horas concluídas. O resumo tem só totais, nunca dados por pessoa.
*   As iterações fechadas ficam em **Iterações fechadas**, com o seu resumo; não aceitam novas tarefas.
*   No campo **Retrospetiva** anota o que correu bem e o que mudar, e depois **Guardar retrospetiva**.

Quem só pode ler o projeto vê o backlog, as iterações e os limites, sem os comandos para os alterar.

---

## Lista de verificação

Utilize uma lista de verificação para dividir uma tarefa, como «Preparar versão», em passos verificáveis.

1. Abra a tarefa no Planeador ou escolha **Editar** no respetivo cartão Kanban.
2. Em Lista de verificação, adicione «Atualizar changelog» e «Verificar artefactos» com Enter.
3. Escolha **Atualizar** para guardar.
4. Ao editar novamente, assinale os passos concluídos e guarde. Mova a tarefa para Concluído quando todo o trabalho estiver terminado.

---

## Sequência de trabalho

1.  **Registar as tarefas que chegam**: durante o dia, coloque cada ideia na **Caixa de entrada**; mova-a para um projeto quando tiver tempo.
2.  **Começar o dia**: abra o Kanban e veja a coluna «Em curso».
3.  **Foco**: clique em «Reproduzir» na tarefa mais importante. O temporizador arranca e o estado é atualizado.
4.  **Execução**: trabalhe. Se precisar de informações, abra a tarefa e consulte os Anexos ou a Lista de verificação.
5.  **Conclusão**: quando terminar, arraste o cartão para «Concluído». Pare o temporizador, se ainda não o tiver feito.
6.  **Revisão**: no fim do dia, veja a coluna «Concluído» para rever o trabalho realizado.

---

## Capítulo seguinte

Consulte o capítulo 4: **Planeamento e Gantt**.
