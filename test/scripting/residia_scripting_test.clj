(ns scripting.residia-scripting-test
  (:require [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]
            [scripting.residia-scripting :as residia]))

(deftest extracts-listings-in-document-order
  (let [html (slurp (io/resource "fixtures/listings.html") :encoding "UTF-8")]
    (is (= [{:name "メープルハウス & Annex"
             :details "2003年01月 東京都港区 1R～3LDK"
             :href "/housing/maple?a=1&b=2"}
            {:name "Oak Court" :details "Renovated studios" :href "#oak"}
            {:name "Birch Place" :details nil :href nil}]
           (residia/parse-listings html)))))

(deftest handles-empty-or-unmatched-html
  (is (= [] (residia/parse-listings "")))
  (is (= [] (residia/parse-listings "    ")))
  (is (= [] (residia/parse-listings "<div class='col-lg bg-white-extra'>Different class</div>")))
  (is (= [{:name nil :details nil :href nil}]
         (residia/parse-listings "<div class='BG-WHITE col-lg'></div>"))))

(deftest extracts-text-without-rendering-and-reparsing
  (testing "Separates lines but does not insert spaces inside inline words"
    (is (= [{:name "A < B", :details "One two three and four", :href nil}]
           (residia/parse-listings
            (str "<div class='bg-white col-lg'><h3>A &lt; B</h3>"
                 "<p>One<br>two<br/>three<span> and</span> four"
                 "<!-- not public --><script>not text</script><style>not text</style></p></div>")))))
  (testing "Tolerates missing closing tags"
    (is (= [{:name "Pine", :details "Under renovation", :href nil}]
           (residia/parse-listings
            "<div class='col-lg bg-white'><h3>Pine</h3><p>Under renovation")))))

(deftest nested-cards-do-not-supply-parent-fields
  (is (= [{:name nil, :details "Outer description", :href nil}
          {:name "Inner", :details nil, :href "/inner"}]
         (residia/parse-listings
          (str "<div class='col-lg bg-white'><div class='wrapper'>"
               "<div class='col-lg bg-white'><h3>Inner</h3><a href='/inner'></a></div>"
               "</div><p>Outer description</p></div>")))))

(deftest ignores-inert-listing-markup
  (is (= []
         (residia/parse-listings
          (str "<script class='col-lg bg-white'>not a card</script>"
               "<template class='col-lg bg-white'>"
               "<article class='col-lg bg-white'><h3>Hidden</h3></article></template>")))))

(deftest invalid-input-has-an-actionable-error
  (doseq [input [nil 42 {:body "<p>Not a string</p>"}]]
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"Expected an HTML string"
                          (residia/parse-listings input)))))
