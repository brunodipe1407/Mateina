# Mateína

> **Nome provisório.** Alternativas em avaliação: Alvorada, Minuano — decisão pendente do product owner (seção 16 da especificação).

Assistente pessoal de rotina e execução para adultos com TDAH, já em tratamento, que ainda lutam para **iniciar** e **manter** rotinas. Android nativo (Kotlin + Jetpack Compose), distribuído como APK pessoal (sideload), fora da Play Store.

**Não** é tratamento, terapia digital nem dispositivo médico — é um assistente de rotina para reduzir o atrito no início de tarefas, organizar hábitos e apoiar pessoas que enfrentam dificuldades de atenção e função executiva.

## Princípios centrais

1. **Uma ação por vez** — a interface de execução nunca exibe a lista completa.
2. **Metas mínimas** — 3 minutos contam; a meta não infla com bom desempenho.
3. **Retomada sem culpa** — falhar não existe como conceito; existe retomar.
4. **Preparação antecipada do ambiente** — a noite anterior fabrica a manhã seguinte.

## Como funciona

Um único motor de rotinas (sequência de micropassos, um por tela, log de eventos automático) acessado por três portas:

- **Preparar o amanhã** — rotina noturna disparada por notificação (padrão 21h);
- **Começar a manhã** — alarme em tela cheia que só cala ao encostar o celular na **tag NFC** colada no espelho do banheiro, abrindo a rotina na mesma hora;
- **Resgatar o dia** — recomeço sem culpa, a um toque, em qualquer momento.

Todo o histórico é um **log imutável de eventos** (event sourcing); indicadores e análises são derivados por consulta, nunca gravados.

## Privacidade

Local-first radical: a v1 **não declara a permissão `INTERNET`** — sem conta, sem nuvem, sem SDK de terceiros, sem analytics. Dados sensíveis (ex.: medicação) têm salvaguardas reforçadas e ficam fora do export por padrão.

## Documentação

- **[Arquitetura e Especificação v1.0](docs/arquitetura-e-especificacao.md)** — visão e recorte, jornada do usuário, motor de rotinas, mecânica de alarme/NFC, modelo de dados, dicionário de indicadores, mapa de telas, stack Android, riscos, roadmap e decisões registradas (ADRs).

## Estado

- **Especificação v1.0** consolidada (link acima).
- **Sprint 0 entregue:** projeto Android (Kotlin + Jetpack Compose + Material 3 + Hilt), navegação com as três abas, Room com `event_log` append-only, `EventLogger` como escritor único e o **dicionário de indicadores** (seção 8.5) coberto por testes unitários.
- **Sprint 1 entregue:** motor de execução um-passo-por-tela (T4), passo com timer e meta mínima (T5), checklist de saída (T6), celebração (T7), editor de rotinas (T10), rotinas seed da seção 3 e modos manuais noite/manhã na tela Hoje — todos os caminhos gravando eventos no `event_log`.
- **Sprint 2 entregue (pendente de teste físico):** despertador com `setAlarmClock` + re-registro no boot, AlarmActivity em tela cheia sobre o bloqueio (T3) com som `USAGE_ALARM`, leitura NFC que cala o alarme e abre a rotina, rota de fuga de 15 s, gravação da tag, configuração de horários por dia + janela de início, e o checklist de confiança (T1) com "Testar alarme agora". Suíte completa: 33 testes. **Validação em aparelho físico:** [docs/roteiro-teste-fisico-sprint2.md](docs/roteiro-teste-fisico-sprint2.md).
- Próximo passo: **Sprint 3** — notificações (21h, canais), Resgatar o dia (T8) e a tela Hoje real (T2).

## Desenvolvimento

- Abrir no **Android Studio** (JDK 17+). Build e depuração sempre em aparelho físico via USB (seção 15 da especificação).
- Testes do dicionário de indicadores: `./gradlew :app:testDebugUnitTest` — são JVM puros, sem Android nem emulador.
