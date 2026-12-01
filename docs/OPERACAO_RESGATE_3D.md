# Operação Resgate 3D

Modo offline independente, acessível pela nova opção **0. Operação Resgate 3D** no menu. Mantém as regras, os placares, a campanha e os modos existentes. Não envia resultados ao servidor.

## Jogar

Na raiz do projeto, execute `./gradlew :lwjgl3:run`. Entre como convidado ou com sua conta e escolha a opção 0. No Android, a mesma opção abre os controles de toque.

Decole da base, procure os três astronautas nas plataformas e traga todos de volta em até cinco minutos. A nave leva duas pessoas por viagem. A abertura mostra a nave por cinco segundos e pode ser pulada com Enter ou o primeiro comando, sem consumir tempo da missão. Cada embarque exige três segundos de pouso contínuo. Na base, o desembarque é automático e o combustível é reposto enquanto a nave permanece pousada. Há aviso de tempestade aos 105 segundos; aos 120 segundos o vento começa a desviar a nave e a visibilidade diminui.

| Comando | Teclado |
| --- | --- |
| Inclinar para frente / trás | W / S ou setas para cima / baixo |
| Inclinar para os lados | A / D ou setas para esquerda / direita |
| Acionar o motor | Espaço |
| Alternar câmera | V |
| Pausar / continuar | Esc |
| Som | M |
| Recomeçar durante a pausa ou após o resultado | R |
| Ajuda de pilotagem | F1 |

A gravidade, o empuxo, o arrasto, o consumo e os limites de pouso usam `ConfigDeVoo.medio()` do jogo original, convertidos para a escala 3D. O modo 3D acrescenta assistência de orientação: o joystick indica a inclinação desejada, limitada a um cone total de 35 graus. Segurar o dedo mantém essa inclinação; não acumula voltas. O centro tem resposta progressiva para ajustes pequenos. Soltar o joystick endireita a nave suavemente, em aproximadamente 0,6 s a partir da inclinação normal máxima. A recuperação de uma posição invertida é limitada a 120 graus/s, sem teleporte de atitude.

O botão MOTOR aciona o empuxo. Soltá-lo mantém a inércia e deixa a gravidade agir. Endireitar não freia o deslocamento, não sustenta altitude e não aciona o motor. Não existem botões de descer ou frear. Pouse com velocidade horizontal até 2,5 m/s, queda até 3,75 m/s e inclinação até 20 graus. Pousar no solo natural, sobre rochas ou sobre o arco destrói a nave. Os modos originais permanecem intactos.

A câmera elevada acompanha a posição sem girar com a trajetória. O joystick segue a referência da visão. No celular, o joystick grande fica à esquerda e MOTOR à direita; ambos aceitam dedos independentes. Pausar ou perder foco libera os comandos. A simulação básica continua recebendo taxas angulares; `ControleDeInclinacao` é o adaptador usado pela tela para produzir essas taxas a partir da inclinação pedida.

## Modelos e edição

- `arte/entregas/resgate3d/operacao_resgate_3d.blend`: nave, rampa, cenário, base e plataforma, com materiais, câmera e iluminação. A nave aparece inicialmente; ative as outras coleções para editá-las.
- `arte/blender/operacao_resgate_3d.py`: fonte reproduzível dos novos modelos. Executar no Blender em background gera os GLBs e três renders de avaliação.
- `arte/entregas/resgate3d/astronauta_editavel.blend`: fonte editável do astronauta preparado anteriormente.
- `assets/resgate3d/`: oito GLBs autossuficientes e metadados de escala. Não dependem de texturas externas.
- `arte/blender/verificar_resgate3d.py`: reimporta os oito GLBs no Blender e verifica malhas, clipes, recursos externos e limite de ossos.

No Blender: metros, +Z para cima e -Y para frente. Nos GLBs e no jogo: +Y para cima e +Z para frente. A origem da nave fica 1,10 m acima dos pés. A rampa tem os clipes `abrir_porta` e `fechar_porta`. O astronauta usa 15 ossos e oito clipes; no resgate, `parado` e `andar` são usados de forma independente. As pessoas aguardam, contornam a nave, sobem a rampa e aparecem na base após serem salvas.

Materiais PBR com cores constantes, sem efeitos procedurais que dependam de bake. A nave original tem aproximadamente 6,6 mil triângulos, o cenário 19,3 mil, a base 10,5 mil, cada plataforma 5,2 mil e o astronauta 32,4 mil. Os três postos têm cerca de 2,6 a 3,5 mil triângulos cada. Os estáticos foram agrupados por material para reduzir chamadas de desenho. A malha do astronauta é compartilhada entre as instâncias.

## Validação reproduzível

Testes dirigidos: `./gradlew :nucleo:test --tests '*MissaoResgate3DTeste' :core:test --tests '*ComandosResgate3DTeste' --tests '*MenuResgate3DTeste' --tests '*ControladorDoMenuTeste' --tests '*MissaoMarteGameTeste'`.

Ensaio na janela OpenGL: `./gradlew -I validacao/resgate3d/ensaio.gradle :lwjgl3:ensaioResgate3D`. Usa um relógio fixo de 30 Hz e envia comandos à mesma entrada da tela. Registra imagens do framebuffer em `docs/evidencias/resgate3d/`.

Ensaio do joystick e dos botões de toque durante tempestade: acrescente `-PensaioToque`. Para as evidências da revisão visual, use também `-PensaioShowcase`. Este cenário prepara a missão com 121 segundos de espera na base e depois usa somente eventos de toque para pilotar, retornando à base para reabastecer após cada resgate. As imagens ficam na subpasta `toque-tempestade`.

A passagem sob o arco oferece abrigo parcial do vento. O teto e os pilares têm colisão; também é possível seguir por cima ou pelas laterais. Os postos têm antena, painel solar avariado e abrigo distintos.

A cena inclui céu em gradiente, luz quente, câmera elevada com referência fixa, acompanhamento de posição e colisão, inclinação visual da nave, poeira, vento e áudio do motor com volume e altura variáveis. No Android, a sombra usa resolução 1024; no desktop, 2048.

Durante o voo, uma mira circular ciano marca no chão a posição diretamente abaixo da nave, acompanhando a altura das plataformas. Use-a para alinhar a descida; ela indica a posição atual, sem prever a deriva futura. A mira desaparece ao pousar ou encerrar a missão.

O pacote Android é gerado por `./gradlew :android:assembleDebug`.

## Limites desta versão

É um modo de apresentação com um mapa fixo e uma missão completa. A física usa volumes simples; não é um simulador aerodinâmico. Não inclui multiplayer, gravação da missão nem placar próprio. A nave é o modelo original, preservado com escala uniforme; os tempos do motor, porta e suspensão usam AnimacaoDaNave/PortaDaNave originais. A entrada na cabine usa um percurso visual aproximado; a simulação não calcula navegação por malha para os astronautas. A versão foi instalada no Galaxy S24 Ultra e a abertura, a nave original e o HUD com joystick ampliado foram inspecionados no aparelho. Isso não substitui uma campanha de desempenho e compatibilidade em diferentes celulares antes de uma publicação ampla.
