package uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.client

import io.netty.channel.ConnectTimeoutException
import org.springframework.core.codec.CodecException
import org.springframework.http.HttpStatusCode
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClientRequestException
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono
import uk.gov.justice.digital.hmpps.hmppselectronicmonitoringcreateanorderapi.service.EventService
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.TimeSource

// this is a helper/fallback class for interpreting low quality responses when calling upstream
@Component
class FmsCallTelemetry(private val eventService: EventService) {
  internal fun <T> observe(operation: String, call: Observation.() -> T): T {
    val start = TimeSource.Monotonic.markNow()
    val observation = Observation()
    var completed = false
    try {
      return observation.call().also { completed = true }
    } finally {
      val failure = observation.failure ?: if (completed) null else Failure("client_error")
      if (failure != null) {
        eventService.recordDiagnosticEvent(
          "FMS_Dependency_Call",
          buildMap {
            put("operation", operation)
            put("outcome", "failure")
            put("failureCategory", failure.category)
            failure.status?.let { put("httpStatusCode", it.toString()) }
          },
          start.elapsedNow().inWholeMilliseconds,
        )
      }
    }
  }

  internal class Observation {
    private val observedFailure = AtomicReference<Failure>()
    val failure: Failure? get() = observedFailure.get()

    fun httpError(status: HttpStatusCode) {
      observedFailure.set(Failure("http_error", status.value()))
    }

    fun responseError() {
      observedFailure.compareAndSet(null, Failure("response_error"))
    }

    fun <T : Any> Mono<T>.blockObserved(): T? = doOnError { error ->
      observedFailure.compareAndSet(null, classify(error))
    }.block().also { if (it == null) responseError() }

    // infer the failure category from the exception type, and set it if not already set
    private fun classify(error: Throwable): Failure = when {
      error is WebClientResponseException && error.statusCode.isError -> Failure("http_error", error.statusCode.value())
      generateSequence(error) { it.cause }.any {
        it is TimeoutException || it is io.netty.handler.timeout.TimeoutException || it is ConnectTimeoutException
      } -> Failure("timeout")
      error is WebClientRequestException -> Failure("transport_error")
      error is CodecException -> Failure("response_error")
      else -> Failure("client_error")
    }
  }

  internal data class Failure(val category: String, val status: Int? = null)
}
