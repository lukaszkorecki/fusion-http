(ns fusion-http.server
  (:require [fusion-http.server.ring :as ring]
            [fusion-http.impl.logger :as logger])
  (:import [io.fusionauth.http.server
            HTTPServer
            HTTPListenerConfiguration

            HTTPHandler HTTPRequest HTTPResponse]
           [io.fusionauth.http.log
            LoggerFactory
            Logger]
           [java.time Duration]
           [java.nio.file Path]))

(set! *warn-on-reflection* true)

(def logger-factory ^LoggerFactory (logger/factory))

(def ^:private ^Logger default-logger
  (LoggerFactory/.getLogger logger-factory HTTPServer))

;; XXX: only synchronous handlers supported for now, no async
;; but that might not matter since FusionAuth HTTP server handles threading via virtual threads

(defn- ->duration
  "Converts a value to java.time.Duration. Accepts a Duration instance or a number of seconds."
  ^Duration [v]
  (if (instance? Duration v)
    v
    (Duration/ofSeconds (long v))))

(defn ring-fn->handler [handler]
  (reify HTTPHandler
    (^void handle [_this ^HTTPRequest request ^HTTPResponse response]
      (try
        (->> (ring/->req-map request)
             handler
             (ring/->http-response response))
        (catch Exception e
          (Logger/.error default-logger "Error processing request" e)
          (ring/->http-response response {:status 500
                                          :body (str "Internal Server Error: " (ex-message e))
                                          :headers {"content-type" "text/plain"}}))))))

(defn create [ring-handler {:keys [port
                                    context-path
                                    compress-by-default
                                    base-dir
                                    initial-read-timeout
                                    keep-alive-timeout
                                    processing-timeout
                                    shutdown-duration
                                    request-buffer-size
                                    response-buffer-size
                                    max-pending-socket-connections
                                    max-request-body-size
                                    max-request-header-size
                                    max-requests-per-connection
                                    max-response-chunk-size
                                    minimum-read-throughput
                                    minimum-write-throughput
                                    max-bytes-to-drain
                                    chunked-buffer-size
                                    read-throughput-calculation-delay
                                    write-throughput-calculation-delay]
                             :or {port 3000}
                             :as _options}]
  {:pre [(fn? ring-handler)
         (integer? port)]}
  (let [^HTTPServer server
        (-> (doto (HTTPServer.)
              (.withHandler (ring-fn->handler ring-handler))
              (.withListener (HTTPListenerConfiguration. port))
              (.withLoggerFactory logger-factory))
            (cond->
              context-path (.withContextPath context-path)
              (some? compress-by-default) (.withCompressByDefault (boolean compress-by-default))
              base-dir (.withBaseDir (Path/of (str base-dir) (into-array String [])))
              initial-read-timeout (.withInitialReadTimeout (->duration initial-read-timeout))
              keep-alive-timeout (.withKeepAliveTimeoutDuration (->duration keep-alive-timeout))
              processing-timeout (.withProcessingTimeoutDuration (->duration processing-timeout))
              shutdown-duration (.withShutdownDuration (->duration shutdown-duration))
              request-buffer-size (.withRequestBufferSize (int request-buffer-size))
              response-buffer-size (.withResponseBufferSize (int response-buffer-size))
              max-pending-socket-connections (.withMaxPendingSocketConnections (int max-pending-socket-connections))
              max-request-body-size (.withMaxRequestBodySize max-request-body-size)
              max-request-header-size (.withMaxRequestHeaderSize (int max-request-header-size))
              max-requests-per-connection (.withMaxRequestsPerConnection (int max-requests-per-connection))
              max-response-chunk-size (.withMaxResponseChunkSize (int max-response-chunk-size))
              minimum-read-throughput (.withMinimumReadThroughput (long minimum-read-throughput))
              minimum-write-throughput (.withMinimumWriteThroughput (long minimum-write-throughput))
              max-bytes-to-drain (.withMaximumBytesToDrain (int max-bytes-to-drain))
              chunked-buffer-size (.withChunkedBufferSize (int chunked-buffer-size))
              read-throughput-calculation-delay (.withReadThroughputCalculationDelayDuration (->duration read-throughput-calculation-delay))
              write-throughput-calculation-delay (.withWriteThroughputCalculationDelayDuration (->duration write-throughput-calculation-delay))))]
    (.start server)))
