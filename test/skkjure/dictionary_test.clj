(ns skkjure.dictionary-test
  (:require
   [clojure.test :as t]
   [skkjure.dictionary :as dictionary])
  (:import
   (java.io File)
   (java.nio.charset Charset)
   (java.nio.file Files)
   (java.nio.file.attribute FileAttribute)))

(defn- dictionary-file [contents encoding]
  (let [file (.toFile (Files/createTempFile "skkjure-" ".jisyo" (make-array FileAttribute 0)))]
    (Files/write (.toPath file) (.getBytes ^String contents (Charset/forName encoding)) (make-array java.nio.file.OpenOption 0))
    file))

(t/deftest load-local-dictionaries
  (let [primary (dictionary-file
                 "\uFEFF;; okuri-nasi entries.\r\n\r\nかな /仮名;phonetic/カナ/\r\nかな /かな/カナ/\r\nかない /家内/\r\nき /木/\r\n"
                 "UTF-8")
        fallback (dictionary-file "かな /カナ/仮名/\nかながわ\t/神奈川/\n" "UTF-8")]
    (try
      (let [index (dictionary/load-index [primary fallback])]
        (t/is (= ["仮名;phonetic" "カナ" "かな" "仮名"] (dictionary/lookup index "かな")))
        (t/is (= [] (dictionary/lookup index "ない")))
        (t/is (= ["かな" "かない" "かながわ"] (dictionary/complete index "かな" 5)))
        (t/is (= ["かな" "かない"] (dictionary/complete index "かな" 2)))
        (t/is (= ["かな"] (dictionary/complete (dictionary/load-index [fallback]) "かな" 1)))
        (t/is (= [] (dictionary/complete index "し" 5))))
      (finally
        (Files/deleteIfExists (.toPath ^File primary))
        (Files/deleteIfExists (.toPath ^File fallback))))))

(t/deftest dictionary-encoding
  (let [file (dictionary-file "かな /仮名/\n" "EUC-JP")]
    (try
      (t/is (= ["仮名"] (dictionary/lookup (dictionary/load-index [file] "EUC-JP") "かな")))
      (t/is (thrown-with-msg? clojure.lang.ExceptionInfo #"Cannot read dictionary .* using UTF-8"
                              (dictionary/load-index [file])))
      (finally
        (Files/deleteIfExists (.toPath ^File file))))))

(t/deftest malformed-entry-reports-its-location
  (doseq [entry ["missing-candidates" "かな //カナ/" "かな /仮名" "かな / /"]]
    (let [file (dictionary-file (str ";; comment\n" entry "\n") "UTF-8")]
      (try
        (t/is (thrown-with-msg? clojure.lang.ExceptionInfo
                                #"Invalid SKK entry in .* at line 2"
                                (dictionary/load-index [file])))
        (finally
          (Files/deleteIfExists (.toPath ^File file)))))))
