# Câmera e referencial de pilotagem 3D

O usuário escolheu câmera atrás da direção do movimento, com horizonte estável e controles relativos à visão. Preservar física, joystick ampliado e demais modos.

1. Testar rumo com limite de velocidade angular, retenção em baixa velocidade, passagem por 180 graus e projeção dos comandos nos quatro quadrantes.
2. Aplicar rumo à câmera, acompanhar translação imediatamente e suavizar apenas o deslocamento relativo. Preservar colisão, introdução e resultado.
3. Projetar entrada de teclado/joystick pelo rumo real da câmera antes da simulação. Atualizar piloto de ensaio para produzir entradas de tela equivalentes.
4. Validar missão e mudança de referencial em OpenGL, compilar Android, instalar por atualização e inspecionar no aparelho.

Revisar: inversão em 180 graus, deriva do referencial parada, teleporte de câmera, queda com motor solto e colisões da câmera.

## Ajuste após teste no aparelho
O usuário considerou a câmera que gira com o deslocamento pior. Decisão atual: vista elevada, azimute fixo, translação acompanhando a nave imediatamente e comandos relativos à visão. Remover giro automático. Validar ida/volta à base com mesma referência.
