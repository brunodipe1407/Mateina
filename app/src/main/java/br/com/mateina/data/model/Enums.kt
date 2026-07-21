package br.com.mateina.data.model

/** Tipo de rotina (seção 8.2 — routine_template). */
enum class TipoRotina { NOITE, MANHA }

/** Tipo de micropasso (seção 8.2 — step_template). CONTEXTO é v2. */
enum class TipoPasso { SIMPLES, TIMER, CHECKLIST_SAIDA, CONTEXTO }

/** Modo de execução de uma rotina (payload de ROUTINE_STARTED e dos eventos de passo). */
enum class ModoExecucao { NORMAL, MINIMO, RESGATE }

/** Origem do início de uma rotina (payload de ROUTINE_STARTED). */
enum class OrigemInicio { ALARME, NFC, MANUAL, NOTIFICACAO }

/**
 * Taxonomia completa de eventos (seção 8.3).
 *
 * ADR-05: capturamos tudo desde o dia 1 e exibimos progressivamente — por isso os
 * eventos de features futuras (fricção adaptativa e medicação, v1.1) já constam aqui;
 * o app só passa a emiti-los quando a feature existir.
 */
enum class TipoEvento {
    // Alarme
    ALARM_SCHEDULED,
    ALARM_FIRED,
    ALARM_DISMISSED_NFC,
    ALARM_DISMISSED_ESCAPE,

    // Rotina — payload: modo (ModoExecucao), origem (OrigemInicio), tipoRotina (TipoRotina)
    ROUTINE_STARTED,
    ROUTINE_COMPLETED,
    ROUTINE_ABANDONED,

    // Micropasso — payload: modo, tipoPasso; STEP_STARTED somente em passos TIMER (ADR-06)
    STEP_PRESENTED,
    STEP_STARTED,
    STEP_COMPLETED,
    STEP_MINIMAL,
    STEP_POSTPONED,
    STEP_SKIPPED,
    STEP_SUBSTITUTED,
    STEP_TIMER_EXTENDED,

    // Resgate
    RESCUE_OFFERED,
    RESCUE_ACCEPTED,
    RESCUE_DECLINED,

    // Notificação — payload de NOTIF_ACTION: acao (COMECAR, ADIAR, MINIMA)
    NOTIF_SHOWN,
    NOTIF_ACTION,
    NOTIF_DISMISSED,

    // Fricção adaptativa (v1.1) — payload de FRICTION_ANSWERED: motivo
    FRICTION_ASKED,
    FRICTION_ANSWERED,
    ADJUSTMENT_SUGGESTED,
    ADJUSTMENT_CHOICE,

    // Revisão semanal — payload de REVIEW_CHOICE: escolha (APLICAR, MANTER, OUTRO)
    REVIEW_SHOWN,
    REVIEW_CHOICE,

    // Medicação (v1.1) — payload de MED_MARKED: marcacao (TOMEI, NAO_TOMEI, INCERTO)
    MED_REMINDER_SHOWN,
    MED_MARKED,
}

/** Chaves canônicas do payload JSON do event_log. */
object ChavePayload {
    const val MODO = "modo"
    const val ORIGEM = "origem"
    const val TIPO_ROTINA = "tipoRotina"
    const val TIPO_PASSO = "tipoPasso"
    const val ACAO = "acao"
    const val MOTIVO = "motivo"
    const val ESCOLHA = "escolha"
    const val MARCACAO = "marcacao"
    const val DURACAO_SEG = "duracaoSeg"
    const val HORARIO = "horario"
    const val TESTE = "teste"
}
