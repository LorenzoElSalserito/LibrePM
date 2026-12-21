# Capítulo 8: Termo de abertura e painel executivo

A página **Termo de abertura**, intitulada **Painel executivo**, reúne os objetivos, os riscos, os entregáveis e os indicadores do **projeto atual**.

---

## Escolher o projeto

Na barra superior encontra:
*   Um **seletor de projeto**: escolha o projeto a analisar. A entrada **«Selecionar projeto...»** leva-o à página Projetos.
*   Um botão  **Atualizar** para recarregar os dados.

Se não houver nenhum projeto selecionado, a página mostra apenas a mensagem **«Selecione um projeto»**.

No topo da página vê o **nome do projeto**, a legenda «Painel executivo e termo de abertura», a **etiqueta de estado** e um botão **«Atualizar»**.

---

## A linha de estatísticas

Quatro cartões de resumo dão uma visão geral imediata:

| Cartão | O que mostra |
|------|---------------|
| **Conclusão** | Percentagem de tarefas concluídas no projeto |
| **Em atraso** | Número de tarefas que ultrapassaram o prazo |
| **Entregáveis** | Entregáveis concluídos (progresso a 100%) em relação ao total (p. ex., «3/7») |
| **Riscos elevados** | Número de riscos com **impacto** Alto ou Crítico |

### A etiqueta de estado
Junto ao nome do projeto vê o estado geral:
*    **Dentro do previsto** (verde): tudo corre conforme o plano.
*    **Em risco** (amarelo): a linha de base mais recente mostra um pequeno desvio.
*    **Atrasado** (vermelho): a linha de base mais recente mostra um desvio significativo.
*    **Bloqueado**: pelo menos um risco tem impacto **Crítico**.

Como é calculado: se algum risco tiver impacto Crítico, o estado é sempre **Bloqueado**; caso contrário, resulta da comparação com a linha de base mais recente (consulte «Linhas de base e desvio»). Sem linhas de base, o projeto está **Dentro do previsto**.

---

## Termo de abertura do projeto

O termo de abertura é o documento fundador do seu projeto.

### O cartão «Termo de abertura do projeto»
*   **Patrocinador**: quem patrocina/financia o projeto (campo de texto).
*   **Gestor do projeto**: quem lidera o projeto (campo de texto).
*   **Objetivos**: o que o projeto pretende alcançar (área de texto).
*   Clique em **«Editar»** no cabeçalho do cartão para modificar os campos e, em seguida, em **«Guardar»** para os guardar.

### Secções Markdown
Por baixo do cartão encontra duas secções com um editor Markdown:
*   **Metas / definição do problema**: que problema resolve este projeto?
*   **Caso de negócio**: porque vale a pena fazer este projeto?

Cada secção tem um botão **«Editar»** / **«Guardar»**. No modo de edição aparece o editor Markdown; depois de guardar, é apresentado o conteúdo formatado. Uma secção vazia indica «Sem conteúdo. Clique em Editar para adicionar.»

---

## OKR (objetivos e resultados-chave)

Os OKR ajudam a acompanhar objetivos estratégicos e resultados mensuráveis.

### Criar um OKR
1. Clique no botão **«+»** no cabeçalho da secção **OKR**.
2. Escreva o objetivo no campo **«Objetivo...»** (p. ex., «Aumentar o envolvimento dos utilizadores»).
3. Clique em **«Adicionar»** (ou prima Enter).

### Adicionar resultados-chave
Cada OKR pode ter vários resultados-chave:
1. Clique no ícone **⊕** («Adicionar resultado-chave») junto ao OKR.
2. Preencha:
    *   **Nome do resultado-chave** (p. ex., «Atingir 1000 utilizadores ativos diários»).
    *   **Meta**: o valor-alvo (p. ex., 1000).
    *   **Unidade** (p. ex., «utilizadores», «%», «€»).
3. Clique em **«Adicionar»**.

### Acompanhar o progresso
*   Clique num OKR para **expandir** os respetivos resultados-chave.
*   Cada resultado-chave mostra um campo com o **valor atual** (edite-o: é guardado quando sai do campo), a meta com a respetiva unidade («/ 1000 utilizadores») e uma pequena barra de progresso.
*   O **progresso global** do OKR é a média dos seus resultados-chave. A barra é verde (≥100%),  azul (≥50%) ou amarela (<50%).

### Eliminar
*   Clique no **ícone do caixote do lixo** junto a um OKR para o eliminar (com confirmação).
*   Clique no ícone **ⓧ** junto a um resultado-chave para o remover (sem confirmação).

