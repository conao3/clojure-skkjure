(ns skkjure.skkjure-test
  (:require
   [clojure.test :as t]
   [skkjure.skkjure :as c.skkjure]))

(t/deftest add-test
  (t/testing "Adding 2 positive numbers"
    (t/is (= 3 (c.skkjure/add 1 2)))))

(t/deftest help-and-invalid-options
  (let [output (java.io.StringWriter.)
        errors (java.io.StringWriter.)]
    (binding [*out* output *err* errors]
      (c.skkjure/-main "help")
      (t/is (re-find #"--dictionary PATH" (str errors)))
      (t/is (= "" (str output)))))
  (t/is (thrown-with-msg? clojure.lang.ExceptionInfo #"--dictionary requires a value"
                          (c.skkjure/-main "serve" "--dictionary")))
  (t/is (thrown-with-msg? clojure.lang.ExceptionInfo #"Unknown serve option"
                          (c.skkjure/-main "serve" "--unexpected"))))
