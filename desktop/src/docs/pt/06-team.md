# Capítulo 6: Equipa e colaboração

Uma **equipa** liga pessoas e funções a projetos. Os membros fantasma representam recursos sem conta; as permissões determinam as ações disponíveis para cada membro.

> **Trabalhar realmente em conjunto:** os outros utilizadores do LibrePM que pode encontrar e adicionar são os que estão na **mesma base de dados**: outros perfis criados neste computador ou, se o seu administrador tiver configurado uma base de dados MariaDB partilhada, os colegas que utilizam o mesmo servidor. Consulte o capítulo 21.

---

## A página Equipa

Clique em **«Equipa»** na barra lateral (o título da página é **«Gestão da equipa»**). Aqui gere quem tem acesso aos seus projetos e com que função.

### A tabela da equipa
A vista principal é uma tabela que mostra os membros de todos os seus projetos ativos (uma linha por par membro/projeto):

| Coluna | O que mostra |
|--------|---------------|
| **Membro** | Avatar (círculo com as iniciais), nome apresentado e @nome de utilizador |
| **Tipo de conta** | Etiqueta **«LibrePM»** (utilizador real) ou etiqueta **«Local»** (utilizador virtual) |
| **Projeto** | O projeto a que esta participação pertence |
| **Função** | Uma etiqueta **«Proprietário»** para o proprietário; para os restantes, uma lista pendente com **Administrador**, **Editor**, **Leitor** |
| **Função no sistema** | Uma lista pendente opcional (**«Nenhuma»** ou uma função do sistema); não está disponível para o proprietário |
| **Ações** |  **«Editar membro»** (apenas utilizadores locais) e  **«Remover do projeto»** (não está disponível para o proprietário) |

### Filtrar por projeto
Utilize o **seletor de projeto** no canto superior esquerdo para mostrar apenas os membros de um projeto, ou escolha **«Todos os projetos»** para ver todas as pessoas.

---

## Funções e permissões

Cada membro do projeto tem uma **função no projeto**:

| Função | O que pode fazer |
|------|------------------|
| **Proprietário** (OWNER) | Tudo. É a pessoa que criou o projeto; a sua função não pode ser alterada e não pode ser removido. Só o proprietário pode **adicionar** ou **remover** membros. |
| **Administrador** (ADMIN) | Todas as permissões sobre o conteúdo do projeto, e pode **alterar as funções** dos outros membros. |
| **Editor** (EDITOR) | Pode ler e modificar o conteúdo do projeto (tarefas, notas, mensagens...). É a função predefinida para os novos membros. |
| **Leitor** (VIEWER) | Acesso só de leitura: vê o conteúdo, mas não o pode modificar nem escrever. |

### Alterar uma função
Na coluna **Função**, escolha o novo valor na lista pendente. A alteração é imediata (aparece a mensagem «Função atualizada»). Só o **Proprietário** do projeto ou um **Administrador** podem alterar funções: para qualquer outra pessoa, a operação é recusada com um erro.

### Função no sistema (opcional)
A coluna **Função no sistema** associa ao membro uma função do catálogo (por exemplo **Gestor financeiro** ou **Planeador**). Quando está definida, os membros que não são Proprietário nem Administrador recebem as permissões dessa função em vez da função de projeto. Deixe **"Nenhuma"** para usar simplesmente a função de projeto. As funções incluídas no LibrePM não podem ser alteradas nem eliminadas.

### O relatório de permissões
Por baixo da tabela da equipa, a secção **Funções e permissões** mostra o que pode fazer uma função de projeto, uma função do catálogo ou um membro concreto do projeto selecionado: para cada área (tarefas, notas, orçamentos, Gantt...) indica se são permitidas a leitura e a edição. As tarefas, as notas e os registos de tempo não têm uma permissão de leitura própria: lê-os quem pode ler o projeto. Para um membro mostra as permissões efetivas, as mesmas que o LibrePM aplica ao guardar. **Exportar CSV** transfere a tabela completa de todas as funções para abrir numa folha de cálculo; **Imprimir** imprime apenas o relatório.

Quem tem a função **Leitor** vê as tarefas, mas não os comandos que as alteram: no Planner e no Kanban faltam o botão de nova tarefa, o arrastar e o menu de ações, e um aviso lembra que o acesso é só de leitura.

Se a sua função não inclui uma área do projeto (por exemplo, Finanças ou Subvenções), a página informa-o. Se a sua função não lhe permite abrir um projeto, o respetivo cartão na página **Projetos** informa-o.

---

## Adicionar membros à equipa

Clique no botão **«+ Novo membro»** no canto superior direito. Abre-se a caixa de diálogo **«Adicionar membro à equipa»**:

### 1. Selecionar um projeto
Primeiro, escolha em **«Projeto \*»** o projeto ao qual pretende adicionar o membro (obrigatório).

### 2. Escolher o tipo de membro
Um interruptor permite escolher entre dois modos:

#### Associar utilizador LibrePM (amigo)
Utilize este modo para adicionar alguém que já existe:
*   A lista pendente **«Selecionar contacto \*»** mostra dois grupos: **«Contactos»** (os seus contactos LibrePM ligados) e **«Membros virtuais»** (utilizadores locais que já criou).
*   As pessoas que já são membros do projeto selecionado aparecem desativadas.
*   Clique em **«Adicionar à equipa»**. O membro é adicionado com a função **Editor**; pode alterá-la de imediato na tabela.

> **Nota:** um utilizador LibrePM real tem de ser primeiro um dos seus **Contactos** (ver abaixo). Se ainda não tiver ligações, a caixa de diálogo indica-o.

