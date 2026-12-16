(ns scripting.test-runner
  (:require [clojure.test :as test]
            [scripting.residia-scripting-test]))

(defn -main [& _]
  (let [{:keys [error fail]} (test/run-tests 'scripting.residia-scripting-test)]
    (when (pos? (+ error fail))
      (System/exit 1))))
