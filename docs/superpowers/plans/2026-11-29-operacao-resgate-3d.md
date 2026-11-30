# Operação Resgate 3D — implementação

**Objetivo:** acrescentar ao mesmo jogo uma missão 3D completa de pilotagem e resgate, independente dos modos e rankings existentes.

**Direção aprovada:** a nave é controlada pelo jogador; três sobreviventes são resgatados por pouso e embarque animado e entregues na base. Cenário marciano com cânion, combustível, capacidade de dois passageiros, tempestade e final de missão. Câmera acompanha a nave; pouso assistido. Assets e animações produzidos no Blender.

**Arquitetura:** simulação determinística em Java puro no `nucleo/resgate3d`; nova tela e carregamento GLB no `core/grafico/resgate3d`; cena e nave produzidas por bpy; gdx-gltf 2.3.0 para modelos. Entrada própria no menu, sem novos modos nos contratos online. Nova missão funciona offline. Mesmos launchers desktop/Android.

**Workspace:** `/Users/thebylito/.codex/worktrees/4a48/projeto-final`, baseado em `5fa77ee`. O checkout principal conserva os trabalhos anteriores. Não publicar, fazer commit ou alterar `.env`.

## Etapas e validação

- [ ] 1. Simulação `MissaoResgate3D` com testes primeiro: aceleração/freio, limites e colisões, pouso seguro, capacidade, embarque progressivo, entrega, combustível, tempestade, vitória/derrota/abortagem. Testes dirigidos, sem suíte completa.
- [ ] 2. Blender: `arte/blender/operacao_resgate_3d.py` gera `nave.glb`, `cenario.glb`, `base.glb` e `plataforma.glb`, `.blend` editável e renders de avaliação. Nave com rampa animada; propulsores e trem de pouso legíveis. Usar astronauta animado já preparado.
- [ ] 3. Nova `TelaResgate3D`: GLB, câmera estável, teclado e toque, HUD legível, aproximação assistida e animações dos sobreviventes. Integrar por botão próprio no menu; preservar testes e comportamento antigo.
- [ ] 4. Demonstração automatizada na janela real: voar, pousar, embarcar, entregar, finalizar e sair. Capturar PNGs da execução e verificar descarte de recursos e pausa/retorno.
- [ ] 5. Revisão final: testes dos novos fluxos e regressões próximas; pacote executável e documentação de controles/limitações; copiar alterações revisadas ao checkout do usuário sem sobrescrever modificações paralelas.

## Interface da simulação (contrato para tarefas paralelas)

Pacote `br.edu.unifor.missaomarte.resgate3d`, classe pública `MissaoResgate3D`.

- `new MissaoResgate3D()`; `atualizar(double segundos, Entrada entrada)`; `abortar()`.
- `Entrada(double avanco, double giro, double vertical, boolean freio)`; `Entrada.PARADA`.
- `Estado { EM_ANDAMENTO, VITORIA, DERROTA, ABORTADA }`.
- `Nave(double x,double y,double z,double vx,double vy,double vz,double rumo,boolean pousada,String plataformaId)`; `rumo` em graus, zero aponta +Z.
- `Pouso(String id,String nome,double x,double y,double z,double raio,boolean base)`; y é o topo da plataforma.
- `Rocha(double x,double z,double raio,double altura)`.
- `Situacao { ESPERANDO, EMBARCANDO, A_BORDO, ENTREGUE }`.
- `Passageiro(String id,String nome,String plataformaId,Situacao situacao,double progresso)`.
- `Quadro(Nave nave,Estado estado,double tempo,double combustivel,double casco,int aBordo,int entregues,int total,double progressoEmbarque,String mensagem,boolean avisoTempestade,boolean tempestade,List<Passageiro> passageiros,Pouso destino)`.
- `quadro()`, `plataformas()`, `rochas()`; listas imutáveis.

## Cena fixa

Coordenadas em metros, +Y vertical. Base `(0,1,0)`, raio 8. Plataformas: `aurora` `(-18,2.5,30)`, `canion` `(20,5,62)`, `posto` `(-14,8,96)`, raios 6. Personagens: Maria, Rosa, Silva, um por plataforma. Nave tem pés 1,1 m abaixo do centro; começa pousada na base. Limites x ±55 e z -30..120, teto 34.

Rochas (x,z,raio,altura): `(-38,15,7,12)`, `(-8,18,5,11)`, `(13,22,6,13)`, `(36,44,8,17)`, `(-25,48,7,13)`, `(-5,59,6,15)`, `(2,81,7,18)`, `(-36,86,8,15)`, `(30,94,10,20)`, `(-45,116,10,18)`.

Capacidade 2; embarque automático de 3 s em pouso estável; entrega e recarga automáticas na base. Três entregues vencem. Limite 300 s. Tempestade anunciada aos 105 s e iniciada aos 120 s. Simulação subdivide passos longos; parâmetros podem ser afinados após playtest, mantendo as interfaces.

## Riscos a revisar

Compatibilidade OpenGL móvel, carregamento e liberação de GLBs, retomada sem teclas presas, passageiros não duplicados, embarque interrompido ao decolar, comparação de coordenadas do Blender com a física, preservar rankings e salvar somente se houver contrato próprio.
