# Capítulo 18: Privacidade e controlo dos dados

O LibrePM guarda os dados numa base de dados local ou numa base de dados partilhada configurada por um administrador. Este capítulo descreve os controlos de dados pessoais disponíveis e os respetivos limites.

---

## Os seus dados (Definições)

Aceda às **Definições** e desloque-se até ao cartão **«Os seus dados»**, na parte inferior da página. Encontra dois botões:

*   **«Exportar os meus dados»**: regista um pedido de exportação dos seus dados pessoais. Verá a mensagem *«Exportação de dados pedida»*.
*   **«Pedir a eliminação dos dados»**: após uma confirmação (*«Tem a certeza de que pretende pedir a eliminação dos seus dados? Esta ação não pode ser anulada.»*), regista um pedido de eliminação. Verá a mensagem *«Pedido de eliminação enviado»*.

> **Importante:** estes botões **registam um pedido** (no estado «pendente») que tem depois de ser tratado por quem administra a instalação: não produzem nenhum ficheiro e não eliminam nada de imediato. Para obter de imediato uma cópia dos seus dados, utilize antes a exportação da base de dados descrita nos capítulos 5, 12 e 13.

---

## Categorias de dados e conservação

A base de dados do LibrePM já contém cinco categorias de dados predefinidas, cada uma com um nível de sensibilidade e um período de conservação sugerido:

| Categoria | Sensibilidade | Conservação sugerida |
|----------|-------------|---------------------|
| Dados pessoais | Sensível | 3 anos |
| Dados financeiros | Restrito | 10 anos |
| Dados do projeto | Normal | sem prazo |
| Evidências | Sensível | 10 anos |
| Registos de auditoria | Normal | 2 anos |

> **Nota:** as categorias e as políticas de conservação são configurações do backend: atualmente não são visíveis nem editáveis na interface, e o LibrePM não elimina automaticamente os dados quando estes períodos expiram.

---

## Acessibilidade

Algumas medidas já presentes na interface:
*   **Movimento reduzido**: se tiver ativado o movimento reduzido no seu sistema operativo (`prefers-reduced-motion`), o LibrePM reduz ao mínimo as animações e as transições.
*   **Navegação lateral acessível**: as entradas da barra lateral são botões com etiqueta, acessíveis com a tecla Tab; a página ativa é também anunciada aos leitores de ecrã. Quando a barra lateral está recolhida, o nome da página aparece como dica ao passar o rato.
*   **Atalhos de teclado**: a paleta de comandos (**Ctrl+K**) e os outros atalhos descritos no capítulo 1 permitem navegar sem rato.
*   **Tema claro e escuro**: escolha o que lhe for mais legível nas **Definições** (capítulo 13).

---

## Capítulo seguinte

Consulte o capítulo 19: **Mensagens do projeto**.
