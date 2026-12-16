(ns skkjure.serve
  (:require
   [jsonrpc4clj.errors :as errors]
   [jsonrpc4clj.io-server :as io-server]
   [jsonrpc4clj.server :as rpc]
   [skkjure.dictionary :as dictionary]))

(defn app [_req]
  {:status 200
   :body "Hello HTTP!"})

(defn- invalid-params [message]
  {:error (errors/body :invalid-params message nil)})

(defmethod rpc/receive-request "skk/lookup" [_ {::keys [index]} {:keys [key]}]
  (if (dictionary/reading? key)
    {:candidates (dictionary/lookup index key)}
    (invalid-params "key must be a nonempty string without whitespace.")))

(defmethod rpc/receive-request "skk/complete"
  [_ {::keys [index]} {:keys [prefix limit] :or {limit 20}}]
  (cond
    (not (dictionary/reading? prefix))
    (invalid-params "prefix must be a nonempty string without whitespace.")

    (not (and (integer? limit) (<= 1 limit 100)))
    (invalid-params "limit must be an integer from 1 to 100.")

    :else
    {:keys (dictionary/complete index prefix limit)}))

(defn start
  "Start a JSON-RPC stdio server, optionally supplying streams and a dictionary index."
  ([] (start {}))
  ([{:keys [index] :or {index (sorted-map)} :as options}]
   (let [endpoint (io-server/stdio-server (select-keys options [:in :out]))
         completion (rpc/start endpoint {::index index})]
     (vary-meta endpoint assoc ::completion completion))))

(defn await-close [server]
  @(::completion (meta server)))

(defn stop [server]
  (rpc/shutdown server))
