JAVAC = javac
JAVA = java

CLASSPATH = .:./libs/*

SOURCES = $(wildcard *.java)

build:
	$(JAVAC) -cp "$(CLASSPATH)" $(SOURCES)

run:
	$(JAVA) -cp "$(CLASSPATH)" Main $(ARGS)

clean:
	rm -f *.class *.txt