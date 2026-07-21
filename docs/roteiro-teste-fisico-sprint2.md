# Roteiro de teste físico — Sprint 2 (alarme + NFC)

> Critério de aceite da especificação (seção 15): **teste de alarme dispara em tela
> bloqueada; tag cala e abre rotina; rota de fuga funciona.** Emulador vetado —
> tudo abaixo é em aparelho físico via USB.

## Preparação

1. Instalar o APK e abrir o app; o **Checklist de confiança** abre sozinho no primeiro uso.
2. Conceder os quatro itens (notificações, alarme exato, tela cheia, bateria).
3. **Gravar a tag** NTAG213 e colá-la no espelho do banheiro.

## Testes

| # | Teste | Como | Esperado |
|---|---|---|---|
| 1 | Disparo em tela bloqueada | "Testar alarme agora" → bloquear a tela | Em ~10 s a tela acende com o alarme em tela cheia e som contínuo |
| 2 | Tag cala e abre a rotina | Com o alarme tocando, encostar na tag | Som cala na hora; após o desbloqueio, a rotina da manhã abre no 1º passo ("Escovar os dentes") |
| 3 | "NFC seguro" (Samsung) | Repetir o teste 2 **sem desbloquear antes** de encostar | Se a leitura falhar com tela bloqueada, anotar: entra o plano B da seção 10.4 (biometria antes do toque) |
| 4 | Rota de fuga | Alarme tocando → segurar o botão inferior por 15 s | Silencia de vez e fecha, sem abrir rotina e sem mensagem de julgamento |
| 5 | Alarme real | Ajustes → Alarme e janela → horário de amanhã; dormir com o despertador antigo em paralelo | Disparo pontual; ícone de alarme visível na status bar na véspera |
| 6 | Reboot | Reiniciar o aparelho com alarme configurado | Alarme re-registrado (ícone na status bar) e disparo normal |
| 7 | Tag com app fechado | Sem alarme ativo, encostar a tag com o app encerrado | App abre direto na rotina da manhã (origem NFC) |
| 8 | Fabricante agressivo | Ativar economia de bateria máxima e repetir o teste 5 | Se falhar: seguir orientações do fabricante (dontkillmyapp.com) e reavaliar o serviço de primeiro plano da seção 5.1 |

## O que anotar

- Modelo do aparelho e versão do Android.
- Cada teste: OK ou falha, com o que apareceu na tela.
- Falhas do teste 3 ou 8 alimentam as decisões pendentes da seção 10.4 da especificação.
