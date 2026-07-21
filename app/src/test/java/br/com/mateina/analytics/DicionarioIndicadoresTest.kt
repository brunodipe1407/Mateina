package br.com.mateina.analytics

import br.com.mateina.data.model.ModoExecucao
import br.com.mateina.data.model.OrigemInicio
import br.com.mateina.data.model.TipoPasso
import br.com.mateina.data.model.TipoRotina
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes do dicionário de indicadores (seção 8.5) com dados sintéticos —
 * critério de aceite do Sprint 0: todas as fórmulas passam.
 */
class DicionarioIndicadoresTest {

    private val zona = ZoneId.of("America/Sao_Paulo")
    private val dicionario = DicionarioIndicadores(zona)

    private val dia1: LocalDate = LocalDate.of(2026, 7, 6)
    private val semana = Periodo(dia1, dia1.plusDays(6))

    // ------------------------------------------------- 1. Taxa de ativação

    @Test
    fun `taxa de ativacao conta dias distintos com inicio da manha`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1)
        cenario.inicioDeRotina(dia1, hora = "09:00") // mesmo dia conta uma vez
        cenario.inicioDeRotina(dia1.plusDays(2))

        assertEquals(Taxa(2, 7), dicionario.taxaDeAtivacao(cenario.construir(), semana))
    }

    @Test
    fun `taxa de ativacao inclui modos minimo e resgate`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1, modo = ModoExecucao.MINIMO)
        cenario.inicioDeRotina(
            dia1.plusDays(1),
            hora = "11:00",
            modo = ModoExecucao.RESGATE,
            origem = OrigemInicio.MANUAL,
        )

        // Retomada é sucesso (ADR-07): o dia resgatado conta como ativado.
        assertEquals(Taxa(2, 7), dicionario.taxaDeAtivacao(cenario.construir(), semana))
    }

    @Test
    fun `taxa de ativacao ignora rotina noturna e eventos fora do periodo`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1, hora = "21:00", tipoRotina = TipoRotina.NOITE)
        cenario.inicioDeRotina(dia1.minusDays(1))
        cenario.inicioDeRotina(dia1.plusDays(10))

        assertEquals(Taxa(0, 7), dicionario.taxaDeAtivacao(cenario.construir(), semana))
    }

    @Test
    fun `periodo inclui as datas de inicio e de fim`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1, hora = "00:30")
        cenario.inicioDeRotina(dia1.plusDays(6), hora = "23:30")

        assertEquals(Taxa(2, 7), dicionario.taxaDeAtivacao(cenario.construir(), semana))
    }

    // ---------------------------------------------- 2. Preparação noturna

    @Test
    fun `preparacao noturna conta dias com inicio da rotina da noite`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1, hora = "21:00", tipoRotina = TipoRotina.NOITE)
        cenario.inicioDeRotina(dia1.plusDays(1), hora = "21:40", tipoRotina = TipoRotina.NOITE)
        cenario.inicioDeRotina(dia1.plusDays(2)) // manhã não entra aqui

        assertEquals(Taxa(2, 7), dicionario.preparacaoNoturna(cenario.construir(), semana))
    }

    // ------------------------------------------------- 3. Início na janela

    @Test
    fun `inicio na janela usa apenas dias com inicio como denominador`() {
        val janela = JanelaInicio(LocalTime.of(6, 45), LocalTime.of(7, 30))
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1, hora = "07:00") // dentro
        cenario.inicioDeRotina(dia1.plusDays(1), hora = "08:15") // fora
        cenario.inicioDeRotina(dia1.plusDays(2), hora = "06:50") // dentro
        // dias 4 a 7 sem início: não entram no denominador

        assertEquals(Taxa(2, 3), dicionario.inicioNaJanela(cenario.construir(), semana, janela))
    }

    @Test
    fun `inicio na janela considera o primeiro inicio do dia`() {
        val janela = JanelaInicio(LocalTime.of(6, 45), LocalTime.of(7, 30))
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1, hora = "06:00") // primeiro: fora da janela
        cenario.inicioDeRotina(dia1, hora = "07:10") // reinício não substitui o primeiro
        cenario.inicioDeRotina(dia1.plusDays(1), hora = "07:00") // dentro

        assertEquals(Taxa(1, 2), dicionario.inicioNaJanela(cenario.construir(), semana, janela))
    }

    // ----------------------------------------------- 4. Latência de início

    @Test
    fun `latencia de inicio usa a mediana e nao a media`() {
        val cenario = ConstrutorDeCenario(zona)
        val latenciasSegundos = listOf(10L, 20L, 30L, 600L) // média seria 165 s
        latenciasSegundos.forEachIndexed { indice, segundos ->
            val dia = dia1.plusDays(indice.toLong())
            val instancia = cenario.inicioDeRotina(dia)
            cenario.passoApresentado(dia, "07:00:00", instancia, passo = 1)
            cenario.passoConcluido(dia, LocalTime.of(7, 0).plusSeconds(segundos).toString(), instancia, passo = 1)
        }

        // Mediana de contagem par: média das duas centrais (20 e 30).
        assertEquals(
            Duration.ofSeconds(25),
            dicionario.latenciaDeInicio(cenario.construir(), semana),
        )
    }

    @Test
    fun `latencia de passo timer usa o evento de iniciar`() {
        val cenario = ConstrutorDeCenario(zona)
        val instancia = cenario.inicioDeRotina(dia1)
        cenario.passoApresentado(dia1, "07:00:00", instancia, passo = 5, tipoPasso = TipoPasso.TIMER)
        cenario.passoIniciado(dia1, "07:00:45", instancia, passo = 5)
        cenario.passoConcluido(dia1, "07:05:00", instancia, passo = 5, tipoPasso = TipoPasso.TIMER)

        // Modelo híbrido (ADR-06): no TIMER a latência real é apresentada → iniciada.
        assertEquals(
            Duration.ofSeconds(45),
            dicionario.latenciaDeInicio(cenario.construir(), semana),
        )
    }

    @Test
    fun `latencia sem dados retorna nulo`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.inicioDeRotina(dia1) // rotina iniciada, mas nenhum passo apresentado

        assertNull(dicionario.latenciaDeInicio(cenario.construir(), semana))
    }

    @Test
    fun `mediana de contagem impar e o valor central`() {
        val duracoes = listOf(10L, 600L, 20L).map(Duration::ofSeconds)
        assertEquals(Duration.ofSeconds(20), DicionarioIndicadores.mediana(duracoes))
        assertNull(DicionarioIndicadores.mediana(emptyList()))
    }

    // ----------------------------------------------- 5. Taxa de retomada

    @Test
    fun `taxa de retomada exige aceite e desfecho positivo no dia`() {
        val cenario = ConstrutorDeCenario(zona)

        // Dia 1: oferta aceita com conclusão em modo resgate → conta.
        cenario.resgateOferecido(dia1)
        cenario.resgateAceito(dia1)
        val resgate = cenario.inicioDeRotina(
            dia1,
            hora = "10:06",
            modo = ModoExecucao.RESGATE,
            origem = OrigemInicio.MANUAL,
        )
        cenario.passoConcluido(dia1, "10:08", resgate, passo = 1, modo = ModoExecucao.RESGATE)

        // Dia 2: oferta ignorada.
        cenario.resgateOferecido(dia1.plusDays(1))

        // Dia 3: oferta aceita, mas sem desfecho positivo (só adiou).
        cenario.resgateOferecido(dia1.plusDays(2))
        cenario.resgateAceito(dia1.plusDays(2))
        cenario.passoAdiado(dia1.plusDays(2), "10:10", passo = 1, modo = ModoExecucao.RESGATE)

        assertEquals(Taxa(1, 3), dicionario.taxaDeRetomada(cenario.construir(), semana))
    }

    @Test
    fun `taxa com denominador zero tem valor nulo`() {
        val taxa = dicionario.taxaDeRetomada(emptyList(), semana)
        assertEquals(Taxa(0, 0), taxa)
        assertNull(taxa.valor)
    }

    // ------------------------------------- 6. Meta mínima de movimento

    @Test
    fun `versao minima do passo timer conta como sucesso pleno`() {
        val cenario = ConstrutorDeCenario(zona)
        cenario.passoConcluido(dia1, "07:20", passo = 6, tipoPasso = TipoPasso.TIMER)
        cenario.passoMinimo(dia1.plusDays(1), "07:25", passo = 6, tipoPasso = TipoPasso.TIMER)
        cenario.passoMinimo(dia1.plusDays(2), "07:25", passo = 2) // SIMPLES: não é movimento

        // Concluída e mínima têm o MESMO peso (ADR-08): 2 dias de meta cumprida.
        assertEquals(Taxa(2, 7), dicionario.metaMinimaDeMovimento(cenario.construir(), semana))
    }

    // ------------------------------------------------- 7. Funil da rotina

    @Test
    fun `funil usa denominador fixo de dias com rotina iniciada`() {
        val cenario = ConstrutorDeCenario(zona)
        val instancias = (0L..3L).map { deslocamento ->
            val dia = dia1.plusDays(deslocamento)
            dia to cenario.inicioDeRotina(dia)
        }

        // Etapa 1: positiva em 3 dos 4 dias; pulada no último.
        instancias.take(3).forEach { (dia, instancia) ->
            cenario.passoConcluido(dia, "07:02", instancia, passo = 1)
        }
        cenario.passoPulado(instancias[3].first, "07:02", instancias[3].second, passo = 1)

        // Etapa 2: positiva em 2 dias; adiada no terceiro; ausente no quarto.
        cenario.passoConcluido(instancias[0].first, "07:05", instancias[0].second, passo = 2)
        cenario.passoMinimo(instancias[1].first, "07:05", instancias[1].second, passo = 2)
        cenario.passoAdiado(instancias[2].first, "07:05", instancias[2].second, passo = 2)

        // Rotina da noite não entra no funil da manhã.
        val noite = cenario.inicioDeRotina(dia1, hora = "21:00", tipoRotina = TipoRotina.NOITE)
        cenario.passoConcluido(dia1, "21:05", noite, passo = 99)

        val funil = dicionario.funilDaRotina(cenario.construir(), semana)

        // ADR-12: o denominador da etapa 2 segue sendo os 4 dias iniciados,
        // mesmo com atrito a montante na etapa 1.
        assertEquals(Taxa(3, 4), funil.getValue(1L))
        assertEquals(Taxa(2, 4), funil.getValue(2L))
        assertFalse(funil.containsKey(99L))
    }

    // ------------------------------------------------- 8. Ponto de atrito

    @Test
    fun `ponto de atrito soma adiados pulados e nao iniciados`() {
        val cenario = ConstrutorDeCenario(zona)
        val i1 = cenario.inicioDeRotina(dia1)
        val i2 = cenario.inicioDeRotina(dia1.plusDays(1))
        val i3 = cenario.inicioDeRotina(dia1.plusDays(2))

        // Etapa 7: um adiamento e um pulo = 2 pontos de atrito.
        cenario.passoAdiado(dia1, "07:10", i1, passo = 7)
        cenario.passoPulado(dia1.plusDays(1), "07:10", i2, passo = 7)

        // Etapa 8: apresentada sem desfecho em dois dias + um adiamento = 3 pontos.
        cenario.passoApresentado(dia1, "07:12", i1, passo = 8)
        cenario.passoApresentado(dia1.plusDays(1), "07:12", i2, passo = 8)
        cenario.passoAdiado(dia1.plusDays(2), "07:12", i3, passo = 8)

        // Etapa 1: concluída não gera atrito.
        cenario.passoConcluido(dia1, "07:01", i1, passo = 1)

        assertEquals(8L, dicionario.pontoDeAtrito(cenario.construir(), semana))
    }

    @Test
    fun `ponto de atrito sem eventos negativos e nulo`() {
        val cenario = ConstrutorDeCenario(zona)
        val instancia = cenario.inicioDeRotina(dia1)
        cenario.passoApresentado(dia1, "07:00", instancia, passo = 1)
        cenario.passoConcluido(dia1, "07:02", instancia, passo = 1)

        assertNull(dicionario.pontoDeAtrito(cenario.construir(), semana))
    }

    // ------------------------------------------------------ 9. Facilitador

    @Test
    fun `facilitador compara ativacao por preparacao na vespera com n dos grupos`() {
        val periodo = Periodo(dia1, dia1.plusDays(5))
        val cenario = ConstrutorDeCenario(zona)

        // Preparações noturnas: véspera do período e duas noites dentro dele.
        cenario.inicioDeRotina(dia1.minusDays(1), hora = "21:00", tipoRotina = TipoRotina.NOITE)
        cenario.inicioDeRotina(dia1, hora = "21:00", tipoRotina = TipoRotina.NOITE)
        cenario.inicioDeRotina(dia1.plusDays(1), hora = "21:00", tipoRotina = TipoRotina.NOITE)

        // Manhãs iniciadas: dias 1, 2 e 3 (grupo com véspera) e dia 5 (grupo sem).
        cenario.inicioDeRotina(dia1)
        cenario.inicioDeRotina(dia1.plusDays(1))
        cenario.inicioDeRotina(dia1.plusDays(2))
        cenario.inicioDeRotina(dia1.plusDays(4))

        val comparacao = dicionario.facilitadorPreparacaoNoturna(cenario.construir(), periodo)

        // Sempre com o n dos dois grupos à vista (ADR-11): 3 dias em cada grupo.
        assertEquals(Taxa(3, 3), comparacao.comPreparacao)
        assertEquals(Taxa(1, 3), comparacao.semPreparacao)
    }

    // ------------------------------------------------ 10. Retomadas no mês

    @Test
    fun `retomadas no periodo contam dias e nao eventos`() {
        val cenario = ConstrutorDeCenario(zona)

        // Dois desfechos positivos de resgate no mesmo dia = 1 dia retomado.
        cenario.passoConcluido(dia1, "11:00", passo = 1, modo = ModoExecucao.RESGATE)
        cenario.passoMinimo(dia1, "11:10", passo = 2, modo = ModoExecucao.RESGATE)

        // Substituição em modo resgate também é desfecho positivo (seção 8.4).
        cenario.passoSubstituido(dia1.plusDays(2), "15:00", passo = 3, modo = ModoExecucao.RESGATE)

        // Conclusão normal não é retomada.
        cenario.passoConcluido(dia1.plusDays(3), "07:10", passo = 1)

        assertEquals(2, dicionario.retomadasNoPeriodo(cenario.construir(), semana))
    }

    // ----------------------------------------------- Limiares de exibição

    @Test
    fun `limiar minimo de dias para analise e sete`() {
        assertFalse(LimiaresProduto.baseSuficiente(6))
        assertTrue(LimiaresProduto.baseSuficiente(7))
    }
}
