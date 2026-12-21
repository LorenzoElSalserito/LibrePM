# Capítulo 12: Importação, exportação e integrações

A página **Integrações**, intitulada **Integrações e dados**, gere os feeds de calendário, os repositórios de código, as importações, as exportações e os perfis de mapeamento.

O botão **Atualizar** no cabeçalho recarrega os perfis de mapeamento.

---

## Calendário externo (iCal)

O LibrePM gera um **feed iCal** (norma ICS) pessoal: uma ligação que uma aplicação de calendário, como o Microsoft Outlook ou o Calendário da Apple, lê para mostrar as suas tarefas e os marcos dos seus projetos.

O cartão **"Calendário externo (iCal)"** é o mesmo das **Definições** (Capítulo 13): o que mudar aqui vale também lá.
*   O campo só de leitura com a ligação e o botão **Copiar**.
*   **Regenerar token**: cria uma nova ligação, após confirmação. A ligação anterior deixa de funcionar de imediato e tem de ser atualizada em cada calendário onde a adicionou.
*   **Desativar o feed**: desliga o feed, após confirmação. Nenhuma ligação funciona até escolher **Ativar com uma nova ligação**.

---

## Webhooks de saída

No cartão **Webhooks de saída** escolhe um programa que deve saber o que acontece nos seus projetos: um chat da equipa, uma folha de cálculo, um script. Para cada destino indica um nome, o endereço e os eventos: projeto criado, tarefa criada, tarefa concluída, entregável concluído, relatório da subvenção enviado. Só são enviados os eventos dos projetos que o seu perfil pode ler.

*   Os endereços públicos têm de usar `https://`. Um endereço deste computador ou da rede privada só é aceite se marcar **Permitir este computador e a rede privada**.
*   Quando adiciona o destino, o LibrePM mostra o **segredo de assinatura** **uma única vez**: copie-o para o programa que recebe.
*   Cada pedido leva o cabeçalho `X-LibrePM-Signature`: `sha256=` seguido do HMAC-SHA256, calculado com o segredo, do valor de `X-LibrePM-Timestamp`, de um ponto e do corpo do pedido. O programa volta a calcular a assinatura e descarta os pedidos que não correspondem. O cabeçalho `X-LibrePM-Event` diz de que evento se trata.
*   Só viajam o código, o nome e o estado do projeto e da tarefa, nunca descrições, pessoas ou montantes.
*   **Enviar um teste** verifica o destino de imediato. Em **Últimas entregas** vê o resultado de cada envio: um envio falhado é repetido sozinho, com uma espera de um minuto até seis horas, e para ao fim de dez tentativas. **Tentar agora** envia-o de novo de imediato.

---

## Repositórios de código

O cartão **Repositórios de código** liga o projeto selecionado a uma pasta Git deste computador, a um repositório GitHub ou a um projeto GitLab. É preciso ter permissão para alterar o projeto; quem lê o projeto vê a lista e o código ligado às tarefas.

### Ligar um repositório

1. Prima **Adicionar repositório** e escolha **Pasta local**, **GitHub** ou **GitLab**.
2. Para uma pasta local indique o caminho ou prima **Escolher…**: o LibrePM apenas a lê, com o comando `git` instalado no computador, e nunca a altera. Numa instalação em servidor só se podem ligar as pastas permitidas pelo administrador.
3. Para o GitHub escreva `proprietário/repositório`; para o GitLab o endereço da instância (https) e `grupo/projeto`. O **token de acesso** é opcional e serve para repositórios privados: fica guardado cifrado e nunca mais é mostrado.

### Citar uma tarefa no código

Cada tarefa tem um número de registo. Escreva `#12`, `LP#12` ou `LP-12` na mensagem de um commit, no título ou na descrição de um pedido de integração, ou use o ramo que o LibrePM propõe: o separador **Desenvolvimento** da tarefa mostra o **nome do ramo** (por exemplo `lp-12-preparar-a-sala`) para copiar. **Analisar** lê os últimos commits e ramos de uma pasta local; **Atualizar** pede ao GitHub ou ao GitLab os últimos pedidos de integração. Cada nova ligação aparece no **Histórico** da tarefa.

### Webhooks assinados

Numa instalação que o GitHub ou o GitLab consigam alcançar pode ativar **Receber webhooks**. O LibrePM mostra uma única vez o endereço e o segredo a copiar para as definições de webhooks do repositório; cada chamada tem de ser assinada com esse segredo, caso contrário é recusada. Se perder o segredo, gere um novo ao editar o repositório. Os tokens e os segredos precisam do porta-chaves do sistema.

### Quando um pedido é integrado

Quando um pedido ligado é integrado, o histórico da tarefa regista-o e quem conduz a tarefa recebe uma notificação **Código**: o separador **Desenvolvimento** propõe **Marcar como concluída**. O estado nunca muda sozinho.

## Exportar dados

