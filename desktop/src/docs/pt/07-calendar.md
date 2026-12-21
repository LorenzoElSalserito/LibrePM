# Capítulo 7: Calendário

A página **Calendário** mostra tarefas, marcos e entregas de versão nas vistas de dia, semana, mês e agenda. Com o botão **Roteiro**, a mesma página lista versões, marcos e iterações mês a mês.

Por cima do calendário escolha que projetos ver:
*   **Este projeto**: só o projeto atual (predefinido). Para o mudar, use o seletor no Planner, Kanban ou Gantt, ou abra um projeto na página Projetos.
*   **Todos os projetos**: todos os projetos que pode ler. Cada elemento começa pelo nome do seu projeto.

---

## O que aparece no Calendário

O Calendário lê as tarefas onde estão e não cria cópias (as tarefas arquivadas ficam de fora).
*   Se a tarefa tiver **Início previsto** e **Fim previsto**, aparece como uma barra que cobre todos os dias do início ao fim.
*   Se tiver só um **Prazo**, aparece como um elemento de um único dia nessa data.
*   Um **marco** (tarefa do tipo Marco) aparece no seu dia com o símbolo **◆** antes do título e contorno contínuo.
*   Uma **versão** aparece no dia de entrega previsto, ou no dia em que foi entregue, como **Versão** seguida do nome, com contorno tracejado.
*   As tarefas sem datas previstas nem prazo não aparecem.

Quando um dia tem demasiados elementos, aparece uma ligação "+ N mais": clique para os ver todos.

---

## Vistas do Calendário

O Calendário suporta quatro vistas diferentes:
*   **Mês**: veja o mês inteiro num relance.
*   **Semana**: concentre-se numa semana, com mais detalhe por dia.
*   **Dia**: aprofunde um único dia.
*   **Agenda**: uma lista simples dos itens, ordenada cronologicamente.

Alterne entre as vistas com os botões da barra de ferramentas do calendário. A mesma barra tem **Voltar**, **Hoje** e **Seguinte** para percorrer o período apresentado.

---

## Navegação

O cabeçalho no topo dá-lhe um controlo preciso da navegação:

*   **Seletor do mês**: uma lista pendente com todos os meses (no seu idioma). Escolha qualquer mês para ir diretamente para ele.
*   **Seletor do ano**: uma lista pendente com os anos (ano atual ± 10). Mude de ano de imediato.
*   **Botão Hoje**: clique para regressar de imediato à data de hoje.
*   **Botão Atualizar**: recarrega as tarefas a partir do servidor.

---

## Como distinguir os elementos

Cada elemento tem fundo claro e uma barra colorida à esquerda; a **Legenda** no painel direito resume os sinais.
*   **Barra vermelha**: tarefas com o prazo já ultrapassado e ainda abertas. Uma tarefa com prazo hoje ainda não está em atraso; as tarefas **Concluída** ou **Cancelada** nunca estão.
*   **Barra verde**: tarefas **Concluída**.
*   **Barra azul**: tarefas **Em curso**.
*   **Barra cinzenta**: todas as outras tarefas.
*   **◆ e contorno contínuo**: marco. **Contorno tracejado**: entrega de versão.

A cor nunca é o único sinal: o símbolo, o contorno e o texto já dizem o que é cada elemento. Ao clicar numa tarefa, o painel lateral mostra o seu **estado** e a sua **prioridade**.

---

## Criar uma tarefa a partir do Calendário

Clique num dia (ou selecione um intervalo) no calendário para criar uma nova tarefa:

1. Abre-se o **editor de tarefas** («Nova tarefa», consulte o capítulo 3) com as datas já preenchidas: **Início previsto** no dia clicado, **Fim previsto** e **Prazo** no dia seguinte.
2. Introduza pelo menos o **Título**. Se quiser, no campo **Tipo** escolha, por exemplo, **Reunião**, **Chamada**, **Compromisso** ou **Bloco de tarefas**.
3. Clique em **«Criar tarefa»**.

A tarefa aparece no calendário (e também no Planeador, no Kanban e no Gantt).

Com **Todos os projetos**, clicar num dia não cria tarefas: mostre só o projeto atual para adicionar uma.

---

## Ver os detalhes

Clique num item do calendário para ver o seu **título** e a sua **data** no **painel direito**.

Para editar a tarefa, abra-a a partir do Planeador ou do quadro Kanban.

---

## Estatísticas do calendário

O painel direito (**Calendário de tarefas**) mostra também uma caixa **Estatísticas**:
*   **Eventos no calendário**: quantas tarefas do projeto aparecem no calendário.
*   **Tarefas com data limite**: número total de tarefas que têm um prazo definido.
*   **Este mês**: quantas tarefas se situam no mês apresentado (com base no início previsto ou, na sua falta, no prazo).
*   **Em atraso**: quantas tarefas ultrapassaram o prazo.

