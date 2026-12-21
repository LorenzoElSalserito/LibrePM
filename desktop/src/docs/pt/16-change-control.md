# Capítulo 16: Controlo de alterações e ramos

A página **Controlo de alterações** contém os pedidos de alteração, os ramos de cenário e o registo de decisões.

Trabalha sobre o **projeto ativo** (escolhido com o seletor de projeto no Planeador, no Kanban, no Gantt ou no Termo de abertura, ou abrindo um projeto a partir de **Projetos**). Sem projetos, mostra *«Selecione um projeto»*.

No topo encontra três separadores: **Pedidos de alteração**, **Ramos** e **Registo de decisões**.

> **Atenção:** a eliminação de pedidos e decisões editáveis é imediata. Remover propostas e eliminar ramos requer confirmação. Os registos de integração estão protegidos.

---

## Pedidos de alteração

À esquerda está a lista de pedidos; à direita, o formulário do pedido selecionado.

### Criar um pedido
1. Clique em **"Novo"**.
2. O LibrePM cria um "Novo pedido de alteração" em **Rascunho**, em seu nome, e abre-o à direita.
3. Preencha título, prioridade, âmbito, descrição, motivação e impacto previsto. Os campos de texto são guardados quando sai deles; prioridade e âmbito assim que os escolhe.

### O percurso de um pedido

O menu **Estado** mostra apenas os passos possíveis a partir daí:

*   **Rascunho** → **Submetido**: quem escreve o pedido submete-o. A partir de **Submetido** pode devolvê-lo a **Rascunho** para o retirar.
*   **Em revisão**, **Aprovado** e **Recusado** são decididos por quem gere o projeto, ou seja, o proprietário ou um administrador. Uma aprovação reabre-se devolvendo-a a **Em revisão**. Tirar um pedido de **Em revisão** ou de **Aprovado** também cabe apenas a quem gere o projeto.
*   **Implementado** nunca se escolhe à mão: surge quando um ramo associado ao pedido é integrado.

Um pedido aprovado, rejeitado ou implementado é um registo: o conteúdo é só de leitura. Só se podem eliminar rascunhos e pedidos rejeitados sem ramos nem decisões associados.

Por baixo do formulário encontra **Ramos associados** e **Decisões associadas**: clique num ramo para abrir a sua pré-visualização.

---

## Ramos

Um ramo reúne propostas sem copiar tarefas. **Novo ramo** cria um cenário ativo. Os estados selecionáveis são Ativo, Aprovado, Rejeitado e Arquivado: **Integrado** só é atribuído por uma integração bem-sucedida. O cartão do ramo mostra o pedido associado e o respetivo estado.

### Propor alterações

1. Abra **Pré-visualizar e integrar** no ramo.
2. Para uma tarefa: escolha-a e altere título, descrição, início e fim previstos, prazo ou estimativa em horas; depois prima **Guardar proposta**. Uma descrição vazia propõe removê-la. A tarefa original mantém-se.
3. Para o orçamento, se o puder ver: em **Propor alterações ao orçamento** escolha uma rubrica e escreva o novo montante previsto. As rubricas calculadas a partir da quantidade e do custo unitário alteram-se numa revisão do orçamento, não aqui.
4. Verifique a tabela **Valor inicial**, **Valor proposto**, **Valor atual**. **Atualizar pré-visualização** volta a ler os dados atuais.
5. Se surgir um conflito, remova a proposta com confirmação e crie-a de novo sobre os valores atualizados. Nenhum dado é substituído para resolver um conflito.
6. Nas rubricas de um orçamento em vigor com uma revisão em curso, o valor inicial é o da revisão, onde o montante será escrito. Se o orçamento for substituído, ou a rubrica desaparecer ou passar a ser calculada na revisão, a proposta é assinalada e o ramo não pode ser integrado enquanto ela se mantiver.

### Impacto e linha de base

A secção **Impacto** indica o que mudaria: o fim do projeto (o fim previsto ou o prazo mais tardio), as horas estimadas e, para quem vê o orçamento, o total previsto de cada orçamento envolvido. Com **Comparar com uma linha de base** vê, para cada tarefa proposta, o fim na linha de base, o fim proposto e o desvio em dias. A comparação não escreve nada.

### Propor a integração

**Propor a integração** cria o pedido associado, se o ramo não tiver nenhum, com o impacto no planeamento já escrito, e submete-o. Cada pedido cobre um único ramo. Os totais do orçamento ficam fora desse texto, porque todos os membros do projeto podem ler o pedido. A partir daí as propostas ficam bloqueadas: para as alterar, o pedido tem de voltar a **Rascunho**. Assim, quem aprova vê exatamente o que será aplicado.

### Integrar as alterações

Como proprietário ou administrador, prima **Integrar alterações** num ramo ativo ou aprovado e confirme. Antes, guarde ou descarte os rascunhos pendentes.

*   Se o ramo tiver um pedido associado, este tem de estar **Aprovado**; após a integração passa a **Implementado**.
*   As rubricas do orçamento exigem também permissão para alterar o orçamento. Um orçamento em rascunho recebe logo o novo montante. Um orçamento em vigor não muda: o montante vai para a sua revisão em rascunho, que o LibrePM cria se faltar e que depois se aprova no módulo Finanças. Um orçamento substituído não aceita propostas.
*   Se mudarem datas ou estimativas, o LibrePM recalcula o plano do projeto.

O servidor volta a verificar todas as propostas: se uma falhar, nenhuma é aplicada. Criar ou eliminar tarefas, anexos e os outros campos ficam fora da integração.

Depois do sucesso, o ramo e as suas decisões passam a só de leitura. **Integração verificada** identifica a integração registada pelo servidor; **Histórico não verificado** indica um estado antigo que não prova a aplicação das alterações. As propostas não suportadas continuam visíveis. Um ramo com propostas ou decisões não pode ser eliminado.

---

## Registo de decisões

Regista as decisões tomadas no projeto, com a data.

1. Clique em **"Adicionar"**: o LibrePM cria uma "Nova decisão" em seu nome, com a data de hoje.
2. Em cada entrada pode escrever o **título** (primeira linha), a **Decisão** e a **Fundamentação**.
3. Os textos são guardados quando sai do campo.

À direita de cada entrada vê o pedido e o ramo a que a decisão está associada, a data e o **ícone do caixote do lixo** para a eliminar.

As decisões associadas a um ramo integrado e o registo de integração do servidor são só de leitura, com os valores iniciais e finais conservados.

---

## Capítulo seguinte

Consulte o capítulo 17: **Carteira e programas**.
