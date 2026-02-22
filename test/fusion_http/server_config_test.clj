(ns fusion-http.server-config-test
  (:require
   [clojure.test :refer [deftest is testing use-fixtures]]
   [fusion-http.server :as server]
   [hato.client :as http])
  (:import
   [java.time Duration]))

(def app
  (fn [_req]
    {:status 200
     :body "ok"
     :headers {"content-type" "text/plain"}}))

(deftest server-with-config-options-test
  (testing "server starts with custom configuration options"
    (with-open [_server (server/create app {:port 4003
                                            :context-path "/api"
                                            :compress-by-default false
                                            :keep-alive-timeout 30
                                            :initial-read-timeout 5
                                            :processing-timeout 15
                                            :shutdown-duration 5
                                            :request-buffer-size (* 32 1024)
                                            :response-buffer-size (* 128 1024)
                                            :max-pending-socket-connections 500
                                            :max-request-header-size (* 64 1024)
                                            :max-requests-per-connection 50000
                                            :max-response-chunk-size (* 32 1024)
                                            :minimum-read-throughput 8192
                                            :minimum-write-throughput 8192
                                            :chunked-buffer-size (* 8 1024)
                                            :read-throughput-calculation-delay 10
                                            :write-throughput-calculation-delay 10})]
      (let [response (http/request {:url "http://localhost:4003/test"
                                    :method :get
                                    :throw-exceptions false
                                    :coerce :always
                                    :as :text})]
        (is (= 200 (:status response)))
        (is (= "ok" (:body response)))))))

(deftest server-with-duration-objects-test
  (testing "server accepts java.time.Duration objects for timeout options"
    (with-open [_server (server/create app {:port 4004
                                            :keep-alive-timeout (Duration/ofSeconds 30)
                                            :initial-read-timeout (Duration/ofSeconds 5)
                                            :processing-timeout (Duration/ofMinutes 1)
                                            :shutdown-duration (Duration/ofSeconds 15)})]
      (let [response (http/request {:url "http://localhost:4004/test"
                                    :method :get
                                    :throw-exceptions false
                                    :coerce :always
                                    :as :text})]
        (is (= 200 (:status response)))
        (is (= "ok" (:body response)))))))

(deftest server-with-max-request-body-size-test
  (testing "server accepts max-request-body-size map"
    (with-open [_server (server/create app {:port 4005
                                            :max-request-body-size {"*" (* 64 1024 1024)
                                                                    "application/json" (* 1 1024 1024)}})]
      (let [response (http/request {:url "http://localhost:4005/test"
                                    :method :get
                                    :throw-exceptions false
                                    :coerce :always
                                    :as :text})]
        (is (= 200 (:status response)))
        (is (= "ok" (:body response)))))))

(deftest server-with-defaults-only-test
  (testing "server works with only port specified (backward compatibility)"
    (with-open [_server (server/create app {:port 4006})]
      (let [response (http/request {:url "http://localhost:4006/test"
                                    :method :get
                                    :throw-exceptions false
                                    :coerce :always
                                    :as :text})]
        (is (= 200 (:status response)))
        (is (= "ok" (:body response)))))))