O cartão **«Importar / exportar dados»** tem dois grupos de botões. Na aplicação de ambiente de trabalho, cada botão abre a caixa de diálogo do sistema para escolher o ficheiro; durante a execução é apresentado um indicador de progresso, seguido de uma mensagem com o resultado e o caminho do ficheiro.

### Espaço de trabalho (JSON) → Exportar JSON
O botão **«Exportar JSON»** (azul) guarda um ficheiro `LibrePM-export-….json` com **todos os projetos do perfil atual**, incluindo tarefas, subtarefas, estado, prioridade, datas, etiquetas e listas de verificação. Funciona tanto com a base de dados local como com uma **base de dados partilhada** (MariaDB). A mesma exportação está disponível no menu do perfil, **«Exportar dados (JSON)»**.

### Tarefas do projeto (CSV) → Exportar CSV (projeto)
O botão **«Exportar CSV (projeto)»** (cinzento, ícone de folha de cálculo) exporta as tarefas do **projeto atual** para um ficheiro CSV que pode abrir no Excel, no LibreOffice ou no Google Sheets.
*   O botão está **desativado** quando não há nenhum projeto selecionado.
*   As descrições com várias linhas são colocadas entre aspas, para que o ficheiro possa ser importado de novo sem perdas.

---

## Importar dados

### Importar JSON
O botão **«Importar JSON»** abre um ficheiro criado com **«Exportar JSON»** e **adiciona** os projetos que contém como **novos projetos** do perfil atual (com as respetivas tarefas, subtarefas, etiquetas e listas de verificação). Os dados existentes **não são alterados nem eliminados**: importar o mesmo ficheiro duas vezes cria duas cópias. Se o ficheiro for inválido, nada é importado. Quando termina, a página é recarregada para mostrar os novos projetos.
*   As etiquetas são reutilizadas quando já tiver uma com o mesmo nome. Se o nome já for utilizado por **outro perfil**, a etiqueta não é aplicada e um aviso informa-o.
*   Uma **cópia de segurança cifrada** (`.enc.json`) não pode ser importada aqui: utilize **«Importar cópia de segurança cifrada»** nas Definições (capítulo 13).

### Importar CSV (projeto)
O botão **«Importar CSV (projeto)»** adiciona ao **projeto atual** as tarefas de um ficheiro CSV, por exemplo um criado com **«Exportar CSV (projeto)»**. Colunas reconhecidas: `title` (obrigatória), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. As linhas sem título são ignoradas e assinaladas.

---

### Utilizadores a partir de uma folha ODS ou XLSX

O cartão **Utilizadores a partir de uma folha de cálculo** cria de uma só vez os perfis das pessoas de uma associação ou de um grupo de trabalho. ODS é o formato principal e abre no LibreOffice; XLSX é a alternativa para outros programas; também é aceite um CSV com as mesmas colunas. Os botões **Importar CSV** e **Importar JSON** do cartão «Importar / exportar dados» não carregam este formato de utilizadores: use este cartão.

1. Descarregue o **Modelo ODS** ou o **Modelo XLSX**.
2. Escreva uma pessoa por linha na folha **members**, a partir da terceira linha. Primeira linha: nomes técnicos; segunda linha: etiquetas legíveis, que não são importadas. A folha **examples** contém exemplos fictícios e nunca é importada; **instructions** reúne as instruções e o dicionário de campos (por agora só em italiano).
3. **Carregue o ficheiro preenchido**: o LibrePM lê-o sem guardar nada e mostra cada linha com os seus problemas. Pode corrigir valores na tabela, excluir uma linha ou mostrar só as linhas a corrigir; depois de uma alteração prima **Verificar as linhas de novo**.
4. Quando todas as linhas estão corretas, o botão **Importar** cria todos os perfis em conjunto. Se entretanto uma linha deixar de ser válida, por exemplo porque um nome de utilizador acabou de ser usado, não é criado nenhum perfil e as linhas a corrigir são indicadas.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Sócio de exemplo 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Voluntário de exemplo 02 | | SI | PLACEHOLDER |

Os exemplos são fictícios. `username` requer de 3 a 50 caracteres sem espaços; `displayName` no máximo 100; o e-mail é opcional, no máximo 100. `active` aceita SI ou NO (vazio equivale a SI). `PLACEHOLDER` cria um marcador sem credenciais que pode ser atribuído a equipas; `UTENTE_DA_ATTIVARE` cria um perfil que não pode entrar enquanto não for ativado. A ativação ainda não está disponível na aplicação. Nunca coloque palavras-passe, tokens ou códigos de recuperação no ficheiro. Os nomes de utilizador e e-mails já usados são assinalados: a importação não atualiza nem funde perfis existentes.

### Tarefas a partir do OpenProject ou do Jira

O cartão **A partir do OpenProject ou do Jira** traz para o projeto selecionado os pacotes de trabalho exportados do OpenProject ou os pedidos exportados do Jira, em CSV ou XLSX. A origem é reconhecida pelos cabeçalhos das colunas. É preciso ter permissão para alterar as tarefas do projeto.

