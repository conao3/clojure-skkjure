(ns skkjure.serve-test
  (:require
   [clojure.test :as t]
   [com.stuartsierra.component :as component]
   [skkjure.core :as core]
   [skkjure.serve :as serve])
  (:import
   (java.io ByteArrayOutputStream PipedInputStream PipedOutputStream)
   (java.util.concurrent LinkedBlockingQueue TimeUnit)))

(defn- send-frame [^PipedOutputStream client message]
  (let [body (.getBytes ^String message "UTF-8")
        header (.getBytes (str "Content-Length: " (alength body) "\r\n\r\n") "US-ASCII")]
    (.write client header)
    (.write client body)
    (.flush client)))

(t/deftest stdio-requests-and-lifecycle
  (let [replies (LinkedBlockingQueue.)
        output (proxy [ByteArrayOutputStream] []
                 (flush []
                   (.offer replies (.toString ^ByteArrayOutputStream this "UTF-8"))
                   (.reset ^ByteArrayOutputStream this)))]
    (with-open [input (PipedInputStream.)
                client (PipedOutputStream. input)]
      (let [stopped (core/new-system {:in input
                                      :out output
                                      :index (sorted-map "かな" ["仮名"] "かない" ["家内"])})
            running (component/start-system stopped)
            endpoint (get-in running [:server :server])]
        (try
          (t/is (= stopped (component/stop-system stopped)))
          (t/is (identical? endpoint (get-in (component/start-system running) [:server :server])))
          (doseq [[request expected] [["{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"skk/lookup\",\"params\":{\"key\":\"かな\"}}" #"\"candidates\":\[\"仮名\"\]"]
                                      ["{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"skk/lookup\",\"params\":{\"key\":\"absent\"}}" #"\"candidates\":\[\]"]
                                      ["{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"skk/lookup\",\"params\":{\"key\":\" \"}}" #"\"code\":-32602"]
                                      ["{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"skk/complete\",\"params\":{\"prefix\":\"か\",\"limit\":1}}" #"\"keys\":\[\"かな\"\]"]
                                      ["{\"jsonrpc\":\"2.0\",\"id\":5,\"method\":\"skk/complete\",\"params\":{\"prefix\":\"か\",\"limit\":null}}" #"\"code\":-32602"]
                                      ["{\"jsonrpc\":\"2.0\",\"id\":6,\"method\":\"unknown\"}" #"\"code\":-32601"]]]
            (send-frame client request)
            (let [reply (.poll replies 5 TimeUnit/SECONDS)]
              (t/is (re-find #"^Content-Length: \d+\r\n\r\n" (or reply "")))
              (t/is (re-find expected (or reply "")))))
          (.close client)
          (let [closed (future (serve/await-close endpoint))]
            (try
              (t/is (= :done (deref closed 5000 ::timed-out)))
              (finally
                (future-cancel closed))))
          (finally
            (let [stopped-again (component/stop-system running)]
              (t/is (nil? (get-in stopped-again [:server :server])))
              (t/is (= stopped-again (component/stop-system stopped-again))))))))))
