(ns skkjure.dictionary
  (:require
   [clojure.java.io :as io]
   [clojure.string :as str])
  (:import
   (java.io BufferedReader IOException InputStreamReader)
   (java.nio.charset Charset)))

(defn reading?
  "True for a nonempty SKK reading without whitespace."
  [value]
  (and (string? value) (boolean (re-matches #"(?U)\S+" value))))

(defn- entry [line path line-number]
  (let [line (if (= line-number 1) (str/replace-first line #"^\uFEFF" "") line)]
    (when-not (or (str/blank? line) (str/starts-with? (str/triml line) ";"))
      (let [[_ reading candidate-list] (re-matches #"(?U)(\S+)[ \t]+/(.*)/[ \t]*" line)
            candidates (when candidate-list (str/split candidate-list #"/" -1))]
        (when-not (and candidates (not-any? str/blank? candidates))
          (throw (ex-info (format "Invalid SKK entry in %s at line %d." path line-number)
                          {:path path :line line-number})))
        [reading candidates]))))

(defn- merge-file [index path ^Charset charset]
  (try
    (with-open [stream (io/input-stream (io/file path))
                reader (BufferedReader. (InputStreamReader. stream (.newDecoder charset)))]
      (reduce (fn [acc [line-number line]]
                (if-let [[reading candidates] (entry line path line-number)]
                  (update acc reading #(into [] (distinct) (concat % candidates)))
                  acc))
              index
              (map-indexed (fn [i line] [(inc i) line]) (line-seq reader))))
    (catch IOException cause
      (throw (ex-info (format "Cannot read dictionary %s using %s." path (.name charset))
                      {:path path :encoding (.name charset)}
                      cause)))))

(defn load-index
  "Load local SKK-JISYO files in priority order into a sorted reading index.
  Candidate strings, including annotations, are preserved without evaluation."
  ([paths] (load-index paths "UTF-8"))
  ([paths encoding]
   (let [charset (Charset/forName encoding)]
     (reduce #(merge-file %1 %2 charset) (sorted-map) paths))))

(defn lookup [index reading]
  (get index reading []))

(defn complete [index prefix limit]
  (into []
        (comp (map key)
              (take-while #(str/starts-with? % prefix))
              (take limit))
        (subseq index >= prefix)))