*   O carregamento é uma **prova sem escrita**: para cada linha vê o tipo, o estado, a prioridade, as datas, as horas estimadas, o responsável e a tarefa-mãe, com os avisos (estado ou tipo desconhecido, data inválida, responsável que não é membro do projeto, tarefa-mãe em falta).
*   As linhas sem título ou com um identificador repetido são ignoradas; as tarefas-mãe são criadas antes das filhas e um ciclo entre tarefas-mãe é interrompido.
*   **Importar** cria todas as tarefas em conjunto; repetir o mesmo pedido não as cria duas vezes.

### Páginas wiki a partir de Markdown

O cartão **Páginas wiki a partir de Markdown** traz para a wiki do projeto um ficheiro `.md` ou um arquivo `.zip` com pastas e ficheiros Markdown. É preciso ter permissão para alterar o conhecimento do projeto.

*   As pastas tornam-se a árvore de páginas; o `README.md` ou o `index.md` de uma pasta é a página da pasta; o primeiro título `#` dá o nome à página.
*   São excluídos e assinalados os ficheiros que não são Markdown, os ocultos, os que não estão em UTF-8, os com mais de 1 MB e os caminhos que saem do arquivo.
*   Também aqui o carregamento não escreve nada; **Importar** cria todas as páginas em conjunto. As ligações entre ficheiros Markdown ficam como estão e não são reescritas.

### Pacote do espaço de trabalho

O cartão **Pacote do espaço de trabalho** guarda todos os projetos do perfil num ficheiro `LibrePM-workspace-….zip` que contém os dados (`workspace.json`) e uma lista de controlo (`manifest.json`): formato, versão do LibrePM, número de projetos e de tarefas e a impressão SHA-256 de cada ficheiro.

*   **Exportar o pacote** descarrega o ficheiro.
*   **Importar um pacote** verifica-o por inteiro antes de escrever qualquer coisa. Se faltar a lista de controlo, se um ficheiro tiver sido alterado depois da exportação, se houver ficheiros a mais ou a menos ou se as contagens não corresponderem, o pacote é recusado e nada muda. Se for válido, os projetos são adicionados como novos, tal como com **Importar JSON**. Repetir o mesmo pedido, por exemplo depois de uma falha de rede, não importa o pacote uma segunda vez.

No fim, o LibrePM volta a ler o que guardou e compara-o com o ficheiro; a mesma comparação é feita depois de **Importar JSON**. As diferenças aparecem no quadro descrito a seguir.

### Recuperação guiada após uma importação: apenas como último recurso

A recuperação guiada serve **apenas como último recurso**, quando a comparação após uma importação encontra diferenças entre o ficheiro e os dados guardados: por exemplo, um nome encurtado por ser mais longo do que o permitido, ou uma etiqueta não aplicada porque outro perfil já usa o nome. O ficheiro fica como está. A simples mudança entre SQLite e MariaDB não é uma migração e não ativa esta recuperação.

No quadro **A verificar após a importação** as diferenças aparecem **uma de cada vez**:

1. O LibrePM mostra o valor **no ficheiro** e o valor **guardado agora**, com o campo já preenchido com o valor do ficheiro.
2. Corrija o valor (o contador indica o limite de caracteres) e prima **Confirmar e verificar de novo**. A correção só se aplica se ninguém tiver alterado o valor entretanto; depois o LibrePM volta a lê-lo e a diferença só se fecha se a nova verificação for bem-sucedida.
3. **Mais tarde** passa à diferença seguinte e deixa a atual em aberto: ignorá-la não equivale a resolvê-la. As diferenças em aberto continuam no quadro, também da próxima vez que abrir a página.

Nenhum outro campo é substituído. Se o projeto ou a tarefa for eliminado, a diferença fecha-se sozinha. Outros casos de recuperação, como um utilizador em falta após uma migração da base de dados, uma pertença a um projeto perdida ou um e-mail já usado por outro perfil, ainda não estão disponíveis.

---

## Perfis de mapeamento de importação

O último cartão, **«Perfis de mapeamento de importação»**, lista os perfis de mapeamento de colunas guardados para as importações CSV, com **Nome**, **Tipo de entidade** e data de criação (**Criado**). Pode eliminar um perfil com o ícone do caixote do lixo (após confirmação).

Se não houver perfis, verá *«Ainda não há perfis de mapeamento guardados.»* Atualmente, a aplicação não oferece forma de criar novos perfis a partir desta página.

---

## Também disponível nas Definições

O feed de calendário, a exportação/importação do ficheiro da base de dados (.db) e a **cópia de segurança cifrada** (exportação e importação) encontram-se em **Definições → Cópia de segurança e sincronização** (capítulo 13). Se utilizar uma **base de dados partilhada** (MariaDB), consulte o capítulo 21.

---

## Capítulo seguinte

Consulte o capítulo 13: **Definições e preferências**.
