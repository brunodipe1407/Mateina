package br.com.mateina.data

import br.com.mateina.data.db.dao.RoutineTemplateDao
import br.com.mateina.data.db.dao.StepTemplateDao
import br.com.mateina.data.db.entity.RoutineTemplateEntity
import br.com.mateina.data.db.entity.StepTemplateEntity
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Insere as rotinas seed da v1 (seção 3 da especificação) no primeiro uso.
 * Todos os títulos começam com verbo físico concreto (seção 7).
 * Os horários ficam vazios até o Sprint 2 (alarme e janelas).
 */
@Singleton
class SemeadorDeRotinas @Inject constructor(
    private val rotinas: RoutineTemplateDao,
    private val passos: StepTemplateDao,
) {
    suspend fun garantirRotinasSeed() {
        if (rotinas.contagem() > 0) return

        val manhaId = rotinas.inserir(
            RoutineTemplateEntity(tipo = TipoRotina.MANHA, nome = "Começar a manhã", horarios = "{}"),
        )
        passos.inserirTodos(
            listOf(
                passo(manhaId, 1, "Escovar os dentes", 120),
                passo(manhaId, 2, "Beber um copo de água", 60),
                passo(manhaId, 3, "Abrir a cortina", 30),
                passo(manhaId, 4, "Tomar um banho rápido", 300, minima = "Só molhar o rosto"),
                passo(manhaId, 5, "Vestir a roupa separada", 120),
                StepTemplateEntity(
                    routineId = manhaId,
                    ordem = 6,
                    titulo = "Mexer o corpo por 3 minutos",
                    tipoPasso = TipoPasso.TIMER,
                    duracaoEstimadaSeg = 180,
                    metaMinimaSeg = 180,
                    textoVersaoMinima = "Alongar braços e costas",
                ),
                passo(manhaId, 7, "Ver o primeiro compromisso", 60),
                StepTemplateEntity(
                    routineId = manhaId,
                    ordem = 8,
                    titulo = "Conferir chaves, carteira e crachá",
                    tipoPasso = TipoPasso.CHECKLIST_SAIDA,
                    duracaoEstimadaSeg = 60,
                ),
            ),
        )

        val noiteId = rotinas.inserir(
            RoutineTemplateEntity(tipo = TipoRotina.NOITE, nome = "Preparar o amanhã", horarios = "{}"),
        )
        passos.inserirTodos(
            listOf(
                passo(noiteId, 1, "Separar a roupa de amanhã", 120),
                passo(noiteId, 2, "Colocar o tênis perto da esteira", 60),
                passo(noiteId, 3, "Deixar a garrafa de água pronta", 60),
                passo(noiteId, 4, "Ver o primeiro compromisso de amanhã", 60),
                passo(noiteId, 5, "Escolher a primeira tarefa do trabalho", 120),
            ),
        )
    }

    private fun passo(
        rotinaId: Long,
        ordem: Int,
        titulo: String,
        duracaoSeg: Int,
        minima: String? = null,
    ): StepTemplateEntity = StepTemplateEntity(
        routineId = rotinaId,
        ordem = ordem,
        titulo = titulo,
        tipoPasso = TipoPasso.SIMPLES,
        duracaoEstimadaSeg = duracaoSeg,
        textoVersaoMinima = minima,
    )
}
