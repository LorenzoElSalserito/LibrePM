# Capítulo 14: Finanças do projeto

A página **Finanças** planeia o que um projeto vai gastar, regista o que gasta e mostra em que ponto está: orçamentos com as suas versões, financiamento, custos, taxas horárias e análise.

---

## Em que projeto está a trabalhar?

A página **Finanças** não tem um seletor próprio: mostra sempre o **projeto ativo**, ou seja, o escolhido com o seletor de projeto no Planeador, no Kanban, no Gantt ou no Termo de abertura, ou abrindo um projeto a partir da página **Projetos**. No arranque, o projeto ativo é o primeiro da lista.

Se não houver nenhum projeto, a página mostra a mensagem *«Selecione um projeto»*.

No topo encontra cinco separadores: **Orçamento**, **Financiamento**, **Custos**, **Taxas** e **Análise**.

Quem vê o projeto lê todos os separadores. Alterar orçamentos, financiamento e taxas exige a permissão de editar orçamentos; registar custos exige a de gerir custos (funções e permissões no capítulo 6). Sem elas não se pode alterar nada e os botões não aparecem.

---

## Separador Orçamento

### Estados de um orçamento
Um orçamento passa por três estados, mostrados ao lado do nome e na lista **Orçamento**:

| Estado | O que significa |
|--------|-----------------|
| **Rascunho** | Tudo pode mudar: nome, rubricas, quantidades e montantes. Um rascunho pode ser eliminado. |
| **Aprovado** | O orçamento em vigor. Os montantes previstos estão bloqueados; comprometido e previsão continuam a mudar e os custos registam-se nas suas rubricas. Um projeto tem um só orçamento aprovado de cada vez. |
| **Substituído** | Uma versão anterior, substituída por uma revisão. Continua legível e já não muda. |

Uma nota curta sob o nome diz o que o orçamento selecionado permite.

### Criar um orçamento
1. Clique em **«Novo orçamento»**.
2. O LibrePM cria um rascunho chamado «Orçamento» e seleciona-o. Clique no nome para o mudar.

A lista **Orçamento** mostra todos os orçamentos do projeto como *nome · versão · estado*. Escolha um para ver os seus montantes e rubricas.

### O resumo
Por cima das rubricas, quatro montantes resumem o orçamento selecionado:

*   **Previsto**: a soma dos montantes previstos.
*   **Comprometido**: o que já está comprometido (encomendas, contratos).
*   **Gasto**: os custos registados nas suas rubricas.
*   **Disponível**: previsto menos gasto menos comprometido. Fica vermelho abaixo de zero.

### Limiar de alerta
Por baixo do resumo, **Limiar de alerta (%)** define quando avisar a pessoa responsável pelo projeto: 80% salvo se escolher outro número inteiro de 1 a 100. Quando os custos registados no orçamento atingem essa parte do previsto, e de novo aos 100%, o proprietário do projeto recebe uma notificação com o motivo **É responsável**, uma vez para cada um; se a despesa voltar a descer, o alerta fica de novo pronto. O limiar pode ser alterado em qualquer orçamento que não tenha sido substituído, mantém-se nas revisões e segue com a exportação. Só as funções que podem alterar o orçamento o guardam; a notificação pode ser desativada nas preferências de notificações.

### Rubricas orçamentais
Num rascunho, clique em **«Adicionar rubrica»** para inserir uma linha «Nova rubrica orçamental» na categoria **Diversos**. As células editam-se diretamente:

| Coluna | O que contém |
|--------|--------------|
| **Nome** | O nome da rubrica |
| **Categoria** | Pessoal, Fornecedores, Software, Deslocações, Eventos, Equipamento, Custos indiretos, Diversos |
| **Quantidade** e **Custo unitário** | Opcionais: por exemplo, 12 dias a 50,00. Quando ambos estão preenchidos, o montante previsto é o seu produto e não se escreve à mão. |
| **Previsto** | O montante orçamentado |
| **Comprometido** | O montante já comprometido |
| **Real** | A soma dos custos registados no separador **Custos**, só de leitura |
| **Previsão** | A sua estimativa no fim |

Textos e montantes guardam-se ao sair da célula; a categoria, logo que a escolhe. O **ícone do caixote do lixo** no fim da linha pede confirmação (*«Eliminar esta rubrica?»*): a rubrica sai com os custos nela registados. A linha **Total** soma as colunas de montantes.

### Aprovar um orçamento
Num rascunho, clique em **«Aprovar»** e confirme. O orçamento entra em vigor e os seus montantes previstos ficam bloqueados. Se já houver outro orçamento em vigor, o LibrePM recusa: altere então o orçamento em vigor com uma revisão.

### Rever o orçamento em vigor
Para alterar o plano de um orçamento aprovado:

1. Selecione-o e clique em **«Nova revisão»**. O LibrePM cria um rascunho com o número de versão seguinte e uma cópia de cada rubrica, sem custos.
2. Altere o plano da revisão: montantes, quantidades, novas rubricas. As rubricas copiadas do orçamento em vigor não se podem eliminar se tiverem custos ou financiamento registados: ponha o seu montante previsto a zero.
3. Clique em **«Aprovar»**. A revisão entra em vigor, a versão anterior passa a **Substituído** e os custos nela registados passam para as rubricas correspondentes da revisão.

Cada orçamento em vigor admite uma só revisão aberta de cada vez. Se, com a revisão aberta, for registado um custo numa rubrica do orçamento em vigor que a revisão já não tem, a aprovação é recusada: mova primeiro esse custo para outra rubrica.

### Histórico
**«Histórico»** abre o registo do que mudou no orçamento selecionado e nas versões que ele revê, do mais recente para o mais antigo: rubricas adicionadas e eliminadas, cada valor alterado (de quê para quê), aprovações e substituições, com data, versão e autor.

