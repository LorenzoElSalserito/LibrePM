# Capítulo 19: Mensagens do projeto

A página **Mensagens** oferece uma conversa de texto para cada projeto, disponível para os respetivos membros. As **Notas** continuam a ser documentos Markdown separados.

> **Mensagens e notas são duas coisas diferentes.** Uma mensagem é texto simples na conversa de um projeto; uma nota é um documento Markdown associado a um projeto ou a uma tarefa, com título e pré-visualização. As mensagens não geram notificações no sino; as notas, sim.

---

## Abrir as Mensagens

Na barra lateral, abra o grupo **Colaboração** e selecione **Mensagens**.

No topo encontra o título **«Mensagens»** com a linha *«Conversas partilhadas no projeto.»* e, à direita, um **seletor de projeto**.
*   Escolha o projeto cuja conversa pretende ver.
*   Atenção: o seletor altera o **projeto ativo** de toda a aplicação, pelo que o Planeador, o Kanban e as outras páginas passam também para esse projeto.
*   Se ainda não tiver nenhum projeto, verá *«Selecione ou crie um projeto para começar.»*

---

## Ler a conversa

O cartão central mostra as mensagens do projeto, da **mais antiga no topo à mais recente em baixo**. Cada mensagem mostra:
*   **Quem a escreveu**: **«Eu»** nas suas próprias mensagens; nas mensagens de outras pessoas, o nome apresentado do autor (ou «Antigo membro», se esse utilizador já não existir).
*   A **data e a hora** de envio.
*   O **texto**, com as quebras de linha que escreveu.

Se a conversa estiver vazia, lerá *«Ainda não há mensagens. Inicie a conversa.»*

### Atualização automática
A página verifica sozinha se há novas mensagens **a cada 10 segundos**. Se não quiser esperar, clique em **«Atualizar»**.

### Mensagens mais antigas
A conversa é apresentada em páginas de **50 mensagens** de cada vez:
*   **«Anteriores»**: carrega as 50 mensagens anteriores (ativado apenas quando a página atual está cheia).
*   **«Mais recentes»**: regressa às mensagens mais recentes.

---

## Escrever uma mensagem

Na parte inferior da página existe a caixa **«Nova mensagem»**:
1. Escreva o texto (até **4000 caracteres**; o contador no canto inferior esquerdo mostra quantos utilizou, p. ex., «120/4000»).
2. Clique em **«Enviar mensagem»**. Durante o envio, a caixa de composição é limpa, o campo de texto e o seletor de projeto ficam desativados e o botão mostra «A enviar…».
3. Depois de o backend confirmar o pedido, a mensagem aparece na conversa e a vista regressa às mensagens mais recentes.
4. Se o envio falhar e ainda estiver no mesmo projeto, o rascunho original é restaurado e aparece um erro. Resolva o problema e clique novamente em **«Enviar mensagem»**.

O botão permanece desativado enquanto o texto estiver vazio. As mensagens são **texto simples**: sem Markdown, anexos nem reações e, depois de enviadas, **não podem ser editadas nem eliminadas**.

---

## Quem pode ler e escrever

As mensagens seguem a sua função no projeto (capítulo 6):

| Função | Ler | Escrever |
|------|------|-------|
| **Proprietário** | Sim | Sim |
| **Administrador** | Sim | Sim |
| **Editor** | Sim | Sim |
| **Leitor** | Sim | Não |
| Não membro | Não | Não |

Se tentar algo que a sua função não permite, aparece um aviso vermelho no topo da página com um botão **«Tentar novamente»**.

Com a **mesma base de dados partilhada** (capítulo 21), os membros do projeto veem a mesma conversa a partir dos seus próprios computadores.

---

## Capítulo seguinte

Consulte o capítulo 20: **Registo de tempo**.
