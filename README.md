# Celular em Pausa

Aplicativo Android que bloqueia o celular em um horário fixo (padrão: das 22h às 11h, todos os dias).

- Sempre liberados: WhatsApp, telefone, relógio e os aplicativos escolhidos na configuração.
- Senha de emergência, cadastrada por outra pessoa: libera tudo por 15 minutos, por 1 hora ou até o próximo bloqueio, ou só um aplicativo por 1 hora.
- Sem permissão de internet: nenhum dado sai do celular.

Versão 1.0, ainda não testada em um aparelho real. Requer Android 8 ou mais recente.

## Instalação

Com a depuração USB ativada e o celular conectado ao computador:

    adb install Celular-em-Pausa.apk

Depois, abra o aplicativo e siga os três passos: aplicativos liberados, senha e permissão de acessibilidade.

## Compilação

Execute `sh compilar.sh` no Ubuntu; as dependências estão no início do arquivo.

A chave de assinatura (`chave.jks`) não fica neste repositório. Sem ela, o script cria uma nova, e o Android recusa a atualização por cima da versão já instalada.
