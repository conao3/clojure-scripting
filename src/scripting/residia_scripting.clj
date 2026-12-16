(ns scripting.residia-scripting
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [hickory.core :as hickory])
  (:import [java.io IOException]
           [java.util Locale]))

(def ^:private ignored-tags #{:script :style :template})
(def ^:private text-break-tags
  #{:address :article :blockquote :dd :div :dl :dt :figcaption :figure
    :h1 :h2 :h3 :h4 :h5 :h6 :hr :li :ol :p :pre :section :table :td :th :tr :ul})

(defn- content-node? [node]
  (and (#{:document :element} (:type node))
       (not (ignored-tags (:tag node)))))

(defn- listing-card? [node]
  (when-let [classes (get-in node [:attrs :class])]
    (let [tokens (set (str/split (.toLowerCase ^String classes Locale/ROOT) #"\s+"))]
      (and (tokens "col-lg") (tokens "bg-white")))))

(defn- text-parts [node]
  (cond
    (string? node) [node]
    (not (content-node? node)) nil
    (= :br (:tag node)) [" "]
    :else
    (let [children (mapcat text-parts (:content node))]
      (if (text-break-tags (:tag node))
        (concat [" "] children [" "])
        children))))

(defn- node-text [node]
  (not-empty (-> (str/join (text-parts node))
                 (str/replace #"(?U)\s+" " ")
                 str/trim)))

(defn- node-href [node]
  (some-> (get-in node [:attrs :href]) str/trim not-empty))

(defn- first-field [nodes tag read-field]
  (some #(when (= tag (:tag %)) (read-field %)) nodes))

(defn- parse-card [card]
  ;; Nested cards are extracted separately; their fields do not belong to this card.
  (let [children #(remove listing-card? (:content %))
        nodes (rest (tree-seq content-node? children card))]
    {:name (first-field nodes :h3 node-text)
     :details (first-field nodes :p node-text)
     :href (first-field nodes :a node-href)}))

(defn parse-listings
  "Extract a vector of listing maps from an HTML string, in document order.

  A listing is an element with both the col-lg and bg-white classes. Its
  first nonblank h3, p and anchor href become :name, :details and :href.
  Missing fields are nil. Link values are trimmed but not resolved against a
  base URL. This function does not make any HTTP requests."
  [html]
  (when-not (string? html)
    (throw (ex-info "Expected an HTML string." {:input-type (type html)})))
  (let [tree (hickory/as-hickory (hickory/parse html))]
    (into [] (comp (filter content-node?)
                   (filter listing-card?)
                   (map parse-card))
          (tree-seq content-node? :content tree))))

(def ^:private usage "Usage: clojure -M:residia <html-file | ->")

(defn- read-html [input]
  (if (= "-" input)
    (slurp (io/reader System/in :encoding "UTF-8"))
    (slurp (io/file input) :encoding "UTF-8")))

(defn- run-cli [args]
  (let [[input] args]
    (cond
      (and (= 1 (count args)) (#{"-h" "--help"} input))
      (do (println usage) 0)

      (or (not= 1 (count args))
          (str/blank? input)
          (and (not= "-" input) (str/starts-with? input "-")))
      (do (binding [*out* *err*] (println usage)) 2)

      :else
      (try
        (prn (parse-listings (read-html input)))
        0
        (catch IOException e
          (binding [*out* *err*]
            (println "Could not read HTML:" (.getMessage e)))
          1)))))

(defn -main [& args]
  (let [status (run-cli args)]
    (when-not (zero? status)
      (System/exit status))))
