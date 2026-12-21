# Capítulo 15: Subvenções e partes interessadas

As páginas **Subvenções** e **Partes interessadas** abrangem o financiamento, os requisitos, as obrigações e as pessoas envolvidas num projeto.

Tal como a página Finanças, ambas trabalham sobre o **projeto ativo** (escolhido com o seletor de projeto do Planner, Kanban, Gantt ou Charter, ou abrindo um projeto a partir de **Projetos**). Sem projetos mostram *"Selecione um projeto"*.

Quem pode alterar o quê depende da função no projeto: quem apenas consulta lê tudo, enquanto os campos, os formulários para adicionar e os botões de eliminar só aparecem a quem pode alterar subvenções ou partes interessadas. Cada eliminação pede primeiro confirmação. Quando o servidor recusa um valor (um intervalo de datas errado, uma moeda desconhecida, um montante negativo), o campo volta ao valor guardado e uma mensagem explica o motivo.

---

## A página de subvenções

No topo encontra três separadores: **Concursos**, **Obrigações** e **Relatórios**.

### Concursos

À esquerda está a lista **Concursos de financiamento**: cada concurso mostra o título, o estado, o financiador e o prazo. Para adicionar um, escreva o título no campo acima da lista e clique em **Adicionar**. Escolha um concurso para abrir os seus dados à direita.

#### Dados do concurso

O formulário **Dados do concurso** contém:

*   **Título** (obrigatório) e **Estado**: Identificado, Em avaliação, Em preparação, Submetido, Concedido, Recusado, Encerrado.
*   **Financiador** e **Código do concurso no financiador**.
*   **Prazo**, e a **Data de início** e a **Data de fim** da atividade financiada.
*   **Orçamento disponível**, **Montante atribuído** e **Cofinanciamento**, com a **Moeda**.
*   **Página do concurso**, **Descrição** e **Notas**.

Altere os campos de que precisa e clique em **Guardar alterações**; **Anular alterações** repõe os valores guardados. Esvaziar uma data ou um montante remove-o. O fim não pode ser anterior ao início.

**Eliminar**, no canto superior direito dos dados, remove o concurso com os seus requisitos e candidaturas, depois de confirmar.

#### Elegibilidade

A lista **Elegibilidade** enumera o que o concurso pede. Adicione um requisito com **Novo requisito**; em cada um pode:

*   marcá-lo quando está cumprido;
*   alterar o texto e o tipo (Elegibilidade, Documento, Orçamento, Parceiro, Técnico);
*   marcá-lo como **Obrigatório** ou opcional;
*   escrever a **Evidência** que o comprova (um documento, uma referência);
*   eliminá-lo.

A etiqueta ao lado do título dá o veredicto: **Elegível** quando todos os requisitos obrigatórios estão cumpridos; caso contrário, quantos requisitos obrigatórios ainda faltam. Os requisitos opcionais nunca bloqueiam uma candidatura.

#### Candidaturas

Uma candidatura começa como **rascunho**: escreva uma nota em **Notas para um novo rascunho** e clique em **Novo rascunho**. Um rascunho pode ser eliminado, ou enviado com **Enviar** quando o concurso é elegível. O envio regista quem enviou e quando, e passa o concurso a *Submetido* se ainda estava a ser identificado, avaliado ou preparado.

Uma candidatura enviada fica registada: só pode ser **retirada**, depois de confirmar, e uma candidatura retirada já não muda.

#### Projeto do concurso

Quando um concurso está **Concedido**, aparece o painel **Projeto do concurso**. Indique o **Nome do projeto** e, se quiser, um **Modelo**, e clique em **Iniciar projeto**. O novo projeto recebe:

*   o concurso, já concedido, com os seus requisitos;
*   o montante atribuído como subvenção no seu financiamento, e o cofinanciamento quando existe.

Um concurso inicia um único projeto: depois o painel mostra **Abrir projeto**, que leva ao painel desse projeto. Iniciá-lo de novo, mesmo a partir de outro dispositivo, abre o mesmo projeto em vez de criar um segundo.

Quando o concurso vem do AssociaGo, uma nota por baixo do título indica a candidatura de onde vem.

### Obrigações

Aqui regista o que o projeto deve aos financiadores: relatórios, publicidade, auditorias. Escreva um título em **Nova obrigação**, escolha um **Prazo** se existir e clique em **Adicionar**. Na tabela pode alterar:

*   **Título** e **Tipo**: Contratual, Subvenção, Regulamentar, Relatórios.
*   **Prazo**: esvaziá-lo remove o prazo.
*   **Dias de aviso prévio**: com quantos dias de antecedência chega o aviso (de 0 a 365).
*   **Responsável**: uma pessoa do projeto; quando ninguém é escolhido, responde o **Titular do projeto**.
*   **Estado**: Pendente, Em curso, Concluída.

Uma obrigação com o prazo ultrapassado e não concluída mostra sozinha a etiqueta **Em atraso**: não a define à mão.

