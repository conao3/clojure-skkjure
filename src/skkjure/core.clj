(ns skkjure.core
  (:require
   [clojure.tools.logging :as log]
   [com.stuartsierra.component :as component]
   [skkjure.serve :as serve]))

(defrecord Server [server]
  component/Lifecycle
  (start [this]
    (if server
      this
      (do
        (log/info "Starting SKK server")
        (assoc this :server (serve/start (:options this))))))

  (stop [this]
    (if server
      (do
        (serve/stop server)
        (log/info "Stopped SKK server")
        (assoc this :server nil))
      this)))

(defn new-system
  ([] (new-system {}))
  ([options]
   (component/system-map
    :server (map->Server {:options options}))))
