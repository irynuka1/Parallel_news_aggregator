JAVAC   = javac
JAVA    = java
SRC_DIR = src
BIN_DIR = build
OUT_DIR = output
CP      = $(BIN_DIR):libs/*

# Run parameters (paths are resolved to absolute ones since the program runs inside $(OUT_DIR))
THREADS  ?= 4
ARTICLES ?= articles.txt
INPUTS   ?= inputs.txt

.PHONY: build run clean

build:
	mkdir -p $(BIN_DIR)
	$(JAVAC) -cp "libs/*" -d $(BIN_DIR) $(SRC_DIR)/*.java

run: build
	mkdir -p $(OUT_DIR)
	cd $(OUT_DIR) && $(JAVA) -cp "$(abspath $(BIN_DIR)):$(abspath libs)/*" Main $(THREADS) $(abspath $(ARTICLES)) $(abspath $(INPUTS))

clean:
	rm -rf $(BIN_DIR) $(OUT_DIR)