---

## Registo de riscos

Acompanhe e gira os riscos do projeto com avaliação de probabilidade e impacto. A etiqueta vermelha no cabeçalho mostra o número total de riscos.

### Adicionar um risco
1. Clique no botão **«+»** no cabeçalho da secção **Riscos**.
2. Preencha:
    *   **«Descrição do risco...»** (p. ex., «Um programador-chave pode sair a meio do projeto»).
    *   **Probabilidade**: Baixa, Média, Alta ou Crítica (predefinição: Média).
    *   **Impacto**: Baixo, Médio, Alto ou Crítico (predefinição: Médio).
    *   **«Estratégia de mitigação...»** (p. ex., «Formação cruzada da equipa, documentar tudo»).
3. Clique em **«Adicionar»**.

### Ver os riscos
*   Cada risco mostra a sua descrição e duas etiquetas: **P** (probabilidade) e **I** (impacto).
*   Clique num risco para o **expandir** e ler a **Mitigação**.
*   Clique no **ícone do caixote do lixo** para o eliminar (com confirmação).

> **Lembre-se:** um risco com impacto **Crítico** coloca o estado do projeto em **Bloqueado**, e os riscos com impacto Alto ou Crítico são contabilizados em **Riscos elevados**.

---

## Entregáveis principais

Acompanhe o que o seu projeto tem de produzir, com o progresso e o estado de risco.

### Adicionar um entregável
1. Clique no botão **«+»** no cabeçalho da secção **Entregáveis principais**.
2. Preencha:
    *   **«Nome do entregável...»** (p. ex., «Maquetas da interface do utilizador»).
    *   A **data limite** (opcional).
3. Clique em **«Adicionar»**. O entregável começa a 0% com o estado OK.

### Acompanhar os entregáveis
Cada entregável mostra:
*   O **Nome** (riscado quando o progresso chega a 100%) e a data limite.
*   **Lista pendente do estado de risco**: OK, Em risco ou Bloqueado.
*   **Barra de progresso** e um campo numérico (0–100) para atualizar a percentagem.
*   **Botão**: elimina o entregável (com confirmação).

---

## Linhas de base e desvio

As linhas de base são um «instantâneo» do plano do projeto num momento específico: permitem medir quanto a realidade se está a afastar do plano.

### Criar uma linha de base
1. Clique no botão **«+»** no cabeçalho da secção **Linhas de base**.
2. Introduza um nome no campo **«Nome da linha de base...»** (p. ex., «Plano inicial», «Cronograma original»).
3. Clique em **«Criar»**.

O LibrePM guarda as **datas de início e de fim previstas** e o **esforço estimado** de cada tarefa.

### Ver o desvio
No topo da secção, a caixa **«Último desvio»** compara o plano atual com a linha de base mais recente:
*   **Nome da linha de base** e **etiqueta de estado** (Dentro do previsto, Em risco, Atrasado).
*   **Desvio do cronograma**: quantos dias o fim previsto do projeto se deslocou em relação à linha de base.  Vermelho (positivo) = atraso,  verde (negativo) = adiantamento.
*   **Desvio do esforço**: diferença em horas entre o esforço estimado atual e o da linha de base.

O estado é **Dentro do previsto** se nem o cronograma nem o esforço tiverem aumentado, **Em risco** se o deslize for no máximo de 3 dias ou o esforço tiver aumentado no máximo 10%, e **Atrasado** nos restantes casos.

### A lista de linhas de base
*   Cada linha de base mostra o nome, a data e o número de tarefas registadas.
*   Clique numa linha de base para ver o seu desvio (**Cronograma** e **Esforço**); clique novamente para a fechar.
*   Clique no **ícone do caixote do lixo** para a eliminar (com confirmação).

---

## Cartão da equipa

Um cartão rápido que mostra:
*   O **Patrocinador** e o **Gestor do projeto** (do termo de abertura).
*   Se algum membro estiver sobrecarregado entre hoje e o fim do mês, uma etiqueta **«N sobrecarregados»**.
*   Se o Patrocinador e o Gestor do projeto não estiverem definidos: «Consulte a página da equipa para ver a lista completa».
*   Botão **«Gerir»**: abre a página Equipa.

---

## Ligações rápidas

Na parte inferior da coluna direita:
*   **«Ir para o gráfico de Gantt»**: abre a vista Gantt.
*   **«Recursos e carga de trabalho»**: abre a página Recursos.

---

## Capítulo seguinte

Consulte o capítulo 9: **Recursos e carga de trabalho**.
