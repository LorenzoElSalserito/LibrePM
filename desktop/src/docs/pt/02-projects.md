# Capítulo 2: Projetos

Um **projeto** agrupa tarefas, notas e dados relacionados em torno de um objetivo, como uma remodelação ou uma campanha de marketing.

As tarefas e as notas estão associadas ao respetivo projeto.

---

## Vamos criar o primeiro projeto!

### 1. Onde ir?
Clique em **«Projetos»** no menu à esquerda.

### 2. Como fazer?
1. No canto superior direito existe um botão azul: **«+ Novo projeto»**. Clique no botão.
   *   Se ainda não tiver nenhum projeto, encontra também um botão **«Criar projeto»** no centro da página.
2. Aparece uma pequena janela (uma «janela de contexto») que lhe pede duas coisas:
    *   **Título**: escreva um nome claro (p. ex., «Sítio web da empresa»). É obrigatório: enquanto estiver vazio, o botão «Criar» permanece desativado.
    *   **Descrição**: explique o que é preciso fazer (p. ex., «Redesenhar o sítio web da empresa»). É opcional, mas ajuda a recordar.
    *   **Projeto principal**: mantenha **«Nenhum (nível superior)»** para um projeto independente, ou escolha um projeto ativo para criar um subprojeto.
3. Clique em **«Criar»** (ou prima Enter; **«Cancelar»** para desistir).

O novo projeto passa automaticamente a ser o **projeto atual** (o que é apresentado pelo Planeador, Kanban, Gantt e Calendário).

> **Sugestão:** também pode criar um projeto a partir da **paleta de comandos**: prima **Ctrl+K** e, sem escrever nada na caixa de pesquisa, escolha **«Novo projeto»** na lista inicial.

> **Quem pode fazer o quê:** quem cria o projeto é o seu **Proprietário**. Os outros membros podem ser **Editor** (podem fazer alterações) ou **Leitor** (só leitura). Consulte o capítulo 6.

---

## Subprojetos, estado e fase

Um projeto pode conter **subprojetos**, a qualquer profundidade: por exemplo, um programa com os seus pacotes de trabalho.

*   **Criar um subprojeto**: no menu de três pontos (⋮) do cartão do projeto, escolha **«Novo subprojeto»**: o projeto principal já está selecionado. Também pode escolher o **Projeto principal** na janela «Novo projeto».
*   **Mover um projeto**: no separador **Informação** do Detalhe do projeto, altere o **Projeto principal** ou escolha **«Nenhum (nível superior)»**. A lista nunca propõe o próprio projeto nem os seus subprojetos, pelo que não é possível criar ciclos.
*   **Na lista**, cada subprojeto aparece a seguir ao projeto principal, tem uma margem esquerda azul e a linha **«Subprojeto de …»**; o projeto principal mostra quantos subprojetos tem.
*   **Quem pode fazê-lo**: criar ou mover requer a função Proprietário, Administrador ou Editor no novo projeto principal. Quem edita apenas o subprojeto guarda-o sem direitos sobre o projeto principal; se não conseguir ver o projeto principal, o campo mostra «Projeto principal atual (não partilhado consigo)».

No separador **Informação** pode também definir:

*   **Estado**: Dentro do previsto, Em risco, Fora do previsto, Em pausa, Encerrado. Trata-se da sua própria avaliação, independente da cor de saúde calculada a partir das tarefas em atraso.
*   **Fase do ciclo de vida**: Conceção, Iniciação, Planeamento, Execução, Monitorização, Encerramento.

Ambos aparecem no cartão como etiquetas com texto e um ícone. **«Não definido»** remove-os. O arquivamento continua a ser uma ação separada (ver abaixo).

---

## A cor da saúde

A margem do cartão e a barra de progresso mostram a saúde do projeto, calculada a partir das tarefas em atraso com os limiares abaixo. É independente do **Estado** que escolhe.

*   **Sem margem colorida (OK)**: não existem tarefas em atraso.
*   **Margem amarela (WARNING)**: existem de 1 a 3 tarefas em atraso.
*   **Margem vermelha (CRITICAL)**: existem mais de 3 tarefas em atraso. A barra de progresso também fica vermelha.

Uma tarefa está «em atraso» quando o prazo já passou e não está no estado Concluído.

### O que mostra o cartão do projeto?
Cada cartão de projeto mostra informações úteis num relance:
*   **Descrição**: o texto que escreveu ao criá-lo.
*   **Progresso das tarefas**: um contador das tarefas concluídas em relação ao total (p. ex., «3/10 Tarefa»).
*   **Contagem de atrasos**: se existirem tarefas em atraso, aparece um aviso vermelho (p. ex., «2 Fora do prazo»).
*   **Barra de progresso**: uma barra fina que mostra quantas tarefas foram concluídas.
*   **Ícone de arquivamento**: se o projeto estiver arquivado, o título aparece riscado com um ícone de arquivamento e o cartão fica cinzento.

---

## Abrir, fechar e arquivar

