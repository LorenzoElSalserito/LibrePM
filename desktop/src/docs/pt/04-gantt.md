# Capítulo 4: Planeamento e Gantt

O **Gantt** apresenta as tarefas, as datas e as dependências do projeto numa cronologia.

---

## O que é um Gantt?

O gráfico mostra as datas na parte superior e as tarefas no eixo vertical.
Cada tarefa é uma barra colorida que vai de uma data de início a uma data de fim.

Quanto mais longa a barra, mais tempo a tarefa demora.

Aceda à página **«Gantt»** na barra lateral: o gráfico mostra as tarefas do **projeto atual**, que pode alterar com o seletor no topo.

### De onde vêm as datas?
As barras utilizam o **Início previsto** e o **Fim previsto** da tarefa (a secção «Planeamento e Gantt» do editor de tarefas, capítulo 3). Se uma tarefa não os tiver, o LibrePM estima-os para que possa ser desenhada na mesma:
*   **Início**: a partir do prazo menos a duração estimada (esforço), ou o dia anterior ao prazo, ou a data de criação.
*   **Fim**: a partir do prazo, ou início + esforço, ou início + 1 dia.

Estas estimativas servem apenas para apresentação: para um planeamento preciso, defina as datas no editor.

---

## Dependências

Num projeto complexo, não é possível fazer tudo ao mesmo tempo.
Exemplo: «Primeiro tenho de comprar a tinta (tarefa A), depois posso pintar a parede (tarefa B)».


Uma dependência diz: **«A tarefa B depende da tarefa A»**.
No Gantt aparece como uma **seta** que liga A a B.

O motor de planeamento suporta quatro tipos de dependência:
*   **FS (fim-início)**: a mais comum. B começa depois de A terminar.
*   **SS (início-início)**: B começa quando A começa.
*   **FF (fim-fim)**: B termina quando A termina.
*   **SF (início-fim)**: B termina quando A começa.

### De onde vêm?
As dependências de uma tarefa gerem-se no editor de tarefas, no quadro **Antecessoras** da secção «Planeamento e Gantt» (visível para as tarefas já guardadas):
1.  Escolha a **Antecessora**, a tarefa que tem de vir antes.
2.  Escolha o **Tipo de ligação**: Fim para início, Início para início, Fim para fim ou Início para fim.
3.  Se necessário, indique um **Atraso em dias úteis** (um número negativo faz as duas tarefas sobreporem-se).
4.  Clique em **Adicionar antecessora**. O X ao lado de uma antecessora remove-a.

Uma ligação com a qual duas tarefas esperariam uma pela outra (A depois de B e B depois de A, mesmo através de outras tarefas) é recusada com uma mensagem. As dependências também são criadas quando inicia um projeto a partir de um **modelo da galeria** (capítulo 10) que as inclua.

### O que acontece quando uma tarefa muda?
Cada tarefa tem um **Modo de planeamento**, na secção «Planeamento e Gantt» do editor de tarefas:
*   **Automático** (predefinido): quando uma antecessora passa para lá do início da tarefa, esta é empurrada para o **primeiro dia útil** permitido, saltando fins de semana e feriados do calendário de trabalho, e mantém a sua duração em dias úteis. Uma tarefa nunca é puxada para trás: se a antecessora se antecipar, fica onde está.
*   **Manual**: a tarefa mantém as datas que definir, mesmo quando uma antecessora se desloca.

Se uma tarefa tiver início e um esforço estimado, mas não tiver fim, o fim planeado é calculado a partir do esforço, contando apenas o tempo de trabalho. Os marcos ficam com duração zero (fim = início).

---

## Marcos

Os **marcos** representam pontos de controlo do projeto.
Não são coisas a fazer (duram zero minutos), mas são **objetivos importantes**.
Exemplo: «Entrega do projeto», «Aprovação do cliente», «Lançamento do sítio web».

No Gantt, os marcos aparecem destacados a **laranja** (representados como losangos na legenda).
Ajudam a ver de imediato as datas cruciais.

### Como criá-los?
No editor de tarefas, no campo **«Tipo»**, escolha **«Marco»**.
O fim previsto passa automaticamente a ser igual ao início e o esforço passa a «0 min».

---

## Navegar no tempo

### Modos de vista
No canto superior direito encontra três **botões de vista** para alterar a escala temporal:
*   **Dia**: veja cada dia individualmente; ideal para o planeamento a curto prazo.
*   **Semana**: veja o projeto por semanas; é a vista predefinida.
*   **Mês**: veja o panorama geral; ideal para projetos de longo prazo.

O modo selecionado aparece a negrito.

O botão flutuante **«Hoje»** no canto do gráfico leva a vista de volta à data de hoje (o Gantt também se centra no dia de hoje quando é aberto).

