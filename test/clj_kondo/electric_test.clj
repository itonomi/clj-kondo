(ns clj-kondo.electric-test
  (:require
   [clj-kondo.test-utils :refer [assert-submaps2 lint!] :rename {assert-submaps2 assert-submaps}]
   [clojure.test :refer [deftest is testing]]))

(deftest electric-context-switching-test
  (testing "e/client switches to cljs context"
    (testing "js/console is valid in e/client"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
                   (e/client (js/console.log \"hello\"))"
                  "--lang" "cljc"))))
    (testing "Thread/sleep is invalid in e/client (cljs context)"
      (assert-submaps
       '({:level :warning
          :message "Unresolved namespace Thread. Are you missing a require?"})
       (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
               (e/client (Thread/sleep 100))"
              "--lang" "cljc"))))

  (testing "e/server switches to clj context"
    (testing "Thread/sleep is valid in e/server"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
                   (e/server (Thread/sleep 100))"
                  "--lang" "cljc"))))
    (testing "js/console is invalid in e/server (clj context)"
      (assert-submaps
       '({:level :warning
          :message "Unresolved namespace js. Are you missing a require?"})
       (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
               (e/server (js/console.log \"hello\"))"
              "--lang" "cljc"))))

  (testing "hyperfiddle.electric (v2) also works"
    (testing "e/client with v2 namespace"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric :as e]))
                   (e/client (js/console.log \"hello\"))"
                  "--lang" "cljc"))))
    (testing "e/server with v2 namespace"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric :as e]))
                   (e/server (Thread/sleep 100))"
                  "--lang" "cljc")))))

  (testing "nested contexts"
    (testing "e/server inside e/client switches back to clj"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
                   (e/client
                     (js/console.log \"client\")
                     (e/server (Thread/sleep 100)))"
                  "--lang" "cljc"))))
    (testing "e/client inside e/server switches back to cljs"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
                   (e/server
                     (Thread/sleep 100)
                     (e/client (js/console.log \"client\")))"
                  "--lang" "cljc"))))
    (testing "deeply nested contexts"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3 :as e]))
                   (e/client
                     (js/console.log \"client1\")
                     (e/server
                       (Thread/sleep 100)
                       (e/client
                         (js/console.log \"client2\"))))"
                  "--lang" "cljc")))))

  (testing "only works for actual hyperfiddle.electric namespaces"
    (testing "works with any alias name"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3 :as electric]))
                   (electric/client (js/console.log \"hello\"))"
                  "--lang" "cljc"))))
    (testing "works with fully qualified names"
      (is (empty?
           (lint! "(ns foo (:require [hyperfiddle.electric3]))
                   (hyperfiddle.electric3/client (js/console.log \"hello\"))"
                  "--lang" "cljc"))))
    (testing "does NOT work for other namespaces with same function names"
      (assert-submaps
       '({:level :warning
          :message "Unresolved namespace js. Are you missing a require?"})
       (lint! "(ns foo (:require [some.other.ns :as e]))
               (e/client (js/console.log \"hello\"))"
              "--lang" "cljc")))))
