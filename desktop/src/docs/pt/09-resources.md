# Capítulo 9: Recursos e carga de trabalho

A página **Recursos**, intitulada **Recursos e carga de trabalho**, mostra a carga de trabalho do projeto e compara as estimativas com as horas registadas.

---

## A grelha de recursos

A vista principal é uma **tabela em grelha** com:
*   **Linhas**: uma linha por membro do projeto, com avatar (círculo com as iniciais) e nome, fixada à esquerda. Se existirem tarefas sem responsável no período, aparece também uma linha **«Non assegnato»** (não atribuído).
*   **Colunas**: uma coluna por dia do intervalo selecionado, com a abreviatura do dia da semana e o número do dia.
*   **Células**: as horas de trabalho estimadas para esse membro nesse dia (p. ex., «2.5h»). As células sem carga ficam vazias.
*   **Última coluna (Estim. / Real)**: para cada membro, o total de horas **estimadas** e, por baixo, as horas **reais** das tarefas do período. O valor real fica vermelho se exceder a estimativa e  verde no caso contrário.

### De onde vêm as horas
A carga baseia-se no **esforço estimado** das tarefas atribuídas ao membro (capítulo 3):
*   Se a tarefa tiver **início e fim previstos**, o esforço é distribuído uniformemente por todos os dias desse intervalo.
*   Se tiver apenas um **prazo**, todo o esforço é contabilizado no dia do prazo.
*   As tarefas sem datas, sem esforço estimado ou arquivadas não são contabilizadas.

### Código de cores
As células são coloridas para mostrar num relance o nível de carga:
*    **Ideal (≤ 4h)** (verde): carga saudável.
*    **Completa (4h - 8h)** (amarelo): no limite da capacidade.
*    **Sobrecarga (> 8h)** (vermelho): carga de trabalho acima da capacidade disponível.

Uma **legenda** por baixo da tabela recorda as cores. Passar o rato sobre uma célula mostra uma dica com as «horas estimadas».

As cores e a legenda só aparecem a quem gere a equipa do projeto. Os restantes veem as horas previstas sem qualquer juízo sobre a carga.

---

## Controlos

*   **Seletor de projeto** (na barra superior e na barra de ferramentas da página): escolha os recursos de que projeto pretende ver. São listados os projetos não arquivados; o primeiro é selecionado quando a página abre.
*    **Atualizar** (barra superior): recarrega os dados.
*   **Data de início**: escolha o primeiro dia do intervalo a apresentar.
*   **Duração do intervalo**: escolha quantos dias mostrar:
    *   **7 dias**: foco na semana.
    *   **14 dias**: vista de duas semanas.
    *   **21 dias**: perspetiva de três semanas.
    *   **30 dias**: visão geral de um mês.

---

## Detalhes das tarefas por célula

Clique em qualquer célula da grelha para ver que tarefas pesam sobre esse membro nesse dia.

Abre-se uma janela **«Tarefa: nome do membro»**, que mostra:
*   O dia selecionado (**«Dia:»**).
*   A lista de tarefas, cada uma com:
    *   O título da tarefa.
    *   O esforço estimado em minutos (ou **«Não definido»**).
    *   O botão **«Remover atribuição»** (ícone de pessoa com X): remove o responsável da tarefa.
*   Se não houver tarefas: «Não há tarefas atribuídas nesta data.»

---

## Gestão de membros

Clique no **nome de um membro** na coluna esquerda para abrir a janela **«Gestão do membro: nome»**:
*   **Detalhes**: o ID do membro.
*   Botão **«Remover do projeto»**: remove o membro do projeto (com confirmação). Tal como na página Equipa, só o **Proprietário** do projeto o pode fazer.

> **Sugestão:** para adicionar membros ao projeto ou alterar a respetiva função, utilize a página **Equipa** (capítulo 6).

---

## Capítulo seguinte

Consulte o capítulo 10: **Modelos e galeria**.
