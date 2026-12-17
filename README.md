# BattleLanguage

## Executar QuestScript no terminal

Execute `questscript.Main` pelo IDE sem argumentos para abrir o menu interativo.
O menu permite rodar os exemplos de combate ou informar o caminho de um arquivo
`.qs`. Também é possível passar o arquivo nos argumentos de execução de
`questscript.Main` para executar diretamente, sem abrir o menu.

Durante a execução, os eventos de `log_battle` são exibidos por turno. Ao final,
a interface mostra o estado de cada personagem e seu HP atual/máximo; se o jogador
chegar a 0 HP, a execução é interrompida e o resultado é game over.

Loops `while` podem ser interrompidos com `break;`. Para evitar espera indefinida,
o interpretador também encerra um loop que ultrapassar 10.000 iterações.