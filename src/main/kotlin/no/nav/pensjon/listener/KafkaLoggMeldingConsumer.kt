package no.nav.pensjon.listener

import io.micrometer.core.instrument.Metrics
import jakarta.annotation.PostConstruct
import no.nav.pensjon.controller.LoggMeldingValidator.validateRequest
import no.nav.pensjon.controller.SporingsloggValidationException
import no.nav.pensjon.domain.LoggMelding
import no.nav.pensjon.metrics.MetricsHelper
import no.nav.pensjon.tjeneste.LoggTjeneste
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Service
import tools.jackson.core.JacksonException
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.json.JsonMapper
import java.util.*
import java.util.concurrent.CountDownLatch

@Service
class KafkaLoggMeldingConsumer(
    private val loggTjeneste: LoggTjeneste,
    private val metricsHelper: MetricsHelper,
) {

    private val mapper = JsonMapper.builder()
        .disable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .build()
    private val log = LoggerFactory.getLogger(javaClass)
    private lateinit var kafkaCounter: MetricsHelper.Metric

    @PostConstruct
    fun initMetrics() {
        kafkaCounter = metricsHelper.init("sporingslogg_kafka")
    }

    private val latch = CountDownLatch(6)
    fun getLatch() = latch


    private fun temaJson(hendelse: String): String = try {
        val tema = mapper.readTree(hendelse)["tema"]
        when {
            tema == null -> "*UKJENT*"
            tema.isNull -> "null"
            else -> tema.asString("")
        }
    } catch (_: JacksonException) {
        "*UKJENT*"
    }

    @KafkaListener(
        containerFactory = "aivenKafkaListenerContainerFactory",
        topics = ["\${kafka.sporingslogg.aiventopic}"],
        groupId = "\${kafka.sporingslogg.aivengroupid}"
    )
    fun sporingsloggConsumer(hendelse: String, cr: ConsumerRecord<Int, String>, acknowledgment: Acknowledgment) {
        MDC.putCloseable("x_request_id", UUID.randomUUID().toString()).use {
            kafkaCounter.measure {
                MDC.put("tema",temaJson(hendelse))
                log.info("*** Innkommende hendelse. Offset: ${cr.offset()}, Partition: ${cr.partition()}")

                val loggMelding: LoggMelding = try {
                    LoggMelding.fromJson(hendelse)
                } catch (e: Exception) {
                    log.error("Mottatt sporingsmelding kan ikke deserialiseres, må evt rettes og sendes inn på nytt.", e)
                    acknowledgment.acknowledge()
                    return@measure
                }

                try {
                    log.info("Prøver å validere innkommende melding, tema: ${loggMelding.tema}")
                    validateRequest(loggMelding)
                } catch (sve: SporingsloggValidationException) {
                    log.error("Mottatt sporingsmelding kan ikke valideres, må evt rettes og sendes inn på nytt. feil: ${sve.message}", sve)
                    acknowledgment.acknowledge()
                    return@measure
                }

                try {
                    val loggId = loggTjeneste.lagreLoggInnslag(LoggMelding.checkForAndEncode(loggMelding))
                    loggMelding.tema?.let { countEnhet(it) } //metrics from who. .
                    val melding = "ID: $loggId, tema: ${loggMelding.tema}, mottaker: ${loggMelding.mottaker}"
                    log.info("Lagret melding med unik: $melding")
                    log.debug("Loggelding lagret: TEMA: ${loggMelding.tema}, Grunnlag: ${loggMelding.behandlingsGrunnlag}, Mottaker: ${loggMelding.mottaker}, Leverandør: ${loggMelding.leverandoer}")

                    acknowledgment.acknowledge()
                    log.info("*** Acket, klar for neste loggmelding.. .")
                } catch (e: Exception) {
//                    if (loggMelding.tema == "NYK!" && checkForErrorMsgAndAck(e.message)) {
//                        acknowledgment.acknowledge()
//                        log.error("Feilet ved lagre LoggInnslag, må evt rettes og sendes inn på nytt, melding: ${e.message}", e)
//                        return@measure
//                    }
                    log.error("Feilet ved lagre LoggInnslag, melding: ${e.message}", e)
                    Thread.sleep(3000L) //sleep 3sek..
                    throw Exception("Feilet ved lagre LoggInnslag", e)
                }
                MDC.remove("tema")
            }
        }
        latch.countDown()
    }

    private fun checkForErrorMsgAndAck(errmsg: String?): Boolean {
        val msg = errmsg ?: return false
        return when {
            msg.contains("ORA-12899") -> true
            else -> false
        }
    }

    private fun countEnhet(tema: String) {
        try {
            Metrics.counter("LoggInnslag",   "tema", tema).increment()
        } catch (e: Exception) {
            log.warn("Metrics feilet på enhet: $tema")
        }
    }


}