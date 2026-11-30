# Controle de inclinação do modo 3D

Aprovado pelo usuário: joystick determina inclinação, limite total de 35 graus, centro retorna à vertical, sensibilidade progressiva e recuperação de inversão. Preservar câmera fixa elevada, joystick grande, gravidade, empuxo, arrasto, combustível, colisões e modos originais.

Implementação: adaptador de comandos antes da simulação existente. Meta de inclinação em cone de 35 graus; expoente radial 1,5; retorno exponencial de 8/s e velocidade angular limitada a 120 graus/s. Aplicação em ambos os eixos, pelo caminho angular mais curto.

Verificar: manter dedo não acumula giros; diagonal não excede cone; centro endireita em aproximadamente 0,6 s; inversão recupera em aproximadamente 2 s; motor desligado continua queda e inércia; toque e teclado usam o mesmo adaptador. Testar integração real e atualizar Android.
