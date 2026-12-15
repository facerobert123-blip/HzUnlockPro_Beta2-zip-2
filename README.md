# HzUnlock Pro Beta 2

Projeto Android para diagnóstico e tentativa de seleção de modos de tela externa.

## Novidades
- Interface Beta 2.
- Detecção de displays externos.
- Lista modos suportados com resolução e Hz.
- Botão por modo detectado (inclui 120 Hz somente se o Android anunciar esse modo).
- Tentativa de aplicação usando `su` e o comando `cmd display set-user-preferred-display-mode`.
- Botão para limpar a preferência por display e restaurar o padrão.
- Verificação básica de Root.

## Limitações importantes
- A aplicação depende de o firmware expor/permitir o comando no serviço Display.
- Shizuku ainda não está integrado nesta versão.
- O sucesso do comando não garante que a taxa física HDMI/DP mudou; confira o OSD do monitor ou ferramenta própria dele.
- Se o modo não estiver listado, o app não cria nem injeta um modo novo.
- Testar primeiro com o monitor ligado e manter o botão de restaurar disponível.

## Build
Use o workflow GitHub Actions já configurado no repositório. Substitua os arquivos do projeto pelos desta versão e faça commit. O workflow deve compilar `assembleDebug`.