---

## Roteiro e versões

O botão **Roteiro**, ao lado de **Calendário**, lista mês a mês:
*   as **versões**, com a data de entrega prevista (ou de entrega) e quantas das suas tarefas estão concluídas;
*   os **marcos**, com o estado **Por atingir** ou **Atingido**;
*   as **iterações**, com o seu período (Capítulo 3).

Os elementos sem data ficam no fim, em **Sem data**. Com **Todos os projetos**, o roteiro mostra também o projeto de cada elemento.

### As versões do projeto
Com **Este projeto**, à direita aparece o painel **Versões**. Uma versão agrupa as tarefas que vão sair juntas, por exemplo a reabertura de um balcão de atendimento ou uma entrega do sítio web.
*   **Nova versão** pede **Nome**, **Entrega prevista** e **Descrição**; **Criar versão** acrescenta-a como **Planeada**.
*   **Editar** muda o nome, a entrega prevista e a descrição, também depois da entrega; um campo deixado vazio é apagado. Uma versão arquivada já não pode ser alterada.
*   As tarefas entram numa versão pelo campo **Versão** do editor de tarefas, ou no Kanban com colunas por versão (Capítulo 3).
*   **Entregar** marca a versão como **Entregue** com a data de hoje; **Arquivar** retira-a das opções do editor e do Kanban, mantendo-a no roteiro e nas tarefas que a referem.
*   **Eliminar** só é possível numa versão ainda planeada: as suas tarefas mantêm-se, sem versão.

Quem só pode ler o projeto vê o roteiro e as versões, sem os comandos que os alteram.

---

## Reuniões

O botão **Reuniões**, ao lado de **Roteiro**, reúne as reuniões de trabalho do projeto atual: à esquerda as **Próximas** e as **Passadas**, à direita a reunião escolhida. As reuniões aparecem também no calendário à sua hora, com o contorno contínuo; uma reunião cancelada continua visível, riscada. Ao clicar numa, o painel direito mostra quando e onde decorre e o botão **Abrir reunião**.

### Criar uma reunião ou uma série
**Nova reunião** pede **Título**, **Data**, **Início**, **Fim** e **Local ou ligação**. Em **Repetir** escolha **Todas as semanas**, **De duas em duas semanas** ou **Todos os meses**; em **Termina** indique após quantas reuniões (de 2 a 104) ou em que dia, no prazo de dois anos. Cada reunião da série é uma reunião própria, com a sua agenda e as suas notas. Uma série mensal iniciada no dia 31 volta ao dia 31 nos meses que o têm.

Nos **Detalhes** de uma reunião de uma série escolhe se as alterações e a eliminação se aplicam a **Só esta reunião** ou a **Esta e as seguintes da série**: título, local, objetivo e uma mudança de horário chegam também às reuniões seguintes; o estado e as notas ficam sempre nessa reunião.

### Agenda, participantes e notas
*   A **Agenda** é feita de secções (por exemplo «Novidades») com os seus pontos por ordem; as setas movem secções e pontos. **Editar** abre os campos de um ponto: **Minutos previstos**, **Apresentado por**, **Secção**, **Tarefa relacionada**, **Notas de preparação** e **O que foi dito**. No canto superior direito vê quantos minutos a agenda prevê face à duração da reunião, com um aviso quando a ultrapassa.
*   **Participantes** lista as pessoas do projeto (uma vez cada) e os convidados, com a sua presença: **Convidado**, **Presente**, **Ausente** ou **Justificado**. Ninguém recebe convites nem mensagens.
*   **Notas gerais** guarda o que foi dito fora dos pontos da agenda; grava-se com **Guardar notas**.

### Decisões e ações
*   **Registar decisão** leva a decisão ao registo de decisões do **Controlo de alterações** (capítulo 16), ligada à reunião e, se quiser, a um ponto da agenda. **Abrir um pedido de alteração** abre um pedido de alteração em rascunho com o mesmo título, a decisão como descrição e a justificação.
*   Cada **ação** é uma tarefa do projeto: **Criar tarefa** cria-a com responsável e vencimento, e acompanha-a no Planeador como qualquer outra. Retirar uma ação da reunião não elimina a tarefa.

Eliminar uma reunião elimina a sua agenda e as suas notas; as decisões ficam no registo e as tarefas no projeto.

### As notas em PDF
**Notas da reunião (PDF)** descarrega as notas da reunião na língua da interface: quando e onde, participantes, a agenda com o que foi dito, decisões e ações. São notas de trabalho do projeto; para as atas dos órgãos de uma associação, use a ferramenta própria.

Quem só pode ler o projeto vê reuniões, agendas e notas e descarrega o PDF, sem os comandos para as alterar.

---

## Capítulo seguinte

Consulte o capítulo 8: **Termo de abertura e painel executivo**.
