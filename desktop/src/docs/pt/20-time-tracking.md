# Capítulo 20: Registo de tempo

A página **Registo de tempo** recolhe o tempo despendido nas tarefas do projeto: com um temporizador enquanto trabalha, ou à mão depois.

Cada registo está ligado a uma **tarefa**. A soma dos registos de uma tarefa é o seu tempo despendido: preenche as **Horas reais** da tarefa, que deixam de poder ser escritas à mão depois de registado tempo (capítulo 3), e alimenta a comparação com a estimativa na Análise (capítulo 11).

---

## Abrir a página

Clique em **«Registo de tempo»** na barra lateral.

A página trabalha sobre o **projeto ativo**. Se nenhum projeto estiver selecionado, verá a mensagem *«Selecione um projeto para registar o tempo»*.

No topo encontra dois painéis, **Temporizador** e **Entrada manual**; por baixo, os totais e a lista de registos.

---

## O temporizador

Cada pessoa tem **um só temporizador de cada vez**. Continua em curso quando muda de página e quando fecha e volta a abrir a aplicação, porque é guardado no servidor.

1. No painel **Temporizador**, escolha a **Tarefa** em que está a trabalhar.
2. Clique em **«Iniciar temporizador»**.

Enquanto está em curso, o painel mostra a tarefa e o tempo decorrido, e a **barra superior** mostra um botão com o relógio e o nome da tarefa, visível em todas as páginas.

Também o pode iniciar a partir do quadro **Kanban**: o botão **Iniciar temporizador** de um cartão inicia o temporizador nessa tarefa e passa-a para *Em curso* (capítulo 3). Se já houver um temporizador em curso noutra tarefa, o LibrePM pede-lhe que o pare primeiro.

Para iniciar o temporizador precisa de permissão para registar tempo no projeto. Quem só pode ler o projeto vê o temporizador desativado.

---

## Parar o temporizador

Clique em **«Parar o temporizador»** no painel, no botão da barra superior ou no botão do cartão no quadro. Abre-se uma janela e **nada é registado até escolher**:

*   **Minutos**: o tempo medido, arredondado ao minuto (pelo menos 1). Pode corrigi-lo, de 1 minuto a 24 horas.
*   **Dia**: o dia em que o tempo conta, hoje por predefinição.
*   **Tipo de trabalho**: Trabalho, Reunião, Revisão, Deslocação, Formação, Apoio ou Outro.
*   **Descrição (opcional)**.

Depois escolha:

*   **«Guardar o tempo»** cria o registo e confirma-o com *«Tempo guardado»*.
*   **«Descartar o tempo»** para o temporizador sem registar nada.
*   **«Manter em curso»** fecha a janela e o temporizador continua.

Se o temporizador estiver em curso há **mais de 12 horas**, a janela assinala-o: muitas vezes é um temporizador esquecido. Verifique os minutos antes de guardar.

---

## Entrada manual

Esqueceu-se do temporizador? Preencha o painel **Entrada manual**:

1. Escolha a **Tarefa**.
2. Defina o **Dia** (hoje por predefinição).
3. Escreva os **Minutos** (de 1 a 1440, ou seja, 24 horas).
4. Escolha o **Tipo de trabalho**.
5. Se quiser, acrescente uma **Descrição (opcional)**.
6. Clique em **«Adicionar registo»**.

Se faltar a tarefa ou a duração não for válida, um aviso indica-o.

---

## Totais e lista

*   **Total**: o tempo registado no projeto, em horas e minutos, seguido do total por tipo de trabalho.
*   Filtro **Tipo de trabalho**: mostra só os registos de um tipo; o total segue o filtro. **Todas** volta a mostrar todos os registos.

A lista agrupa os registos **por dia**, do mais recente para o mais antigo, com o total do dia. Cada linha mostra a tarefa, o tipo de trabalho, quem o registou, a descrição e a duração; um ícone distingue os registos do temporizador dos manuais.

### Alterar e eliminar

*   O **lápis** abre o registo no próprio lugar: altere o dia, os minutos, o tipo ou a descrição e clique em **«Guardar alterações»** (ou **«Cancelar»**).
*   O **caixote do lixo** pede confirmação (*«Eliminar este registo de tempo?»*) antes de eliminar: o tempo deixa de contar no tempo despendido da tarefa.

Pode alterar ou eliminar **os seus próprios registos**. O **proprietário** do projeto, e quem o administra com a função Administrador, pode também corrigir os dos outros. Para todos os outros, os botões não aparecem.

---

## Capítulo seguinte

Consulte o capítulo 21: **Base de dados partilhada e colaboração**.
