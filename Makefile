JAVAC = javac
JAVA = java

CLASSPATH = .:./*

SOURCES = $(wildcard *.java)

.PHONY: build run clean

build:
	$(JAVAC) -cp "$(CLASSPATH)" -d . $(SOURCES)

run:
	$(JAVA) -cp "$(CLASSPATH)" Tema1 $(ARGS)

clean:
	rm -f *.class *.txt