### 1. Abrir o projeto
Para ver os detalhes do projeto, clique no botão **«Abrir projeto»** na parte inferior do cartão (o botão está desativado nos projetos arquivados). Abre-se a janela **Detalhe do projeto**.

#### A janela Detalhe do projeto
A janela contém **quatro separadores**:

*   **Informação**: aqui pode editar o **Nome do projeto**, a **Descrição**, o **Projeto principal**, o **Estado** e a **Fase do ciclo de vida**. Clique em **«Guardar alterações»** quando terminar.
*   **Notas**: mostra as notas mais recentes associadas ao projeto. O botão **+** cria de imediato uma nova nota de projeto (que abre na página Notas); clicar numa nota abre-a na página Notas. Se existirem mais de cinco notas, aparece uma ligação **«Ver todas»**.
*   **Equipa**: o botão **«Abrir gestão da equipa»** abre uma janela onde vê os **Membros** do projeto com a respetiva função (e pode remover, com o ícone do caixote do lixo, quem não for o Proprietário) e, no separador **Adicionar**, pode adicionar um utilizador do LibrePM (**«Associar utilizador LibrePM»**) ou criar um utilizador local (**«Criar utilizador local»**), escolhendo a **Função** (Editor ou Leitor). Só o Proprietário pode adicionar membros.
*   **Módulos**: interruptores para ativar ou desativar os módulos funcionais do projeto: **Registo de tempo**, **Planeamento**, **Finanças** e **Subvenções e partes interessadas**. Clique em **«Guardar alterações»** para guardar a sua escolha.
*   **Tipos de tarefa disponíveis**: No mesmo separador escolhe que tipos de tarefa o projeto oferece. As tarefas e as tarefas de resumo estão sempre disponíveis; as tarefas existentes mantêm o seu tipo mesmo que o desative.
*   **Plugins**: No fundo do separador, quem gere o projeto ativa os plugins instalados em **Definições → Plugins**. O interruptor tem efeito de imediato, sem **«Guardar alterações»** (Capítulo 13).

> **Nota:** na versão atual, as definições dos Módulos são guardadas no projeto, mas todas as páginas continuam acessíveis a partir da barra lateral.

Na parte inferior da janela encontra:
*   **Eliminar** (botão vermelho, à esquerda): elimina o projeto de forma permanente (com confirmação).
*   **Arquivar / Reabrir** (botão cinzento, à esquerda): arquiva um projeto concluído ou reabre um projeto arquivado.
*   **Ir para o planeador** (botão verde, à direita): torna o projeto atual e passa diretamente para a vista Planeador para começar a trabalhar nas tarefas.

### 2. Editar o projeto
Nome errado? Clique em **«Abrir projeto»**, mantenha-se no separador **Informação**, altere o nome ou a descrição e clique em **«Guardar alterações»**.

Os Leitores não podem editar, arquivar nem reabrir o projeto.

### 3. Ações rápidas a partir do cartão
Cada cartão de projeto tem um **menu de três pontos** (⋮) no canto superior direito com ações rápidas:
*   **Arquivar** (ou **Reabrir**, se já estiver arquivado): arquiva o projeto sem o eliminar.
*   **Eliminar**: remove o projeto de forma permanente (com confirmação).

### 4. Arquivar o projeto
Terminou o trabalho? Não o deite fora! Pode pô-lo de parte (**Arquivar**).
1. Clique nos três pontos (⋮).
2. Escolha **«Arquivar»**.
O projeto desaparece da lista principal, mas não se perde! Os seus subprojetos ficam onde estão e continuam a indicar o projeto principal arquivado.

### 5. Rever trabalho antigo
Quer ver os projetos concluídos?
1. No topo da página Projetos, ative o interruptor **«Mostrar arquivados»**.
2. Agora a lista mostra **apenas** os projetos arquivados: aparecem a cinzento com o título riscado, para saber que estão fechados. Desative o interruptor para voltar aos projetos ativos.
3. Se quiser reabrir um, clique nos três pontos e escolha **«Reabrir»**.

---

## Eliminar para sempre (atenção!)
Se criou um projeto por engano e o quer eliminar de forma permanente:
1. Clique nos três pontos (⋮).
2. Escolha **«Eliminar»**.
3. É pedida uma confirmação (**«Eliminar o projeto?»**) com o botão **«Eliminar projeto»**. Se confirmar, o projeto **desaparece** juntamente com todas as suas tarefas e notas. Os seus **subprojetos mantêm-se** e passam para o nível superior. Utilize com cuidado!

Também pode eliminar a partir da janela **Detalhe do projeto**, com o botão vermelho **«Eliminar»** no canto inferior esquerdo.

> **Nota:** só o **Proprietário** do projeto o pode eliminar. Se for Editor ou Leitor, a eliminação é recusada.

---

## Começar a partir de um modelo
Não quer começar do zero? O LibrePM oferece uma **Galeria** de modelos de projeto pré-configurados! Aceda à página **Galeria** na barra lateral para explorar e utilizar modelos. Mais detalhes no capítulo 10.

---

## Capítulo seguinte

Consulte o capítulo 3: **Tarefas, planeador e Kanban**.