### Funcionalidades interativas
*   **Arrastar uma barra** desloca a tarefa no tempo; as pegas nas extremidades da barra (visíveis ao passar o rato) alteram o início ou o fim. Ao largar, o LibrePM guarda as novas datas, mantendo a hora do dia que a tarefa tinha, e volta a ler o diagrama: as tarefas automáticas que se lhe seguem deslocam-se. Se não for possível guardar, aparece uma mensagem e a barra volta ao seu lugar. As tarefas de resumo não se arrastam: as suas datas seguem as subtarefas.
*   **Clique**: mostra um resumo (título, distintivo do caminho crítico, se houver, tipo, início, fim, progresso, estado e, quando escolhe uma linha de base, as datas aprovadas e o desvio).
*   **Duplo clique**: abre o editor de tarefas para alterar detalhes, datas, esforço, modo de planeamento e antecessoras. Ao fechar, o diagrama é atualizado.
*   **Progresso**: a percentagem que define no editor da tarefa (**Progresso (%)**, capítulo 3) ou arrastando a pequena pega no fim da parte colorida da barra; a alteração é guardada de imediato. Enquanto uma tarefa não tiver progresso definido, o gráfico estima-o a partir da lista de verificação; caso contrário, da relação entre esforço real e estimado. As tarefas num estado concluído contam sempre como 100%.

Quem só pode ler o projeto vê o diagrama com o aviso de só leitura: as barras não se movem e os botões para adicionar tarefas não aparecem.

### Botões da barra de ferramentas
*   **Seletor de projeto** e **+ Tarefa** no cabeçalho da página.
*   **Comparar com a linha de base**: escolhe uma linha de base do projeto para mostrar sob as barras (ver abaixo).
*   **Dia**, **Semana**, **Mês**: a escala temporal.
*   **PNG** e **PDF**: exportam o diagrama (ver abaixo).
*   **Atualizar**: recarrega todos os dados do Gantt a partir do servidor.
*   **+ Adicionar tarefa**: crie uma nova tarefa diretamente a partir da vista Gantt (abre o editor de tarefas).

Se o projeto não tiver tarefas, verá uma mensagem que o convida a adicionar tarefas com datas de início e de fim.

---

## A legenda

Quando o projeto tem tarefas, junto ao título «| Timeline» aparece uma **legenda**:
*    **Crítica** (vermelho): tarefas do caminho crítico.
*    **Marco** (laranja): pontos de controlo de duração zero.
*    **Tarefa** (azul): tarefas normais.
*    **Dia não útil** (colunas sombreadas, nas vistas Dia e Semana): fins de semana e feriados do calendário de trabalho.
*    **Linha de base** (linha fina sob a barra): as datas aprovadas, quando escolhe uma linha de base.

As **tarefas de resumo** (tipo «Tarefa de resumo») são desenhadas a **cinzento-escuro**.

---

## Comparar com uma linha de base

Uma **linha de base** é uma fotografia do plano aprovado, criada na página **Termo de abertura** (capítulo 8, «Linhas de base e desvio»). No Gantt, o menu **Comparar com a linha de base** escolhe uma: sob cada barra aparece uma linha fina com as datas aprovadas, e o resumo de cada tarefa mostra as datas da linha de base e o **desvio em dias** do seu fim (positivo quando a tarefa termina mais tarde do que o previsto). Escolha **Sem linha de base** para a retirar.

---

## Exportar o diagrama

Os botões **PNG** e **PDF** guardam o diagrama tal como o vê, com a vista e a linha de base escolhidas: PNG como imagem, PDF como uma página A4 na horizontal. O nome do ficheiro contém o nome do projeto e a data de hoje. A exportação é feita no seu computador: nada é enviado para lado nenhum.

---

## Códigos EDT

Quando uma tarefa faz parte de uma EDT (estrutura de decomposição do trabalho, WBS), o seu **código EDT** (p. ex., «1.1», «1.2.3») aparece antes do título na barra e no resumo. Ajuda a identificar a posição de cada tarefa na estrutura do projeto.

> **Nota:** na versão atual, a interface não tem um editor da estrutura EDT: os códigos só aparecem nas tarefas que já têm um nó EDT atribuído. Se nenhuma tarefa tiver um, as barras mostram apenas o título.

---

## O caminho crítico

Algumas tarefas são mais importantes do que outras para terminar a tempo.
Se atrasar «Comprar cadeiras», talvez nada aconteça.
Mas se atrasar «Construir o telhado», atrasa a casa inteira!

As tarefas que não podem ser atrasadas sem atrasar todo o projeto formam o **caminho crítico**.
O LibrePM pinta-as a **vermelho** no Gantt e mostra a etiqueta **«Caminho crítico»** no resumo.

O caminho crítico é calculado automaticamente pelo **motor de planeamento** do LibrePM com o algoritmo CPM (método do caminho crítico), com base nas datas previstas e nas dependências entre as tarefas.

---

## Capítulo seguinte

Consulte o capítulo 5: **Notas, indicadores e gestão de dados**.