#### Criar utilizador local (virtual)
Utilize este modo para um **membro de substituição**: alguém que não utiliza o LibrePM mas tem de aparecer no projeto:
*   Introduza um **«Nome apresentado \*»** (p. ex., «John Doe (externo)»).
*   Introduza um **«Identificador do utilizador \*»** (p. ex., «john.doe.ext»); tem de ser único no sistema.
*   Clique em **«Criar local»**. O utilizador é criado e adicionado ao projeto como **Editor**.

Os utilizadores locais não têm início de sessão. São úteis para:
*   Partes interessadas externas ou fornecedores que não utilizam a aplicação.
*   Atribuir tarefas a pessoas que ainda não estão no LibrePM.
*   Planear e afetar recursos antes de a equipa estar totalmente constituída.

> **Permissões:** só o **Proprietário** do projeto pode adicionar membros.

### Compreender os tipos
O **painel direito** da página («Gestão de membros») explica a diferença:
*   **LibrePM — Utilizador real**: um dos seus contactos LibrePM com conta própria.
*   **Local — Utilizador virtual**: um membro de substituição sem início de sessão, utilizado para atribuir tarefas a recursos externos.

---

## Editar um utilizador local

Para os utilizadores locais, o botão  **«Editar membro»** abre uma caixa de diálogo onde pode:
*   Alterar o **«Nome apresentado \*»** e o **«Identificador do utilizador \*»**.
*   Assinalar ou desassinalar os **Projetos** a que pertence (os projetos assinalados de novo adicionam-no como Editor; os desassinalados removem-no).

Clique em **«Guardar alterações»** para confirmar.

---

## Remover membros
Para remover um membro de um projeto:
1. Encontre-o na tabela.
2. Clique no **ícone do caixote do lixo** na coluna Ações.
3. Confirme a remoção.

> **Nota:** só o **Proprietário** pode remover membros, e o próprio Proprietário não pode ser removido.

---

## Colaboradores externos

Por baixo da tabela de membros encontra-se a secção **«Colaboradores externos»**: um registo de pessoas externas (consultores, revisores, parceiros) que contribuem para o trabalho sem serem membros do projeto.

1. Clique em **«+ Adicionar externo»**.
2. Preencha **«Nome apresentado \*»**, **Email** e **Organização**.
3. Opcionalmente, escolha uma **Função no sistema**.
4. Escolha o **Âmbito**: **Projeto**, **Entregável** ou **Revisão**, e a **Entidade associada** (para o âmbito Projeto, um projeto ou **«Todas»**; para os outros, o ID do item).
5. Clique em **«Adicionar externo»**.

A tabela mostra Nome, Email, Organização, Função no sistema e Âmbito. O botão **«Revogar acesso»** remove o colaborador do registo (com confirmação).

> **Nota:** os colaboradores externos são um registo informativo: não recebem conta nem acesso à aplicação.

---

## Contactos: a sua rede profissional

Aceda à página **«Contactos»** na barra lateral. Aqui gere a sua rede de utilizadores do LibrePM e os seus membros virtuais.

### Coluna esquerda: a sua rede

#### Pedidos recebidos
Se alguém lhe tiver enviado um pedido de ligação, verá o cartão **«Pedidos recebidos»** com:
*   O nome e o nome de utilizador da pessoa.
*   Botão **«Aceitar»**: adiciona-a à sua rede.
*   Botão **«Recusar»**: recusa o pedido.

Os novos pedidos e as ligações aceites chegam também como notificações no sino (capítulo 1).

#### Os seus contactos
Uma lista dos seus contactos ligados, cada um com avatar, nome apresentado e nome de utilizador, e um botão **«Remover»** (ícone de pessoa vermelho) para desligar.

#### Membros virtuais
O cartão **«Membros virtuais»** lista os utilizadores locais que criou (etiqueta **«Virtual»**):
*    **Editar**: altera o nome apresentado e o nome de utilizador.
*    **Remover**: elimina o membro virtual (com confirmação).
*   Na parte inferior do cartão pode criar um novo, introduzindo o **Nome apresentado** e o **Nome de utilizador** e clicando em **«Criar»**. Se tiver projetos ativos, abre-se de imediato a caixa de diálogo **«Atribuir a projetos»**: assinale os projetos e clique em **«Atribuir»** (será adicionado como Editor), ou clique em **«Ignorar»**.

### Coluna direita: pesquisar e ligar

#### Pesquisar contactos
*   Escreva pelo menos 2 caracteres de um **nome de utilizador, nome ou email** no campo **«Nome de utilizador ou email...»**.
*   Clique em **«Pesquisar...»** (ou prima Enter).
*   Nos resultados (que excluem o próprio utilizador, os contactos existentes e os pedidos pendentes), clique em **«Enviar pedido»** para enviar um pedido.

#### Pedidos enviados
Por baixo dos resultados vê os seus **«Pedidos enviados»** pendentes («Para: nome») com uma etiqueta **«Pendente»**.

---

## Capítulo seguinte

Consulte o capítulo 7: **Calendário**.


## Aviso de privacidade

Antes de abrir os registos de pessoas em Equipa, Contactos ou Partes interessadas, escolha **Abrir o registo de pessoas**, leia o aviso e assinale a caixa de confirmação obrigatória. Os registos não são mostrados antes disso. A tecla Escape, os cliques fora da janela e os atalhos de navegação não fecham o aviso; é necessária a confirmação para continuar.

A confirmação aplica-se ao perfil do titular dos registos neste dispositivo e regista uma data ISO. Outro perfil confirma separadamente. **Aviso de privacidade** em cada registo volta a abrir o aviso e disponibiliza o modelo ODT. A aplicação não entrega avisos às pessoas nem recolhe as respetivas assinaturas por si.
