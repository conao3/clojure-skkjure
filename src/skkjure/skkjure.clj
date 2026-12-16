(ns skkjure.skkjure
  (:gen-class)
  (:require
   [clojure.string :as str]
   [com.stuartsierra.component :as component]
   [skkjure.core :as core]
   [skkjure.dictionary :as dictionary]
   [skkjure.serve :as serve]))

(declare commands)

(defn add [a b]
  (+ a b))

(defn eprintln [& args]
  (binding [*out* *err*]
    (apply println args)))

(defn- serve-options [args]
  (loop [[option value & more] args
         options {:paths [] :encoding "UTF-8"}]
    (cond
      (nil? option) options

      (not (#{"--dictionary" "--encoding"} option))
      (throw (ex-info (str "Unknown serve option: " option) {:option option}))

      (or (str/blank? value) (str/starts-with? value "--"))
      (throw (ex-info (str option " requires a value.") {:option option}))

      (= option "--dictionary")
      (recur more (update options :paths conj value))

      :else
      (recur more (assoc options :encoding value)))))

(defn cmd-serve
  "Start the SKK dictionary server over stdio."
  [& args]
  (let [{:keys [paths encoding]} (serve-options (if (= "serve" (first args)) (rest args) args))
        index (dictionary/load-index paths encoding)
        system (component/start-system (core/new-system {:index index}))]
    (try
      (serve/await-close (get-in system [:server :server]))
      (finally
        (component/stop-system system)))))

(defn cmd-help
  "Display available commands."
  [& _args]
  (eprintln "Available commands:")
  (doseq [[k v] commands]
    (eprintln (format "  %s - %s" (name k) (:doc (meta v)))))
  (eprintln "Usage: skkjure serve [--dictionary PATH ...] [--encoding CHARSET]"))

(def commands {:serve #'cmd-serve
               :help #'cmd-help})

(defn -main [& args]
  (if-let [command (get commands (keyword (first args)))]
    (apply command args)
    (do (when (first args)
          (eprintln (format "`%s' is not a skkjure command." (first args))))
        (apply cmd-help args))))