#### Avisos

A partir do número de dias indicado antes do prazo, a pessoa responsável (ou o titular do projeto) recebe um aviso uma vez por cada prazo: uma mensagem na aplicação, uma notificação do sistema se estiver ativa nas preferências de notificação e uma entrada por baixo do sino. **Abrir** no sino leva diretamente às obrigações do projeto. Alterar o prazo ou os dias de aviso volta a armar o aviso.

### Relatórios

A tabela **Períodos de relatório** lista os períodos sobre os quais presta contas. Preencha **Novo período**, **De**, **Até** e, se a souber, **Entrega do relatório**, e clique em **Adicionar**. Cada campo de um período continua editável na sua linha: nome, datas, entrega do relatório (que pode ser esvaziada) e **Estado**: Próximo, Aberto, Submetido, Aceite.

---

## A página de partes interessadas

No topo encontra quatro separadores: **Mapa das partes interessadas**, **Patrocinadores**, **Doadores** e **Parceiros**. Os campos são guardados quando sai deles; as listas e caixas, assim que as altera.

### Mapa das partes interessadas

#### A matriz

A **Matriz influência / interesse** é uma tabela: as linhas são os níveis de influência (Crítico, Alto, Médio, Baixo) e as colunas os níveis de interesse (Baixo, Médio, Alto). Cada célula nomeia as partes interessadas que nela se encontram. Escolher um nome, com o rato ou com Tab e Enter, leva à linha dessa pessoa no registo.

As cores das células seguem as quatro abordagens habituais, indicadas na legenda por baixo da matriz e na coluna **Abordagem** do registo:

*   **Gerir de perto**: influência alta ou crítica, interesse alto.
*   **Manter satisfeitos**: influência alta ou crítica, interesse menor.
*   **Manter informados**: influência menor, interesse alto.
*   **Monitorizar**: todos os outros.

#### O registo

Escreva um nome em **Nova parte interessada** e clique em **Adicionar**. Colunas: **Nome**, **Organização**, **Função**, **Influência**, **Interesse**, **Abordagem** e **Canal** (Email, Telefone, Reunião, Portal). Alterar a influência ou o interesse desloca a pessoa na matriz. A seta no fim da linha abre a **Estratégia de envolvimento** e as **Notas**.

### Patrocinadores

Escreva um nome em **Novo patrocinador** e clique em **Adicionar**. Cada patrocinador tem uma ficha com **Nome**, **Tipo** (Empresa, Particular, Fundação, Administração pública, Outro), **Organização**, **Contacto**, **Email** e **Notas**.

Em **Compromissos**, **Adicionar compromisso** regista o que o patrocinador prometeu: **Descrição**, **Montante**, **Moeda**, **Estado** (Proposto, Acordado, Ativo, Concluído, Retirado) e **Data do acordo**. Eliminar um patrocinador elimina também os seus compromissos.

### Doadores

Escreva um nome em **Novo doador** e clique em **Adicionar**. Cada doador tem uma ficha com **Nome**, **Tipo**, **Organização**, **Telefone**, **Email** e **Notas**.

Em **Donativos**, **Adicionar donativo** regista uma doação: **Data**, **Montante**, **Moeda**, **Restrito** para fundos com destino fixado, a própria **Restrição** e **Notas**. Eliminar um doador elimina também os seus donativos.

#### Apoiantes partilhados com outros projetos

Um patrocinador ou doador registado por outro projeto, mas ligado a este por um compromisso ou um donativo, aparece com uma nota: aqui a sua ficha é só de leitura, enquanto os seus compromissos ou donativos para este projeto continuam editáveis. Só pode ser eliminado a partir do projeto que o registou, e só quando já não tem nada noutros projetos.

### Parceiros

A tabela **Organizações parceiras** serve os projetos em consórcio. Escreva um nome em **Novo parceiro** e clique em **Adicionar**. Colunas: **Nome**, **País**, **Função** (Coordenador, Parceiro, Associado, Subcontratado), **Contacto**, **Email**, **Quota do orçamento** e **Notas**.

---

## No painel

O quadro **Cobertura do financiamento** do painel mostra que parte do orçamento o financiamento ativo cobre, na moeda do orçamento, com a diferença que falta. O financiamento noutras moedas não é convertido: o quadro diz quantas fontes deixou de fora. **Abrir financiamento** leva ao separador Financiamento da página Finanças. O quadro só aparece a quem pode ler o orçamento.

## Nas exportações

Os concursos com os seus requisitos e candidaturas, as obrigações, os períodos de relatório, as partes interessadas, os parceiros, os patrocinadores com os seus compromissos e os doadores com os seus donativos viajam com o projeto na exportação do espaço de trabalho e regressam com a importação. As obrigações regressam sem pessoa responsável nem ligações, que pertencem ao espaço de trabalho de origem.

---

## Capítulo seguinte

Consulte o capítulo 16: **Controlo de alterações e ramos**.