### Eliminar um orçamento
**«Eliminar orçamento»** só aparece nos rascunhos. Pede confirmação e remove o rascunho com as suas rubricas.

---

## Separador Financiamento

Clique em **«Adicionar fonte de financiamento»** para criar uma linha «Nova fonte de financiamento» do tipo **Interno**. Também aqui cada célula é editada no próprio local:

| Coluna | O que contém |
|--------|---------------|
| **Nome** | O nome da fonte |
| **Tipo** | Interno, Subvenção, Patrocinador, Donativo, Cofinanciamento |
| **Montante total** | O montante disponibilizado |
| **Moeda** | Código da moeda (predefinição EUR) |
| **Estado** | Ativo, Pendente, Esgotado, Cancelado |
| **Nome de contacto** / **Email de contacto** | O seu contacto junto do financiador |
| **Restrito** | Assinale-o se os fundos tiverem uma restrição de utilização |

Quando assinala **Restrito**, aparece por baixo da linha um campo *«Descrição da restrição...»* (com um ícone de cadeado) para descrever a restrição.

O **ícone do caixote do lixo** pede confirmação (*«Eliminar esta fonte de financiamento?»*). Sem fontes, verá *«Não há fontes de financiamento»*. As fontes canceladas não contam para a cobertura.

---

## Separador Custos

O separador **Custos** é o registo das despesas uma a uma.

1. Em **Registar um custo** escolha a **Rubrica orçamental**, a **Data** (hoje por predefinição), o **Montante** e uma **Descrição**.
2. Clique em **«Registar»**: o custo aparece na lista e soma-se ao montante real da rubrica.

Só são propostas as rubricas dos rascunhos e do orçamento em vigor: as versões substituídas não recebem novos custos. O custo assume a moeda da sua rubrica.

*   O **lápis** abre o custo no próprio lugar: corrija o montante, a data, a descrição ou mova-o para outra rubrica; os montantes reais de ambas as rubricas acompanham. Clique em **«Guardar alterações»** (ou **«Cancelar»**).
*   O **caixote do lixo** pede confirmação (*«Eliminar este custo?»*) e retira o montante do real da sua rubrica.

Os custos precisam de uma rubrica: se o projeto não tiver nenhuma, o separador convida a adicionar uma primeiro no separador **Orçamento**.

---

## Separador Taxas

As taxas horárias transformam em custo o tempo registado no projeto (capítulo 3 e página **Registo de tempo**).

1. Em **Adicionar uma taxa** escolha em **Aplica-se a**: **Todo o projeto**, ou uma pessoa entre o proprietário e os membros.
2. Indique a **Taxa horária**, **Válida desde** e, se a taxa terminar, **Válida até**. Deixe o último dia vazio para uma taxa ainda em uso.
3. Clique em **«Adicionar»**.

Cada hora registada é valorizada à taxa da pessoa nesse dia; se a pessoa não tiver, à do projeto. Os períodos da mesma taxa não se podem sobrepor: feche a antiga (indicando o último dia) antes de adicionar a seguinte. O **lápis** altera uma taxa, o **caixote do lixo** elimina-a após confirmação.

---

## Separador Análise

Se o projeto ainda não tiver orçamento, o separador mostra *«Crie um orçamento para ver as análises»* e só o relatório por período.

Caso contrário, a análise baseia-se no orçamento em vigor; se não houver, no rascunho com a versão mais alta. Encontra:

*   **Os montantes do orçamento**: previsto, comprometido, gasto, disponível e previsão, com a barra **Ritmo de despesa** (gasto face ao previsto: verde abaixo do limiar de alerta, amarelo a partir do limiar, vermelho a partir de 100%).
*   **Custo do tempo registado**: as horas registadas, o seu custo às taxas do projeto e o que o orçamento prevê para pessoal. As horas sem taxa contam-se à parte, com o lembrete de adicionar uma em **Taxas**.
*   **Cobertura do financiamento**: o financiamento do projeto, que parte do total previsto cobre e a **Diferença** a vermelho quando falta algo.
*   **Real por categoria**: os custos agrupados por categoria.
*   **Custos por período**: escolha **De** e **Até** (por predefinição o ano corrente; no máximo cinco anos) e clique em **«Mostrar»**. A tabela apresenta, mês a mês, os custos por categoria, o custo do tempo registado e o total, com os totais do período no fim.

---

## Exportação e importação

O ficheiro de **«Exportar JSON»** (capítulo 12) inclui os orçamentos com as suas versões e rubricas, os custos, o financiamento e as taxas horárias do projeto. As taxas de pessoas concretas não são exportadas, porque essas pessoas podem não existir onde o ficheiro for importado.

---

## Primeiros passos

1. Escolha o projeto ativo (por exemplo, a partir do seletor do Planeador).
2. Vá à página **Finanças** → separador **Orçamento** → **«Novo orçamento»**.
3. Adicione rubricas com **«Adicionar rubrica»** e preencha os montantes previstos, ou a quantidade e o custo unitário.
4. Clique em **«Aprovar»** quando o plano estiver acordado.
5. No separador **Financiamento**, registe quem financia o projeto; no separador **Taxas**, defina a taxa horária.
6. À medida que gasta, registe cada despesa no separador **Custos** e atualize as colunas **Comprometido** e **Previsão**.
7. Quando o plano tiver de mudar, crie uma **revisão** e aprove-a.
8. Consulte o separador **Análise** para ver o ritmo de despesa, o custo do tempo registado, a cobertura e os custos de um período.

---

## Capítulo seguinte

Consulte o capítulo 15: **Subvenções e partes interessadas**.
